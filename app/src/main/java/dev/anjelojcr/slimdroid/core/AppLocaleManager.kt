package dev.anjelojcr.slimdroid.core

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    SPANISH("es"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

object AppLocaleManager {
    private const val PREFS_NAME = "slimdroid_prefs"
    private const val KEY_LANGUAGE = "app_language"

    fun getLanguage(context: Context): AppLanguage {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, AppLanguage.SYSTEM.code)
        return AppLanguage.fromCode(raw)
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.code)
            .apply()
    }

    fun wrapContext(base: Context): Context {
        val lang = getLanguage(base)
        if (lang == AppLanguage.SYSTEM) return base
        val locale = Locale.forLanguageTag(lang.code)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun resolveIsSpanish(language: AppLanguage, systemLanguageTag: String): Boolean {
        return when (language) {
            AppLanguage.SPANISH -> true
            AppLanguage.ENGLISH -> false
            AppLanguage.SYSTEM -> systemLanguageTag.lowercase(Locale.ROOT).startsWith("es")
        }
    }

    fun isSpanish(context: Context): Boolean {
        val lang = getLanguage(context)
        val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.resources.configuration.locales[0] ?: Locale.getDefault()
        } else {
            @Suppress("DEPRECATION")
            context.resources.configuration.locale ?: Locale.getDefault()
        }
        return resolveIsSpanish(lang, locale.language)
    }

    fun tr(context: Context, es: String, en: String): String =
        if (isSpanish(context)) es else en
}

@Composable
fun isSpanishUi(): Boolean {
    val config = LocalConfiguration.current
    val context = LocalContext.current
    val activeLocale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        config.locales[0] ?: Locale.getDefault()
    } else {
        @Suppress("DEPRECATION")
        config.locale ?: Locale.getDefault()
    }
    return AppLocaleManager.resolveIsSpanish(
        AppLocaleManager.getLanguage(context),
        activeLocale.language
    )
}

@Composable
fun tr(es: String, en: String): String = if (isSpanishUi()) es else en
