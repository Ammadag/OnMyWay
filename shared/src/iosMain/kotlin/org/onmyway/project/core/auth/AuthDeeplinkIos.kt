package org.onmyway.project.core.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.handleDeeplinks
import org.koin.mp.KoinPlatform
import platform.Foundation.NSURL

fun handleAuthDeeplink(url: NSURL) {
    KoinPlatform.getKoin().get<SupabaseClient>().handleDeeplinks(url)
}
