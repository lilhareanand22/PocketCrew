package com.example.pocketcrew

import android.app.Application
import com.example.pocketcrew.data.CloudConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class PocketCrewApplication : Application() {

    @Inject lateinit var cloudConfig: CloudConfig

    override fun onCreate() {
        super.onCreate()
        // Must happen before the first cloud request, or that request is sent without proof.
        if (cloudConfig.isConfigured) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(appCheckProviderFactory())
        }
    }
}
