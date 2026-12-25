package com.arupakaman.kohi.services

import android.annotation.SuppressLint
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
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.arupakaman.kohi.BuildConfig
import com.arupakaman.kohi.KohiApp
import com.arupakaman.kohi.R
import com.arupakaman.kohi.data.KohiSharedPrefs
import com.arupakaman.kohi.utils.KohiRes
import com.arupakaman.kohi.utils.reportExceptionToCrashlytics
import com.arupakaman.kohi.utils.setFirebaseAnalyticsLogEvent

class ForegroundService : Service() {

    companion object {
        private val TAG by lazy { "ForegroundService" }
        private const val ACTION_STOP = "stop_action"
        const val ACTION_FOREGROUND_SERVICE_TOGGLE = "foreground_service_toggle"
        const val EXTRA_FOREGROUND_SERVICE_TOGGLE_RUNNING = "foreground_service_running"
        const val NOTIFICATION_ID = 101

        var isRunning = false

        fun startOrStopService(mContext: Context, start: Boolean) {
            val mPrefs = KohiSharedPrefs.getInstance(mContext)
            Log.d(TAG, "startOrStop start -> $start ${getCurrentTimeout(mContext)}  ${getOriginalTimeout(mContext, mPrefs)}")
            mPrefs.isForegroundServiceRunning = start
            Intent(mContext, ForegroundService::class.java).let { intent->
                if (start) {
                    // The user may have changed the timeout since the process started.
                    updateInitialTimeout(mContext, mPrefs)
                    setOriginalTimeout(getOriginalTimeout(mContext, mPrefs), mPrefs)
                    ContextCompat.startForegroundService(mContext, intent)
                    if (BuildConfig.isAdsOn && mPrefs.toggleClickCount < 6){
                        mPrefs.toggleClickCount = mPrefs.toggleClickCount+1
                    }
                    mContext.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Kohi_Toggle" to "On"))
                } else {
                    mContext.stopService(intent)
                    setTimeout(mContext, getOriginalTimeout(mContext, mPrefs))
                    LocalBroadcastManager.getInstance(mContext).sendBroadcast(
                        getForegroundServiceToggleIntent(false))
                    mContext.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Kohi_Toggle" to "Off"))
                }
                isRunning = start
            }
        }

        fun getForegroundServiceToggleIntent(isRunning: Boolean) = Intent(ACTION_FOREGROUND_SERVICE_TOGGLE).apply {
            putExtra(EXTRA_FOREGROUND_SERVICE_TOGGLE_RUNNING, isRunning)
        }


        fun getOriginalTimeout(mContext: Context, mPrefs: KohiSharedPrefs): Int {
            val origTimeout = mPrefs.origTimeout
            return if (origTimeout == 0) {
                getCurrentTimeout(mContext)
            } else {
                origTimeout
            }
        }

        fun setOriginalTimeout(value: Int, mPrefs: KohiSharedPrefs) {
            mPrefs.origTimeout = value
        }

        fun getCurrentTimeout(mContext: Context): Int {
            return Settings.System.getInt(mContext.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 60000)
        }

        fun setTimeout(mContext: Context, timeout: Int) {
            Log.d(TAG, "setTimeout -> $timeout")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.System.canWrite(mContext))
                Settings.System.putInt(mContext.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, timeout)
        }

