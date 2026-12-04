package org.onmyway.project.feature.splash.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.repository.AuthRepository

@Composable
fun SplashRoute(
    onNavigateToToday: () -> Unit,
    onNavigateToWelcome: () -> Unit,
    authRepository: AuthRepository = koinInject(),
    viewModel: SplashViewModel = viewModel { SplashViewModel(authRepository) },
) {
    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                SplashUiEffect.NavigateToToday -> onNavigateToToday()
                SplashUiEffect.NavigateToWelcome -> onNavigateToWelcome()
            }
        }
    }

    SplashScreen()
}

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ink),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(OmwShapes.card)
                    .background(colors.lime),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = OmwIcons.Logo,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = colors.onLime,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "OnMyWay",
                style = type.brand,
                color = colors.onInk,
            )
        }
    }
}
