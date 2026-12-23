package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.MoneyAndDecimal
import com.example.core.TrustBrandingConfig
import com.example.data.local.ReceiptEntity
import java.io.File
import java.io.FileOutputStream

object PdfReceiptGenerator {

    fun generateReceiptPdf(
        context: Context,
        receipt: ReceiptEntity,
        branding: TrustBrandingConfig = TrustBrandingConfig()
    ): File {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val safeName = receipt.receiptNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(dir, "$safeName.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 points
        val page = pdf.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#145A3E") }
        val amberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C68B17") }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7F5EF") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6CFC2")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3F0EA")
            textSize = 11f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#54615A")
            textSize = 11f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A241F")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        // Header block
        canvas.drawRect(0f, 0f, 595f, 132f, greenPaint)
        canvas.drawRect(0f, 128f, 595f, 132f, amberPaint)
        canvas.drawText(branding.trustName.take(36), 40f, 44f, titlePaint)
        canvas.drawText(
            branding.subtitle.take(72),
            40f,
            66f,
            subtitlePaint
        )
        canvas.drawText(
            branding.receiptTagline.take(78),
            40f,
            86f,
            subtitlePaint
        )
        val contactLine = listOfNotNull(
            branding.villageName.takeIf { it.isNotBlank() },
            branding.helplinePhone.takeIf { it.isNotBlank() }?.let { "Tel: $it" }
        ).joinToString("  •  ")
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine.take(78), 40f, 108f, subtitlePaint)
        }

        // Status Stamp
        val statusText = if (receipt.status == "REVERSED") "REVERSED" else "OFFICIAL RECEIPT"
        val stampColor = if (receipt.status == "REVERSED") "#B3261E" else "#F2C464"
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(stampColor)
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(statusText, 555f, 52f, stampPaint)
        canvas.drawText(receipt.receiptNumber, 555f, 74f, subtitlePaint.apply { textAlign = Paint.Align.RIGHT })

        // Card container
        canvas.drawRoundRect(36f, 160f, 559f, 540f, 12f, 12f, bgPaint)
        canvas.drawRoundRect(36f, 160f, 559f, 540f, 12f, 12f, borderPaint)

        var y = 205f
        val rows = listOf(
            "Receipt Type" to receipt.receiptType.replace("_", " "),
            "Receipt Number" to receipt.receiptNumber,
            "Farmer Name" to receipt.farmerName,
            "Farmer ID" to receipt.farmerId,
            "Monetary Amount" to if (receipt.amountMinor > 0L) {
                MoneyAndDecimal.formatMinor(receipt.amountMinor, receipt.currency)
            } else "N/A (In-Kind / Free Service)",
            "Agricultural Produce" to if (receipt.produceQuantityDecimal.isNotBlank() && receipt.produceQuantityDecimal != "0") {
                MoneyAndDecimal.formatDecimal(receipt.produceQuantityDecimal, receipt.produceUnit)
            } else "N/A",
            "Date Issued" to MoneyAndDecimal.formatDateTime(receipt.createdAtMillis),
            "Issued By (UID)" to receipt.issuedByUid.take(24),
            "Idempotency Ref" to receipt.idempotencyKey.take(24),
            "Status" to receipt.status
        )

        rows.forEach { (label, value) ->
            canvas.drawText(label, 60f, y, labelPaint)
            canvas.drawText(value, 240f, y, valuePaint)
            y += 32f
        }

        // QR Verification section
        val qrBitmap = QrCodeGenerator.generateQrBitmap(receipt.qrVerificationCode, 220)
        if (qrBitmap != null) {
            val dst = Rect(60, 575, 200, 715)
            canvas.drawBitmap(qrBitmap, null, dst, null)
            qrBitmap.recycle()
        }

        canvas.drawText("Digital Receipt Verification", 225f, 610f, valuePaint)
        canvas.drawText("Verification Code:", 225f, 634f, labelPaint)
        canvas.drawText(receipt.qrVerificationCode, 225f, 654f, valuePaint.apply { textSize = 11f })
        canvas.drawText(
            "Verify this receipt inside the ${branding.trustName.take(24)} app using the code above.",
            225f,
            682f,
            labelPaint
        )
        canvas.drawText(
            "Completed receipts are immutable. Corrections require formal reversal.",
            225f,
            702f,
            labelPaint
        )

        // Footer
        canvas.drawLine(36f, 770f, 559f, 770f, borderPaint)
        canvas.drawText(
            branding.receiptFooter.take(92),
            40f,
            795f,
            labelPaint
        )

        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    fun shareReceiptPdf(
        context: Context,
        pdfFile: File,
        receiptNumber: String,
        trustName: String = "QIUT"
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$trustName Receipt $receiptNumber")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Receipt PDF"))
    }
}
