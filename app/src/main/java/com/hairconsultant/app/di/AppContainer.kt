package com.hairconsultant.app.di

import android.content.Context
import androidx.room.Room
import com.google.firebase.database.FirebaseDatabase
import com.hairconsultant.app.data.analysis.FaceAnalyzer
import com.hairconsultant.app.data.analysis.FaceLandmarkStore
import com.hairconsultant.app.data.analysis.FaceParsingSegmenter
import com.hairconsultant.app.data.analysis.FaceShapeTfliteClassifier
import com.hairconsultant.app.data.analysis.HairTypeTfliteClassifier
import com.hairconsultant.app.data.analysis.LandmarkFaceAnalyzer
import com.hairconsultant.app.data.analysis.MlKitFaceMeshVerifier
import com.hairconsultant.app.data.analysis.HairChangeDetector
import com.hairconsultant.app.data.analysis.StillImageFaceLandmarker
import com.hairconsultant.app.data.analysis.StillImageHairSegmenter
import com.hairconsultant.app.data.local.AppDatabase
import com.hairconsultant.app.data.local.IntroPreference
import com.hairconsultant.app.data.local.LastEmailPreference
import com.hairconsultant.app.data.local.ScanPhotoStore
import com.hairconsultant.app.data.local.ThemePreference
import com.hairconsultant.app.data.remote.NetworkMonitor
import com.hairconsultant.app.data.remote.firebase.AuthRepository
import com.hairconsultant.app.data.remote.firebase.ChatHistoryRemoteRepository
import com.hairconsultant.app.data.remote.firebase.ConsultationRemoteRepository
import com.hairconsultant.app.data.remote.firebase.FeedbackRemoteRepository
import com.hairconsultant.app.data.remote.firebase.FirebaseAuthRepository
import com.hairconsultant.app.data.remote.firebase.FirebaseMediaStorageRepository
import com.hairconsultant.app.data.remote.firebase.FirestoreChatHistoryRepository
import com.hairconsultant.app.data.remote.firebase.FirestoreConsultationRepository
import com.hairconsultant.app.data.remote.firebase.FirestoreFeedbackRepository
import com.hairconsultant.app.data.remote.firebase.FirestoreHaircutRepository
import com.hairconsultant.app.data.remote.firebase.FirestoreUserProfileRepository
import com.hairconsultant.app.data.remote.firebase.HaircutRemoteRepository
import com.hairconsultant.app.data.remote.firebase.MediaStorageRepository
import com.hairconsultant.app.data.remote.firebase.UserProfileRemoteRepository
import com.hairconsultant.app.data.remote.gemini.GeminiChatRepository
import com.hairconsultant.app.data.remote.gemini.GeminiChatRepositoryImpl
import com.hairconsultant.app.data.remote.gemini.GeminiHairKnowledgeRetriever
import com.hairconsultant.app.data.remote.gemini.GeminiImageRepository
import com.hairconsultant.app.data.remote.gemini.GeminiImageRepositoryImpl
import com.hairconsultant.app.data.remote.gemini.HairKnowledgeRetriever
import com.hairconsultant.app.data.repository.ChatHistoryRepository
import com.hairconsultant.app.data.repository.ChatHistoryRepositoryImpl
import com.hairconsultant.app.data.repository.ConsultationRepository
import com.hairconsultant.app.data.repository.ConsultationRepositoryImpl
import com.hairconsultant.app.data.repository.FeedbackRepository
import com.hairconsultant.app.data.repository.FeedbackRepositoryImpl
import com.hairconsultant.app.data.repository.HaircutRepository
import com.hairconsultant.app.data.repository.HaircutRepositoryImpl
import com.hairconsultant.app.data.repository.UserRepository
import com.hairconsultant.app.data.repository.UserRepositoryImpl
import com.hairconsultant.app.ui.chatbot.ChatBotController
import java.io.File

/**
 * Lightweight manual service locator (no Hilt) so the dependency graph stays easy to read.
 *
 * Firebase project: app/google-services.json is attached and the Google Services plugin is
 * applied, so every repository below talks to the real backend:
 *  - Auth -> [FirebaseAuthRepository] (login/register).
 *  - Firestore -> [FirestoreUserProfileRepository] (profile + preferences),
 *    [FirestoreConsultationRepository] (consultation history + favorites + saved looks),
 *    [FirestoreFeedbackRepository] (star ratings + written reviews), and
 *    [FirestoreHaircutRepository] (the face-shape-justified haircut catalog).
 *  - Storage -> [FirebaseMediaStorageRepository] (consultation photos + try-on results).
 *  - Realtime Database -> connected via [realtimeDatabase] only; no data model lives there yet.
 */
class AppContainer(private val appContext: Context) {

