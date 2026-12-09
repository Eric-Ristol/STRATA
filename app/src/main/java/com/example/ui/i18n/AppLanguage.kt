package com.example.ui.i18n

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import java.util.Locale

enum class AppLanguage(
    val tag: String,
    val nativeLabel: String,
    val shortCode: String
) {
    ENGLISH(
        tag = "en",
        nativeLabel = "English",
        shortCode = "EN"
    ),
    SPANISH_ES(
        tag = "es-ES",
        nativeLabel = "Español (España)",
        shortCode = "ES"
    ),
    CATALAN(
        tag = "ca",
        nativeLabel = "Català",
        shortCode = "CA"
    );

    fun toJavaLocale(): Locale = when (this) {
        ENGLISH -> Locale.US
        SPANISH_ES -> Locale.forLanguageTag("es-ES")
        CATALAN -> Locale.forLanguageTag("ca-ES")
    }

    fun aiLanguageInstruction(): String = when (this) {
        ENGLISH -> "Respond in English."
        SPANISH_ES -> "Responde siempre en español de España (es-ES), usando vocabulario natural de España (por ejemplo: entrenamiento, series, repeticiones, calorías, comida, merienda, cena, pechuga de pollo)."
        CATALAN -> "Respon sempre en català natural i correcte (per exemple: entrenament, sèries, repeticions, calories, esmorzar, dinar, sopar, pit de pollastre)."
    }

    companion object {
        fun fromTag(tag: String?): AppLanguage? {
            if (tag.isNullOrBlank()) return null
            val norm = tag.trim().lowercase(Locale.ROOT)
            return when {
                norm == "ca" || norm.startsWith("ca-") || norm.startsWith("ca_") -> CATALAN
                norm == "es" || norm.startsWith("es-") || norm.startsWith("es_") -> SPANISH_ES
                norm == "en" || norm.startsWith("en-") || norm.startsWith("en_") -> ENGLISH
                else -> null
            }
        }

        fun resolveDeviceDefault(): AppLanguage {
            val sysLang = Locale.getDefault().language
            return fromTag(sysLang) ?: ENGLISH
        }
    }
}

/**
 * Persists the user's selected app language locally and syncs with Android 13+ per-app locales.
 */
object AppLanguageStore {
    private const val PREFS_NAME = "ironmetric_language_prefs"
    private const val KEY_LANGUAGE_TAG = "selected_language_tag"

    fun getSelectedLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedTag = prefs.getString(KEY_LANGUAGE_TAG, null)
        AppLanguage.fromTag(savedTag)?.let { return it }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val appLocales = localeManager?.applicationLocales
            if (appLocales != null && !appLocales.isEmpty) {
                AppLanguage.fromTag(appLocales[0]?.toLanguageTag())?.let { return it }
            }
        }

        return AppLanguage.resolveDeviceDefault()
    }

    fun setSelectedLanguage(context: Context, language: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE_TAG, language.tag).apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val localeManager = context.getSystemService(LocaleManager::class.java)
                localeManager?.applicationLocales = LocaleList.forLanguageTags(language.tag)
            }
        }
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.ENGLISH }

fun AppLanguage.pick(en: String, es: String, ca: String): String = when (this) {
    AppLanguage.ENGLISH -> en
    AppLanguage.SPANISH_ES -> es
    AppLanguage.CATALAN -> ca
}

@Composable
fun tr(en: String, es: String, ca: String): String = LocalAppLanguage.current.pick(en, es, ca)
