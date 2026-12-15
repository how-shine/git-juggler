package com.github.howshine.gitjuggler.ui

import com.github.howshine.gitjuggler.model.Settings

/** 选择并解析导入文件的结果。 */
sealed interface ImportOutcome {
    data object Cancelled : ImportOutcome

    data class Error(
        val notice: Notice,
    ) : ImportOutcome

    data class Ready(
        val settings: Settings,
    ) : ImportOutcome
}
