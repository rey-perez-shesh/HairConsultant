package com.hairconsultant.app.ui.navigation

import android.app.Activity
import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.hairconsultant.app.ui.intro.IntroScreen
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hairconsultant.app.di.AppContainer
import com.hairconsultant.app.data.remote.offlineAfter
import com.hairconsultant.app.di.ViewModelFactory
import com.hairconsultant.app.ui.auth.LoginScreen
import com.hairconsultant.app.ui.auth.LoginViewModel
import com.hairconsultant.app.ui.auth.RegisterScreen
import com.hairconsultant.app.ui.auth.RegisterViewModel
import com.hairconsultant.app.ui.auth.isValidEmail
import com.hairconsultant.app.ui.components.HairConsultantBottomBar
import com.hairconsultant.app.ui.components.OfflineBar
import com.hairconsultant.app.ui.facescan.FaceScanScreen
import com.hairconsultant.app.ui.facescan.FaceScanViewModel
import com.hairconsultant.app.ui.haircolor.ColorStudioScreen
import com.hairconsultant.app.ui.haircolor.ColorStudioViewModel
import com.hairconsultant.app.ui.home.HomeScreen
import com.hairconsultant.app.ui.home.HomeViewModel
import com.hairconsultant.app.ui.imageupload.ImageUploadScreen
import com.hairconsultant.app.ui.imageupload.ImageUploadViewModel
import com.hairconsultant.app.ui.profile.ProfileScreen
import com.hairconsultant.app.ui.theme.EaseOutStrong
import com.hairconsultant.app.ui.theme.HairConsultantTheme
import com.hairconsultant.app.ui.theme.ImageWellDark
import com.hairconsultant.app.ui.theme.LocalShopColors
import com.hairconsultant.app.ui.profile.ProfileViewModel
import kotlin.math.sign
import kotlin.time.Duration.Companion.seconds

