package org.howshine.gitjuggler.util

import org.howshine.gitjuggler.model.WindowGeometry
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals

class WindowGeometryVisibilityTest {
    private val singleScreen = listOf(Rectangle(0, 0, 1920, 1080))
    private val visible = WindowGeometry(width = 1100, height = 760, x = 100, y = 50)

    @Test
    fun keepsVisibleGeometryUnchanged() {
        assertEquals(visible, ensureWindowVisibleOnScreens(visible, singleScreen))
        val noPosition = WindowGeometry(x = null, y = null)
        assertEquals(noPosition, ensureWindowVisibleOnScreens(noPosition, singleScreen))
    }

    @Test
    fun centersOffscreenOrMostlyHiddenGeometryOnPrimaryScreen() {
        val centered = visible.copy(x = (1920 - 1100) / 2, y = (1080 - 760) / 2)
        assertEquals(centered, ensureWindowVisibleOnScreens(visible.copy(x = 5000, y = 5000), singleScreen))
        assertEquals(centered, ensureWindowVisibleOnScreens(visible.copy(x = 1850, y = 1040), singleScreen))
    }

    @Test
    fun acceptsGeometryVisibleOnSecondaryScreen() {
        val screens =
            listOf(
                Rectangle(0, 0, 1920, 1080),
                Rectangle(1920, 0, 1920, 1080),
            )
        val onSecond = visible.copy(x = 2500, y = 100)
        assertEquals(onSecond, ensureWindowVisibleOnScreens(onSecond, screens))
    }
}
