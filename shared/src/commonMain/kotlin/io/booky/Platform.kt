package io.booky

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform