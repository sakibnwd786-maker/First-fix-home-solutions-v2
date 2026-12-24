package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.Booking
import com.example.model.Invoice
import java.net.URLEncoder

object WhatsAppHelper {
    // Official First Fix Home Solutions support number (Nawada, Bihar)
    const val COMPANY_WHATSAPP_NUMBER = "919900000000"

    fun openWhatsAppChat(
        context: Context,
        phoneNumber: String,
        message: String,
        lang: AppLanguage = AppLanguage.EN,
    ) {
        val cleaned = phoneNumber.filter { it.isDigit() }.let { digits ->
            when {
                digits.length == 10 -> "91$digits"
                digits.isNotEmpty() -> digits
                else -> COMPANY_WHATSAPP_NUMBER
            }
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$cleaned?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                AppStrings.t(
                    lang,
                    "WhatsApp or browser not available on this device.",
                    "इस डिवाइस पर व्हाट्सएप या ब्राउज़र उपलब्ध नहीं है।"
                ),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun dialNumber(context: Context, phoneNumber: String, lang: AppLanguage = AppLanguage.EN) {
        val cleaned = phoneNumber.filter { it.isDigit() || it == '+' }
        if (cleaned.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                AppStrings.t(lang, "Unable to open phone dialer.", "डायलर खोलने में असमर्थ।"),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun buildSupportMessage(customerName: String, lang: AppLanguage): String =
        if (lang == AppLanguage.HI) {
            "नमस्ते First Fix Home Solutions (नवादा, बिहार), मैं $customerName बोल रहा/रही हूँ। मुझे होम मेंटेनेंस सेवा के बारे में जानकारी चाहिए।"
        } else {
            "Hello First Fix Home Solutions (Nawada, Bihar), this is $customerName. I would like assistance with a home maintenance service."
        }

    fun buildNewBookingAlert(booking: Booking, lang: AppLanguage): String =
        if (lang == AppLanguage.HI) {
            "नई बुकिंग अलर्ट - First Fix Home Solutions\nबुकिंग नंबर: ${booking.bookingNumber}\nग्राहक: ${booking.customerName} (${booking.customerMobile})\nसेवा: ${booking.serviceNameHi}\nपता: ${booking.address}, ${booking.landmark}\nतिथि/समय: ${booking.preferredDate} | ${booking.preferredTime}"
        } else {
            "New Booking Alert - First Fix Home Solutions\nBooking ID: ${booking.bookingNumber}\nCustomer: ${booking.customerName} (${booking.customerMobile})\nService: ${booking.serviceNameEn}\nAddress: ${booking.address}, ${booking.landmark}\nSlot: ${booking.preferredDate} | ${booking.preferredTime}"
        }

    fun buildApprovalMessage(booking: Booking, lang: AppLanguage): String =
        if (lang == AppLanguage.HI) {
            "नमस्ते ${booking.customerName}, आपकी बुकिंग ${booking.bookingNumber} (${booking.serviceNameHi}) First Fix Home Solutions द्वारा स्वीकृत कर दी गई है। जल्द ही तकनीशियन की जानकारी साझा की जाएगी।"
        } else {
            "Hello ${booking.customerName}, your booking ${booking.bookingNumber} (${booking.serviceNameEn}) has been APPROVED by First Fix Home Solutions, Nawada. Technician assignment details will follow shortly."
        }

    fun buildAssignmentMessage(booking: Booking, lang: AppLanguage): String =
        if (lang == AppLanguage.HI) {
            "First Fix Home Solutions अपडेट: बुकिंग ${booking.bookingNumber} के लिए तकनीशियन ${booking.technicianName} (${booking.technicianMobile}) को नियुक्त किया गया है।"
        } else {
            "First Fix Home Solutions Update: Technician ${booking.technicianName} (${booking.technicianMobile}) has been assigned to your booking ${booking.bookingNumber} (${booking.serviceNameEn})."
        }

    fun buildTechnicianVisitUpdate(booking: Booking, lang: AppLanguage): String =
        if (lang == AppLanguage.HI) {
            "नमस्ते ${booking.customerName}, मैं ${booking.technicianName} (First Fix Home Solutions) से बोल रहा हूँ। आपकी बुकिंग ${booking.bookingNumber} की स्थिति अब '${AppStrings.statusLabel(booking.statusEnum, lang)}' है।"
        } else {
            "Hello ${booking.customerName}, this is ${booking.technicianName} from First Fix Home Solutions. Update for booking ${booking.bookingNumber}: Status is now '${booking.status}'."
        }

    fun buildCompletionMessage(booking: Booking, lang: AppLanguage): String =
        if (lang == AppLanguage.HI) {
            "First Fix Home Solutions: आपकी सेवा ${booking.bookingNumber} (${booking.serviceNameHi}) पूर्ण हो चुकी है। कुल अनुमानित राशि: ₹${booking.computedTotal}। कृपया ऐप में फीडबैक दें।"
        } else {
            "First Fix Home Solutions: Your service ${booking.bookingNumber} (${booking.serviceNameEn}) is completed! Total charges: ₹${booking.computedTotal}. Thank you for choosing Repair • Service • Care."
        }

    fun buildInvoiceShareMessage(invoice: Invoice, lang: AppLanguage): String =
        if (lang == AppLanguage.HI) {
            "First Fix Home Solutions चालान: ${invoice.invoiceNumber}\nग्राहक: ${invoice.customerName}\nसेवा: ${invoice.serviceName}\nकुल राशि: ₹${invoice.totalAmount}\nप्राप्त: ₹${invoice.amountReceived}\nशेष राशि: ₹${invoice.pendingAmount}\nस्थिति: ${invoice.paymentStatus}"
        } else {
            "First Fix Home Solutions Invoice: ${invoice.invoiceNumber}\nCustomer: ${invoice.customerName}\nService: ${invoice.serviceName}\nTotal: ₹${invoice.totalAmount}\nReceived: ₹${invoice.amountReceived}\nPending: ₹${invoice.pendingAmount}\nStatus: ${invoice.paymentStatus} (${invoice.paymentMethod})"
        }
}
