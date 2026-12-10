package com.hairconsultant.app.ui.imageupload

import com.hairconsultant.app.data.remote.gemini.isConnectionOrServiceProblem
import com.hairconsultant.app.data.remote.gemini.friendlyAiProblem
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.hairconsultant.app.data.analysis.FaceAnalyzer
import com.hairconsultant.app.data.analysis.HairLengthScale
import com.hairconsultant.app.data.analysis.NoFaceDetectedException
import com.hairconsultant.app.data.local.ScanPhotoStore
import com.hairconsultant.app.data.remote.firebase.AuthRepository
import com.hairconsultant.app.data.remote.firebase.MediaStorageRepository
import com.hairconsultant.app.data.recommendation.HairstyleRecommender
import com.hairconsultant.app.data.remote.gemini.ExtractedPreferences
import com.hairconsultant.app.data.remote.gemini.GeminiChatRepository
import com.hairconsultant.app.data.remote.gemini.asksToSeeHairstyles
import com.hairconsultant.app.data.remote.gemini.GeminiImageRepository
import com.hairconsultant.app.data.analysis.fixedLength
import com.hairconsultant.app.data.analysis.lengthFixChoices
import com.hairconsultant.app.data.analysis.withLengthLabelFor
import com.hairconsultant.app.data.remote.gemini.describeColoringForChatContext
import com.hairconsultant.app.data.remote.gemini.describeForChatContext
import com.hairconsultant.app.data.remote.gemini.describeHairLengthForChatContext
import com.hairconsultant.app.data.remote.gemini.hairLengthPhrase
import com.hairconsultant.app.data.remote.gemini.haircutsNamedIn
import com.hairconsultant.app.data.remote.gemini.skinScanSentence
import com.hairconsultant.app.data.remote.gemini.unsureSentence
import com.hairconsultant.app.data.repository.ConsultationRepository
import com.hairconsultant.app.data.repository.UserRepository
import com.hairconsultant.app.domain.model.Consultation
import com.hairconsultant.app.domain.model.ConsultationSource
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.Gender
import com.hairconsultant.app.domain.model.HairLength
import com.hairconsultant.app.domain.model.HairColor
import com.hairconsultant.app.domain.model.HairTexture
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.domain.model.SAVED_LOOK_ID_PREFIX
import com.hairconsultant.app.domain.model.ScanResult
import com.hairconsultant.app.domain.model.TreatmentPreference
import com.hairconsultant.app.ui.chatbot.ChatBotController
import com.hairconsultant.app.ui.chatbot.ChatBotUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class ImageUploadStage { IDLE, ANALYZING, CONFIRM_RESULT, ASK_FIX, CONSULTING, RECOMMENDING, SUGGESTIONS }

enum class UploadFixTarget { FACE_SHAPE, HAIR_LENGTH, HAIR_TEXTURE }

data class ImageUploadUiState(
    val stage: ImageUploadStage = ImageUploadStage.IDLE,
    val sourceImageUri: Uri? = null,
    val scanResult: ScanResult? = null,
    val desiredLength: HairLength? = null,
    val desiredTexture: HairTexture? = null,
    val desiredTreatment: TreatmentPreference? = null,
    val fixTarget: UploadFixTarget? = null,
    val afterRescan: Boolean = false,
    val suggestions: List<Haircut> = emptyList(),
    val selectedHaircut: Haircut? = null,
    val isGenerating: Boolean = false,
    val generatedImageUri: Uri? = null,
    /** The id the preview on screen is, or would be, saved to Favorites under; null when none is showing. */
    val lookId: String? = null,
    /** Shown over a preview that may not match its style (the AI kept the person's hair or length). */
    val previewNote: String? = null,
    val generationError: String? = null,
    val remoteSourceImageUrl: String? = null,
    val remoteResultImageUrl: String? = null
)

