package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.room.Room
import com.example.data.local.SarvXDatabase
import com.example.data.local.SessionManager
import com.example.data.remote.SarvSetuApiClient
import com.example.data.repository.SarvXRepository

class AppContainer(application: Application) {
    val sessionManager = SessionManager(application)
    val database: SarvXDatabase = Room.databaseBuilder(
        application,
        SarvXDatabase::class.java,
        "sarv_x_offline.db"
    ).fallbackToDestructiveMigration(true).build()
    val apiClient = SarvSetuApiClient(application, sessionManager)
    val repository = SarvXRepository(
        context = application,
        dao = database.sarvXDao(),
        api = apiClient,
        sessionManager = sessionManager
    )
}

class SarvXApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val trackingChannel = NotificationChannel(
                CHANNEL_LIVE_TRACKING,
                getString(R.string.channel_tracking_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_tracking_desc)
            }
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                getString(R.string.channel_alerts_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.channel_alerts_desc)
            }
            nm.createNotificationChannel(trackingChannel)
            nm.createNotificationChannel(alertsChannel)
        }
    }

    companion object {
        const val CHANNEL_LIVE_TRACKING = "sarvx_live_tracking"
        const val CHANNEL_ALERTS = "sarvx_alerts"
    }
}
