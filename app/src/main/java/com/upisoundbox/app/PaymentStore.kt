package com.upisoundbox.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object PaymentStore {
    private const val PREF_NAME = "upi_soundbox_secure_prefs"
    private const val KEY_LANG = "lang"
    private const val KEY_THEME = "theme"
    private const val KEY_ACTIVE = "active"
    private const val KEY_BOOST = "volume_boost"
    private const val KEY_MODE = "role_mode" // OWNER or STAFF
    private const val KEY_OWNER_SYNC = "owner_sync_enabled"
    private const val KEY_SHOP_CODE = "shop_code"
    private const val KEY_STAFF_CODE = "staff_target_code"
    private const val KEY_TODAY_DATE = "today_date"
    private const val KEY_TODAY_TOTAL = "today_total"
    private const val KEY_TODAY_COUNT = "today_count"
    private const val KEY_HISTORY = "history_json"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun ensureToday(ctx: Context) {
        val p = prefs(ctx)
        val today = todayKey()
        if (p.getString(KEY_TODAY_DATE, "") != today) {
            p.edit()
                .putString(KEY_TODAY_DATE, today)
                .putFloat(KEY_TODAY_TOTAL, 0f)
                .putInt(KEY_TODAY_COUNT, 0)
                .apply()
        }
    }

    fun getLanguage(ctx: Context): String = prefs(ctx).getString(KEY_LANG, "mr") ?: "mr"
    fun setLanguage(ctx: Context, lang: String) = prefs(ctx).edit().putString(KEY_LANG, lang).apply()

    fun getThemeStyle(ctx: Context): String = prefs(ctx).getString(KEY_THEME, "obsidian") ?: "obsidian"
    fun setThemeStyle(ctx: Context, style: String) = prefs(ctx).edit().putString(KEY_THEME, style).apply()

    fun isActive(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_ACTIVE, true)
    fun setActive(ctx: Context, active: Boolean) = prefs(ctx).edit().putBoolean(KEY_ACTIVE, active).apply()

    fun isVolumeBoost(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_BOOST, true)
    fun setVolumeBoost(ctx: Context, enabled: Boolean) = prefs(ctx).edit().putBoolean(KEY_BOOST, enabled).apply()

    fun getRoleMode(ctx: Context): String = prefs(ctx).getString(KEY_MODE, "OWNER") ?: "OWNER"
    fun setRoleMode(ctx: Context, mode: String) = prefs(ctx).edit().putString(KEY_MODE, mode).apply()

    fun isOwnerSyncEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_OWNER_SYNC, true)
    fun setOwnerSyncEnabled(ctx: Context, enabled: Boolean) = prefs(ctx).edit().putBoolean(KEY_OWNER_SYNC, enabled).apply()

    fun getOrCreateOwnerShopCode(ctx: Context): String {
        val p = prefs(ctx)
        val existing = p.getString(KEY_SHOP_CODE, null)
        if (!existing.isNullOrBlank()) return existing
        val code = Random.nextInt(100000, 999999).toString()
        p.edit().putString(KEY_SHOP_CODE, code).apply()
        return code
    }

    fun getStaffTargetCode(ctx: Context): String = prefs(ctx).getString(KEY_STAFF_CODE, "") ?: ""
    fun setStaffTargetCode(ctx: Context, code: String) = prefs(ctx).edit().putString(KEY_STAFF_CODE, code.filter { it.isDigit() }.take(6)).apply()

    fun getTodayTotal(ctx: Context): Double {
        ensureToday(ctx)
        return prefs(ctx).getFloat(KEY_TODAY_TOTAL, 0f).toDouble()
    }

    fun getTodayCount(ctx: Context): Int {
        ensureToday(ctx)
        return prefs(ctx).getInt(KEY_TODAY_COUNT, 0)
    }

    fun recordPayment(ctx: Context, payment: ParsedPayment) {
        ensureToday(ctx)
        val p = prefs(ctx)
        val newTotal = p.getFloat(KEY_TODAY_TOTAL, 0f) + payment.amount.toFloat()
        val newCount = p.getInt(KEY_TODAY_COUNT, 0) + 1

        val arr = try {
            JSONArray(p.getString(KEY_HISTORY, "[]"))
        } catch (_: Exception) {
            JSONArray()
        }

        val item = JSONObject().apply {
            put("amt", payment.amount)
            put("app", payment.appName)
            put("sender", payment.sender)
            put("ts", payment.timestamp)
            put("sync", payment.syncedFromOwner)
        }

        val updated = JSONArray()
        updated.put(item)
        val maxKeep = minOf(arr.length(), 49)
        for (i in 0 until maxKeep) {
            updated.put(arr.get(i))
        }

        p.edit()
            .putFloat(KEY_TODAY_TOTAL, newTotal)
            .putInt(KEY_TODAY_COUNT, newCount)
            .putString(KEY_HISTORY, updated.toString())
            .apply()
    }

    fun getRecentPayments(ctx: Context): List<ParsedPayment> {
        val list = mutableListOf<ParsedPayment>()
        val raw = prefs(ctx).getString(KEY_HISTORY, "[]") ?: "[]"
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ParsedPayment(
                        amount = o.optDouble("amt", 0.0),
                        appName = o.optString("app", "UPI"),
                        sender = o.optString("sender", "Verified Customer"),
                        timestamp = o.optLong("ts", System.currentTimeMillis()),
                        syncedFromOwner = o.optBoolean("sync", false)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun formatRupees(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            String.format(Locale("en", "IN"), "%,.0f", amount)
        } else {
            String.format(Locale("en", "IN"), "%,.2f", amount)
        }
    }
}