@Composable
fun HairConsultantNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val currentUser by container.authRepository.currentUser.collectAsState()
    val introSeen by container.introPreference.seen.collectAsState()
    val startDestination = when {
        currentUser == null -> Screen.Login.route
        !introSeen -> Screen.Intro.route
        else -> Screen.Home.route
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomNavItems.any { it.screen.route == currentRoute } &&
        currentRoute !in Screen.fullScreenRoutes
    // The chat is a full page over the current screen, so the tab bar steps aside while it's open.
    val chatOpen by remember { container.chatBotController.state.map { it.isOpen }.distinctUntilChanged() }
        .collectAsState(initial = container.chatBotController.state.value.isOpen)

    // Tabs keep their place (scroll, open screens) when left and come back to.
    val goToTab = { route: String ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openColorStudio = { photo: Uri? -> navController.navigate(Screen.ColorStudio.route(photo)) }
    // Tapping the tab you're already on: its screen goes back to the top.
    val reselectedTabs = remember { MutableSharedFlow<String>(extraBufferCapacity = 1) }
    val homeReselected = remember { reselectedTabs.filter { it == Screen.Home.route }.map { } }
    val profileReselected = remember { reselectedTabs.filter { it == Screen.Profile.route }.map { } }
    // The email carried between login and sign-up, so it's never typed twice.
    var emailForRegister by rememberSaveable { mutableStateOf<String?>(null) }
    var emailForLogin by rememberSaveable { mutableStateOf<String?>(null) }
    // Watched only while the app is on screen.
    val offline by remember { container.networkMonitor.isOnline.offlineAfter(OFFLINE_GRACE) }
        .collectAsStateWithLifecycle(initialValue = false)
    val slidePx = with(LocalDensity.current) { SLIDE_DISTANCE.roundToPx() }

    Scaffold(
        // Camera screens stay dark in both themes, including the strip under the status bar.
        // Login, Register and the intro carry the shell (navy, or white in light mode) up under it.
        containerColor = when (currentRoute) {
            in Screen.fullScreenRoutes -> ImageWellDark
            Screen.Login.route, Screen.Register.route, Screen.Intro.route -> LocalShopColors.current.shell
            else -> MaterialTheme.colorScheme.background
        },
        bottomBar = {
            // Fades in step with the screens rather than popping: it keeps its full height while
            // it shows, so the screen above never resizes mid-fade, and leaves as the old screen does.
            AnimatedVisibility(
                visible = showBottomBar && !chatOpen,
                enter = fadeIn(tween(durationMillis = 210, delayMillis = FADE_OUT_MILLIS, easing = EaseOutStrong)),
                exit = fadeOut(tween(FADE_OUT_MILLIS))
            ) {
                HairConsultantBottomBar(
                    currentRoute = currentRoute,
                    onItemSelected = { route -> if (route == currentRoute) reselectedTabs.tryEmit(route) else goToTab(route) },
                    onOpenColorStudio = { openColorStudio(null) }
                )
            }
        }
    ) { padding ->
        // Tab screens draw their shell header under the status bar themselves; every other screen
        // gets the full inset, consumed so nested insets padding doesn't add it a second time.
        // In light mode every screen is light from top to bottom (the white header, the page, the
        // white tab bar), so the clock and the gesture bar are drawn dark; in dark mode, light.
        // Camera screens stay dark in both modes, so they keep light ones.
        val view = LocalView.current
        // Read from the applied theme, not the system flag: Profile's toggle can override the system.
        val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val lightBars = !darkTheme && currentRoute !in Screen.fullScreenRoutes
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as Activity).window
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightBars
                    isAppearanceLightNavigationBars = lightBars
                }
            }
        }
        // Face Scan and Upload keep their scan, chat stage and picks for the whole session (until
        // the app is closed), not just while their tab is on the back stack: Face Scan has no tab
        // bar, so leaving it pops its entry, which used to clear the scan.
        val sessionOwner = checkNotNull(LocalViewModelStoreOwner.current)
        val layoutDirection = LocalLayoutDirection.current
        // The offline bar takes the status bar's place, so while it's up the screen below starts
        // under it: no status bar height of its own on top, and its headers' status bar inset is
        // marked as used. Always this Column, bar or not, so the screens keep their state.
        Column(modifier = Modifier.fillMaxSize()) {
            if (offline) OfflineBar(overCamera = currentRoute in Screen.fullScreenRoutes)
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.weight(1f).then(
                    if (showBottomBar) {
                        // Down to the screen's edge while the chat is open: its message bar keeps itself
                        // above the gesture bar and the keyboard. Otherwise the tab bar's height counts as
                        // already-covered keyboard space, so a text field's ime padding isn't doubled.
                        val bottom = if (chatOpen) 0.dp else padding.calculateBottomPadding()
                        Modifier.padding(bottom = bottom).consumeWindowInsets(PaddingValues(bottom = bottom))
                    } else {
                        val edges = if (!offline) padding else PaddingValues(
                            start = padding.calculateStartPadding(layoutDirection),
                            end = padding.calculateEndPadding(layoutDirection),
                            bottom = padding.calculateBottomPadding()
                        )
                        Modifier.padding(edges).consumeWindowInsets(edges)
                    }
                ).then(if (offline) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier),
                // Fade-through: the old screen fades out quickly, then the new one fades in and settles
                // from slightly smaller. Camera screens only fade, as a camera preview can't be scaled.
                // Between screens that sit side by side (the tabs, log in and sign up) both also slide
                // a little the way you're going, so next and back feel like moving along a row.
                enterTransition = { pageEnter(slidePx) },
                exitTransition = { pageExit(slidePx) },
                popEnterTransition = { pageEnter(slidePx) },
                popExitTransition = { pageExit(slidePx) }
            ) {
                composable(Screen.Login.route) {
                    val viewModel: LoginViewModel = viewModel(factory = ViewModelFactory(container) { c ->
                        LoginViewModel(c.authRepository, c.userRepository, c.lastEmailPreference)
                    })
                    // Back from sign-up's "Log in instead", with the email that already has an account.
                    LaunchedEffect(emailForLogin) {
                        emailForLogin?.let { email ->
                            viewModel.useEmail(email)
                            emailForLogin = null
                        }
                    }
                    LoginScreen(
                        viewModel = viewModel,
                        onLoginSuccess = {
                            val next = if (container.introPreference.seen.value) Screen.Home.route else Screen.Intro.route
                            navController.navigate(next) { popUpTo(0) }
                        },
                        onCreateAccountClick = { email ->
                            emailForRegister = email.trim().takeIf(::isValidEmail)
                            navController.navigate(Screen.Register.route)
                        }
                    )
                }
                composable(Screen.Intro.route) {
                    IntroScreen(
                        onDone = {
                            container.introPreference.markSeen()
                            navController.navigate(Screen.Home.route) { popUpTo(0) }
                        }
                    )
                }
                composable(Screen.Register.route) {
                    val viewModel: RegisterViewModel = viewModel(factory = ViewModelFactory(container) { c ->
                        RegisterViewModel(c.authRepository, c.userRepository, c.lastEmailPreference, initialEmail = emailForRegister)
                    })
                    RegisterScreen(
                        viewModel = viewModel,
                        onRegisterSuccess = {
                            navController.navigate(Screen.Login.route) { popUpTo(0) }
                        },
                        onBackToLoginClick = { navController.popBackStack() },
                        onLogInInstead = { email ->
                            emailForLogin = email.trim()
                            if (!navController.popBackStack(Screen.Login.route, inclusive = false)) {
                                navController.navigate(Screen.Login.route) { popUpTo(0) }
                            }
                        }
                    )
                }
                // Going to and from the Color Studio is quicker than the default tab cross-fade: its
                // camera only starts once the transition has finished, so a slow one is a black screen.
                val exitToStudio: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition? = {
                    if (targetState.destination.route == Screen.ColorStudio.route) fadeOut(tween(220)) else null
                }
                val returnFromStudio: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition? = {
                    if (initialState.destination.route == Screen.ColorStudio.route) fadeIn(tween(160)) else null
                }

                composable(
                    route = Screen.ColorStudio.route,
                    arguments = listOf(
                        navArgument(Screen.ColorStudio.PHOTO_ARG) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                    enterTransition = {
                        fadeIn(tween(220, easing = EaseOutStrong)) + scaleIn(tween(220, easing = EaseOutStrong), initialScale = 0.96f)
                    },
                    exitTransition = { fadeOut(tween(160)) },
                    popExitTransition = { fadeOut(tween(160)) }
                ) { entry ->
                    val viewModel: ColorStudioViewModel = viewModel(factory = ViewModelFactory(container) { c ->
                        ColorStudioViewModel(c.authRepository, c.consultationRepository, c.mediaStorageRepository)
                    })
                    // Camera screens stay dark in both modes, so their gold controls show over the feed.
                    HairConsultantTheme(darkTheme = true) {
                        ColorStudioScreen(
                            viewModel = viewModel,
                            photoUri = entry.arguments?.getString(Screen.ColorStudio.PHOTO_ARG)?.let(Uri::parse),
                            onClose = { navController.popBackStack() },
                            onViewLooks = {
                                navController.navigate(Screen.Profile.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
                composable(Screen.Home.route, exitTransition = exitToStudio, popEnterTransition = returnFromStudio) {
                    val viewModel: HomeViewModel = viewModel(factory = ViewModelFactory(container) { c ->
                        HomeViewModel(
                            c.haircutRepository,
                            c.geminiChatRepository,
                            c.chatBotController,
                            c.authRepository,
                            c.userRepository,
                            c.consultationRepository
                        )
                    })
                    LaunchedEffect(Unit) { viewModel.activateChat() }
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenColorStudio = { openColorStudio(null) },
                        scrollToTop = homeReselected
                    )
                }
                composable(Screen.FaceScan.route, exitTransition = exitToStudio, popEnterTransition = returnFromStudio) {
                    val viewModel: FaceScanViewModel = viewModel(viewModelStoreOwner = sessionOwner, factory = ViewModelFactory(container) { c ->
                        FaceScanViewModel(
                            c.faceAnalyzer,
                            c.hairstyleRecommender,
                            c.faceLandmarkStore,
                            c.geminiChatRepository,
                            c.chatBotController,
                            c.authRepository,
                            c.userRepository,
                            c.consultationRepository,
                            c.scanPhotoStore
                        )
                    })
                    LaunchedEffect(Unit) { viewModel.activateChat() }
                    HairConsultantTheme(darkTheme = true) {
                        FaceScanScreen(viewModel = viewModel, onOpenColorStudio = { openColorStudio(null) })
                    }
                }
                composable(Screen.ImageUpload.route, exitTransition = exitToStudio, popEnterTransition = returnFromStudio) {
                    val viewModel: ImageUploadViewModel = viewModel(viewModelStoreOwner = sessionOwner, factory = ViewModelFactory(container) { c ->
                        ImageUploadViewModel(
                            c.faceAnalyzer,
                            c.hairstyleRecommender,
                            c.geminiImageRepository,
                            c.geminiChatRepository,
                            c.chatBotController,
                            c.authRepository,
                            c.userRepository,
                            c.consultationRepository,
                            c.mediaStorageRepository,
                            c.scanPhotoStore
                        )
                    })
                    LaunchedEffect(Unit) { viewModel.activateChat() }
                    ImageUploadScreen(viewModel = viewModel, onOpenColorStudio = openColorStudio)
                }
                composable(Screen.Profile.route) {
                    val viewModel: ProfileViewModel = viewModel(factory = ViewModelFactory(container) { c ->
                        ProfileViewModel(c.authRepository, c.userRepository, c.consultationRepository, c.feedbackRepository)
                    })
                    ProfileScreen(
                        viewModel = viewModel,
                        isDarkTheme = darkTheme,
                        onToggleTheme = { container.themePreference.setDarkMode(!darkTheme) },
                        onLoggedOut = { navController.navigate(Screen.Login.route) { popUpTo(0) } },
                        onScanFace = { goToTab(Screen.FaceScan.route) },
                        onUploadPhoto = { goToTab(Screen.ImageUpload.route) },
                        onBrowseCuts = { goToTab(Screen.Home.route) },
                        scrollToTop = profileReselected
                    )
                }
            }
        }
    }
}

private const val FADE_OUT_MILLIS = 90

/** How long the connection must be gone before the offline bar shows: longer than a Wi-Fi to mobile data hand-over. */
private val OFFLINE_GRACE = 3.seconds

/** How far screens slide when moving between side-by-side ones: the incoming screen travels all of it. */
private val SLIDE_DISTANCE = 30.dp

/**
 * Screens you move between side by side, each row left to right: log in then sign up, and the tabs
 * in the tab bar's order. The camera screens aren't here: they only fade, like any other move.
 */
private val sideBySide = listOf(
    listOf(Screen.Login.route, Screen.Register.route),
    listOf(Screen.Home.route, Screen.ImageUpload.route, Screen.Profile.route)
)

/** 1 when [to] is right of [from] in the same row, -1 when left of it, 0 when they aren't in one row. */
internal fun slideDirection(from: String?, to: String?): Int {
    val row = sideBySide.firstOrNull { from in it && to in it } ?: return 0
    return (row.indexOf(to) - row.indexOf(from)).sign
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageEnter(slidePx: Int): EnterTransition {
    val fade = fadeIn(tween(durationMillis = 220, delayMillis = FADE_OUT_MILLIS, easing = EaseOutStrong))
    val direction = slideDirection(initialState.destination.route, targetState.destination.route)
    return when {
        direction != 0 -> fade + slideInHorizontally(tween(durationMillis = 220 + FADE_OUT_MILLIS, easing = EaseOutStrong)) { direction * slidePx }
        targetState.destination.route in Screen.fullScreenRoutes -> fade
        else -> fade + scaleIn(tween(durationMillis = 220, delayMillis = FADE_OUT_MILLIS, easing = EaseOutStrong), initialScale = 0.96f)
    }
}

/** The old screen leaves within the quick fade, so it's never kept on screen longer than before. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageExit(slidePx: Int): ExitTransition {
    val fade = fadeOut(tween(FADE_OUT_MILLIS))
    val direction = slideDirection(initialState.destination.route, targetState.destination.route)
    return if (direction != 0) {
        fade + slideOutHorizontally(tween(FADE_OUT_MILLIS)) { -direction * slidePx / 3 }
    } else {
        fade
    }
}
