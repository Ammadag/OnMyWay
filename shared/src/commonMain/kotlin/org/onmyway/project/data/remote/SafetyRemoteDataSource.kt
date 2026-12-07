package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import org.onmyway.project.domain.model.ReportReason

@Serializable
data class InsertReportDto(
    @SerialName("reported_user_id") val reportedUserId: String,
    @SerialName("post_id") val postId: String? = null,
    @SerialName("chat_message_id") val chatMessageId: String? = null,
    val reason: ReportReason,
    val details: String? = null,
)

@Serializable
data class InsertBlockDto(
    @SerialName("blocked_id") val blockedId: String,
)

interface SafetyRemoteDataSource {
    suspend fun reportUser(reportedUserId: String, postId: String?, messageId: String?, reason: ReportReason, details: String?)
    suspend fun blockUser(blockedUserId: String)
    suspend fun reportLostItem(reportId: String, bookingId: String, details: String)
}

class SupabaseSafetyRemoteDataSource(
    private val supabase: SupabaseClient
) : SafetyRemoteDataSource {

    override suspend fun reportUser(
        reportedUserId: String,
        postId: String?,
        messageId: String?,
        reason: ReportReason,
        details: String?
    ) {
        val dto = InsertReportDto(
            reportedUserId = reportedUserId,
            postId = postId,
            chatMessageId = messageId,
            reason = reason,
            details = details?.takeIf { it.isNotBlank() },
        )
        supabase.postgrest.from("reports").insert(dto)
    }

    override suspend fun blockUser(blockedUserId: String) {
        val dto = InsertBlockDto(blockedId = blockedUserId)
        supabase.postgrest.from("blocks").insert(dto)
    }

    override suspend fun reportLostItem(reportId: String, bookingId: String, details: String) {
        val params = buildJsonObject {
            put("p_id", reportId)
            put("p_booking_id", bookingId)
            put("p_details", details)
        }
        supabase.postgrest.rpc("report_lost_item", params)
    }
}
