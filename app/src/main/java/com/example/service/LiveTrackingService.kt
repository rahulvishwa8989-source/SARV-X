package com.example.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.SarvXApplication
import com.example.util.LocationCaptureResult
import com.example.util.LocationHelper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LiveTrackingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var locationHelper: LocationHelper

    override fun onCreate() {
        super.onCreate()
        locationHelper = LocationHelper(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTracking()
            return START_NOT_STICKY
        }

        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            _isTrackingRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification("Live field tracking is active")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        _isTrackingRunning.value = true

        scope.launch {
            val app = applicationContext as SarvXApplication
            while (isActive && _isTrackingRunning.value) {
                if (!locationHelper.hasLocationPermission() || !locationHelper.isLocationEnabled()) {
                    stopTracking()
                    break
                }
                when (val result = locationHelper.captureCurrentLocation()) {
                    is LocationCaptureResult.Success -> {
                        app.container.repository.pushLiveLocation(result.reading)
                    }
                    else -> Unit
                }
                delay(60_000L)
            }
        }
        return START_STICKY
    }

    private fun stopTracking() {
        _isTrackingRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        _isTrackingRunning.value = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(content: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, LiveTrackingService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, SarvXApplication.CHANNEL_LIVE_TRACKING)
            .setContentTitle("SARV X • Live Tracking Active")
            .setContentText(content)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop Tracking", stopIntent)
            .build()
    }

    companion object {
        const val ACTION_START = "com.example.sarvx.START_TRACKING"
        const val ACTION_STOP = "com.example.sarvx.STOP_TRACKING"
        private const val NOTIFICATION_ID = 4102

        private val _isTrackingRunning = MutableStateFlow(false)
        val isTrackingRunning: StateFlow<Boolean> = _isTrackingRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, LiveTrackingService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            _isTrackingRunning.value = false
            runCatching {
                context.stopService(Intent(context, LiveTrackingService::class.java))
            }
        }
    }
}
