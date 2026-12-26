package com.upisoundbox.app

object AppConfig {
    // Replace with your new Start.io App ID for UPI Soundbox from https://portal.start.io/
    const val STARTIO_APP_ID = "REPLACE_WITH_STARTIO_APP_ID"

    const val ACTION_PAYMENT_RECEIVED = "com.upisoundbox.app.PAYMENT_RECEIVED"
    const val ACTION_SYNC_STATUS = "com.upisoundbox.app.SYNC_STATUS"

    val SUPPORTED_APPS: Map<String, String> = mapOf(
        "com.phonepe.app" to "PhonePe",
        "com.phonepe.app.business" to "PhonePe Business",
        "com.google.android.apps.nbu.paisa.user" to "Google Pay",
        "com.google.android.apps.nbu.paisa.merchant" to "GPay Business",
        "net.one97.paytm" to "Paytm",
        "com.paytm.business" to "Paytm Business",
        "in.org.npci.upiapp" to "BHIM UPI",
        "in.amazon.mShop.android.shopping" to "Amazon Pay",
        "com.bharatpe.app" to "BharatPe",
        "com.dreamplug.androidapp" to "CRED",
        "com.naviapp" to "Navi UPI",
        "com.fampay.in" to "FamPay",
        "money.super.payments" to "Super Money",
        "com.mobikwik_new" to "Mobikwik",
        "com.freecharge.android" to "Freecharge",
        "com.whatsapp" to "WhatsApp Pay",
        "com.whatsapp.w4b" to "WhatsApp Business",
        "com.sbi.lotusintouch" to "SBI YONO",
        "com.snapwork.hdfc" to "HDFC Bank",
        "com.csam.icici.bank.imobile" to "ICICI iMobile",
        "com.axis.mobile" to "Axis Bank",
        "com.msf.kbank.mobile" to "Kotak Bank",
        "com.google.android.apps.messaging" to "Bank SMS",
        "com.android.mms" to "Bank SMS",
        "com.samsung.android.messaging" to "Bank SMS",
        "com.oplus.mms" to "Bank SMS"
    )
}
