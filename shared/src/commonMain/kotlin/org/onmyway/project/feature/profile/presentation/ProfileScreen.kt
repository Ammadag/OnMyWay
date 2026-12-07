package org.onmyway.project.feature.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.OmwAvatar
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.OmwPill
import org.onmyway.project.core.designsystem.components.PillTone
import org.onmyway.project.core.designsystem.components.PrivacyNote
import org.onmyway.project.core.designsystem.components.StatTile
import org.onmyway.project.core.designsystem.components.StepState
import org.onmyway.project.core.designsystem.components.VerificationProgress
import org.onmyway.project.core.designsystem.components.VerificationRow
import org.onmyway.project.core.designsystem.components.VerificationRowStatus
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.spacing.Spacing
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.repository.VerificationRepository
import org.onmyway.project.domain.repository.ReviewRepository

@Composable
fun ProfileRoute(
    onOpenVerificationCenter: () -> Unit,
    onSignOut: () -> Unit,
    onOpenReviewQueue: () -> Unit = {},
    onOpenDeleteAccount: () -> Unit = {},
    authRepository: AuthRepository = koinInject(),
    profileRepository: ProfileRepository = koinInject(),
    verificationRepository: VerificationRepository = koinInject(),
    reviewRepository: ReviewRepository = koinInject(),
    viewModel: ProfileViewModel = viewModel { ProfileViewModel(authRepository, profileRepository, verificationRepository, reviewRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(ProfileUiIntent.ScreenResumed)
        onPauseOrDispose { }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                ProfileUiEffect.OpenVerificationCenter -> onOpenVerificationCenter()
                ProfileUiEffect.SignOut -> onSignOut()
                ProfileUiEffect.OpenReviewQueue -> onOpenReviewQueue()
                ProfileUiEffect.OpenDeleteAccount -> onOpenDeleteAccount()
            }
        }
    }

    ProfileScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onIntent: (ProfileUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.bottomBarClearance),
    ) {
        // 1. DarkHeader
        DarkHeader(spacing = 18.dp) {
            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.name.isNotBlank()) {
                    OmwAvatar(
                        initials = state.initials,
                        size = 68.dp,
                        tone = AvatarTone.Lime,
                    )
                } else {
                    Icon(
                        imageVector = OmwIcons.Person,
                        contentDescription = null,
                        modifier = Modifier.padding(12.dp),
                        tint = colors.onInk,
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    val nameText = if (state.name.isNotBlank()) state.name else "Your profile"
                    Text(text = nameText, style = type.titleM.copy(fontSize = 22.sp), color = colors.onInk)
                    if (state.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = state.subtitle, style = type.body.copy(fontSize = 13.sp), color = colors.onInkMuted)
                    }
                }
            }

            if (state.stats.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.stats.forEach { (value, label) ->
                        StatTile(
                            label = label,
                            value = value,
                            onDark = true,
                            big = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Error message card
        if (state.errorMessage != null) {
            OmwCard(
                modifier = Modifier.padding(horizontal = 20.dp).padding(top = 12.dp),
                padding = PaddingValues(14.dp),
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
                        onClick = { onIntent(ProfileUiIntent.ErrorDismissed) },
                    )
                }
            }
        }

        // 2. Trust & Verification Card
        val doneCount = state.steps.count { it.status == VerificationRowStatus.Done }
        OmwCard(
            shape = OmwShapes.cardL,
            padding = PaddingValues(16.dp),
            modifier = Modifier.padding(horizontal = 20.dp).padding(top = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Trust & verification", style = type.titleS, color = colors.text)
                OmwPill(text = "$doneCount of ${state.steps.size}", tone = PillTone.Lime)
            }

            Spacer(modifier = Modifier.height(12.dp))

            val progressSteps = state.steps.map {
                when (it.status) {
                    VerificationRowStatus.Done -> StepState.Done
                    VerificationRowStatus.InReview -> StepState.InReview
                    VerificationRowStatus.Todo -> StepState.Todo
                }
            }
            VerificationProgress(steps = progressSteps)

            Spacer(modifier = Modifier.height(12.dp))

            PrivacyNote("Only our review team sees your documents. Other members just see the badge.")

            Spacer(modifier = Modifier.height(12.dp))

            state.steps.forEach { step ->
                val icon = when (step.status) {
                    VerificationRowStatus.Done -> OmwIcons.Check
                    VerificationRowStatus.InReview -> OmwIcons.Clock
                    VerificationRowStatus.Todo -> when (step.kind) {
                        StepKind.Phone -> OmwIcons.Phone
                        StepKind.Cnic -> OmwIcons.IdCard
                        StepKind.Licence -> OmwIcons.IdCard
                        StepKind.Car -> OmwIcons.Car
                    }
                }
                VerificationRow(
                    icon = icon,
                    title = step.title,
                    subtitle = step.subtitle,
                    status = step.status,
                    onAdd = { onIntent(ProfileUiIntent.AddStepClicked(step.kind)) },
                )
            }
        }

        // Reviewers only
        if (state.isReviewer) {
            OmwCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp),
                onClick = { onIntent(ProfileUiIntent.ReviewQueueClicked) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = OmwIcons.Shield, contentDescription = null, tint = colors.text)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Review queue",
                        style = type.bodyStrong,
                        color = colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(imageVector = OmwIcons.Chevron, contentDescription = null, tint = colors.textMuted)
                }
            }
        }

        // 3. Privacy & Sign out Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OmwCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onIntent(ProfileUiIntent.PrivacyClicked) },
                padding = PaddingValues(14.dp),
            ) {
                Icon(imageVector = OmwIcons.Lock, contentDescription = null, tint = colors.text)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Privacy", style = type.labelStrong.copy(fontSize = 13.sp), color = colors.text)
            }

            OmwCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onIntent(ProfileUiIntent.SignOutClicked) },
                padding = PaddingValues(14.dp),
            ) {
                Icon(imageVector = OmwIcons.SignOut, contentDescription = null, tint = colors.danger)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Sign out", style = type.labelStrong.copy(fontSize = 13.sp), color = colors.danger)
            }
        }

        // 4. Delete account (Google Play / App Store requirement: easy to find, in the app)
        Text(
            text = "Delete account",
            style = type.label,
            color = colors.danger,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp)
                .clickable { onIntent(ProfileUiIntent.DeleteAccountClicked) }
                .padding(vertical = 8.dp, horizontal = 4.dp),
        )
    }
}
