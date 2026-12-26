package com.upisoundbox.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class SoundboxForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "upi_soundbox_live_channel"
        private const val NOTIF_ID = 1001

        fun start(ctx: Context) {
            val intent = Intent(ctx, SoundboxForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        SoundboxSpeaker.init(applicationContext)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val mode = PaymentStore.getRoleMode(this)
        val statusText = if (mode == "STAFF") {
            "Staff Mode Active • Listening to Owner Shop Sync"
        } else {
            "Live Guard Active • PhonePe, GPay, Paytm, BHIM & Amazon Pay"
        }

        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_soundbox)
            .setContentTitle("UPI Soundbox Active")
            .setContentText(statusText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .build()

        startForeground(NOTIF_ID, notif)

        if (mode == "STAFF" && PaymentStore.getStaffTargetCode(this).length == 6) {
            ShopSyncManager.startStaffListener(this)
        } else {
            ShopSyncManager.stopStaffListener()
        }

        return START_STICKY
    }

    override fun onDestroy() {
        ShopSyncManager.stopStaffListener()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "UPI Soundbox Live Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps UPI Soundbox voice alerts active even when screen is locked"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(ch)
        }
    }
}
