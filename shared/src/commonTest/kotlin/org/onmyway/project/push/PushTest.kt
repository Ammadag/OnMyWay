package org.onmyway.project.push

import kotlinx.coroutines.test.runTest
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.data.remote.PushRemoteDataSource
import org.onmyway.project.data.repository.PushRepositoryImpl
import org.onmyway.project.domain.service.PushTokenProvider
import org.onmyway.project.navigation.NotificationRouter
import org.onmyway.project.navigation.NotificationTarget
import org.onmyway.project.navigation.notificationTargetFrom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeTokenProvider(var token: String?) : PushTokenProvider {
    override val platform = "android"
    override suspend fun currentToken() = token
}

private class FakePushRemote : PushRemoteDataSource {
    val registered = mutableListOf<Pair<String, String>>()
    val unregistered = mutableListOf<String>()
    var fail = false
    override suspend fun register(token: String, platform: String) {
        if (fail) error("network down")
        registered += token to platform
    }
    override suspend fun unregister(token: String) {
        unregistered += token
    }
}

class PushTest {
    @Test
    fun notification_targets_from_server_data() {
        assertEquals(NotificationTarget.Chat("r1"), notificationTargetFrom(mapOf("type" to "chat", "room_id" to "r1")))
        assertNull(notificationTargetFrom(mapOf("type" to "chat", "room_id" to "")))
        assertEquals(NotificationTarget.MyRides, notificationTargetFrom(mapOf("type" to "seat_request", "request_id" to "q")))
        assertEquals(NotificationTarget.MyRides, notificationTargetFrom(mapOf("type" to "booking")))
        assertEquals(NotificationTarget.Verification, notificationTargetFrom(mapOf("type" to "verification", "verification_id" to "v")))
        assertNull(notificationTargetFrom(mapOf("type" to "something_new")))
        assertNull(notificationTargetFrom(emptyMap()))
    }

    @Test
    fun router_keeps_target_until_consumed() {
        val router = NotificationRouter()
        router.open(mapOf("type" to "unknown"))
        assertNull(router.pending.value)
        router.open(mapOf("type" to "chat", "room_id" to "r9"))
        assertEquals(NotificationTarget.Chat("r9"), router.pending.value)
        router.consume()
        assertNull(router.pending.value)
    }

    @Test
    fun registers_token_with_platform_only_when_signed_in() = runTest {
        val remote = FakePushRemote()
        var signedIn = false
        val repo = PushRepositoryImpl(FakeTokenProvider("tok"), remote, isSignedIn = { signedIn })

        assertIs<AppResult.Success<Unit>>(repo.registerThisDevice())
        assertTrue(remote.registered.isEmpty())

        signedIn = true
        repo.registerThisDevice()
        repo.registerToken("tok2")
        assertEquals(listOf("tok" to "android", "tok2" to "android"), remote.registered)
    }

    @Test
    fun no_token_means_nothing_to_do_and_errors_are_returned() = runTest {
        val remote = FakePushRemote()
        val provider = FakeTokenProvider(null)
        val repo = PushRepositoryImpl(provider, remote, isSignedIn = { true })
        assertIs<AppResult.Success<Unit>>(repo.registerThisDevice())
        assertIs<AppResult.Success<Unit>>(repo.unregisterThisDevice())
        assertTrue(remote.registered.isEmpty() && remote.unregistered.isEmpty())

        provider.token = "tok"
        remote.fail = true
        assertIs<AppResult.Error>(repo.registerThisDevice())
        repo.unregisterThisDevice()
        assertEquals(listOf("tok"), remote.unregistered)
    }
}
