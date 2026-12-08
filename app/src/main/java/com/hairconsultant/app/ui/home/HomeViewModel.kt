package com.hairconsultant.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hairconsultant.app.data.remote.firebase.AuthRepository
import com.hairconsultant.app.data.remote.gemini.GeminiChatRepository
import com.hairconsultant.app.data.remote.gemini.describeColoringForChatContext
import com.hairconsultant.app.data.remote.gemini.describeForChatContext
import com.hairconsultant.app.domain.model.ScanResult
import com.hairconsultant.app.data.remote.gemini.haircutsNamedIn
import com.hairconsultant.app.data.repository.ConsultationRepository
import com.hairconsultant.app.data.repository.HaircutRepository
import com.hairconsultant.app.data.repository.UserRepository
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.Gender
import com.hairconsultant.app.domain.model.HairLength
import com.hairconsultant.app.domain.model.HairTexture
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.domain.model.HaircutCluster
import com.hairconsultant.app.domain.model.matchingHaircutStyles
import com.hairconsultant.app.ui.chatbot.ChatBotController
import com.hairconsultant.app.ui.chatbot.ChatBotUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    /** Every cluster as loaded from the catalog, before the filter row below is applied. */
    val allClusters: List<HaircutCluster> = emptyList(),
    /** What's actually shown: [allClusters] narrowed by the four filters below. */
    val clusters: List<HaircutCluster> = emptyList(),
    val isLoading: Boolean = true,
    val selectedHaircut: Haircut? = null,
    val cameraTryOnHaircut: Haircut? = null,
    /** Defaults to the signed-in user's profile gender once loaded, so Home opens already personalized. */
    val genderFilter: Gender? = null,
    /** True once the user picks from the gender dropdown, so the late-loading profile default never overrides them. */
    val genderFilterChosen: Boolean = false,
    val faceShapeFilter: FaceShape? = null,
    val hairLengthFilter: HairLength? = null,
    val hairTextureFilter: HairTexture? = null,
    /** Face shape from the user's latest consultation, ringed on each card's fit tiles; null before any scan. */
    val userFaceShape: FaceShape? = null
)

class HomeViewModel(
    private val haircutRepository: HaircutRepository,
    private val chatRepository: GeminiChatRepository,
    val chatBot: ChatBotController,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val consultationRepository: ConsultationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    /** The user's latest saved scan, so the Home chat can give hair-colour advice from their skin tone. */
    private var latestScan: ScanResult? = null

    val chatState: StateFlow<ChatBotUiState> = chatBot.state.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ChatBotUiState()
    )

    /** Claims the shared chatbot's next reply whenever Home becomes the active screen. */
    fun activateChat() {
        chatBot.setHandler { text -> respondToChat(text) }
    }

    init {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            haircutRepository.seedIfEmpty()
            _uiState.update { it.copy(isLoading = false) }
            haircutRepository.syncWithRemote()
        }
        viewModelScope.launch {
            haircutRepository.observeClusters().collect { clusters ->
                _uiState.update { it.copy(allClusters = clusters, clusters = applyFilters(clusters, it)) }
            }
        }
        viewModelScope.launch {
            val gender = profileGender() ?: return@launch
            // The profile loads asynchronously; if the user already picked a gender filter
            // (including "All") in the meantime, their choice wins over the profile default.
            updateFilters { if (it.genderFilterChosen) it else it.copy(genderFilter = gender) }
        }
        viewModelScope.launch {
            val uid = authRepository.currentUser.value?.uid ?: return@launch
            // History is newest first, so its head is the latest confirmed scan.
            consultationRepository.observeHistory(uid).collect { history ->
                latestScan = history.firstOrNull()?.scanResult
                _uiState.update { it.copy(userFaceShape = latestScan?.faceShape) }
            }
        }
    }

    private suspend fun profileGender(): Gender? {
        val uid = authRepository.currentUser.value?.uid ?: return null
        return userRepository.get(uid)?.gender
    }

    /** The dropdown row's four filters — pass `null` to mean "All" for that category. */
    fun setGenderFilter(gender: Gender?) = updateFilters { it.copy(genderFilter = gender, genderFilterChosen = true) }
    fun setFaceShapeFilter(faceShape: FaceShape?) = updateFilters { it.copy(faceShapeFilter = faceShape) }
    fun setHairLengthFilter(length: HairLength?) = updateFilters { it.copy(hairLengthFilter = length) }
    fun setHairTextureFilter(texture: HairTexture?) = updateFilters { it.copy(hairTextureFilter = texture) }

    /** "Show all cuts" when the filters leave nothing: every filter back to All, gender included. */
    fun clearFilters() = updateFilters {
        it.copy(genderFilter = null, genderFilterChosen = true, faceShapeFilter = null, hairLengthFilter = null, hairTextureFilter = null)
    }

    private inline fun updateFilters(transform: (HomeUiState) -> HomeUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            updated.copy(clusters = applyFilters(updated.allClusters, updated))
        }
    }

    /** Narrows the full catalog to [HomeUiState]'s current filter selections; empty clusters drop out. */
    private fun applyFilters(clusters: List<HaircutCluster>, filters: HomeUiState): List<HaircutCluster> {
        val allowedStyles = filters.genderFilter
            ?.takeIf { it != Gender.NON_BINARY && it != Gender.PREFER_NOT_TO_SAY }
            ?.matchingHaircutStyles()
        return clusters
            .filter { filters.hairLengthFilter == null || it.length == filters.hairLengthFilter }
            .filter { filters.hairTextureFilter == null || it.texture == filters.hairTextureFilter }
            .map { cluster ->
                cluster.copy(
                    haircuts = cluster.haircuts.filter { haircut ->
                        (allowedStyles == null || haircut.genderStyle in allowedStyles) &&
                            (filters.faceShapeFilter == null || filters.faceShapeFilter in haircut.recommendedFaceShapes)
                    }
                )
            }
            .filter { it.haircuts.isNotEmpty() }
    }

    /** Tapping a catalog card (or a chat-suggested style) shows a quick-look preview first. */
    fun onHaircutSelected(haircut: Haircut) {
        _uiState.update { it.copy(selectedHaircut = haircut) }
    }

    fun dismissHaircutDetail() {
        _uiState.update { it.copy(selectedHaircut = null) }
    }

    /** The preview's "Try It On" button: closes the preview and opens the live camera filter. */
    fun onTryOnClicked(haircut: Haircut) {
        // The camera opens under the chat's page, so the chat steps aside when the try-on starts there.
        chatBot.setOpen(false)
        _uiState.update { it.copy(selectedHaircut = null, cameraTryOnHaircut = haircut) }
    }

    fun closeCameraTryOn() {
        _uiState.update { it.copy(cameraTryOnHaircut = null) }
    }

    /**
     * Routes free-form chat through the AI consultant, grounded on the *whole* catalog
     * ([HomeUiState.allClusters], not the filtered grid) so it can reason over every style the
     * app has. The pictures under the reply are exactly the styles the reply names
     * ([haircutsNamedIn]), so images always match what's being discussed.
     */
    private suspend fun respondToChat(text: String) {
        val catalog = _uiState.value.allClusters.flatMap { it.haircuts }
        val context = buildString {
            profileGender().describeForChatContext()?.let { append(it).append("\n") }
            latestScan?.let { scan ->
                append("From the user's latest scan: ${scan.faceShape.displayName} face shape. ")
                scan.describeColoringForChatContext()?.let { append(it) }
                append("\n")
            }
            append("Hairstyle catalog (every style the app has):\n${catalog.describeForChatContext()}")
        }
        val conversation = chatBot.buildReplyContext()
        chatRepository.reply(conversation.recentMessages, text, context, conversation.summary)
            .onSuccess { reply -> chatBot.pushBotMessage(reply, haircutOptions = haircutsNamedIn(reply, catalog)) }
            .onFailure { error ->
                chatBot.pushBotMessage(
                    "I couldn't reach the AI consultant right now (${error.message}). " +
                        "Try the Face Scan or Image Upload tab for a personalized match in the meantime."
                )
            }
    }
}
