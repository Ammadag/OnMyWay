package org.onmyway.project.feature.review.presentation

import org.onmyway.project.core.presentation.DialogUi

data class ReviewQueueUiState(
    val isLoading: Boolean = true,
    /** True when the signed-in member is not a reviewer (the screen shows nothing else). */
    val notAllowed: Boolean = false,
    val items: List<ReviewItemUi> = emptyList(),
    val detail: ReviewDetailUi? = null,
    val isDeciding: Boolean = false,
    val showRejectInput: Boolean = false,
    val rejectReason: String = "",
    /** Licence expiry typed by the reviewer, DD/MM/YYYY. */
    val expiryInput: String = "",
    val message: String? = null,
    /** "Approve this?" question is open. */
    val confirmApprove: Boolean = false,
    /** Success / error alert after an action. */
    val dialog: DialogUi? = null,
)

data class ReviewItemUi(
    val id: String,
    val title: String,          // "CNIC", "Driving licence", "Car"
    val memberName: String,
    val initials: String,
    val submitted: String,      // "Today 4:05 PM"
    val documentCount: Int,
)

data class ReviewDetailUi(
    val id: String,
    val title: String,
    val memberName: String,
    val initials: String,
    val memberLine: String,     // "Member since 6 Dec 2026 · submitted Today 4:05 PM"
    val facts: List<Pair<String, String>>,
    val checklist: List<String>,
    val documents: List<ReviewDocumentUi>,
    /** Driving licence: the reviewer must enter the expiry date to approve. */
    val needsExpiry: Boolean = false,
)

data class ReviewDocumentUi(
    val label: String,
    /** Signed link; null while loading. */
    val url: String?,
    val failed: Boolean = false,
)

val ReviewRejectReasons = listOf(
    "Photo is blurry, please retake it",
    "Part of the document is cut off",
    "Selfie doesn't match the CNIC",
    "Details don't match the official record",
    "Document has expired",
)
