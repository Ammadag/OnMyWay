package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class DeleteAccountResponseDto(
    val deleted: Boolean = false,
    val finished: Boolean = false,
)

interface AccountRemoteDataSource {
    /** Calls the Edge Function "delete-account" with the member's own session. */
    suspend fun deleteAccount(): DeleteAccountResponseDto
}

class SupabaseAccountRemoteDataSource(
    private val supabase: SupabaseClient,
) : AccountRemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun deleteAccount(): DeleteAccountResponseDto {
        // POST with the member's session; non-2xx responses throw (RestException → toAppError()).
        val response = supabase.functions.invoke("delete-account")
        return json.decodeFromString(DeleteAccountResponseDto.serializer(), response.bodyAsText())
    }
}
