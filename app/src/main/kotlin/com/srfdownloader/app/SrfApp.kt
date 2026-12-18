package com.srfdownloader.app

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

class SrfApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrap(base, AppLanguageStore.current(base)))
    }

    override fun onCreate() {
        super.onCreate()
        val desired = LocaleListCompat.forLanguageTags(AppLanguageStore.current(this))
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != desired.toLanguageTags()) {
            AppCompatDelegate.setApplicationLocales(desired)
        }
    }
}
