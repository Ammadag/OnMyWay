package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

interface PushRemoteDataSource {
    /** rpc register_push_token: moves the token to the current member if another account used it. */
    suspend fun register(token: String, platform: String)

    /** Deletes this token row (members may delete their own tokens). */
    suspend fun unregister(token: String)
}

class SupabasePushRemoteDataSource(
    private val supabase: SupabaseClient,
) : PushRemoteDataSource {

    override suspend fun register(token: String, platform: String) {
        supabase.postgrest.rpc(
            function = "register_push_token",
            parameters = buildJsonObject {
                put("p_token", token)
                put("p_platform", platform)
            },
        )
    }

    override suspend fun unregister(token: String) {
        supabase.from("device_push_tokens").delete {
            filter { eq("token", token) }
        }
    }
}
