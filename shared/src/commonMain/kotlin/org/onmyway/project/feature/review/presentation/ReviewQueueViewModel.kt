package org.onmyway.project.feature.review.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.formatChatDateSeparator
import org.onmyway.project.core.presentation.formatChatTimeOnly
import org.onmyway.project.core.presentation.initialsOf
import org.onmyway.project.core.presentation.errorDialog
import org.onmyway.project.core.presentation.successDialog
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.model.ReviewItem
import org.onmyway.project.domain.model.VerificationKind
import org.onmyway.project.domain.repository.ReviewRepository

class ReviewQueueViewModel(
    private val reviewRepository: ReviewRepository,
    private val clock: Clock = Clock.System,
) : MviViewModel<ReviewQueueUiState, ReviewQueueUiIntent, ReviewQueueUiEffect>(ReviewQueueUiState()) {

    private var items: List<ReviewItem> = emptyList()

    init {
        viewModelScope.launch {
            if (!reviewRepository.isReviewer()) {
                setState { copy(isLoading = false, notAllowed = true) }
            } else {
                load()
            }
        }
    }

    override fun onIntent(intent: ReviewQueueUiIntent) {
        when (intent) {
            ReviewQueueUiIntent.BackClicked -> sendEffect(ReviewQueueUiEffect.Back)
            ReviewQueueUiIntent.Refresh -> if (!currentState.notAllowed) viewModelScope.launch { load() }
            is ReviewQueueUiIntent.ItemClicked -> open(intent.id)
            ReviewQueueUiIntent.CloseDetail -> closeDetail()
            ReviewQueueUiIntent.ApproveClicked -> {
                val d = currentState.detail
                if (d != null && d.needsExpiry && parseExpiry(currentState.expiryInput) == null) {
                    setState {
                        copy(dialog = errorDialog(
                            "Enter the expiry date printed on the licence as DD/MM/YYYY. It must be in the future.",
                            title = "Expiry date needed",
                        ))
                    }
                } else {
                    setState { copy(confirmApprove = true) }
                }
            }
            is ReviewQueueUiIntent.ExpiryChanged -> setState { copy(expiryInput = intent.text.filter { it.isDigit() || it == '/' }.take(10)) }
            ReviewQueueUiIntent.ConfirmApprove -> decide(approve = true)
            ReviewQueueUiIntent.CancelApprove -> if (!currentState.isDeciding) setState { copy(confirmApprove = false) }
            ReviewQueueUiIntent.DialogDismissed -> setState { copy(dialog = null) }
            ReviewQueueUiIntent.RejectClicked -> setState { copy(showRejectInput = true) }
            ReviewQueueUiIntent.CancelReject -> setState { copy(showRejectInput = false, rejectReason = "") }
            is ReviewQueueUiIntent.ReasonChanged -> setState { copy(rejectReason = intent.text.take(300)) }
            ReviewQueueUiIntent.ConfirmReject -> decide(approve = false)
            ReviewQueueUiIntent.MessageShown -> setState { copy(message = null) }
        }
    }

    private suspend fun load() {
        setState { copy(isLoading = true) }
        when (val res = reviewRepository.queue()) {
            is AppResult.Success -> {
                items = res.data
                val now = clock.now()
                setState { copy(isLoading = false, items = res.data.map { it.toUi(now) }) }
            }
            is AppResult.Error -> setState {
                copy(isLoading = false, dialog = errorDialog(res.error.toUserMessage(), title = "Couldn't load the queue"))
            }
        }
    }

    private fun open(id: String) {
        val item = items.firstOrNull { it.id == id } ?: return
        val now = clock.now()
        val labels = documentLabels(item.kind, item.documentPaths.size)
        setState {
            copy(
                detail = item.toDetail(now, labels),
                showRejectInput = false,
                rejectReason = "",
                expiryInput = "",
            )
        }
        item.documentPaths.forEachIndexed { index, path ->
            viewModelScope.launch {
                val res = reviewRepository.documentUrl(path)
                setState {
                    val d = detail
                    if (d == null || d.id != id) {
                        this
                    } else {
                        val docs = d.documents.toMutableList()
                        docs[index] = when (res) {
                            is AppResult.Success -> docs[index].copy(url = res.data)
                            is AppResult.Error -> docs[index].copy(failed = true)
                        }
                        copy(detail = d.copy(documents = docs))
                    }
                }
            }
        }
    }

    private fun closeDetail() {
        setState { copy(detail = null, showRejectInput = false, rejectReason = "", expiryInput = "") }
    }

    private fun decide(approve: Boolean) {
        val d = currentState.detail ?: return
        if (currentState.isDeciding) return
        val reason = currentState.rejectReason.trim()
        if (!approve && reason.isEmpty()) {
            setState { copy(dialog = errorDialog("Pick or type a reason the member can act on.", title = "Reason needed")) }
            return
        }
        setState { copy(isDeciding = true) }
        viewModelScope.launch {
            val res = if (approve) {
                reviewRepository.approve(d.id, if (d.needsExpiry) parseExpiry(currentState.expiryInput) else null)
            } else {
                reviewRepository.reject(d.id, reason)
            }
            when (res) {
                is AppResult.Success -> {
                    removeItem(d.id)
                    setState {
                        copy(
                            isDeciding = false,
                            confirmApprove = false,
                            dialog = successDialog(
                                title = if (approve) "${d.title} approved" else "${d.title} rejected",
                                message = if (approve) {
                                    "${d.memberName} has been notified."
                                } else {
                                    "${d.memberName} has been notified with your reason and can resubmit."
                                },
                            ),
                        )
                    }
                }
                is AppResult.Error -> {
                    val error = res.error
                    val text = when {
                        error is AppError.Conflict -> "Already decided by another reviewer."
                        error is AppError.AccessDenied -> "You can't review your own documents."
                        else -> error.toUserMessage()
                    }
                    if (error is AppError.Conflict) removeItem(d.id)
                    setState { copy(isDeciding = false, confirmApprove = false, dialog = errorDialog(text, title = "Couldn't save")) }
                }
            }
        }
    }

    private fun removeItem(id: String) {
        items = items.filterNot { it.id == id }
        setState {
            copy(
                items = this.items.filterNot { it.id == id },
                detail = null,
                showRejectInput = false,
                rejectReason = "",
            )
        }
    }

    private fun ReviewItem.toUi(now: Instant) = ReviewItemUi(
        id = id,
        title = kind.title(),
        memberName = memberName,
        initials = initialsOf(memberName),
        submitted = submittedAt?.let { formatWhen(it, now) } ?: "",
        documentCount = documentPaths.size,
    )

    private fun ReviewItem.toDetail(now: Instant, labels: List<String>): ReviewDetailUi {
        val since = memberSince.toLocalDateTime(TimeZone.currentSystemDefault()).date
        val sinceText = "${since.day} ${since.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)} ${since.year}"
        val submittedText = submittedAt?.let { " · submitted ${formatWhen(it, now)}" } ?: ""
        val facts = buildList {
            vehicle?.let {
                add("Car" to it.makeModel)
                add("Colour" to it.color)
                add("Registration" to it.registrationNumber)
                add("Seats" to it.seats.toString())
            }
            if (kind != VerificationKind.CNIC) add("CNIC verified" to if (cnicVerified) "Yes" else "Not yet")
            if (kind == VerificationKind.VEHICLE) add("Licence verified" to if (licenceVerified) "Yes" else "Not yet")
        }
        return ReviewDetailUi(
            id = id,
            title = kind.title(),
            memberName = memberName,
            initials = initialsOf(memberName),
            memberLine = "Member since $sinceText$submittedText",
            facts = facts,
            checklist = checklist(kind),
            documents = labels.map { ReviewDocumentUi(label = it, url = null) },
            needsExpiry = kind == VerificationKind.LICENCE,
        )
    }

    /** DD/MM/YYYY, strictly after today; null when invalid. */
    internal fun parseExpiry(text: String): LocalDate? {
        val parts = text.trim().split("/")
        if (parts.size != 3) return null
        val day = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val year = parts[2].toIntOrNull() ?: return null
        if (year < 2000 || month !in 1..12 || day !in 1..31) return null
        val date = runCatching { LocalDate(year, month, day) }.getOrNull() ?: return null
        val today = clock.now().toLocalDateTime(TimeZone.of("Asia/Karachi")).date
        return date.takeIf { it > today }
    }

    private fun formatWhen(at: Instant, now: Instant): String =
        "${formatChatDateSeparator(at, now)} ${formatChatTimeOnly(at)}"
}

