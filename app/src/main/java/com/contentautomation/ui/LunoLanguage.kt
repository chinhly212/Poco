package com.contentautomation.ui

enum class LunoLanguage(
    val code: String,
    val nativeName: String
) {
    VIETNAMESE("vi", "Tiếng Việt"),
    CHINESE("zh-Hans", "简体中文"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): LunoLanguage =
            values().firstOrNull { it.code == code } ?: VIETNAMESE
    }
}
