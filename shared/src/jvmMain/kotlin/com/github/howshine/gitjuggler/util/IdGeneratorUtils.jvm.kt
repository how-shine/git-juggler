package com.github.howshine.gitjuggler.util

import java.util.*

actual fun generateId(): String = UUID.randomUUID().toString()