private fun VerificationKind.title(): String = when (this) {
    VerificationKind.PHONE -> "Phone number"
    VerificationKind.CNIC -> "CNIC"
    VerificationKind.LICENCE -> "Driving licence"
    VerificationKind.VEHICLE -> "Car"
}

/** Labels follow the upload order used by the Verification Centre. */
internal fun documentLabels(kind: VerificationKind, count: Int): List<String> {
    val known = when (kind) {
        VerificationKind.CNIC -> listOf("CNIC front", "CNIC back", "Selfie holding CNIC")
        VerificationKind.LICENCE -> listOf("Licence front", "Licence back")
        VerificationKind.VEHICLE -> listOf("Car photo")
        VerificationKind.PHONE -> emptyList()
    }
    return List(count) { i -> known.getOrNull(i) ?: "Document ${i + 1}" }
}

private fun checklist(kind: VerificationKind): List<String> = when (kind) {
    VerificationKind.CNIC -> listOf(
        "Front and back are sharp and fully in frame",
        "Selfie shows the same person holding the same card",
        "Name on the card roughly matches the profile name",
    )
    VerificationKind.LICENCE -> listOf(
        "Licence number checks out on DLIMS (Punjab) or Islamabad Traffic Police",
        "Not expired, and the category covers a car",
        "Name matches the CNIC",
    )
    VerificationKind.VEHICLE -> listOf(
        "Registration checks out on MTMIS (Punjab or Islamabad Excise)",
        "Make, model and colour match the photo and the form",
    )
    VerificationKind.PHONE -> emptyList()
}
