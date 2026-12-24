package com.example.localization

import com.example.model.BookingStatus

enum class AppLanguage(val code: String, val displayLabel: String) {
    EN("en", "English"),
    HI("hi", "हिन्दी"),
}

data class BilingualText(val en: String, val hi: String) {
    fun get(lang: AppLanguage): String = if (lang == AppLanguage.HI) hi else en
}

object AppStrings {
    fun t(lang: AppLanguage, en: String, hi: String): String = if (lang == AppLanguage.HI) hi else en

    val brandName = "FIRST FIX HOME SOLUTIONS"
    val tagline = BilingualText("Repair • Service • Care", "मरम्मत • सेवा • देखभाल")
    val locationLabel = BilingualText("Nawada, Bihar, India", "नवादा, बिहार, भारत")

    fun statusLabel(status: BookingStatus, lang: AppLanguage): String = when (status) {
        BookingStatus.PENDING -> t(lang, "Pending Approval", "स्वीकृति लंबित")
        BookingStatus.APPROVED -> t(lang, "Approved", "स्वीकृत")
        BookingStatus.ASSIGNED -> t(lang, "Technician Assigned", "तकनीशियन नियुक्त")
        BookingStatus.ACCEPTED -> t(lang, "Accepted by Tech", "तकनीशियन द्वारा स्वीकार")
        BookingStatus.ON_THE_WAY -> t(lang, "On The Way", "रास्ते में हैं")
        BookingStatus.IN_PROGRESS -> t(lang, "Work In Progress", "कार्य प्रगति पर")
        BookingStatus.COMPLETED -> t(lang, "Completed", "पूर्ण हुआ")
        BookingStatus.VERIFIED -> t(lang, "Admin Verified", "एडमिन सत्यापित")
        BookingStatus.CANCELLED -> t(lang, "Cancelled", "रद्द")
        BookingStatus.REJECTED -> t(lang, "Rejected", "अस्वीकृत")
    }

    fun paymentStatusLabel(status: String, lang: AppLanguage): String = when (status) {
        "Paid" -> t(lang, "Paid (Verified)", "भुगतान पूर्ण (सत्यापित)")
        "Partial" -> t(lang, "Partially Paid", "आंशिक भुगतान")
        else -> t(lang, "Payment Pending", "भुगतान शेष")
    }
}
