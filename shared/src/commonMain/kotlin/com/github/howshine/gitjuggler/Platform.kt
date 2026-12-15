package com.github.howshine.gitjuggler

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