    val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .addMigrations(AppDatabase.MIGRATION_6_7)
            .fallbackToDestructiveMigration()
            .build()
    }

    // --- Firebase-backed repositories ---
    val authRepository: AuthRepository by lazy { FirebaseAuthRepository() }
    private val userProfileRemoteRepository: UserProfileRemoteRepository by lazy { FirestoreUserProfileRepository() }
    private val consultationRemoteRepository: ConsultationRemoteRepository by lazy { FirestoreConsultationRepository() }
    private val chatHistoryRemoteRepository: ChatHistoryRemoteRepository by lazy { FirestoreChatHistoryRepository() }
    private val feedbackRemoteRepository: FeedbackRemoteRepository by lazy { FirestoreFeedbackRepository() }
    private val haircutRemoteRepository: HaircutRemoteRepository by lazy { FirestoreHaircutRepository() }
    val mediaStorageRepository: MediaStorageRepository by lazy { FirebaseMediaStorageRepository() }

    /**
     * Realtime Database is connected to the Firebase project but intentionally unused for now —
     * Firestore is the source of truth for profiles/consultations/favorites. Enable Realtime
     * Database for this project in the Firebase console (which adds a `databaseURL` to
     * google-services.json) before touching this, or FirebaseDatabase.getInstance() will throw.
     */
    val realtimeDatabase: FirebaseDatabase by lazy { FirebaseDatabase.getInstance() }

    val themePreference: ThemePreference by lazy { ThemePreference(appContext) }
    val introPreference: IntroPreference by lazy { IntroPreference(appContext) }
    val lastEmailPreference: LastEmailPreference by lazy { LastEmailPreference(appContext) }
    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(appContext) }

    // --- Gemini (image-upload AR try-on generation + the AI consultant chatbot's reasoning) ---
    val geminiImageRepository: GeminiImageRepository by lazy {
        GeminiImageRepositoryImpl(appContext, hairChange = HairChangeDetector(appContext, stillFaceLandmarker, stillHairSegmenter))
    }

    // RAG: embeds HairKnowledgeBase's chunks and retrieves the ones relevant to each question,
    // so the chatbot is grounded on just the passages that answer it rather than the whole base.
    private val hairKnowledgeRetriever: HairKnowledgeRetriever by lazy { GeminiHairKnowledgeRetriever() }
    val geminiChatRepository: GeminiChatRepository by lazy { GeminiChatRepositoryImpl(hairKnowledgeRetriever) }

    /**
     * One shared chatbot conversation for the whole app (Home, Face Scan, Image Upload all use
     * this same instance) so switching tabs never starts a new conversation. Each screen's
     * ViewModel calls [ChatBotController.setHandler] when it becomes active. The conversation
     * itself is scoped to the signed-in user via [chatHistoryRepository] (Room + Firestore-backed,
     * see [ChatBotController]'s doc) so it persists across app restarts and doesn't leak between
     * different users signing in on the same device.
     */
    val chatBotController: ChatBotController by lazy { ChatBotController(authRepository, chatHistoryRepository) }

    // --- Face + hair: MediaPipe live landmarker/hair mask + ML Kit second check ---
    // Swap LandmarkFaceAnalyzer(...) for MockFaceAnalyzer() to restore random results.
    val faceLandmarkStore = FaceLandmarkStore()
    // noBackupFilesDir: face photos stay out of Google auto-backup (allowBackup is on).
    val scanPhotoStore by lazy { ScanPhotoStore(File(appContext.noBackupFilesDir, "scan_photos")) }
    private val stillFaceLandmarker by lazy { StillImageFaceLandmarker(appContext) }
    private val mlKitFaceMeshVerifier by lazy { MlKitFaceMeshVerifier(appContext) }
    private val stillHairSegmenter by lazy { StillImageHairSegmenter(appContext) }
    private val faceParsingSegmenter by lazy { FaceParsingSegmenter(appContext) }
    // CNN classifiers trained on Kaggle data (see ml/train_classifiers.ipynb); both are optional
    // at runtime and fall back to the geometric/pixel heuristics until their .tflite assets exist.
    private val faceShapeCnn by lazy { FaceShapeTfliteClassifier(appContext) }
    private val hairTypeCnn by lazy { HairTypeTfliteClassifier(appContext) }
    val faceAnalyzer: FaceAnalyzer by lazy {
        LandmarkFaceAnalyzer(
            appContext,
            faceLandmarkStore,
            stillFaceLandmarker,
            mlKitFaceMeshVerifier,
            stillHairSegmenter,
            faceParsingSegmenter,
            faceShapeCnn,
            hairTypeCnn
        )
    }

    // --- Repositories consumed by the UI layer (offline-first via Room) ---
    val userRepository: UserRepository by lazy { UserRepositoryImpl(database.userDao(), userProfileRemoteRepository) }
    val haircutRepository: HaircutRepository by lazy { HaircutRepositoryImpl(database.haircutDao(), haircutRemoteRepository) }
    val hairstyleRecommender: com.hairconsultant.app.data.recommendation.HairstyleRecommender by lazy {
        com.hairconsultant.app.data.recommendation.HairstyleRecommender(haircutRepository, geminiChatRepository)
    }
    val consultationRepository: ConsultationRepository by lazy {
        ConsultationRepositoryImpl(database.consultationDao(), database.haircutDao(), consultationRemoteRepository)
    }
    val feedbackRepository: FeedbackRepository by lazy { FeedbackRepositoryImpl(database.feedbackDao(), feedbackRemoteRepository) }
    val chatHistoryRepository: ChatHistoryRepository by lazy {
        ChatHistoryRepositoryImpl(
            database.chatMessageDao(),
            database.chatSummaryDao(),
            database.haircutDao(),
            chatHistoryRemoteRepository,
            geminiChatRepository
        )
    }
}
