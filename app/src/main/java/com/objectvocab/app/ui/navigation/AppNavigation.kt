package com.objectvocab.app.ui.navigation

import android.app.Activity
import android.net.Uri
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.objectvocab.app.ui.auth.ForgotPasswordScreen
import com.objectvocab.app.ui.auth.LoginScreen
import com.objectvocab.app.ui.auth.RegisterScreen
import com.objectvocab.app.ui.detection.DetectionResultScreen
import com.objectvocab.app.ui.detection.DetectionScreen
import com.objectvocab.app.ui.main.MainScreen
import com.objectvocab.app.ui.profile.PersonalVocabularyScreen
import com.objectvocab.app.ui.profile.ProfileScreen
import com.objectvocab.app.ui.progress.ProgressScreen
import com.objectvocab.app.ui.vocabulary.CategoryFlashcardScreen
import com.objectvocab.app.ui.vocabulary.FlashcardSessionListScreen
import com.objectvocab.app.ui.vocabulary.FlashcardStudyScreen
import com.objectvocab.app.ui.vocabulary.PersonalVocabularySessionScreen
import com.objectvocab.app.ui.vocabulary.VocabularyDetailScreen
import com.objectvocab.app.viewmodel.AuthViewModel
import com.objectvocab.app.viewmodel.DetectionViewModel
import com.objectvocab.app.viewmodel.FlashcardStudyViewModel
import com.objectvocab.app.viewmodel.FlashcardViewModel
import com.objectvocab.app.viewmodel.MainViewModel
import com.objectvocab.app.viewmodel.PersonalVocabularyViewModel
import com.objectvocab.app.viewmodel.ProfileViewModel
import com.objectvocab.app.viewmodel.ProgressViewModel
import com.objectvocab.app.viewmodel.VocabularyViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password?email={email}"
    const val MAIN_TABS = "main_tabs"
    const val PERSONAL_VOCABULARY = "personal_vocabulary"
    const val PROGRESS = "progress"
    const val CATEGORY_FLASHCARD = "category_flashcard"
    const val PERSONAL_VOCAB_SESSIONS = "personal_vocab_sessions"

    const val DETECTION_RESULT =
        "detection_result?fromHistory={fromHistory}&recognizedWords={recognizedWords}&imageUrl={imageUrl}"

    const val VOCABULARY_DETAIL =
        "vocabulary_detail?vocabId={vocabId}&imagePath={imagePath}&errorMessage={errorMessage}"

    const val FLASHCARD_SESSIONS =
        "flashcard_sessions?categoryId={categoryId}&categoryName={categoryName}&totalWords={totalWords}"

    const val FLASHCARD_STUDY =
        "flashcard_study?categoryId={categoryId}&categoryName={categoryName}&sessionNumber={sessionNumber}&sessionId={sessionId}&vocabIds={vocabIds}"

    fun forgotPassword(email: String = ""): String {
        return "forgot_password?email=${Uri.encode(email)}"
    }

    fun detectionResult(
        fromHistory: Boolean = false,
        recognizedWords: String = "",
        imageUrl: String = ""
    ): String {
        return "detection_result?fromHistory=$fromHistory" +
            "&recognizedWords=${Uri.encode(recognizedWords)}" +
            "&imageUrl=${Uri.encode(imageUrl)}"
    }

    fun vocabularyDetail(
        vocabId: String,
        imagePath: String = "",
        errorMessage: String = ""
    ): String {
        return "vocabulary_detail?vocabId=${Uri.encode(vocabId)}" +
            "&imagePath=${Uri.encode(imagePath)}" +
            "&errorMessage=${Uri.encode(errorMessage)}"
    }

    fun flashcardSessions(categoryId: String, categoryName: String, totalWords: Int): String {
        return "flashcard_sessions?categoryId=${Uri.encode(categoryId)}" +
            "&categoryName=${Uri.encode(categoryName)}" +
            "&totalWords=$totalWords"
    }

    fun flashcardStudy(
        categoryId: String,
        categoryName: String,
        sessionNumber: Int,
        sessionId: String,
        vocabIds: List<String>
    ): String {
        val joinedIds = vocabIds.joinToString(",")
        return "flashcard_study?categoryId=${Uri.encode(categoryId)}" +
            "&categoryName=${Uri.encode(categoryName)}" +
            "&sessionNumber=$sessionNumber" +
            "&sessionId=${Uri.encode(sessionId)}" +
            "&vocabIds=${Uri.encode(joinedIds)}"
    }
}

