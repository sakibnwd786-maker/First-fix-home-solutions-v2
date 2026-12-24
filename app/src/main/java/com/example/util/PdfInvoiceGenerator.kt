package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.Invoice
import java.io.File
import java.io.FileOutputStream

object PdfInvoiceGenerator {

    fun generateAndShareInvoice(context: Context, invoice: Invoice): Result<File> {
        return try {
            val file = createInvoicePdf(context, invoice)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "First Fix Home Solutions - Invoice ${invoice.invoiceNumber}"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Invoice ${invoice.invoiceNumber}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateAndOpenInvoice(context: Context, invoice: Invoice): Result<File> {
        return try {
            val file = createInvoicePdf(context, invoice)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
            Result.success(file)
        } catch (_: Exception) {
            generateAndShareInvoice(context, invoice)
        }
    }

    fun createInvoicePdf(context: Context, invoice: Invoice): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 at 72 DPI
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val navyColor = Color.parseColor("#0B2D5C")
        val skyColor = Color.parseColor("#2196F3")
        val lightBg = Color.parseColor("#F4F7FB")
        val textDark = Color.parseColor("#102038")
        val textMuted = Color.parseColor("#526580")
        val borderCol = Color.parseColor("#D6E0EE")
        val greenCol = Color.parseColor("#0E8A4E")
        val redCol = Color.parseColor("#C62828")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderCol
            strokeWidth = 1f
        }

        // Top Corporate Navy Header Banner
        fillPaint.color = navyColor
        canvas.drawRect(0f, 0f, 595f, 128f, fillPaint)

        // Accent strip
        fillPaint.color = skyColor
        canvas.drawRect(0f, 124f, 595f, 130f, fillPaint)

        // Company Logo
        try {
            val rawLogo = BitmapFactory.decodeResource(context.resources, R.drawable.firstfix_logo)
            if (rawLogo != null) {
                val scaled = Bitmap.createScaledBitmap(rawLogo, 72, 72, true)
                canvas.drawBitmap(scaled, 32f, 26f, null)
            }
        } catch (_: Exception) {
        }

        // Brand Header Text
        textPaint.color = Color.WHITE
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 20f
        canvas.drawText("FIRST FIX HOME SOLUTIONS", 118f, 52f, textPaint)

        textPaint.textSize = 11f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.color = Color.parseColor("#B8D4F5")
        canvas.drawText("Repair • Service • Care", 118f, 72f, textPaint)
        canvas.drawText("Nawada, Bihar, India", 118f, 90f, textPaint)

        // Right-aligned INVOICE Badge
        textPaint.color = Color.WHITE
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 18f
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("TAX / SERVICE INVOICE", 563f, 52f, textPaint)
        textPaint.textSize = 11f
        textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        canvas.drawText(invoice.invoiceNumber, 563f, 74f, textPaint)
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText("Date: ${invoice.invoiceDate}", 563f, 92f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        // Demo Watermark label if demoRecord
        var cursorY = 160f
        if (invoice.demoRecord) {
            fillPaint.color = Color.parseColor("#FEF3C7")
            canvas.drawRoundRect(RectF(32f, 140f, 563f, 166f), 6f, 6f, fillPaint)
            textPaint.color = Color.parseColor("#92400E")
            textPaint.textSize = 10.5f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText("DEMO INVOICE RECORD — FOR TESTING & PREVIEW ONLY", 44f, 157f, textPaint)
            cursorY = 186f
        }

        // Customer & Technician Details Card
        fillPaint.color = lightBg
        canvas.drawRoundRect(RectF(32f, cursorY, 563f, cursorY + 120f), 10f, 10f, fillPaint)

        textPaint.color = navyColor
        textPaint.textSize = 11f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("BILLED TO (CUSTOMER)", 48f, cursorY + 24f, textPaint)
        canvas.drawText("SERVICE & TECHNICIAN", 315f, cursorY + 24f, textPaint)

        textPaint.color = textDark
        textPaint.textSize = 12f
        canvas.drawText(invoice.customerName, 48f, cursorY + 46f, textPaint)
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.textSize = 10.5f
        textPaint.color = textMuted
        canvas.drawText("Mobile: ${invoice.customerMobile}", 48f, cursorY + 64f, textPaint)
        val addrLines = wrapText(invoice.customerAddress, 36)
        addrLines.take(2).forEachIndexed { idx, line ->
            canvas.drawText(line, 48f, cursorY + 82f + idx * 15f, textPaint)
        }

        textPaint.color = textDark
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 11.5f
        val svcLines = wrapText(invoice.serviceName, 32)
        svcLines.take(2).forEachIndexed { idx, line ->
            canvas.drawText(line, 315f, cursorY + 46f + idx * 15f, textPaint)
        }
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.textSize = 10.5f
        textPaint.color = textMuted
        canvas.drawText("Technician: ${invoice.technicianName.ifBlank { "Assigned Staff" }}", 315f, cursorY + 82f, textPaint)
        canvas.drawText("Booking Ref: ${invoice.bookingId}", 315f, cursorY + 99f, textPaint)

        cursorY += 146f

        // Itemized Charges Table Header
        fillPaint.color = navyColor
        canvas.drawRoundRect(RectF(32f, cursorY, 563f, cursorY + 32f), 6f, 6f, fillPaint)
        textPaint.color = Color.WHITE
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 11f
        canvas.drawText("CHARGE DESCRIPTION", 48f, cursorY + 20f, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("AMOUNT (INR)", 547f, cursorY + 20f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        cursorY += 44f
        val rows = listOf(
            "Technician Labour & Service Charges" to invoice.labourCharges,
            "Spare Parts & Materials Used" to invoice.materialCharges,
            "Inspection / Other Charges" to invoice.otherCharges,
        )
        rows.forEach { (label, amount) ->
            textPaint.color = textDark
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = 11.5f
            canvas.drawText(label, 48f, cursorY + 12f, textPaint)

            textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("₹$amount", 547f, cursorY + 12f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            canvas.drawLine(32f, cursorY + 24f, 563f, cursorY + 24f, linePaint)
            cursorY += 34f
        }

        cursorY += 10f

        // Totals Summary Box
        fillPaint.color = lightBg
        canvas.drawRoundRect(RectF(280f, cursorY, 563f, cursorY + 118f), 10f, 10f, fillPaint)

        fun drawSummaryRow(label: String, value: String, yOffset: Float, color: Int, bold: Boolean = false) {
            textPaint.color = color
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textPaint.textSize = if (bold) 13f else 11f
            canvas.drawText(label, 296f, yOffset, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            canvas.drawText(value, 547f, yOffset, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }

        drawSummaryRow("Total Amount", "₹${invoice.totalAmount}", cursorY + 26f, navyColor, true)
        drawSummaryRow("Amount Received", "₹${invoice.amountReceived}", cursorY + 54f, greenCol)
        drawSummaryRow(
            "Pending Balance",
            "₹${invoice.pendingAmount}",
            cursorY + 80f,
            if (invoice.pendingAmount > 0) redCol else greenCol,
            true
        )
        drawSummaryRow("Payment Method", invoice.paymentMethod, cursorY + 104f, textMuted)

        // Payment Verification Status Badge on Left
        fillPaint.color = when (invoice.paymentStatus) {
            "Paid" -> Color.parseColor("#E6F6EE")
            "Partial" -> Color.parseColor("#FEF3C7")
            else -> Color.parseColor("#FDECEC")
        }
        canvas.drawRoundRect(RectF(32f, cursorY, 260f, cursorY + 86f), 10f, 10f, fillPaint)
        textPaint.color = when (invoice.paymentStatus) {
            "Paid" -> greenCol
            "Partial" -> Color.parseColor("#D97706")
            else -> redCol
        }
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 12f
        canvas.drawText("PAYMENT STATUS", 48f, cursorY + 28f, textPaint)
        textPaint.textSize = 16f
        canvas.drawText(invoice.paymentStatus.uppercase(), 48f, cursorY + 52f, textPaint)
        textPaint.textSize = 9.5f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.color = textMuted
        canvas.drawText("Verified by First Fix Admin Desk", 48f, cursorY + 72f, textPaint)

        // Footer
        canvas.drawLine(32f, 770f, 563f, 770f, linePaint)
        textPaint.color = textMuted
        textPaint.textSize = 9.5f
        canvas.drawText("First Fix Home Solutions • Nawada, Bihar, India • Repair • Service • Care", 32f, 790f, textPaint)
        canvas.drawText("Note: Payments are recorded only after verification by company administration.", 32f, 806f, textPaint)

        pdfDocument.finishPage(page)

        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeName = invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_\\-]"), "_")
        val outFile = File(dir, "$safeName.pdf")
        FileOutputStream(outFile).use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return outFile
    }

    private fun wrapText(input: String, maxChars: Int): List<String> {
        if (input.isBlank()) return listOf("-")
        val words = input.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxChars) {
                current.append(' ').append(word)
            } else {
                lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
