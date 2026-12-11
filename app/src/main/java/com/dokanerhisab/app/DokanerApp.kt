package com.dokanerhisab.app

import android.app.Application
import android.content.Context
import com.dokanerhisab.app.data.CacheRepo
import com.dokanerhisab.app.data.Prefs
import com.dokanerhisab.app.data.api.ApiClient
import com.dokanerhisab.app.data.api.DokanerApi
import com.dokanerhisab.app.data.db.DokanerDatabase
import com.dokanerhisab.app.data.sync.MutationQueue
import com.dokanerhisab.app.data.sync.SyncManager

/** Manual dependency holder (no DI framework), mirroring the previous app's approach. */
class AppContainer(context: Context) {
    val prefs: Prefs = Prefs.get(context)
    val api: ApiClient = ApiClient(prefs)
    val dokaner: DokanerApi = DokanerApi(api)
    val db: DokanerDatabase = DokanerDatabase.get(context)
    val cache: CacheRepo = CacheRepo(db.cacheDao())
    val queue: MutationQueue = MutationQueue(db.pendingDao())
    val sync: SyncManager = SyncManager(dokaner, queue)
}

class DokanerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        com.dokanerhisab.app.data.sync.SyncScheduler.schedulePeriodic(this)
        registerNetworkListener()
    }

    /** Trigger an immediate sync as soon as connectivity returns. */
    private fun registerNetworkListener() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                com.dokanerhisab.app.data.sync.SyncScheduler.syncNow(this@DokanerApp)
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(callback) }
    }
}