package com.arupakaman.kohi.services

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.arupakaman.kohi.R
import com.arupakaman.kohi.broadcastReceivers.launchAsync
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.utils.inAppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Keeps the display on for as long as it runs. Use [KohiController] to start and stop it. */
class ForegroundService : Service() {

    companion object {
        private const val ACTION_STOP = "stop_action"
        private const val NOTIFICATION_ID = 101
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val phoneStateReceiver = PhoneStateReceiver()
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        showNotification()
        kohiApp.controller.onServiceCreated()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_BATTERY_LOW)
        }
        ContextCompat.registerReceiver(this, phoneStateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        serviceScope.launch {
            if (!kohiApp.controller.disableTimeout()) acquireWakeLock()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            kohiApp.controller.turnOff()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        unregisterReceiver(phoneStateReceiver)
        wakeLock?.release()
        wakeLock = null
        kohiApp.controller.onServiceDestroyed()
        super.onDestroy()
    }

    /** Fallback for when Kohi may not change the screen timeout. */
    @SuppressLint("WakelockTimeout")
    private fun acquireWakeLock() {
        @Suppress("DEPRECATION")
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK, "Kohi::ForegroundService")
            .apply { acquire() }
    }

    private fun showNotification() {
        val channelId = getString(R.string.notification_channel_name)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, getString(R.string.app_name), NotificationManager.IMPORTANCE_MIN
            ).apply {
                setShowBadge(true)
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(channelId), serviceType)
    }

    private fun buildNotification(channelId: String): Notification {
        val strings = inAppLanguage()
        val title = strings.getString(R.string.msg_keeping_display_on)
        val builder = NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setTicker(title)
            .setSmallIcon(R.drawable.ic_kohi_outline)
            .setOngoing(true)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setColor(ContextCompat.getColor(this, R.color.colorCoffee))
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
        val lockScreenVersion = builder.build()

        val stopIntent = Intent(this, ForegroundService::class.java).setAction(ACTION_STOP)
        val pendingStopIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE)
        } else {
            PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE)
        }
        return builder
            .setContentText(strings.getString(R.string.msg_tap_to_turn_off))
            .setContentIntent(pendingStopIntent)
            .setPublicVersion(lockScreenVersion)
            .build()
    }

    private class PhoneStateReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val app = context.kohiApp
            launchAsync(context) {
                val settings = app.store.settings.first()
                val shouldStop = when (intent.action) {
                    // "Restore on unlock" (unfinished, see BroadcastReceiverScreenUnlock) would need
                    // store.setWasOnAtLock(true) here.
                    Intent.ACTION_SCREEN_OFF -> settings.stopOnLock
                    Intent.ACTION_BATTERY_LOW -> settings.stopOnLowBattery
                    else -> false
                }
                if (shouldStop) app.controller.turnOff()
            }
        }
    }

}
