package org.onmyway.project

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform