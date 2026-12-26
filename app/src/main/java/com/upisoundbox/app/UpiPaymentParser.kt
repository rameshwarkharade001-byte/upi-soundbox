package com.upisoundbox.app

import java.util.Locale

data class ParsedPayment(
    val amount: Double,
    val appName: String,
    val sender: String,
    val timestamp: Long = System.currentTimeMillis(),
    val syncedFromOwner: Boolean = false
)

object UpiPaymentParser {

    private val BLOCKED_KEYWORDS = listOf(
        "debited", "sent to", "paid to", "transfer to", "withdrawn",
        "requested", "request from", "collect request", "has requested",
        "approve", "declined", "failed", "unsuccessful", "pending",
        "otp", "one time password", "mpin", "upi pin", "cvv",
        "offer", "cashback up to", "win up to", "reward", "scratch card",
        "loan", "credit limit", "due date", "bill reminder", "recharge"
    )

    private val CREDIT_KEYWORDS = listOf(
        "received", "credited", "paid you", "sent you", "deposited",
        "money received", "payment received", "received from", "credited to",
        "has paid you", "transferred to your", "प्राप्त", "मिळाले", "जमा"
    )

    private val AMOUNT_REGEX = Regex(
        """(?:₹|rs\.?|inr)\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val FROM_REGEX = Regex(
        """(?:from|by)\s+([A-Za-z][A-Za-z0-9 .]{1,24})""",
        RegexOption.IGNORE_CASE
    )

    private var lastSignature: String = ""
    private var lastTimeMs: Long = 0L

    fun parse(packageName: String, title: String, text: String): ParsedPayment? {
        val appName = AppConfig.SUPPORTED_APPS[packageName] ?: return null
        val combined = "$title $text".trim()
        if (combined.isEmpty()) return null
        val lower = combined.lowercase(Locale.ENGLISH)

        // WhatsApp / SMS extra guard: must mention UPI or payment credit explicitly
        if (packageName.contains("whatsapp") || appName == "Bank SMS") {
            val isPaymentMsg = lower.contains("upi") || lower.contains("credited") ||
                lower.contains("received ₹") || lower.contains("received rs") ||
                lower.contains("paid you")
            if (!isPaymentMsg) return null
        }

        // Strict Fake-Request / Debit / OTP rejection
        for (bad in BLOCKED_KEYWORDS) {
            if (lower.contains(bad)) return null
        }

        // Must contain verified incoming money credit signal
        var hasCredit = false
        for (good in CREDIT_KEYWORDS) {
            if (lower.contains(good)) {
                hasCredit = true
                break
            }
        }
        if (!hasCredit) return null

        val match = AMOUNT_REGEX.find(combined) ?: return null
        val rawNum = match.groupValues[1].replace(",", "")
        val amount = rawNum.toDoubleOrNull() ?: return null
        if (amount <= 0.0 || amount > 1000000.0) return null

        // Deduplicate within 12 seconds (e.g. PhonePe + Bank SMS firing together)
        val now = System.currentTimeMillis()
        val sig = "${amount.toInt()}_${(amount * 100).toInt()}"
        if (sig == lastSignature && (now - lastTimeMs) < 12000L) {
            return null
        }
        lastSignature = sig
        lastTimeMs = now

        val senderMatch = FROM_REGEX.find(combined)
        val sender = senderMatch?.groupValues?.getOrNull(1)?.trim()
            ?.replace(Regex("""\s+(on|via|to|for|using).*$""", RegexOption.IGNORE_CASE), "")
            ?.take(22)
            ?.ifEmpty { "Verified Customer" }
            ?: "Verified Customer"

        return ParsedPayment(
            amount = amount,
            appName = appName,
            sender = sender,
            timestamp = now,
            syncedFromOwner = false
        )
    }
}
