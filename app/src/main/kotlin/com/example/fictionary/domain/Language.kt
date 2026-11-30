package com.example.fictionary.domain

import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage(
  val code: String,
  val nativeName: String,
  val flag: String,
  val isRtl: Boolean,
) {
  ENGLISH(code = "en", nativeName = "English", flag = "\uD83C\uDDEC\uD83C\uDDE7", isRtl = false),
  HEBREW(code = "he", nativeName = "\u05E2\u05D1\u05E8\u05D9\u05EA", flag = "\uD83C\uDDEE\uD83C\uDDF1", isRtl = true),
  GERMAN(code = "de", nativeName = "Deutsch", flag = "\uD83C\uDDE9\uD83C\uDDEA", isRtl = false);

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
  }
}

@Serializable
enum class DeckSource {
  BUILT_IN,
  DOWNLOADED,
  CUSTOM,
}
