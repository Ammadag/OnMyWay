package org.onmyway.project.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.FloatingBottomBar
import org.onmyway.project.core.designsystem.components.TopLevelTab
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.feature.auth.presentation.WelcomeRoute
import org.onmyway.project.feature.chat.presentation.ChatListRoute
import org.onmyway.project.feature.chat.presentation.ChatThreadRoute
import org.onmyway.project.feature.create_post.presentation.CreatePostRoute
import org.onmyway.project.feature.find_ride.presentation.FindRideRoute
import org.onmyway.project.feature.home.presentation.TodayRoute
import org.onmyway.project.feature.my_rides.presentation.MyRidesRoute
import org.onmyway.project.feature.post_detail.presentation.PostDetailRoute
import org.onmyway.project.feature.profile.presentation.ProfileRoute
import org.onmyway.project.feature.review.presentation.ReviewQueueRoute
import org.onmyway.project.feature.account.presentation.DeleteAccountRoute
import org.onmyway.project.feature.splash.presentation.SplashRoute
import org.onmyway.project.feature.verification.presentation.VerificationCenterRoute
import org.onmyway.project.feature.verification.presentation.phone.PhoneVerifyRoute
import org.onmyway.project.feature.verification.presentation.VerificationCenterScreen

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    authRepository: AuthRepository = koinInject(),
    chatRepository: ChatRepository = koinInject(),
    notificationRouter: NotificationRouter = koinInject(),
    sessionViewModel: AppSessionViewModel = viewModel { AppSessionViewModel(authRepository) },
) {
    val sessionState by sessionViewModel.session.collectAsStateWithLifecycle()

    val backStack by navController.currentBackStackEntryAsState()
    val currentDestination = backStack?.destination

    LaunchedEffect(sessionState, currentDestination) {
        when (sessionState) {
            is SessionState.SignedIn -> {
                if (currentDestination?.hasRoute<Route.Auth>() == true) {
                    navController.navigate(Route.Home) {
                        popUpTo(Route.Auth) { inclusive = true }
                    }
                }
            }
            SessionState.SignedOut -> {
                if (currentDestination != null &&
                    !currentDestination.hasRoute<Route.Splash>() &&
                    !currentDestination.hasRoute<Route.Auth>()
                ) {
                    val rootId = navController.graph.id
                    navController.navigate(Route.Auth) {
                        popUpTo(rootId) { inclusive = true }
                    }
                }
            }
            SessionState.Unknown -> {}
        }
    }

    // A tapped push notification: open its screen once the member is signed in and past Splash/Auth.
    val pendingNotification by notificationRouter.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingNotification, sessionState, currentDestination) {
        val target = pendingNotification ?: return@LaunchedEffect
        val ready = sessionState is SessionState.SignedIn &&
            currentDestination != null &&
            !currentDestination.hasRoute<Route.Splash>() &&
            !currentDestination.hasRoute<Route.Auth>()
        if (!ready) return@LaunchedEffect
        notificationRouter.consume()
        when (target) {
            is NotificationTarget.Chat -> navController.navigate(Route.ChatThread(target.roomId)) { launchSingleTop = true }
            NotificationTarget.MyRides -> navigateToTab(navController, TopLevelTab.Rides)
            NotificationTarget.Verification -> navController.navigate(Route.VerificationCenter) { launchSingleTop = true }
        }
    }

    val tab = when {
        currentDestination?.hasRoute<Route.Home>() == true -> TopLevelTab.Today
        currentDestination?.hasRoute<Route.MyRides>() == true -> TopLevelTab.Rides
        currentDestination?.hasRoute<Route.ChatList>() == true -> TopLevelTab.Chats
        currentDestination?.hasRoute<Route.Profile>() == true -> TopLevelTab.You
        else -> null
    }

    // Show the floating bar only when every screen on screen (including ones still animating in or
    // out) is a top-level tab. Navigation switches the target destination before the transition ends,
    // so checking only the current destination made the bar appear over the Splash fade.
    val visibleEntries by navController.visibleEntries.collectAsState()
    val barVisible = tab != null &&
        visibleEntries.isNotEmpty() &&
        visibleEntries.all { it.destination.isTopLevelTab() }
    // Keep the last highlighted tab while the bar fades out.
    val tabMemory = remember { TabMemory() }
    if (tab != null) tabMemory.tab = tab

    val unreadChatsCount by chatRepository.observeUnreadTotal().collectAsState(initial = 0)

    val colors = OmwTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        NavHost(
            navController = navController,
            startDestination = Route.Splash,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable<Route.Splash> {
                SplashRoute(
                    onNavigateToToday = {
                        navController.navigate(Route.Home) {
                            popUpTo(Route.Splash) { inclusive = true }
                        }
                    },
                    onNavigateToWelcome = {
                        navController.navigate(Route.Auth) {
                            popUpTo(Route.Splash) { inclusive = true }
                        }
                    },
                )
            }
            composable<Route.Auth> {
                WelcomeRoute()
            }
            composable<Route.Home> {
                TodayRoute(
                    onOpenNotifications = { /* TODO */ },
                    onOpenChat = { roomId -> navController.navigate(Route.ChatThread(roomId)) },
                    onOpenChats = { navController.navigate(Route.ChatList) },
                    onOpenPost = { postId -> navController.navigate(Route.PostDetail(postId)) },
                    onOpenCreatePost = { navController.navigate(Route.CreatePost) },
                    onOpenFindRide = { navController.navigate(Route.FindRide) },
                )
            }
            composable<Route.FindRide> {
                FindRideRoute(
                    onBack = { navController.popBackStack() },
                    onOpenPost = { postId -> navController.navigate(Route.PostDetail(postId)) },
                )
            }
            composable<Route.PostDetail> { backStackEntry ->
                val route: Route.PostDetail = backStackEntry.toRoute()
                PostDetailRoute(
                    postId = route.postId,
                    onBack = { navController.popBackStack() },
                    onOpenChat = { roomId -> navController.navigate(Route.ChatThread(roomId)) },
                )
            }
            composable<Route.CreatePost> {
                CreatePostRoute(
                    onClose = { navController.popBackStack() },
                    onOpenVerification = { navController.navigate(Route.VerificationCenter) },
                )
            }
            composable<Route.EditPost> { backStackEntry ->
                val route: Route.EditPost = backStackEntry.toRoute()
                CreatePostRoute(
                    postId = route.postId,
                    onClose = { navController.popBackStack() },
                )
            }
            composable<Route.MyRides> {
                MyRidesRoute(
                    onOpenChat = { roomId -> navController.navigate(Route.ChatThread(roomId)) },
                    onOpenCreatePost = { navController.navigate(Route.CreatePost) },
                    onOpenEditPost = { postId -> navController.navigate(Route.EditPost(postId)) },
                )
            }
            composable<Route.ChatList> {
                ChatListRoute(onOpenThread = { roomId -> navController.navigate(Route.ChatThread(roomId)) })
            }
            composable<Route.ChatThread> { backStackEntry ->
                val route: Route.ChatThread = backStackEntry.toRoute()
                ChatThreadRoute(
                    roomId = route.roomId,
                    onBack = { navController.popBackStack() },
                    onOpenPost = { postId -> navController.navigate(Route.PostDetail(postId)) },
                    onOpenReport = { /* TODO */ },
                )
            }
            composable<Route.Profile> {
                ProfileRoute(
                    onOpenVerificationCenter = { navController.navigate(Route.VerificationCenter) },
                    onOpenReviewQueue = { navController.navigate(Route.ReviewQueue) },
                    onOpenDeleteAccount = { navController.navigate(Route.DeleteAccount) },
                    onSignOut = {
                        // Navigation handled by session observer in AppNavHost
                    },
                )
            }
            composable<Route.VerificationCenter> {
                VerificationCenterRoute(
                    onBack = { navController.popBackStack() },
                    onOpenPhoneVerify = { navController.navigate(Route.PhoneVerify) },
                )
            }
            composable<Route.ReviewQueue> {
                ReviewQueueRoute(onBack = { navController.popBackStack() })
            }
            composable<Route.DeleteAccount> {
                // After deletion the session ends and the session observer opens the welcome screen.
                DeleteAccountRoute(onBack = { navController.popBackStack() })
            }
            composable<Route.PhoneVerify> {
                PhoneVerifyRoute(
                    onBack = { navController.popBackStack() },
                )
            }
        }

        AnimatedVisibility(
            visible = barVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(durationMillis = 200)) +
                slideInVertically(tween(durationMillis = 220)) { height -> height / 3 },
            exit = fadeOut(tween(durationMillis = 120)),
        ) {
            FloatingBottomBar(
                selected = tabMemory.tab,
                onSelect = { selectedTab -> navigateToTab(navController, selectedTab) },
                unreadChatsCount = unreadChatsCount
            )
        }
    }
}

private fun navigateToTab(navController: NavHostController, tab: TopLevelTab) {
    val route: Route = when (tab) {
        TopLevelTab.Today -> Route.Home
        TopLevelTab.Rides -> Route.MyRides
        TopLevelTab.Chats -> Route.ChatList
        TopLevelTab.You -> Route.Profile
    }
    navController.navigate(route) {
        popUpTo(Route.Home) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private class TabMemory(var tab: TopLevelTab = TopLevelTab.Today)

private fun NavDestination.isTopLevelTab(): Boolean =
    hasRoute<Route.Home>() || hasRoute<Route.MyRides>() ||
        hasRoute<Route.ChatList>() || hasRoute<Route.Profile>()

