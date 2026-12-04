package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AreaDto(
    val id: String,
    val name: String,
    val city: String,
    val lat: Double,
    val lng: Double,
    val kind: String,
    @SerialName("sort_order") val sortOrder: Int,
)

interface AreaRemoteDataSource {
    suspend fun fetchAreas(): List<AreaDto>
}

class SupabaseAreaRemoteDataSource(
    private val supabase: SupabaseClient
) : AreaRemoteDataSource {
    override suspend fun fetchAreas(): List<AreaDto> =
        supabase.from("areas").select().decodeList<AreaDto>()
}
