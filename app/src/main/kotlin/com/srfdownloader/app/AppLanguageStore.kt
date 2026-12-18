package com.srfdownloader.app

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import com.srfdownloader.core.AppLanguage
import java.util.Locale

object AppLanguageStore {
    private const val PREFS = "app_language"
    private const val KEY = "tag"

    fun current(context: Context): String {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (!saved.isNullOrBlank()) return saved
        return AppLanguage.resolveDefault(Locale.getDefault().toLanguageTag())
    }

    fun save(context: Context, tag: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, tag)
            .apply()
    }
}

object LocaleHelper {
    fun wrap(context: Context, language: String): Context {
        val locale = Locale.forLanguageTag(language)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }
}