class ImageUploadViewModel(
    private val faceAnalyzer: FaceAnalyzer,
    private val recommender: HairstyleRecommender,
    private val geminiImageRepository: GeminiImageRepository,
    private val chatRepository: GeminiChatRepository,
    val chatBot: ChatBotController,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val consultationRepository: ConsultationRepository,
    private val mediaStorageRepository: MediaStorageRepository,
    scanPhotoStore: ScanPhotoStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImageUploadUiState())
    val uiState: StateFlow<ImageUploadUiState> = _uiState

    val chatState: StateFlow<ChatBotUiState> = chatBot.state.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ChatBotUiState()
    )

    /** Whether the preview on screen is in the user's Favorites, read from storage so removing it in Profile shows here too. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val isLookSaved: StateFlow<Boolean> = combine(
        _uiState.map { it.lookId }.distinctUntilChanged(),
        authRepository.currentUser.flatMapLatest { user ->
            user?.let { consultationRepository.observeFavorites(it.uid) } ?: flowOf(emptyList())
        }
    ) { lookId, favorites -> lookId != null && favorites.any { it.id == lookId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /** The signed-in user's latest Face Scan frame, offered as a photo; null until they've scanned. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val scanPhotoUri: StateFlow<Uri?> = authRepository.currentUser.flatMapLatest { user ->
        user?.let { scanPhotoStore.observe(it.uid) } ?: flowOf(null)
    }
        .map { file -> file?.let(Uri::fromFile) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Claims the shared chatbot's next reply whenever Image Upload becomes the active screen. */
    fun activateChat() {
        chatBot.setHandler { text -> handleFreeText(text) }
    }

    private var consultationId = UUID.randomUUID().toString()

    /** When the current scan started; everything from here on is this consultation's conversation. */
    private var consultationStartedAt = 0L

    fun onImagePicked(uri: Uri) {
        consultationId = UUID.randomUUID().toString()
        previews.clear()
        generating.clear()
        _uiState.update {
            ImageUploadUiState(sourceImageUri = uri, stage = ImageUploadStage.ANALYZING)
        }
        analyzePhoto(uri)
    }

    /**
     * The photo analysis running now. A newer photo, a rescan or another sign-in cancels it, so an
     * earlier photo's result can't land on the one on screen (Change photo works mid-analysis).
     */
    private var analysisJob: Job? = null

    private fun analyzePhoto(uri: Uri) {
        analysisJob?.cancel()
        chatBot.setOpen(true)
        consultationStartedAt = System.currentTimeMillis()
        chatBot.pushBotMessage("Got your photo! Analyzing your face shape and hair now...")
        analysisJob = viewModelScope.launch {
            try {
                val result = faceAnalyzer.analyzeImage(uri).withLengthLabelFor(profileGender())
                _uiState.update { it.copy(stage = ImageUploadStage.CONFIRM_RESULT, scanResult = result) }
                chatBot.pushBotMessage(
                    "I see a ${result.faceShape.displayName} face shape" +
                        hairScanPhrase(result) + "." +
                        (result.skinScanSentence()?.let { " $it" } ?: "") +
                        (result.analysisNote?.let { " $it" } ?: "") +
                        (result.unsureSentence(FIX_SCAN_LABEL)?.let { " $it" } ?: "") +
                        " Want to see hairstyles that fit you right away, or talk it through with me first? " +
                        "If I got anything wrong, tap \"$FIX_SCAN_LABEL\".",
                    quickReplies = listOf(CONFIRM_LABEL, CONSULT_LABEL, FIX_SCAN_LABEL)
                )
            } catch (error: CancellationException) {
                // Replaced by a newer analysis: that one reports, this one stays quiet.
                throw error
            } catch (error: NoFaceDetectedException) {
                _uiState.update { it.copy(stage = ImageUploadStage.IDLE) }
                chatBot.pushBotMessage(error.message ?: "I couldn't find a face in that photo. Try another one.")
            } catch (error: Exception) {
                _uiState.update { it.copy(stage = ImageUploadStage.IDLE) }
                Log.w(TAG, "Photo analysis failed", error)
                chatBot.pushBotMessage(
                    if (isConnectionOrServiceProblem(error)) "I couldn't analyze that photo. ${friendlyAiProblem(error)}"
                    else "I couldn't analyze that photo. Please try another one."
                )
            }
        }
    }

    fun onQuickReply(reply: String) {
        viewModelScope.launch { chatBot.selectQuickReply(reply) }
    }

    private suspend fun handleFreeText(text: String) {
        when (_uiState.value.stage) {
            ImageUploadStage.CONFIRM_RESULT -> onResultConfirmationReply(text)
            ImageUploadStage.ASK_FIX -> onFixReply(text)
            ImageUploadStage.CONSULTING, ImageUploadStage.SUGGESTIONS -> onConsultingReply(text)
            ImageUploadStage.RECOMMENDING -> chatBot.pushBotMessage("Still thinking about your matches — one moment.")
            else -> respondFreeform(text)
        }
    }

    /**
     * The consultation loop: the user talks freely with the AI consultant for as long as they
     * like, and every tap of [CONFIRM_LABEL], or typed request to see hairstyles
     * ([asksToSeeHairstyles]), runs [showHairstyles]. Anything else said after
     * suggestions are shown reopens the consultation, so new or changed parameters get a fresh
     * round of thinking the next time [CONFIRM_LABEL] is tapped.
     */
    private suspend fun onConsultingReply(text: String) {
        if (asksToSeeHairstyles(text)) {
            showHairstyles()
        } else {
            _uiState.update { it.copy(stage = ImageUploadStage.CONSULTING) }
            respondFreeform(text)
        }
    }

    /**
     * Free-form AI consultant reply, grounded on the *whole* catalog so the consultant can
     * discuss any style the app has — not just the ones closest to the scan, which would leave it
     * blind to e.g. long styles when a short-haired user asks for long hair. During the
     * consultation no pictures are attached: catalog images only appear once [showHairstyles] has
     * worked out the user's top matches, and every reply carries the [CONFIRM_LABEL] chip so it's
     * always one tap away. Outside a consultation (before any scan), the pictures shown are
     * exactly the styles the reply names.
     */
    private suspend fun respondFreeform(text: String) {
        val catalog = recommender.catalog()
        val context = buildConsultationContext(catalog)
        val conversation = chatBot.buildReplyContext()
        val consulting = _uiState.value.stage == ImageUploadStage.CONSULTING
        val quickReplies = if (consulting) listOf(CONFIRM_LABEL) else emptyList()
        chatRepository.reply(conversation.recentMessages, text, context, conversation.summary)
            .onSuccess { reply ->
                val pictures = if (consulting) emptyList() else haircutsNamedIn(reply, catalog)
                // The strip always offers the same styles as the latest pictures in the chat.
                if (pictures.isNotEmpty()) _uiState.update { it.copy(suggestions = pictures) }
                chatBot.pushBotMessage(reply, haircutOptions = pictures, quickReplies = quickReplies)
            }
            .onFailure { error ->
                Log.w(TAG, "Chat reply failed", error)
                chatBot.pushBotMessage("Sorry, I couldn't answer that. ${friendlyAiProblem(error)}", quickReplies = quickReplies)
            }
    }

    /** Everything the app already knows for certain about this consultation, for the AI consultant to reason over. */
    private suspend fun buildConsultationContext(catalog: List<Haircut>): String {
        val state = _uiState.value
        val scan = state.scanResult
        val gender = profileGender()
        return buildString {
            scan?.let { append("Confirmed face shape: ${it.faceShape.displayName}. ") }
            (state.desiredLength ?: scan?.hairLength)?.let { append("Hair length: ${it.displayName}. ") }
            (state.desiredTexture ?: scan?.hairTexture)?.let { append("Hair texture: ${it.displayName}. ") }
            state.desiredTreatment?.takeIf { it != TreatmentPreference.NONE }
                ?.let { append("Planned treatment: ${it.displayName}. ") }
            scan?.describeHairLengthForChatContext(gender)?.let { append("\n").append(it) }
            scan?.describeColoringForChatContext()?.let { append("\n").append(it) }
            gender.describeForChatContext()?.let { append("\n").append(it) }
            if (scan != null) {
                append(
                    "\nNo hairstyle pictures are shown with your replies; the user sees their top matches as " +
                        "pictures when they tap \"$CONFIRM_LABEL\" or ask to see their hairstyles. If they add or change " +
                        "preferences, you can mention that doing so again will update their picks."
                )
                val closest = recommender.shortlist(scan, currentParameters(), gender, CLOSEST_MATCHES_HINT)
                append(
                    "\nClosest catalog matches to the confirmed scan so far (a starting point only — anything in " +
                        "the full catalog below is fair game if it fits what the user asks for): " +
                        closest.joinToString(", ") { "\"${it.name}\"" } + "."
                )
            }
            if (state.suggestions.isNotEmpty()) {
                append("\nCurrently suggested to the user: ${state.suggestions.joinToString(", ") { "\"${it.name}\"" }}.")
            }
            append("\nHairstyle catalog (every style the app has):\n")
            append(catalog.describeForChatContext())
        }
    }

    /**
     * Right after the scan the user chooses: see hairstyles right away, consult first, or fix the
     * scanned features. Typing anything else starts the consultation with that message.
     */
    private suspend fun onResultConfirmationReply(text: String) {
        val typedShape = FaceShape.entries.firstOrNull { it.displayName.equals(text, ignoreCase = true) }
        when {
            text.equals(FIX_SCAN_LABEL, ignoreCase = true) || text.startsWith("No", ignoreCase = true) -> {
                _uiState.update { it.copy(stage = ImageUploadStage.ASK_FIX, fixTarget = null) }
                chatBot.pushBotMessage(
                    "No problem — what would you like to fix?",
                    quickReplies = fixMenuQuickReplies(includeTexture = _uiState.value.scanResult?.hairLength != HairLength.BALD)
                )
            }
            asksToSeeHairstyles(text) -> {
                enterConsulting()
                showHairstyles()
            }
            text.equals(CONSULT_LABEL, ignoreCase = true) -> startConsulting()
            typedShape != null -> {
                _uiState.update { it.copy(scanResult = it.scanResult?.copy(faceShape = typedShape)) }
                startConsulting()
            }
            else -> {
                enterConsulting()
                respondFreeform(text)
            }
        }
    }

    private suspend fun onFixReply(text: String) {
        when {
            text.equals(RESCAN_LABEL, ignoreCase = true) -> rescan()
            _uiState.value.fixTarget == null -> onFixCategorySelected(text)
            else -> onFixValueSelected(text)
        }
    }

    private suspend fun onFixCategorySelected(text: String) {
        when {
            text.equals(FIX_FACE_SHAPE_LABEL, ignoreCase = true) -> {
                _uiState.update { it.copy(fixTarget = UploadFixTarget.FACE_SHAPE) }
                chatBot.pushBotMessage("Pick your face shape:", quickReplies = FaceShape.entries.map { it.displayName })
            }
            text.equals(FIX_HAIR_LENGTH_LABEL, ignoreCase = true) -> {
                _uiState.update { it.copy(fixTarget = UploadFixTarget.HAIR_LENGTH) }
                chatBot.pushBotMessage(
                    "How long is your hair at its longest?",
                    quickReplies = lengthFixChoices(profileGender())
                )
            }
            text.equals(FIX_HAIR_TEXTURE_LABEL, ignoreCase = true) -> {
                _uiState.update { it.copy(fixTarget = UploadFixTarget.HAIR_TEXTURE) }
                chatBot.pushBotMessage("Pick your hair texture:", quickReplies = HairTexture.entries.map { it.displayName })
            }
            else -> chatBot.pushBotMessage(
                "Tap one of the options below, or choose Rescan to analyze the photo again.",
                quickReplies = fixMenuQuickReplies()
            )
        }
    }

    /** A fixed scan leads into the consultation, per "fix the scanned features and be consulted first". */
    private suspend fun onFixValueSelected(text: String) {
        when (_uiState.value.fixTarget) {
            UploadFixTarget.FACE_SHAPE -> {
                val shape = FaceShape.entries.firstOrNull { it.displayName.equals(text, ignoreCase = true) } ?: run {
                    chatBot.pushBotMessage("Pick a face shape from the list.", quickReplies = FaceShape.entries.map { it.displayName })
                    return
                }
                _uiState.update { it.copy(scanResult = it.scanResult?.copy(faceShape = shape), fixTarget = null) }
                startConsulting()
            }
            UploadFixTarget.HAIR_LENGTH -> {
                val gender = profileGender()
                val fixed = fixedLength(text, gender, _uiState.value.scanResult?.hairTexture) ?: run {
                    chatBot.pushBotMessage("Pick a length from the list.", quickReplies = lengthFixChoices(gender))
                    return
                }
                val (length, measured) = fixed
                _uiState.update {
                    it.copy(
                        desiredLength = length,
                        scanResult = it.scanResult?.copy(hairLength = length, measuredHairLength = measured),
                        fixTarget = null
                    )
                }
                startConsulting()
            }
            UploadFixTarget.HAIR_TEXTURE -> {
                val texture = HairTexture.entries.firstOrNull { it.displayName.equals(text, ignoreCase = true) } ?: run {
                    chatBot.pushBotMessage("Pick a texture from the list.", quickReplies = HairTexture.entries.map { it.displayName })
                    return
                }
                _uiState.update {
                    it.copy(
                        desiredTexture = texture,
                        scanResult = it.scanResult?.copy(hairTexture = texture),
                        fixTarget = null
                    )
                }
                startConsulting()
            }
            null -> onFixCategorySelected(text)
        }
    }

    fun rescan() {
        val uri = _uiState.value.sourceImageUri
        if (uri == null) {
            chatBot.pushBotMessage("Upload a photo first, then I can rescan it.")
            return
        }
        consultationId = UUID.randomUUID().toString()
        _uiState.update {
            it.copy(
                stage = ImageUploadStage.ANALYZING,
                scanResult = null,
                desiredLength = null,
                desiredTexture = null,
                desiredTreatment = null,
                fixTarget = null,
                afterRescan = true,
                suggestions = emptyList(),
                selectedHaircut = null,
                isGenerating = false,
                generatedImageUri = null,
                lookId = null,
                previewNote = null,
                generationError = null,
                remoteResultImageUrl = null
            )
        }
        analyzePhoto(uri)
    }

    private fun isBald(): Boolean =
        _uiState.value.scanResult?.hairLength == HairLength.BALD || _uiState.value.desiredLength == HairLength.BALD

    /** Moves into the consultation stage, seeding the wanted length/texture from the confirmed scan. */
    private fun enterConsulting() {
        val bald = isBald()
        _uiState.update {
            it.copy(
                stage = ImageUploadStage.CONSULTING,
                afterRescan = false,
                desiredLength = if (bald) HairLength.BALD else it.desiredLength ?: it.scanResult?.hairLength,
                desiredTexture = if (bald) null else it.desiredTexture ?: it.scanResult?.hairTexture
            )
        }
    }

    /** Opens the free-form consultation, which lasts until the user taps [CONFIRM_LABEL]. */
    private fun startConsulting() {
        enterConsulting()
        chatBot.pushBotMessage(
            if (isBald()) {
                "Since you don't have hair to style right now, tell me about the wig look you want — " +
                    "style, vibe, anything at all. Tap \"$CONFIRM_LABEL\" whenever you're ready to see options."
            } else {
                "Tell me about the cut you want — length, texture, any treatments, your lifestyle, whatever's " +
                    "on your mind. Tap \"$CONFIRM_LABEL\" when you're ready to see your matches."
            },
            quickReplies = listOf(CONFIRM_LABEL)
        )
    }

    /**
     * Show My Hairstyles: compiles this whole consultation (every message since the scan), then
     * [HairstyleRecommender] narrows the catalog to the user's stated parameters, reasons over it
     * with the hairstyling knowledge base, and picks the top matches — shown with the catalog's
     * own images. Runs again from scratch on every tap, so new parameters always get fresh picks.
     */
    private suspend fun showHairstyles() {
        val result = _uiState.value.scanResult ?: return
        if (_uiState.value.stage == ImageUploadStage.RECOMMENDING) return
        _uiState.update { it.copy(stage = ImageUploadStage.RECOMMENDING) }
        chatBot.pushBotMessage("Let me think through everything we discussed and find your best matches in the catalog...")
        try {
            val recommendation = recommender.recommend(
                scan = result,
                known = currentParameters(),
                gender = profileGender(),
                consultation = chatBot.messagesSince(consultationStartedAt).takeLast(MAX_CONSULTATION_MESSAGES),
                conversationSummary = chatBot.buildReplyContext().summary
            )
            val parameters = recommendation.parameters
            _uiState.update {
                it.copy(
                    stage = ImageUploadStage.SUGGESTIONS,
                    suggestions = recommendation.haircuts,
                    desiredLength = parameters.length,
                    desiredTexture = parameters.texture,
                    desiredTreatment = parameters.treatment
                )
            }
            val intro = recommendation.explanation ?: if (parameters.length == HairLength.BALD) {
                "Since you don't have hair to style, you can try a wig. " +
                    "Here are looks that fit your ${result.faceShape.displayName} face — pick one and I'll generate a preview."
            } else {
                "Here are cuts that fit your ${result.faceShape.displayName} face shape. " +
                    "Pick one and I'll generate a preview on your photo."
            }
            chatBot.pushBotMessage(intro, haircutOptions = recommendation.haircuts)
            persistConsultation(selectedHaircut = null)
            persistPreferences()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Matching failed", error)
            _uiState.update { it.copy(stage = ImageUploadStage.CONSULTING) }
            chatBot.pushBotMessage(
                "I couldn't put your matches together. ${friendlyAiProblem(error)}",
                quickReplies = listOf(CONFIRM_LABEL)
            )
        }
    }

    private fun currentParameters(): ExtractedPreferences {
        val state = _uiState.value
        return ExtractedPreferences(
            length = state.desiredLength ?: state.scanResult?.hairLength,
            texture = state.desiredTexture ?: state.scanResult?.hairTexture,
            treatment = state.desiredTreatment
        )
    }

    private suspend fun profileGender(): Gender? {
        val uid = authRepository.currentUser.value?.uid ?: return null
        return userRepository.get(uid)?.gender
    }

    /**
     * A preview already generated for the current photo: the local file, its Storage URL once
     * uploaded, the id it's saved to Favorites under if the user keeps it, and its on-screen note.
     */
    private data class Preview(
        val localUri: Uri,
        val note: String? = null,
        val remoteUrl: String? = null,
        val lookId: String = SAVED_LOOK_ID_PREFIX + UUID.randomUUID()
    )

    /**
     * Previews generated for the current photo, by [previewKey], so going back to a style shows
     * it again instead of paying for a new generation. Cleared when a new photo is picked.
     * shortcut: in memory only, so it's lost when this ViewModel is; persist it if previews
     * should survive leaving the app.
     */
    private val previews = mutableMapOf<String, Preview>()

    /** Styles being generated right now, so a second tap on one doesn't start a duplicate request. */
    private val generating = mutableSetOf<String>()

    init {
        // This lives for the whole app session (see HairConsultantNavHost), so another sign-in
        // mustn't inherit the last account's photo and picks.
        viewModelScope.launch {
            authRepository.currentUser.map { it?.uid }.distinctUntilChanged().drop(1).collect {
                analysisJob?.cancel()
                consultationId = UUID.randomUUID().toString()
                previews.clear()
                generating.clear()
                _uiState.value = ImageUploadUiState()
            }
        }
    }

    /** The treatment is part of the prompt, so the same style with a different one is a different preview. */
    private fun previewKey(haircut: Haircut) =
        "${haircut.id}|${_uiState.value.desiredTreatment ?: haircut.treatment}"

    fun onHaircutSelected(haircut: Haircut) {
        val sourceUri = _uiState.value.sourceImageUri ?: run {
            // From the chat's "Try it on me" before there's a photo to put the cut on.
            chatBot.pushBotMessage("Choose or take a photo first, then I can put the ${haircut.name} on you.")
            return
        }
        val key = previewKey(haircut)
        previews[key]?.let { cached ->
            _uiState.update {
                it.copy(
                    selectedHaircut = haircut,
                    isGenerating = false,
                    generatedImageUri = cached.localUri,
                    lookId = cached.lookId,
                    previewNote = cached.note,
                    generationError = null,
                    remoteResultImageUrl = cached.remoteUrl
                )
            }
            persistConsultation(selectedHaircut = haircut)
            return
        }
        _uiState.update {
            it.copy(
                selectedHaircut = haircut,
                isGenerating = true,
                generatedImageUri = null,
                lookId = null,
                previewNote = null,
                generationError = null,
                remoteResultImageUrl = null
            )
        }
        if (!generating.add(key)) return
        chatBot.pushBotMessage("Generating \"${haircut.name}\" on your photo...")
        viewModelScope.launch {
            val prompt = buildStylePrompt(haircut)
            val referenceUri = runCatching { Uri.parse(haircut.imageUrl) }.getOrNull()
            var result = geminiImageRepository.generateHaircutPreview(sourceUri, referenceUri, prompt)
            // The model tends to restyle the top and keep the person's own length, so the result's
            // length is measured against the cut: one retry that says so, then an honest note.
            var tooLong = result.getOrNull()?.let { lengthMismatch(haircut, it.uri) }
            if (tooLong != null) {
                Log.d(TAG, "\"${haircut.name}\" preview too long ($tooLong); retrying once")
                val retry = geminiImageRepository.generateHaircutPreview(
                    sourceUri, referenceUri, prompt + " The previous attempt kept the person's own hair length ($tooLong). " +
                        "Cut the hair to the length given above, removing everything longer."
                )
                if (retry.isSuccess) {
                    result = retry
                    tooLong = retry.getOrNull()?.let { lengthMismatch(haircut, it.uri) }
                }
            }
            generating.remove(key)
            // The user may have picked a new photo or moved to another style while this ran.
            if (_uiState.value.sourceImageUri != sourceUri) return@launch
            val stillSelected = _uiState.value.selectedHaircut?.id == haircut.id
            result.onSuccess { generated ->
                val generatedUri = generated.uri
                // A miss is still shown, on the person's own photo, with a note on screen saying so.
                val note = when {
                    generated.keptHair ->
                        "The AI kept most of your own hair this time, so this may not look like a ${haircut.name}. " +
                            "Tap Try again for another attempt."
                    tooLong != null ->
                        "This didn't fully match a ${haircut.name}: $tooLong. Tap Try again for another attempt."
                    else -> null
                }
                val preview = Preview(generatedUri, note).also { previews[key] = it }
                if (stillSelected) {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            generatedImageUri = generatedUri,
                            lookId = preview.lookId,
                            previewNote = note
                        )
                    }
                    chatBot.pushBotMessage(
                        when {
                            generated.keptHair ->
                                "Heads up: the AI kept most of your own hair in this one, so it may not look like a " +
                                    "${haircut.name}. Tap Try again for another attempt."
                            tooLong != null ->
                                "Heads up: this preview didn't fully match a ${haircut.name}: $tooLong, so it kept more of " +
                                    "your current length than the cut has. Tap Try again for another attempt."
                            else -> "Here's your new look!"
                        }
                    )
                }
                uploadResultAndPersist(haircut, key, generatedUri)
            }.onFailure { error ->
                if (!stillSelected) return@onFailure
                Log.w(TAG, "Preview generation failed", error)
                val problem = friendlyAiProblem(error)
                _uiState.update { it.copy(isGenerating = false, generationError = problem) }
                chatBot.pushBotMessage("I couldn't make that preview, so here's the style's reference photo instead. $problem")
                persistConsultation(selectedHaircut = haircut)
            }
        }
    }

    /**
     * Throws away the preview on screen and generates the same style afresh, for when the result
     * missed (the model's output varies from one request to the next). A look already saved to
     * Favorites is a record of its own and stays there.
     */
    fun regeneratePreview() {
        val haircut = _uiState.value.selectedHaircut ?: return
        previews.remove(previewKey(haircut))
        onHaircutSelected(haircut)
    }

    /**
     * Why the hair in the generated [preview] is too long for [haircut], measured the way an
     * uploaded photo is ([HairLengthScale.tooLongFor]); null when it fits or can't be measured.
     */
    private suspend fun lengthMismatch(haircut: Haircut, preview: Uri): String? {
        val measured = runCatching { faceAnalyzer.analyzeImage(preview) }
            .onFailure { if (it is CancellationException) throw it }
            .getOrNull()?.measuredHairLength ?: return null
        Log.d(TAG, "\"${haircut.name}\" preview measures ${measured.describe()}")
        return HairLengthScale.tooLongFor(haircut, measured)
    }

    /**
     * Builds the Gemini image prompt for [haircut]: which of the two attached images is which
     * ([GeminiImageRepository.generateHaircutPreview] sends the catalog's reference picture
     * alongside the user's photo), the style's own details, and the chosen treatment.
     *
     * Deliberately carries nothing from the chat: the conversation summary and recent user turns
     * used to be appended, but they name other styles and include button presses ("Rescan",
     * "Show My Hairstyles"), which only pull the image model away from the selected style.
     */
    private fun buildStylePrompt(haircut: Haircut): String {
        val state = _uiState.value
        return buildString {
            // No Short/Medium/Long label: the catalog's can contradict the picture (a neck-length
            // "Short Feathered Shag"), and the model then follows the words over the image. The
            // researched length is given in landmarks instead: with only a cutout to go on, which
            // has no head to measure against, the model kept the person's own length.
            // The cutout is a guide to the cut, not a picture to paste: told to copy it "exactly as
            // shown", the model stuck it onto the head like a sticker (hard outline, no hairline,
            // different light). So the cut is to be followed but fitted, and the result photographic.
            append("The first attached image is a cutout of the \"${haircut.name}\" hairstyle on a plain white ")
            append("background: a reference for the cut, not an image to paste. The second attached image is a ")
            append("photo of the person to restyle. Edit the second image so the person has this haircut, as if a ")
            append("barber had cut their own hair into it: replace their current hair completely, following the ")
            append("reference's layering, parting, fringe, texture and overall silhouette, even where that differs ")
            append("from the style's name, scaled and shaped to fit this person's head, face and hairline. ")
            append(HairLengthScale.cutInstructions(haircut))
            append(" Wherever this cut is shorter than the person's current hair, cut the extra hair away ")
            append("completely and show the ears, neck, collar and background that were behind it; don't keep any ")
            append("of the current length. The result must look clearly different from the person's current ")
            append("haircut. Make it a real photograph, not a composite: the hair grows from the person's own scalp ")
            append("and hairline, falls over the forehead, ears and shoulders the way real hair does, and is lit by ")
            append("the same light as their face, with matching shadows, sharpness and grain. The outer edge of the ")
            append("hair has fine, soft strands that blend into the background, with no cut-out outline, halo, white ")
            append("fringe or pasted-on look. Use the person's own hair color (the reference's color only shows the ")
            append("cut), and keep their face, skin tone, expression, clothing and the photo's framing unchanged; ")
            append("only the hair, and whatever it uncovers, may change.")
            if (haircut.description.isNotBlank()) {
                append(" Style detail: ${haircut.description}")
            }
            (state.desiredTreatment ?: haircut.treatment).takeIf { it != TreatmentPreference.NONE }?.let {
                append(" Include a ${it.displayName.lowercase()} treatment look.")
            }
        }
    }

    /** Uploads the generated try-on preview to Storage, then saves the consultation with its URL. */
    private fun uploadResultAndPersist(haircut: Haircut, key: String, generatedUri: Uri) {
        val uid = authRepository.currentUser.value?.uid ?: return
        viewModelScope.launch {
            val resultUrl = runCatching { mediaStorageRepository.uploadTryOnResult(uid, generatedUri) }
                .getOrElse { generatedUri.toString() }
            // Only if this preview is still the current photo's, and still the one on screen.
            val preview = previews[key]?.takeIf { it.localUri == generatedUri } ?: return@launch
            previews[key] = preview.copy(remoteUrl = resultUrl)
            if (_uiState.value.selectedHaircut?.id != haircut.id) return@launch
            _uiState.update { it.copy(remoteResultImageUrl = resultUrl) }
            persistConsultation(selectedHaircut = haircut)
        }
    }

    /**
     * Keeps the preview on screen in the profile's Favorites as a look of its own, so several
     * styles tried on one photo can be compared there; tapping again removes it.
     */
    fun toggleSaveLook() {
        val state = _uiState.value
        val lookId = state.lookId ?: return
        val haircut = state.selectedHaircut ?: return
        val localUri = state.generatedImageUri ?: return
        val scan = state.scanResult ?: return
        val uid = authRepository.currentUser.value?.uid ?: return
        viewModelScope.launch {
            if (isLookSaved.value) {
                consultationRepository.removeSavedLook(lookId)
                return@launch
            }
            // A saved look needs a link that outlives the cache file, so if the preview's own
            // upload is still running or failed, upload it now.
            val resultUrl = previews.values.firstOrNull { it.lookId == lookId }?.remoteUrl
                ?.takeIf { it.startsWith("http") }
                ?: runCatching { mediaStorageRepository.uploadTryOnResult(uid, localUri) }
                    .getOrElse { localUri.toString() }
            consultationRepository.save(
                Consultation(
                    id = lookId,
                    userId = uid,
                    source = ConsultationSource.IMAGE_UPLOAD,
                    scanResult = scan,
                    selectedHaircut = haircut,
                    sourceImageUrl = state.remoteSourceImageUrl ?: state.sourceImageUri?.toString(),
                    resultImageUrl = resultUrl,
                    isFavorite = true,
                    createdAtEpochMillis = System.currentTimeMillis()
                )
            )
        }
    }

    /** Saves this session as a consultation (Room now, Firestore in the background) once a scan has a result. */
    private fun persistConsultation(selectedHaircut: Haircut?) {
        val uid = authRepository.currentUser.value?.uid ?: return
        val state = _uiState.value
        val result = state.scanResult ?: return
        viewModelScope.launch {
            val sourceUrl = state.remoteSourceImageUrl ?: state.sourceImageUri?.let { uri ->
                runCatching { mediaStorageRepository.uploadConsultationPhoto(uid, uri) }
                    .getOrElse { uri.toString() }
                    .also { url -> _uiState.update { it.copy(remoteSourceImageUrl = url) } }
            }
            consultationRepository.save(
                Consultation(
                    id = consultationId,
                    userId = uid,
                    source = ConsultationSource.IMAGE_UPLOAD,
                    scanResult = result,
                    selectedHaircut = selectedHaircut,
                    sourceImageUrl = sourceUrl,
                    resultImageUrl = _uiState.value.remoteResultImageUrl,
                    createdAtEpochMillis = System.currentTimeMillis()
                )
            )
        }
    }

    /** Remembers the confirmed length/texture/treatment on the user's profile for future personalization. */
    private fun persistPreferences() {
        val uid = authRepository.currentUser.value?.uid ?: return
        val state = _uiState.value
        viewModelScope.launch {
            val current = userRepository.get(uid) ?: return@launch
            userRepository.save(
                current.copy(
                    preferredHairLength = state.desiredLength ?: current.preferredHairLength,
                    preferredHairTexture = state.desiredTexture ?: current.preferredHairTexture,
                    preferredTreatment = state.desiredTreatment ?: current.preferredTreatment
                )
            )
        }
    }
}

