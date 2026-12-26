package com.upisoundbox.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var rootContainer: View
    private lateinit var tvStatusBadge: TextView
    private lateinit var tvTodayAmount: TextView
    private lateinit var tvTodayCount: TextView
    private lateinit var btnToggleActive: TextView
    private lateinit var btnTestVoice: TextView
    private lateinit var permBanner: LinearLayout
    private lateinit var btnGrantNotif: TextView
    private lateinit var btnBatteryOpt: TextView

    private lateinit var btnThemeObsidian: TextView
    private lateinit var btnThemeBlue: TextView
    private lateinit var btnThemeViolet: TextView

    private lateinit var btnModeOwner: TextView
    private lateinit var btnModeStaff: TextView
    private lateinit var ownerSyncPanel: LinearLayout
    private lateinit var staffSyncPanel: LinearLayout
    private lateinit var tvShopCode: TextView
    private lateinit var btnCopyCode: TextView
    private lateinit var switchOwnerSync: SwitchCompat
    private lateinit var etStaffCode: EditText
    private lateinit var btnConnectStaff: TextView
    private lateinit var tvStaffStatus: TextView

    private lateinit var btnLangMr: TextView
    private lateinit var btnLangHi: TextView
    private lateinit var btnLangEn: TextView
    private lateinit var switchVolumeBoost: SwitchCompat

    private lateinit var historyContainer: LinearLayout
    private lateinit var tvEmptyHistory: TextView
    private lateinit var adBannerContainer: FrameLayout

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                AppConfig.ACTION_PAYMENT_RECEIVED -> refreshDashboard()
                AppConfig.ACTION_SYNC_STATUS -> refreshSyncStatus()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initStartIoSafely()
        SoundboxSpeaker.init(applicationContext)
        bindViews()
        setupListeners()
        requestPostNotificationsIfNeeded()
        SoundboxForegroundService.start(this)
        applyThemeStyle()
        refreshDashboard()
        refreshSyncStatus()
    }

    private fun initStartIoSafely() {
        try {
            val appId = AppConfig.STARTIO_APP_ID
            if (appId.isNotEmpty() && appId.all { it.isDigit() }) {
                StartAppSDK.init(this, appId, false)
                StartAppAd.disableSplash()
                StartAppSDK.setUserConsent(this, "pas", System.currentTimeMillis(), true)
            }
        } catch (_: Exception) {
        }
    }

    private fun bindViews() {
        rootContainer = findViewById(R.id.rootContainer)
        tvStatusBadge = findViewById(R.id.tvStatusBadge)
        tvTodayAmount = findViewById(R.id.tvTodayAmount)
        tvTodayCount = findViewById(R.id.tvTodayCount)
        btnToggleActive = findViewById(R.id.btnToggleActive)
        btnTestVoice = findViewById(R.id.btnTestVoice)
        permBanner = findViewById(R.id.permBanner)
        btnGrantNotif = findViewById(R.id.btnGrantNotif)
        btnBatteryOpt = findViewById(R.id.btnBatteryOpt)

        btnThemeObsidian = findViewById(R.id.btnThemeObsidian)
        btnThemeBlue = findViewById(R.id.btnThemeBlue)
        btnThemeViolet = findViewById(R.id.btnThemeViolet)

        btnModeOwner = findViewById(R.id.btnModeOwner)
        btnModeStaff = findViewById(R.id.btnModeStaff)
        ownerSyncPanel = findViewById(R.id.ownerSyncPanel)
        staffSyncPanel = findViewById(R.id.staffSyncPanel)
        tvShopCode = findViewById(R.id.tvShopCode)
        btnCopyCode = findViewById(R.id.btnCopyCode)
        switchOwnerSync = findViewById(R.id.switchOwnerSync)
        etStaffCode = findViewById(R.id.etStaffCode)
        btnConnectStaff = findViewById(R.id.btnConnectStaff)
        tvStaffStatus = findViewById(R.id.tvStaffStatus)

        btnLangMr = findViewById(R.id.btnLangMr)
        btnLangHi = findViewById(R.id.btnLangHi)
        btnLangEn = findViewById(R.id.btnLangEn)
        switchVolumeBoost = findViewById(R.id.switchVolumeBoost)

        historyContainer = findViewById(R.id.historyContainer)
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory)
        adBannerContainer = findViewById(R.id.adBannerContainer)

        // Attach PhonePe-style clean non-intrusive bottom banner ad when Start.io ID is configured
        try {
            val appId = AppConfig.STARTIO_APP_ID
            if (appId.isNotEmpty() && appId.all { it.isDigit() }) {
                adBannerContainer.removeAllViews()
                val banner = Banner(this)
                adBannerContainer.addView(
                    banner,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER
                    )
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun setupListeners() {
        btnGrantNotif.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        btnBatteryOpt.setOnClickListener {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }

        btnTestVoice.setOnClickListener {
            val testPayment = ParsedPayment(100.0, "PhonePe", "Test Payment", System.currentTimeMillis(), false)
            SoundboxSpeaker.announce(this, testPayment.amount, testPayment.appName)
            Toast.makeText(this, "Testing ₹100 Voice Alert...", Toast.LENGTH_SHORT).show()
        }

        btnToggleActive.setOnClickListener {
            val next = !PaymentStore.isActive(this)
            PaymentStore.setActive(this, next)
            refreshDashboard()
        }

        btnThemeObsidian.setOnClickListener { PaymentStore.setThemeStyle(this, "obsidian"); applyThemeStyle() }
        btnThemeBlue.setOnClickListener { PaymentStore.setThemeStyle(this, "paytm_blue"); applyThemeStyle() }
        btnThemeViolet.setOnClickListener { PaymentStore.setThemeStyle(this, "phonepe_violet"); applyThemeStyle() }

        btnModeOwner.setOnClickListener {
            PaymentStore.setRoleMode(this, "OWNER")
            SoundboxForegroundService.start(this)
            refreshSyncStatus()
        }

        btnModeStaff.setOnClickListener {
            PaymentStore.setRoleMode(this, "STAFF")
            SoundboxForegroundService.start(this)
            refreshSyncStatus()
        }

        btnCopyCode.setOnClickListener {
            val code = PaymentStore.getOrCreateOwnerShopCode(this)
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Shop Code", code))
            Toast.makeText(this, "Shop Code $code copied! Share with your shop staff.", Toast.LENGTH_SHORT).show()
        }

        switchOwnerSync.isChecked = PaymentStore.isOwnerSyncEnabled(this)
        switchOwnerSync.setOnCheckedChangeListener { _, isChecked ->
            PaymentStore.setOwnerSyncEnabled(this, isChecked)
        }

        etStaffCode.setText(PaymentStore.getStaffTargetCode(this))
        btnConnectStaff.setOnClickListener {
            val code = etStaffCode.text.toString().filter { it.isDigit() }
            if (code.length != 6) {
                Toast.makeText(this, "Enter valid 6-digit Owner Shop Code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            PaymentStore.setStaffTargetCode(this, code)
            PaymentStore.setRoleMode(this, "STAFF")
            SoundboxForegroundService.start(this)
            Toast.makeText(this, "Connecting to Owner Shop $code...", Toast.LENGTH_SHORT).show()
            refreshSyncStatus()
        }

        btnLangMr.setOnClickListener { PaymentStore.setLanguage(this, "mr"); refreshLanguagePills(); SoundboxSpeaker.announce(this, 50.0, "PhonePe") }
        btnLangHi.setOnClickListener { PaymentStore.setLanguage(this, "hi"); refreshLanguagePills(); SoundboxSpeaker.announce(this, 50.0, "PhonePe") }
        btnLangEn.setOnClickListener { PaymentStore.setLanguage(this, "en"); refreshLanguagePills(); SoundboxSpeaker.announce(this, 50.0, "PhonePe") }

        switchVolumeBoost.isChecked = PaymentStore.isVolumeBoost(this)
        switchVolumeBoost.setOnCheckedChangeListener { _, isChecked ->
            PaymentStore.setVolumeBoost(this, isChecked)
        }
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter().apply {
            addAction(AppConfig.ACTION_PAYMENT_RECEIVED)
            addAction(AppConfig.ACTION_SYNC_STATUS)
        }
        ContextCompat.registerReceiver(this, updateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refreshPermissionBanner()
        refreshDashboard()
        refreshSyncStatus()
    }

    override fun onPause() {
        super.onPause()
        try { unregisterReceiver(updateReceiver) } catch (_: Exception) {}
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val cn = ComponentName(this, UpiNotificationListener::class.java)
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return flat.contains(cn.flattenToString())
    }

    private fun refreshPermissionBanner() {
        val notifOk = isNotificationListenerEnabled()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryOk = pm?.isIgnoringBatteryOptimizations(packageName) == true
        permBanner.visibility = if (notifOk && batteryOk) View.GONE else View.VISIBLE
        btnGrantNotif.visibility = if (notifOk) View.GONE else View.VISIBLE
        btnBatteryOpt.visibility = if (batteryOk) View.GONE else View.VISIBLE
    }

    private fun applyThemeStyle() {
        val style = PaymentStore.getThemeStyle(this)
        val (bgTop, bgBot, accent) = when (style) {
            "paytm_blue" -> Triple("#041428", "#020812", "#00C2FF")
            "phonepe_violet" -> Triple("#15072B", "#080312", "#A855F7")
            else -> Triple("#071210", "#04060A", "#00E5A0")
        }
        val grad = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor(bgTop), Color.parseColor(bgBot))
        )
        rootContainer.background = grad

        stylePill(btnThemeObsidian, style == "obsidian", "#00E5A0")
        stylePill(btnThemeBlue, style == "paytm_blue", "#00C2FF")
        stylePill(btnThemeViolet, style == "phonepe_violet", "#A855F7")
        tvTodayAmount.setTextColor(Color.parseColor(accent))
    }

    private fun stylePill(tv: TextView, selected: Boolean, activeHex: String) {
        val bg = GradientDrawable().apply {
            cornerRadius = 40f
            if (selected) {
                setColor(Color.parseColor(activeHex))
            } else {
                setColor(Color.parseColor("#181D2B"))
                setStroke(2, Color.parseColor("#2B3348"))
            }
        }
        tv.background = bg
        tv.setTextColor(if (selected) Color.parseColor("#05070E") else Color.parseColor("#B8C2D8"))
    }

    private fun refreshLanguagePills() {
        val lang = PaymentStore.getLanguage(this)
        stylePill(btnLangMr, lang == "mr", "#00E5A0")
        stylePill(btnLangHi, lang == "hi", "#00E5A0")
        stylePill(btnLangEn, lang == "en", "#00E5A0")
    }

    private fun refreshSyncStatus() {
        val mode = PaymentStore.getRoleMode(this)
        val isOwner = mode == "OWNER"
        stylePill(btnModeOwner, isOwner, "#00E5A0")
        stylePill(btnModeStaff, !isOwner, "#00C2FF")

        ownerSyncPanel.visibility = if (isOwner) View.VISIBLE else View.GONE
        staffSyncPanel.visibility = if (isOwner) View.GONE else View.VISIBLE

        val rawCode = PaymentStore.getOrCreateOwnerShopCode(this)
        tvShopCode.text = "${rawCode.substring(0, 3)} - ${rawCode.substring(3)}"

        if (!isOwner) {
            val target = PaymentStore.getStaffTargetCode(this)
            tvStaffStatus.text = when {
                target.length != 6 -> "Enter Owner's 6-digit Shop Code to start live sync"
                ShopSyncManager.isConnected -> "CONNECTED TO SHOP $target • LIVE VOICE READY"
                else -> "CONNECTING TO SHOP $target..."
            }
            tvStaffStatus.setTextColor(
                Color.parseColor(if (ShopSyncManager.isConnected) "#00E5A0" else "#FFB800")
            )
        }
    }

    private fun refreshDashboard() {
        refreshLanguagePills()
        val active = PaymentStore.isActive(this)
        tvStatusBadge.text = if (active) "LIVE LISTENING" else "PAUSED"
        tvStatusBadge.setTextColor(Color.parseColor(if (active) "#00E5A0" else "#FF6B6B"))
        btnToggleActive.text = if (active) "Pause Soundbox" else "Resume Soundbox"

        val total = PaymentStore.getTodayTotal(this)
        val count = PaymentStore.getTodayCount(this)
        tvTodayAmount.text = "₹${PaymentStore.formatRupees(total)}"
        tvTodayCount.text = "$count Verified UPI Payments Today"

        val recent = PaymentStore.getRecentPayments(this)
        historyContainer.removeAllViews()
        if (recent.isEmpty()) {
            tvEmptyHistory.visibility = View.VISIBLE
        } else {
            tvEmptyHistory.visibility = View.GONE
            val fmt = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
            for (item in recent.take(15)) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(28, 22, 28, 22)
                    background = GradientDrawable().apply {
                        cornerRadius = 26f
                        setColor(Color.parseColor("#121726"))
                        setStroke(2, Color.parseColor("#222B42"))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 14 }
                }

                val leftCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val tvTitle = TextView(this).apply {
                    text = "${item.appName} • ${item.sender}"
                    textSize = 14f
                    setTextColor(Color.WHITE)
                    paint.isFakeBoldText = true
                }

                val badge = if (item.syncedFromOwner) "OWNER SYNC VERIFIED" else "VERIFIED UPI"
                val tvMeta = TextView(this).apply {
                    text = "${fmt.format(Date(item.timestamp))}  •  $badge"
                    textSize = 11f
                    setTextColor(Color.parseColor(if (item.syncedFromOwner) "#00C2FF" else "#00E5A0"))
                }

                leftCol.addView(tvTitle)
                leftCol.addView(tvMeta)

                val tvAmt = TextView(this).apply {
                    text = "+₹${PaymentStore.formatRupees(item.amount)}"
                    textSize = 17f
                    setTextColor(Color.parseColor("#00E5A0"))
                    paint.isFakeBoldText = true
                }

                row.addView(leftCol)
                row.addView(tvAmt)
                historyContainer.addView(row)
            }
        }
    }

    private fun requestPostNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }
}
