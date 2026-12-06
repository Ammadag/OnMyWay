package org.onmyway.project.feature.verification.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.OmwDialog
import org.onmyway.project.core.designsystem.components.PrivacyNote
import org.onmyway.project.core.designsystem.components.Stepper
import org.onmyway.project.core.designsystem.components.VerificationRow
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.core.media.rememberImagePicker
import org.onmyway.project.domain.model.VehicleDraft
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.repository.VerificationRepository

@Composable
fun VerificationCenterRoute(
    onBack: () -> Unit,
    onOpenPhoneVerify: () -> Unit = {},
    verificationRepository: VerificationRepository = koinInject(),
    profileRepository: ProfileRepository = koinInject(),
    authRepository: AuthRepository = koinInject(),
    viewModel: VerificationCenterViewModel = viewModel {
        VerificationCenterViewModel(verificationRepository, profileRepository, authRepository)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(VerificationCenterUiIntent.ScreenResumed)
        onPauseOrDispose { }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                VerificationCenterUiEffect.Back -> onBack()
                VerificationCenterUiEffect.OpenPhoneVerify -> onOpenPhoneVerify()
            }
        }
    }

    VerificationCenterScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun VerificationCenterScreen(
    state: VerificationCenterUiState,
    onIntent: (VerificationCenterUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            onIntent(VerificationCenterUiIntent.MessageShown)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
        ) {
            DarkHeader {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconCircleButton(
                        icon = OmwIcons.Back,
                        contentDescription = "Back",
                        onClick = { onIntent(VerificationCenterUiIntent.BackClicked) },
                        onDark = true,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Verification", style = type.titleM, color = colors.onInk)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Car owners need all four to offer rides. Riders: CNIC is optional.",
                    style = type.label,
                    color = colors.onInkMuted,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                OmwCard {
                    Column {
                        VerificationRow(
                            icon = OmwIcons.Phone,
                            title = "Phone number",
                            subtitle = state.phoneSubtitle,
                            status = state.phoneStatus,
                            onAdd = { onIntent(VerificationCenterUiIntent.PhoneClicked) },
                        )
                        VerificationRow(
                            icon = OmwIcons.Person,
                            title = "CNIC",
                            subtitle = state.cnicSubtitle,
                            status = state.cnicStatus,
                            onAdd = { onIntent(VerificationCenterUiIntent.OpenStep(VerificationStep.CNIC)) },
                        )
                        VerificationRow(
                            icon = OmwIcons.Shield,
                            title = "Driving licence",
                            subtitle = state.licenceSubtitle,
                            status = state.licenceStatus,
                            onAdd = { onIntent(VerificationCenterUiIntent.OpenStep(VerificationStep.Licence)) },
                        )
                        VerificationRow(
                            icon = OmwIcons.Car,
                            title = "Car",
                            subtitle = state.carSubtitle,
                            status = state.carStatus,
                            onAdd = { onIntent(VerificationCenterUiIntent.OpenStep(VerificationStep.Car)) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                PrivacyNote(text = "Your documents are securely stored and used only for safety verification.")
            }
        }

        when (state.activeStep) {
            VerificationStep.CNIC -> CnicUploadSheet(
                isUploading = state.isUploading,
                onDismiss = { onIntent(VerificationCenterUiIntent.CloseStep) },
                onSubmit = { f, b, s -> onIntent(VerificationCenterUiIntent.SubmitCnic(f, b, s)) },
            )
            VerificationStep.Licence -> LicenceUploadSheet(
                isUploading = state.isUploading,
                onDismiss = { onIntent(VerificationCenterUiIntent.CloseStep) },
                onSubmit = { f, b -> onIntent(VerificationCenterUiIntent.SubmitLicence(f, b)) },
            )
            VerificationStep.Car -> CarDetailsSheet(
                initialVehicle = state.vehicle,
                isSubmitting = state.isSubmitting,
                onDismiss = { onIntent(VerificationCenterUiIntent.CloseStep) },
                onSubmit = { draft, photo -> onIntent(VerificationCenterUiIntent.SubmitCar(draft, photo)) },
            )
            else -> {}
        }

        state.dialog?.let { dialog ->
            OmwDialog(
                tone = dialog.tone,
                title = dialog.title,
                message = dialog.message,
                confirmText = dialog.buttonText,
                onConfirm = { onIntent(VerificationCenterUiIntent.DialogDismissed) },
                onDismiss = { onIntent(VerificationCenterUiIntent.DialogDismissed) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CnicUploadSheet(
    isUploading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (front: ByteArray, back: ByteArray, selfie: ByteArray) -> Unit,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var frontImage by remember { mutableStateOf<ByteArray?>(null) }
    var backImage by remember { mutableStateOf<ByteArray?>(null) }
    var selfieImage by remember { mutableStateOf<ByteArray?>(null) }

    var currentTarget by remember { mutableStateOf<String?>(null) }

    val picker = rememberImagePicker { bytes ->
        if (bytes != null) {
            when (currentTarget) {
                "front" -> frontImage = bytes
                "back" -> backImage = bytes
                "selfie" -> selfieImage = bytes
            }
        }
        currentTarget = null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(text = "CNIC Verification", style = type.titleL, color = colors.text)
            Spacer(modifier = Modifier.height(16.dp))

            ImageSlot("Front of CNIC", frontImage != null) {
                currentTarget = "front"
                picker()
            }
            Spacer(modifier = Modifier.height(12.dp))

            ImageSlot("Back of CNIC", backImage != null) {
                currentTarget = "back"
                picker()
            }
            Spacer(modifier = Modifier.height(12.dp))

            ImageSlot("Selfie holding your CNIC", selfieImage != null) {
                currentTarget = "selfie"
                picker()
            }

            Spacer(modifier = Modifier.height(20.dp))
            PrivacyNote(text = "Only our review team sees these photos. They're deleted 30 days after review.")
            Spacer(modifier = Modifier.height(16.dp))

            val canSubmit = frontImage != null && backImage != null && selfieImage != null && !isUploading

            OmwButton(
                text = if (isUploading) "Uploading..." else "Submit CNIC",
                enabled = canSubmit,
                onClick = {
                    if (frontImage != null && backImage != null && selfieImage != null) {
                        onSubmit(frontImage!!, backImage!!, selfieImage!!)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicenceUploadSheet(
    isUploading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (front: ByteArray, back: ByteArray?) -> Unit,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var frontImage by remember { mutableStateOf<ByteArray?>(null) }
    var backImage by remember { mutableStateOf<ByteArray?>(null) }
    var currentTarget by remember { mutableStateOf<String?>(null) }

    val picker = rememberImagePicker { bytes ->
        if (bytes != null) {
            when (currentTarget) {
                "front" -> frontImage = bytes
                "back" -> backImage = bytes
            }
        }
        currentTarget = null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(text = "Driving Licence", style = type.titleL, color = colors.text)
            Spacer(modifier = Modifier.height(16.dp))

            ImageSlot("Front of licence", frontImage != null) {
                currentTarget = "front"
                picker()
            }
            Spacer(modifier = Modifier.height(12.dp))

            ImageSlot("Back of licence (optional)", backImage != null) {
                currentTarget = "back"
                picker()
            }

            Spacer(modifier = Modifier.height(20.dp))

            val canSubmit = frontImage != null && !isUploading

            OmwButton(
                text = if (isUploading) "Uploading..." else "Submit Licence",
                enabled = canSubmit,
                onClick = {
                    if (frontImage != null) {
                        onSubmit(frontImage!!, backImage)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarDetailsSheet(
    initialVehicle: org.onmyway.project.domain.model.Vehicle?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (VehicleDraft, photo: ByteArray) -> Unit,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var makeModel by remember { mutableStateOf(initialVehicle?.makeModel.orEmpty()) }
    var color by remember { mutableStateOf(initialVehicle?.color.orEmpty()) }
    var registrationNumber by remember { mutableStateOf(initialVehicle?.registrationNumber.orEmpty()) }
    var seatsTotal by remember { mutableStateOf(initialVehicle?.seatsTotal ?: 4) }
    var acAvailable by remember { mutableStateOf(initialVehicle?.acAvailable ?: true) }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }

    val picker = rememberImagePicker { bytes ->
        if (bytes != null) photoBytes = bytes
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(text = "Car Details", style = type.titleL, color = colors.text)
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = makeModel,
                onValueChange = { makeModel = it },
                label = { Text("Make & Model (e.g. Honda Civic)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = color,
                onValueChange = { color = it },
                label = { Text("Car Colour (e.g. White)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = registrationNumber,
                onValueChange = { registrationNumber = it },
                label = { Text("Number Plate / Registration (e.g. LEB-1234)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Total Seats", style = type.bodyStrong, color = colors.text, modifier = Modifier.weight(1f))
                Stepper(
                    value = seatsTotal,
                    min = 1,
                    max = 8,
                    onDecrement = { if (seatsTotal > 1) seatsTotal-- },
                    onIncrement = { if (seatsTotal < 8) seatsTotal++ },
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Air Conditioning (AC)", style = type.bodyStrong, color = colors.text, modifier = Modifier.weight(1f))
                Switch(
                    checked = acAvailable,
                    onCheckedChange = { acAvailable = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = colors.lime, checkedTrackColor = colors.ink),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            ImageSlot("Photo of car showing number plate", photoBytes != null) {
                picker()
            }

            Spacer(modifier = Modifier.height(20.dp))

            val canSubmit = makeModel.isNotBlank() && color.isNotBlank() && registrationNumber.isNotBlank() && photoBytes != null && !isSubmitting

            OmwButton(
                text = if (isSubmitting) "Submitting..." else "Submit Car",
                enabled = canSubmit,
                onClick = {
                    if (canSubmit) {
                        val draft = VehicleDraft(
                            id = initialVehicle?.id,
                            makeModel = makeModel.trim(),
                            color = color.trim(),
                            registrationNumber = registrationNumber.trim(),
                            seatsTotal = seatsTotal,
                            acAvailable = acAvailable,
                        )
                        onSubmit(draft, photoBytes!!)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ImageSlot(
    title: String,
    isSet: Boolean,
    onClick: () -> Unit,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSet) colors.ink else colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                imageVector = if (isSet) OmwIcons.Check else OmwIcons.Plus,
                contentDescription = null,
                tint = if (isSet) colors.lime else colors.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = type.bodyStrong, color = colors.text)
            Text(text = if (isSet) "Photo selected · Tap to retake" else "Tap to choose photo", style = type.label, color = colors.textMuted)
        }
    }
}
