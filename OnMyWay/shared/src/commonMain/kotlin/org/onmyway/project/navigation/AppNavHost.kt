package org.onmyway.project.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.onmyway.project.feature.auth.presentation.AuthScreen
import org.onmyway.project.feature.chat.presentation.ChatListScreen
import org.onmyway.project.feature.create_post.presentation.CreatePostScreen
import org.onmyway.project.feature.home.presentation.HomeScreen
import org.onmyway.project.feature.profile.presentation.ProfileScreen
import org.onmyway.project.feature.splash.presentation.SplashScreen
import org.onmyway.project.feature.verification.presentation.VerificationCenterScreen

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    // TODO(auth): route by SessionState
    NavHost(
        navController = navController,
        startDestination = Route.Splash,
        modifier = modifier,
    ) {
        composable<Route.Splash> {
            SplashScreen(onSplashFinished = { navController.navigate(Route.Auth) })
        }
        composable<Route.Auth> {
            AuthScreen()
        }
        composable<Route.Home> {
            HomeScreen()
        }
        composable<Route.CreatePost> {
            CreatePostScreen()
        }
        composable<Route.ChatList> {
            ChatListScreen()
        }
        composable<Route.Profile> {
            ProfileScreen()
        }
        composable<Route.VerificationCenter> {
            VerificationCenterScreen()
        }
    }
}
