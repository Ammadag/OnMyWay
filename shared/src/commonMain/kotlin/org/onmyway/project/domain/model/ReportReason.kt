package org.onmyway.project.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ReportReason {
    @SerialName("unsafe_driving") UNSAFE_DRIVING,
    @SerialName("harassment") HARASSMENT,
    @SerialName("no_show") NO_SHOW,
    @SerialName("fake_profile") FAKE_PROFILE,
    @SerialName("payment_pressure") PAYMENT_PRESSURE,
    @SerialName("other") OTHER,
}
