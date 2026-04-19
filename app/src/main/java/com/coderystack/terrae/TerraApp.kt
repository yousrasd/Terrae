package com.coderystack.terrae

import android.app.Application
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TerraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val appCheck = FirebaseAppCheck.getInstance()
        when {
            BuildConfig.ENABLE_DEBUG_APP_CHECK -> {
                appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
            }
            !BuildConfig.DEBUG -> {
                appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
            }
        }
    }
}
