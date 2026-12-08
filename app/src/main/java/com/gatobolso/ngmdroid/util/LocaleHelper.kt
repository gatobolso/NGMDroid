package com.gatobolso.ngmdroid.util

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import com.gatobolso.ngmdroid.R

sealed interface UiText {
    data class Dynamic(val text: String) : UiText
    data class Resource(
        @param:StringRes val resId: Int,
        val formatArgs: List<Any> = emptyList()
    ) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Dynamic -> text
    is UiText.Resource -> stringResource(resId, *formatArgs.toTypedArray())
}

data class AppLanguageOption(
    val tag: String,
    @param:StringRes val labelRes: Int
)

object LocaleHelper {
    val supportedLanguages = listOf(
        AppLanguageOption("", R.string.language_system),
        AppLanguageOption("en", R.string.language_en),
        AppLanguageOption("es", R.string.language_es),
        AppLanguageOption("fr", R.string.language_fr),
        AppLanguageOption("de", R.string.language_de),
        AppLanguageOption("pt", R.string.language_pt),
        AppLanguageOption("it", R.string.language_it)
    )

    fun currentLanguageTag(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return ""
        return locales[0]?.language ?: ""
    }

    fun setLanguage(tag: String) {
        val localeList = if (tag.isBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(tag)
        }
        AppCompatDelegate.setApplicationLocales(localeList)
    }
}
