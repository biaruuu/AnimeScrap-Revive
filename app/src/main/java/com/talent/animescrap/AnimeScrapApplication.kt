package com.talent.animescrap

import android.app.Application
import com.talent.animescrapsources.SourceSelector
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AnimeScrapApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SourceSelector.ensureValidSource(this)
    }
}