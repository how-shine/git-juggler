package org.howshine.gitjuggler.model

import kotlinx.serialization.Serializable

/** 窗口大小 / 位置 / 最大化状态，单位为 Compose 的 dp。 */
@Serializable
data class WindowGeometry(
    val width: Int = DEFAULT_WIDTH,
    val height: Int = DEFAULT_HEIGHT,
    val x: Int? = null,
    val y: Int? = null,
    val maximized: Boolean = false,
) {
    fun normalized(): WindowGeometry =
        copy(
            width = width.coerceIn(MIN_WIDTH, MAX_DIMENSION),
            height = height.coerceIn(MIN_HEIGHT, MAX_DIMENSION),
        )

    companion object {
        const val DEFAULT_WIDTH = 1100
        const val DEFAULT_HEIGHT = 760
        const val MIN_WIDTH = 960
        const val MIN_HEIGHT = 640
        private const val MAX_DIMENSION = 10_000
    }
}