        fun updateInitialTimeout(mContext: Context, mPrefs: KohiSharedPrefs){
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.System.canWrite(mContext)) {
                val currTimeOut = getCurrentTimeout(mContext)
                if (currTimeOut != Int.MAX_VALUE)
                    setOriginalTimeout(getCurrentTimeout(mContext), mPrefs)
            }
        }

    }

    private var mWakeLock: PowerManager.WakeLock? = null
    private val mPhoneStateReceiver by lazy { PhoneStateReceiver() }
    private var isPhoneStateListenerRegistered = false


    override fun onBind(p0: Intent?): IBinder? = null

    override fun onCreate() {
        Log.d(TAG, "onCreate")
        super.onCreate()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notifMan = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            with(NotificationChannel(
                KohiRes.getString(R.string.notification_channel_name),
                KohiRes.getString(R.string.app_name),
                NotificationManager.IMPORTANCE_MIN
            )) {
                setShowBadge(true)
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
                notifMan.createNotificationChannel(this)
            }
        }

        val stopIntent = Intent(this, ForegroundService::class.java)
        stopIntent.action = ACTION_STOP
        val pendingStopIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE)
        } else {
            PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE)
        }

        val notification = notifBuilder
            .setContentText(KohiRes.getString(R.string.msg_tap_to_turn_off))
            .setContentIntent(pendingStopIntent)
            .setPublicVersion(notifBuilder.build())
            .build()

        KohiSharedPrefs.getInstance(applicationContext).isForegroundServiceRunning = true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
            KohiTileService.requestTileStateUpdate(this)

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)

        LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(
            getForegroundServiceToggleIntent(true))

    }

    private val notifBuilder: NotificationCompat.Builder
        get() = NotificationCompat.Builder(this, KohiRes.getString(R.string.notification_channel_name))
            .setContentTitle(KohiRes.getString(R.string.msg_keeping_display_on))
            .setTicker(KohiRes.getString(R.string.msg_keeping_display_on))
            .setSmallIcon(R.drawable.ic_kohi_outline)
            .setOngoing(true)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setColor(ContextCompat.getColor(applicationContext, R.color.colorCoffee))
            .setCategory(NotificationCompat.CATEGORY_SERVICE)


    @SuppressLint("WakelockTimeout")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand()")
        val mPrefs = KohiSharedPrefs.getInstance(applicationContext)
        if (intent?.action == ACTION_STOP) {
            Log.d(TAG, "Received ACTION_STOP")
            mPrefs.wasForegroundServiceRunningOnLock = false
            startOrStopService(this, false)
            return START_NOT_STICKY
        }

        fun wakeLockScreenOn(){
            @Suppress("DEPRECATION")
            mWakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK, "Kohi::ForegroundService")
            mWakeLock?.acquire()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.System.canWrite(applicationContext)){
            kotlin.runCatching {
                setTimeout(applicationContext, Int.MAX_VALUE)
            }.onFailure {
                wakeLockScreenOn()
                it.reportExceptionToCrashlytics("Screen_On_Time_Change_Failed____Falling_Back_To_Wake_Lock")
            }
        }else wakeLockScreenOn()

        mPrefs.isForegroundServiceRunning = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            KohiTileService.requestTileStateUpdate(this)
        }
        if (!isPhoneStateListenerRegistered) {
            val intentFilter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_BATTERY_LOW)
            }
            ContextCompat.registerReceiver(this, mPhoneStateReceiver, intentFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
            isPhoneStateListenerRegistered = true
        }
        return START_STICKY
    }

    override fun onDestroy() {
        Log.d(TAG, "onDestroy()")
        isRunning = false
        super.onDestroy()
        mWakeLock?.release()
        if (isPhoneStateListenerRegistered) {
            unregisterReceiver(mPhoneStateReceiver)
            isPhoneStateListenerRegistered = false
        }

        KohiSharedPrefs.getInstance(applicationContext).isForegroundServiceRunning = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            KohiTileService.requestTileStateUpdate(this)
        }
    }


    private class PhoneStateReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            context?.run {
                val action = intent?.action
                val mPrefs = KohiSharedPrefs.getInstance(applicationContext)
                if ((mPrefs.stopOnLock && action == Intent.ACTION_SCREEN_OFF) || (mPrefs.stopOnLowBattery && action == Intent.ACTION_BATTERY_LOW)) {
                    Log.d(TAG, "PhoneStateReceiver -> Stop service")
                    //if (action == Intent.ACTION_SCREEN_OFF) mPrefs.wasForegroundServiceRunningOnLock = true
                    startOrStopService(applicationContext, false)
                }
                /*if (action == Intent.ACTION_SCREEN_OFF || (mPrefs.stopOnLowBattery && action == Intent.ACTION_BATTERY_LOW)) {
                    Log.d(TAG, "PhoneStateReceiver -> Stop service")
                    if (action == Intent.ACTION_SCREEN_OFF) mPrefs.wasForegroundServiceRunningOnLock = true
                    startOrStopService(applicationContext, false)
                }*/
            }
        }
    }

}