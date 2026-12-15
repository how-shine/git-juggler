package com.github.howshine.gitjuggler.util

import java.util.*

actual object IdGeneratorUtils {
    actual fun generateId(): String = UUID.randomUUID().toString()
}