private fun fixMenuQuickReplies(includeTexture: Boolean = true): List<String> = buildList {
    add(FIX_FACE_SHAPE_LABEL)
    add(FIX_HAIR_LENGTH_LABEL)
    if (includeTexture) add(FIX_HAIR_TEXTURE_LABEL)
    add(RESCAN_LABEL)
}

private const val FIX_FACE_SHAPE_LABEL = "Face shape"
private const val FIX_HAIR_LENGTH_LABEL = "Hair length"
private const val FIX_HAIR_TEXTURE_LABEL = "Hair texture"
private const val RESCAN_LABEL = "Rescan"
private const val CONFIRM_LABEL = "Show My Hairstyles"
private const val CONSULT_LABEL = "Consult with me first"
private const val FIX_SCAN_LABEL = "Fix scan results"
private const val TAG = "ImageUpload"
/** How many scan-closest styles are pointed out to the consultant as a starting point. */
private const val CLOSEST_MATCHES_HINT = 8
/** Cap on how much of one consultation gets compiled for Show My Hairstyles. */
private const val MAX_CONSULTATION_MESSAGES = 80

private fun hairScanPhrase(result: ScanResult): String {
    if (result.hairLength == HairLength.BALD) {
        return " and I don't see much hair (bald)"
    }
    val details = buildList {
        if (result.hairLengthConfidence >= 0.5f) {
            add(result.hairLengthPhrase())
        }
        if (result.hairTextureConfidence >= 0.5f) {
            add("${result.hairTexture.displayName.lowercase()} texture")
        }
        if (result.hairColorConfidence >= 0.5f && result.hairColor != HairColor.OTHER) {
            add("${result.hairColor.displayName.lowercase()} color")
        }
    }
    return if (details.isEmpty()) "" else " and ${details.joinToString(", ")}"
}
