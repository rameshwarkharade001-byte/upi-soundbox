package com.upisoundbox.app

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class UpiNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        SoundboxSpeaker.init(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        val ctx = applicationContext
        if (!PaymentStore.isActive(ctx)) return
        if (PaymentStore.getRoleMode(ctx) != "OWNER") return

        val pkg = sbn.packageName ?: return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = bigText ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""

        val parsed = UpiPaymentParser.parse(pkg, title, text) ?: return

        PaymentStore.recordPayment(ctx, parsed)
        SoundboxSpeaker.announce(ctx, parsed.amount, parsed.appName)
        ShopSyncManager.publishFromOwner(ctx, parsed)

        sendBroadcast(Intent(AppConfig.ACTION_PAYMENT_RECEIVED).setPackage(packageName))
    }
}
