package com.example.pocketcrew.di

import android.content.Context
import com.example.pocketcrew.cloud.CloudModel
import com.example.pocketcrew.cloud.cloudModels
import com.example.pocketcrew.cloud.hasOpenAiKey
import com.example.pocketcrew.data.AndroidNetworkMonitor
import com.example.pocketcrew.data.CloudConfig
import com.example.pocketcrew.data.NetworkMonitor
import com.example.pocketcrew.data.TaskStore
import com.example.pocketcrew.gemma.GemmaModelFile
import com.example.pocketcrew.ondevice.MlKitNanoClient
import com.example.pocketcrew.ondevice.NanoClient
import com.google.firebase.FirebaseApp
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** The objects that the whole app shares. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    // Firebase starts itself only when the app was built with a google-services.json.
    @Provides
    @Singleton
    fun cloudConfig(
        @ApplicationContext context: Context,
    ) = CloudConfig(isConfigured = FirebaseApp.getApps(context).isNotEmpty(), hasOpenAiKey = hasOpenAiKey)

    @Provides
    @Singleton
    fun networkMonitor(
        @ApplicationContext context: Context,
    ): NetworkMonitor = AndroidNetworkMonitor(context)

    @Provides
    @Singleton
    fun nanoClient(): NanoClient = MlKitNanoClient()

    @Provides
    @Singleton
    fun gemmaModelFile(
        @ApplicationContext context: Context,
    ) = GemmaModelFile(context.noBackupFilesDir)

    @Provides
    @Singleton
    fun cloudModel(): CloudModel = cloudModels()

    @Provides
    @Singleton
    fun taskStore(
        @ApplicationContext context: Context,
    ): TaskStore {
        val preferences = context.getSharedPreferences("tasks", Context.MODE_PRIVATE)
        return TaskStore(
            load = { preferences.getString("tasks", "").orEmpty() },
            save = { preferences.edit().putString("tasks", it).apply() },
        )
    }
}
