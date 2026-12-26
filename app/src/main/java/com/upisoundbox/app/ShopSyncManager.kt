package com.upisoundbox.app

import android.content.Context
import android.content.Intent
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

object ShopSyncManager {
    private const val TOPIC_SALT = "UPISBX_SECURE_SYNC_2026_"
    private val ioExecutor = Executors.newSingleThreadExecutor()
    @Volatile
    private var staffThread: Thread? = null
    @Volatile
    private var keepListening = false
    @Volatile
    var isConnected: Boolean = false
        private set

    fun topicForCode(code: String): String {
        val clean = code.filter { it.isDigit() }.take(6)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((TOPIC_SALT + clean).toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(18)
        return "upisb_$hex"
    }

    fun publishFromOwner(ctx: Context, payment: ParsedPayment) {
        if (PaymentStore.getRoleMode(ctx) != "OWNER") return
        if (!PaymentStore.isOwnerSyncEnabled(ctx)) return
        val code = PaymentStore.getOrCreateOwnerShopCode(ctx)
        val topic = topicForCode(code)

        ioExecutor.execute {
            try {
                val url = URL("https://ntfy.sh/$topic")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 5000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                val payload = JSONObject().apply {
                    put("amt", payment.amount)
                    put("app", payment.appName)
                    put("sender", payment.sender)
                    put("ts", payment.timestamp)
                }.toString()
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                conn.responseCode
                conn.disconnect()
            } catch (_: Exception) {
            }
        }
    }

    fun startStaffListener(ctx: Context) {
        stopStaffListener()
        val code = PaymentStore.getStaffTargetCode(ctx)
        if (code.length != 6) return
        val topic = topicForCode(code)
        val appCtx = ctx.applicationContext
        keepListening = true

        staffThread = Thread {
            var backoffMs = 2000L
            while (keepListening) {
                var conn: HttpURLConnection? = null
                try {
                    val url = URL("https://ntfy.sh/$topic/sse")
                    conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 10000
                        readTimeout = 0
                    }
                    if (conn.responseCode == 200) {
                        isConnected = true
                        backoffMs = 2000L
                        notifyStatus(appCtx, true)
                        BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                            var line: String? = reader.readLine()
                            while (keepListening && line != null) {
                                if (line.startsWith("data:")) {
                                    val jsonStr = line.removePrefix("data:").trim()
                                    handleSsePayload(appCtx, jsonStr)
                                }
                                line = reader.readLine()
                            }
                        }
                    }
                } catch (_: Exception) {
                    isConnected = false
                    notifyStatus(appCtx, false)
                } finally {
                    try { conn?.disconnect() } catch (_: Exception) {}
                }
                if (keepListening) {
                    try { Thread.sleep(backoffMs) } catch (_: InterruptedException) { break }
                    backoffMs = (backoffMs * 2).coerceAtMost(15000L)
                }
            }
            isConnected = false
            notifyStatus(appCtx, false)
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stopStaffListener() {
        keepListening = false
        isConnected = false
        try { staffThread?.interrupt() } catch (_: Exception) {}
        staffThread = null
    }

    private fun handleSsePayload(ctx: Context, raw: String) {
        try {
            val outer = JSONObject(raw)
            if (outer.optString("event") != "message") return
            val msgStr = outer.optString("message", "")
            if (msgStr.isEmpty()) return
            val inner = JSONObject(msgStr)
            val amt = inner.optDouble("amt", 0.0)
            if (amt <= 0.0) return
            val appName = inner.optString("app", "UPI")
            val sender = inner.optString("sender", "Owner Sync")
            val ts = inner.optLong("ts", System.currentTimeMillis())

            val payment = ParsedPayment(
                amount = amt,
                appName = appName,
                sender = sender,
                timestamp = ts,
                syncedFromOwner = true
            )
            if (PaymentStore.isActive(ctx)) {
                PaymentStore.recordPayment(ctx, payment)
                SoundboxSpeaker.announce(ctx, payment.amount, payment.appName)
                ctx.sendBroadcast(Intent(AppConfig.ACTION_PAYMENT_RECEIVED).setPackage(ctx.packageName))
            }
        } catch (_: Exception) {
        }
    }

    private fun notifyStatus(ctx: Context, connected: Boolean) {
        val intent = Intent(AppConfig.ACTION_SYNC_STATUS)
            .setPackage(ctx.packageName)
            .putExtra("connected", connected)
        ctx.sendBroadcast(intent)
    }
}
