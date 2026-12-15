package com.github.howshine.gitjuggler.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.howshine.gitjuggler.ui.theme.GitJugglerTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class NoticeUiTest {
    @Test
    fun rendersNoticeMessage() =
        runComposeUiTest {
            setContent {
                GitJugglerTheme(darkTheme = false) {
                    NoticeText(Notice("Fallback identity updated", NoticeLevel.SUCCESS))
                }
            }

            onNodeWithText("Fallback identity updated").assertIsDisplayed()
        }
}
