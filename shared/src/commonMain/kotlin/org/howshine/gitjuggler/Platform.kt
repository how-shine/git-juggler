package org.howshine.gitjuggler

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
