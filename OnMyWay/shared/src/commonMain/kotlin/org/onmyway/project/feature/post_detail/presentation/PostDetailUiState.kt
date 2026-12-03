package org.onmyway.project.feature.post_detail.presentation

data class PostDetailUiState(
    val isLoading: Boolean = true,
    val post: PostDetailUi? = null,
    val requestSent: Boolean = false,
    val notFound: Boolean = false,
)

data class PostDetailUi(
    val isOffer: Boolean,
    val badgeText: String,
    val title: String,
    val leaveTime: String,
    val arriveTime: String,
    val seatsText: String,
    val ownerInitials: String,
    val ownerName: String,
    val ownerLine: String,
    val badges: List<String>,
    val features: List<String>,
    val rows: List<Pair<String, String>>,
    val privacyText: String,
    val ownerFirstName: String,
)
