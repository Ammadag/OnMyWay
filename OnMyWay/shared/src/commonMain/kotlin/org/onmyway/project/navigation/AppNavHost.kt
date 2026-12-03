package org.onmyway.project.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.onmyway.project.core.designsystem.components.FloatingBottomBar
import org.onmyway.project.core.designsystem.components.TopLevelTab
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.feature.auth.presentation.WelcomeRoute
import org.onmyway.project.feature.chat.presentation.ChatListRoute
import org.onmyway.project.feature.chat.presentation.ChatThreadRoute
import org.onmyway.project.feature.create_post.presentation.CreatePostRoute
import org.onmyway.project.feature.home.presentation.TodayRoute
import org.onmyway.project.feature.my_rides.presentation.MyRidesRoute
import org.onmyway.project.feature.post_detail.presentation.PostDetailRoute
import org.onmyway.project.feature.profile.presentation.ProfileRoute
import org.onmyway.project.feature.splash.presentation.SplashRoute
import org.onmyway.project.feature.verification.presentation.VerificationCenterScreen

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val backStack by navController.currentBackStackEntryAsState()
    val tab = when {
        backStack?.destination?.hasRoute<Route.Home>() == true -> TopLevelTab.Today
        backStack?.destination?.hasRoute<Route.MyRides>() == true -> TopLevelTab.Rides
        backStack?.destination?.hasRoute<Route.ChatList>() == true -> TopLevelTab.Chats
        backStack?.destination?.hasRoute<Route.Profile>() == true -> TopLevelTab.You
        else -> null
    }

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
                SplashRoute(onDone = {
                    navController.navigate(Route.Auth) {
                        popUpTo(Route.Splash) { inclusive = true }
                    }
                })
            }
            composable<Route.Auth> {
                WelcomeRoute(onSignedIn = {
                    navController.navigate(Route.Home) {
                        popUpTo(Route.Auth) { inclusive = true }
                    }
                })
            }
            composable<Route.Home> {
                TodayRoute(
                    onOpenNotifications = { /* TODO */ },
                    onOpenChat = { roomId -> navController.navigate(Route.ChatThread(roomId)) },
                    onOpenPost = { postId -> navController.navigate(Route.PostDetail(postId)) },
                    onOpenCreatePost = { navController.navigate(Route.CreatePost) },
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
                CreatePostRoute(onClose = { navController.popBackStack() })
            }
            composable<Route.MyRides> {
                MyRidesRoute(
                    onOpenChat = { roomId -> navController.navigate(Route.ChatThread(roomId)) },
                    onOpenCreatePost = { navController.navigate(Route.CreatePost) },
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
                    onSignOut = {
                        navController.navigate(Route.Auth) {
                            popUpTo(Route.Home) { inclusive = true }
                        }
                    },
                )
            }
            composable<Route.VerificationCenter> {
                VerificationCenterScreen(onBack = { navController.popBackStack() })
            }
        }

        if (tab != null) {
            FloatingBottomBar(
                selected = tab,
                onSelect = { selectedTab -> navigateToTab(navController, selectedTab) },
                modifier = Modifier.align(Alignment.BottomCenter),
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
