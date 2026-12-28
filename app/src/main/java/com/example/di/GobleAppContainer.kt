package com.example.di

import android.content.Context
import com.example.data.GobleRepository
import com.example.data.local.GobleDatabase
import com.example.data.local.GoblePreferencesRepository
import com.example.data.remote.CloudflareWorkerModelProvider
import com.example.data.util.GobleSpeechManager

class GobleAppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: GobleDatabase = GobleDatabase.getInstance(appContext)
    val preferencesRepository: GoblePreferencesRepository = GoblePreferencesRepository(appContext)
    val modelProvider: CloudflareWorkerModelProvider = CloudflareWorkerModelProvider()
    val repository: GobleRepository = GobleRepository(
        dao = database.gobleDao(),
        preferencesRepository = preferencesRepository,
        modelProvider = modelProvider,
    )
    val speechManager: GobleSpeechManager = GobleSpeechManager(appContext)
}
