package org.onmyway.project.core.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.compose.auth.composable.NativeSignInResult
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithGoogle
import io.github.jan.supabase.compose.auth.composeAuth
import org.koin.compose.koinInject

sealed interface SignInOutcome {
    data object Success : SignInOutcome
    data object Cancelled : SignInOutcome
    data object Offline : SignInOutcome
    data class Failed(val message: String) : SignInOutcome
}

fun interface SignInLauncher { fun startGoogle() }

@Composable
fun rememberSignInLauncher(onOutcome: (SignInOutcome) -> Unit): SignInLauncher {
    val supabase = koinInject<SupabaseClient>()
    val google = supabase.composeAuth.rememberSignInWithGoogle(onResult = { onOutcome(it.toOutcome()) })
    return remember(google) { SignInLauncher { google.startFlow() } }
}

private fun NativeSignInResult.toOutcome(): SignInOutcome = when (this) {
    is NativeSignInResult.Success -> SignInOutcome.Success
    is NativeSignInResult.ClosedByUser -> SignInOutcome.Cancelled
    is NativeSignInResult.NetworkError -> SignInOutcome.Offline
    is NativeSignInResult.Error -> SignInOutcome.Failed(message)
}