private data class BottomNavTab(
    val index: Int,
    val label: String,
    val icon: ImageVector
)

private val bottomNavTabs = listOf(
    BottomNavTab(0, "Trang chủ", Icons.Default.Home),
    BottomNavTab(1, "Nhận diện", Icons.Default.CameraAlt),
    BottomNavTab(2, "Hồ sơ", Icons.Default.Person)
)

private fun NavHostController.safePopBackStack() {
    if (previousBackStackEntry != null &&
        currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED
    ) {
        popBackStack()
    }
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val sharedAuthViewModel: AuthViewModel = hiltViewModel()
    val sharedMainViewModel: MainViewModel = hiltViewModel()
    val sharedProfileViewModel: ProfileViewModel = hiltViewModel()
    val sharedDetectionViewModel: DetectionViewModel = hiltViewModel()
    val sharedVocabularyViewModel: VocabularyViewModel = hiltViewModel()
    val sharedFlashcardViewModel: FlashcardViewModel = hiltViewModel()

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }

    val startDestination = remember {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null && currentUser.isEmailVerified) Routes.MAIN_TABS else Routes.LOGIN
    }

    val isAuthScreen = currentRoute == Routes.LOGIN ||
        currentRoute == Routes.REGISTER ||
        currentRoute == Routes.FORGOT_PASSWORD
    val darkTheme = isSystemInDarkTheme()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isAuthScreen && !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val emphasizedEasing = remember { CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f) }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = Modifier.fillMaxSize(),
        enterTransition = {
            slideInHorizontally(
                animationSpec = tween(280, easing = emphasizedEasing),
                initialOffsetX = { fullWidth -> fullWidth }
            ) + fadeIn(animationSpec = tween(200))
        },
        exitTransition = {
            slideOutHorizontally(
                animationSpec = tween(280, easing = emphasizedEasing),
                targetOffsetX = { fullWidth -> -fullWidth / 4 }
            ) + fadeOut(animationSpec = tween(180))
        },
        popEnterTransition = {
            slideInHorizontally(
                animationSpec = tween(280, easing = emphasizedEasing),
                initialOffsetX = { fullWidth -> -fullWidth / 4 }
            ) + fadeIn(animationSpec = tween(200))
        },
        popExitTransition = {
            slideOutHorizontally(
                animationSpec = tween(280, easing = emphasizedEasing),
                targetOffsetX = { fullWidth -> fullWidth }
            ) + fadeOut(animationSpec = tween(180))
        }
    ) {
        composable(
            route = Routes.LOGIN,
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) },
            popEnterTransition = { fadeIn(animationSpec = tween(180)) },
            popExitTransition = { fadeOut(animationSpec = tween(150)) }
        ) {
            LoginScreen(
                viewModel = sharedAuthViewModel,
                onLoginSuccess = {
                    selectedTabIndex = 0
                    sharedMainViewModel.refresh()
                    sharedProfileViewModel.refresh()
                    navController.navigate(Routes.MAIN_TABS) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Routes.REGISTER) {
                        launchSingleTop = true
                    }
                },
                onNavigateToForgotPassword = { prefilledEmail ->
                    navController.navigate(Routes.forgotPassword(prefilledEmail)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Routes.FORGOT_PASSWORD,
            arguments = listOf(
                navArgument("email") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            ),
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) },
            popEnterTransition = { fadeIn(animationSpec = tween(180)) },
            popExitTransition = { fadeOut(animationSpec = tween(150)) }
        ) { entry ->
            val prefilledEmail = entry.arguments?.getString("email").orEmpty()
            ForgotPasswordScreen(
                initialEmail = prefilledEmail,
                viewModel = sharedAuthViewModel,
                onNavigateBack = {
                    sharedMainViewModel.refreshSrsOverview()
                    navController.safePopBackStack()
                }
            )
        }

        composable(
            route = Routes.REGISTER,
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) },
            popEnterTransition = { fadeIn(animationSpec = tween(180)) },
            popExitTransition = { fadeOut(animationSpec = tween(150)) }
        ) {
            RegisterScreen(
                viewModel = sharedAuthViewModel,
                onNavigateBackToLogin = { navController.safePopBackStack() },
                onNavigateToMain = {
                    selectedTabIndex = 0
                    sharedMainViewModel.refresh()
                    sharedProfileViewModel.refresh()
                    navController.navigate(Routes.MAIN_TABS) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.MAIN_TABS) {
            val pagerState = rememberPagerState(
                initialPage = selectedTabIndex,
                pageCount = { bottomNavTabs.size }
            )
            val scope = rememberCoroutineScope()
            val navBarContainerColor = if (darkTheme) MaterialTheme.colorScheme.surface else Color.White

            LaunchedEffect(selectedTabIndex) {
                if (pagerState.currentPage != selectedTabIndex) {
                    pagerState.scrollToPage(selectedTabIndex)
                }
            }

            Scaffold(
                bottomBar = {
                    Column {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                        NavigationBar(
                            containerColor = navBarContainerColor,
                            tonalElevation = 0.dp
                        ) {
                            bottomNavTabs.forEach { tab ->
                                val selected = pagerState.currentPage == tab.index
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        selectedTabIndex = tab.index
                                        scope.launch {
                                            pagerState.animateScrollToPage(
                                                page = tab.index,
                                                animationSpec = tween(220, easing = emphasizedEasing)
                                            )
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {

                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 2,
                        userScrollEnabled = false,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        when (page) {
                            0 -> MainScreen(
                                viewModel = sharedMainViewModel,
                                onNavigateToPersonalVocabularySession = {
                                    navController.navigate(Routes.PERSONAL_VOCAB_SESSIONS)
                                },
                                onNavigateToCategoryFlashcard = {
                                    navController.navigate(Routes.CATEGORY_FLASHCARD)
                                },
                                onNavigateToSrsReview = { dueVocabIds ->
                                    navController.navigate(
                                        Routes.flashcardStudy(
                                            categoryId = "srs_review",
                                            categoryName = "Ôn tập hôm nay",
                                            sessionNumber = 1,
                                            sessionId = "srs-review-${System.currentTimeMillis()}",
                                            vocabIds = dueVocabIds
                                        )
                                    )
                                },
                                onOpenDetectionHistory = { detail ->
                                    navController.navigate(
                                        Routes.detectionResult(
                                            fromHistory = true,
                                            recognizedWords = detail.recognizedWords,
                                            imageUrl = detail.imageUrl
                                        )
                                    )
                                }
                            )
                            1 -> DetectionScreen(
                                viewModel = sharedDetectionViewModel,
                                onNavigateBack = null,
                                onDetectionReady = {
                                    navController.navigate(Routes.detectionResult(fromHistory = false))
                                }
                            )
                            2 -> ProfileScreen(
                                viewModel = sharedProfileViewModel,
                                onNavigateBack = null,
                                onNavigateToPersonalVocabulary = {
                                    navController.navigate(Routes.PERSONAL_VOCABULARY)
                                },
                                onNavigateToProgress = {
                                    navController.navigate(Routes.PROGRESS)
                                },
                                onLogoutSuccess = {
                                    sharedProfileViewModel.consumeLogout()
                                    sharedAuthViewModel.clearSessionState()
                                    navController.navigate(Routes.LOGIN) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        composable(
            route = Routes.DETECTION_RESULT,
            arguments = listOf(
                navArgument("fromHistory") {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument("recognizedWords") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("imageUrl") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { entry ->
            val fromHistory = entry.arguments?.getBoolean("fromHistory") ?: false
            val recognizedWords = entry.arguments?.getString("recognizedWords") ?: ""
            val imageUrl = entry.arguments?.getString("imageUrl") ?: ""

            DetectionResultScreen(
                detectionViewModel = sharedDetectionViewModel,
                fromHistory = fromHistory,
                historyRecognizedWords = recognizedWords,
                historyImageUrl = imageUrl,
                onNavigateBack = {
                    sharedMainViewModel.refreshSrsOverview()
                    navController.safePopBackStack()
                },
                onOpenVocabularyDetail = { vocabId, imagePath ->
                    navController.navigate(
                        Routes.vocabularyDetail(vocabId = vocabId, imagePath = imagePath)
                    )
                }
            )
        }

        composable(
            route = Routes.VOCABULARY_DETAIL,
            arguments = listOf(
                navArgument("vocabId") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("imagePath") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("errorMessage") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { entry ->
            val vocabId = entry.arguments?.getString("vocabId").orEmpty()
            val imagePath = entry.arguments?.getString("imagePath").orEmpty()
            val errorMsg = entry.arguments?.getString("errorMessage").orEmpty().ifBlank { null }

            VocabularyDetailScreen(
                vocabId = vocabId,
                imagePath = imagePath,
                initialErrorMessage = errorMsg,
                viewModel = sharedVocabularyViewModel,
                onNavigateBack = {
                    sharedMainViewModel.refreshSrsOverview()
                    navController.safePopBackStack()
                }
            )
        }

        composable(Routes.PERSONAL_VOCABULARY) {
            val viewModel: PersonalVocabularyViewModel = hiltViewModel()
            PersonalVocabularyScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    sharedMainViewModel.refreshSrsOverview()
                    navController.safePopBackStack()
                },
                onNavigateToDetection = {
                    selectedTabIndex = 1
                    navController.popBackStack(Routes.MAIN_TABS, inclusive = false)
                }
            )
        }

        composable(Routes.PROGRESS) {
            val viewModel: ProgressViewModel = hiltViewModel()
            ProgressScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    sharedMainViewModel.refreshSrsOverview()
                    navController.safePopBackStack()
                }
            )
        }

        composable(Routes.CATEGORY_FLASHCARD) {
            CategoryFlashcardScreen(
                viewModel = sharedFlashcardViewModel,
                onNavigateBack = {
                    sharedMainViewModel.refreshSrsOverview()
                    navController.safePopBackStack()
                },
                onCategorySelected = { categoryId, categoryName, totalWords ->
                    navController.navigate(
                        Routes.flashcardSessions(categoryId, categoryName, totalWords)
                    )
                }
            )
        }

        composable(
            route = Routes.FLASHCARD_SESSIONS,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.StringType; defaultValue = "" },
                navArgument("categoryName") { type = NavType.StringType; defaultValue = "Flashcard" },
                navArgument("totalWords") { type = NavType.IntType; defaultValue = 0 }
            )
        ) { entry ->
            val categoryId = entry.arguments?.getString("categoryId") ?: ""
            val categoryName = entry.arguments?.getString("categoryName") ?: "Flashcard"
            val totalWords = entry.arguments?.getInt("totalWords") ?: 0

            FlashcardSessionListScreen(
                categoryId = categoryId,
                categoryName = categoryName,
                totalWords = totalWords,
                viewModel = sharedFlashcardViewModel,
                onNavigateBack = {
                    sharedMainViewModel.refreshSrsOverview()
                    navController.safePopBackStack()
                },
                onStartStudy = { sessionId, sessionNumber, vocabIds ->
                    navController.navigate(
                        Routes.flashcardStudy(
                            categoryId = categoryId,
                            categoryName = categoryName,
                            sessionNumber = sessionNumber,
                            sessionId = sessionId,
                            vocabIds = vocabIds
                        )
                    )
                }
            )
        }

        composable(Routes.PERSONAL_VOCAB_SESSIONS) {
            PersonalVocabularySessionScreen(
                viewModel = sharedFlashcardViewModel,
                onNavigateBack = {
                    sharedMainViewModel.refreshSrsOverview()
                    navController.safePopBackStack()
                },
                onStartStudy = { sessionId, sessionNumber, vocabIds ->
                    navController.navigate(
                        Routes.flashcardStudy(
                            categoryId = "personal_vocabulary",
                            categoryName = "Từ vựng cá nhân",
                            sessionNumber = sessionNumber,
                            sessionId = sessionId,
                            vocabIds = vocabIds
                        )
                    )
                }
            )
        }

        composable(
            route = Routes.FLASHCARD_STUDY,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.StringType; defaultValue = "" },
                navArgument("categoryName") { type = NavType.StringType; defaultValue = "Flashcard" },
                navArgument("sessionNumber") { type = NavType.IntType; defaultValue = 1 },
                navArgument("sessionId") { type = NavType.StringType; defaultValue = "" },
                navArgument("vocabIds") { type = NavType.StringType; defaultValue = "" }
            )
        ) { entry ->
            val categoryId = entry.arguments?.getString("categoryId") ?: ""
            val categoryName = entry.arguments?.getString("categoryName") ?: "Flashcard"
            val sessionNumber = entry.arguments?.getInt("sessionNumber") ?: 1
            val sessionId = entry.arguments?.getString("sessionId")
                ?.takeIf { it.isNotBlank() } ?: "$categoryId-session-$sessionNumber"
            val vocabIds = entry.arguments?.getString("vocabIds")
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            val viewModel: FlashcardStudyViewModel = hiltViewModel()

            FlashcardStudyScreen(
                categoryId = categoryId,
                categoryName = categoryName,
                sessionNumber = sessionNumber,
                sessionId = sessionId,
                vocabIds = vocabIds,
                viewModel = viewModel,
                onNavigateBack = {
                    sharedMainViewModel.refreshSrsOverview()
                    navController.safePopBackStack()
                }
            )
        }
    }
}
