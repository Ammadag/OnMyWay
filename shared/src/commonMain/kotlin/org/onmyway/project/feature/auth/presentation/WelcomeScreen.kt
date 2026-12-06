package org.onmyway.project.feature.auth.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.auth.rememberSignInLauncher
import org.onmyway.project.core.config.AppConfig
import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.OmwAvatar
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.PrivacyNote
import org.onmyway.project.core.designsystem.components.RouteMapArt
import org.onmyway.project.core.designsystem.components.RouteMapStyle
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun WelcomeRoute(
    appConfig: AppConfig = koinInject(),
    viewModel: WelcomeViewModel = viewModel { WelcomeViewModel(showApple = appConfig.appleSignInEnabled) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launcher = rememberSignInLauncher { viewModel.onIntent(WelcomeUiIntent.SignInFinished(it)) }

    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(WelcomeUiIntent.ScreenResumed)
        onPauseOrDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                WelcomeUiEffect.StartGoogleSignIn -> launcher.startGoogle()
            }
        }
    }

    WelcomeScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun WelcomeScreen(
    state: WelcomeUiState,
    onIntent: (WelcomeUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ink)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // 1. Top row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp, top = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(OmwShapes.small)
                    .background(colors.lime),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = OmwIcons.Logo,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = colors.onLime,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "OnMyWay",
                style = type.brand,
                color = colors.onInk,
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 2. Map hero box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
        ) {
            RouteMapArt(
                modifier = Modifier.fillMaxSize(),
                style = RouteMapStyle.Full,
                showPickupArea = false,
            )

            // Overlays (illustration copy)
            // Chip 1
            Row(
                modifier = Modifier
                    .padding(start = 24.dp, top = 196.dp)
                    .clip(OmwShapes.pill)
                    .background(colors.inkRaised)
                    .padding(start = 5.dp, top = 5.dp, bottom = 5.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OmwAvatar("SM", 28.dp, AvatarTone.Violet)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sana joins at 8:05", style = type.labelStrong, color = colors.onInk)
            }

            // Chip 2
            Row(
                modifier = Modifier
                    .padding(start = 150.dp, top = 104.dp)
                    .clip(OmwShapes.pill)
                    .background(colors.inkRaised)
                    .padding(start = 5.dp, top = 5.dp, bottom = 5.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OmwAvatar("HR", 28.dp, AvatarTone.Lime)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hamza · 2 seats", style = type.labelStrong, color = colors.onInk)
            }

            // Text 3
            Text(
                text = "Blue Area",
                style = type.labelStrong,
                color = colors.onInkMuted,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 22.dp, top = 70.dp),
            )
        }

        // 3. Headline & Subtitle
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .padding(top = 8.dp),
        ) {
            val annotatedTitle = buildAnnotatedString {
                append("Same route.\n")
                append("Same time.\n")
                withStyle(SpanStyle(color = colors.lime)) {
                    append("Ride together.")
                }
            }
            Text(
                text = annotatedTitle,
                style = type.display,
                color = colors.onInk,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Meet verified commuters going your way every morning. Share fuel costs your way, no fares, no middleman.",
                style = type.bodyL,
                color = colors.onInkMuted,
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // 4. Bottom action block
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .padding(bottom = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.isSigningIn) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = colors.lime,
                        strokeWidth = 2.5.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = "Signing you in…", style = type.bodyStrong, color = colors.onInk)
                }
            } else {
                OmwButton(
                    text = "Continue with Google",
                    style = OmwButtonStyle.Accent,
                    large = true,
                    onClick = { onIntent(WelcomeUiIntent.GoogleClicked) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.showApple) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OmwButton(
                        text = "Continue with Apple",
                        style = OmwButtonStyle.OnDarkOutline,
                        large = true,
                        onClick = { onIntent(WelcomeUiIntent.AppleClicked) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (state.errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OmwCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = type.body,
                            color = colors.danger,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OmwButton(
                            text = "OK",
                            style = OmwButtonStyle.Secondary,
                            onClick = { onIntent(WelcomeUiIntent.ErrorDismissed) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PrivacyNote(
                text = "Your phone number and home address are never shown to other members.",
                onDark = true,
            )
        }
    }
}
