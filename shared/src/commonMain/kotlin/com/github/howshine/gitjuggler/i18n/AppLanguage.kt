package com.github.howshine.gitjuggler.i18n

/** 语言偏好解析：system / zh / en。 */
object AppLanguage {
    const val SYSTEM = "system"
    const val ZH = "zh"
    const val EN = "en"

    /** 非中英系统回退英文。 */
    fun resolve(preference: String): String =
        when (preference) {
            ZH -> ZH
            EN -> EN
            else -> if (systemLanguage().startsWith("zh")) ZH else EN
        }

    fun stringsFor(language: String): Strings = if (language == ZH) ZhStrings else EnStrings

    fun stringsForSystem(): Strings = stringsFor(resolve(SYSTEM))
}

expect fun systemLanguage(): String

fun stringsFor(language: String): Strings = AppLanguage.stringsFor(language)

fun stringsForSystem(): Strings = AppLanguage.stringsForSystem()
