package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage

interface VerificationRemoteDataSource {
    suspend fun getVerifications(): List<UserVerificationDto>
    suspend fun getVehicles(): List<VehicleDto>
    suspend fun uploadDocument(path: String, bytes: ByteArray)
    suspend fun submit(
        kind: String,
        status: String,
        documentPaths: List<String>,
        vehicleId: String? = null,
        existingId: String? = null
    )
    suspend fun saveVehicle(id: String?, dto: InsertVehicleDto): VehicleDto
}

class SupabaseVerificationRemoteDataSource(
    private val supabase: SupabaseClient
) : VerificationRemoteDataSource {

    override suspend fun getVerifications(): List<UserVerificationDto> =
        supabase.postgrest.from("user_verifications").select().decodeList()

    override suspend fun getVehicles(): List<VehicleDto> =
        supabase.postgrest.from("vehicles").select().decodeList()

    override suspend fun uploadDocument(path: String, bytes: ByteArray) {
        supabase.storage.from("verification-docs").upload(path, bytes) {
            upsert = false
        }
    }

    override suspend fun submit(
        kind: String,
        status: String,
        documentPaths: List<String>,
        vehicleId: String?,
        existingId: String?
    ) {
        if (existingId == null) {
            val dto = InsertUserVerificationDto(
                kind = kind,
                vehicleId = vehicleId,
                status = status,
                documentPaths = documentPaths,
            )
            supabase.postgrest.from("user_verifications").insert(dto)
        } else {
            val dto = UpdateUserVerificationDto(
                status = status,
                documentPaths = documentPaths,
            )
            supabase.postgrest.from("user_verifications").update(dto) {
                filter { eq("id", existingId) }
            }
        }
    }

    override suspend fun saveVehicle(id: String?, dto: InsertVehicleDto): VehicleDto {
        return if (id == null) {
            supabase.postgrest.from("vehicles").insert(dto) {
                select()
            }.decodeSingle()
        } else {
            supabase.postgrest.from("vehicles").update(dto) {
                filter { eq("id", id) }
                select()
            }.decodeSingle()
        }
    }
}
