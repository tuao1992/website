package com.weldrite.app.core

import android.content.Context
import com.weldrite.app.data.local.WeldriteDatabase
import com.weldrite.app.data.preferences.UserPreferences
import com.weldrite.app.data.remote.NetworkModule
import com.weldrite.app.data.repository.BrochureRepository
import com.weldrite.app.data.repository.CatalogRepository
import com.weldrite.app.data.repository.DealerRepository
import com.weldrite.app.data.repository.InquiryRepository
import com.weldrite.app.data.seed.SeedSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/** Manual dependency injection: one instance of each service for the whole app. */
class AppContainer(context: Context) {
    private val app = context.applicationContext

    /** Outlives screens: brochure downloads and network monitoring run here. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val okHttpClient by lazy { NetworkModule.okHttpClient(app) }
    val seed by lazy { SeedSource(app) }
    val preferences by lazy { UserPreferences(app) }
    val networkMonitor by lazy { NetworkMonitor(app, appScope) }
    val productImages by lazy { ProductImages(seed) }
    private val database by lazy { WeldriteDatabase.create(app) }

    val catalog by lazy { CatalogRepository(database, NetworkModule.storeService(okHttpClient), seed, preferences) }
    val brochures by lazy { BrochureRepository(seed, okHttpClient, File(app.filesDir, "brochures"), appScope) }
    val dealers by lazy { DealerRepository(seed, okHttpClient, File(app.filesDir, "dealers.json")) }
    val inquiries by lazy { InquiryRepository(database.inquiryDao()) }
}
