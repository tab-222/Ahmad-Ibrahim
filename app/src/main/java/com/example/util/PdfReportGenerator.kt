package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.local.AnimalReportEntity
import com.example.data.local.ReferralWithDetails
import com.example.data.local.RescueOrganizationEntity
import com.example.model.DashboardStats
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val TEAL_COLOR = 0xFF0E5A61.toInt()
    private const val NAVY_COLOR = 0xFF172B4D.toInt()
    private const val MUTED_COLOR = 0xFF5E6C84.toInt()
    private const val LINE_COLOR = 0xFFDFE1E6.toInt()

    private class PdfWriter(private val context: Context, private val title: String) {
        private var document: PdfDocument? = runCatching { PdfDocument() }.getOrNull()
        private var pageNumber = 1
        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        var y = MARGIN
        private val fallbackLines = mutableListOf<String>()

        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEAL_COLOR
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY_COLOR
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEAL_COLOR
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
        }
        private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED_COLOR
            textSize = 9.5f
        }
        private val dividerPaint = Paint().apply {
            color = LINE_COLOR
            strokeWidth = 1f
        }

        init {
            try {
                val p = document?.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                page = p
                canvas = p?.canvas
            } catch (_: Throwable) {
                runCatching { document?.close() }
                document = null
                page = null
                canvas = null
            }
            fallbackLines.add("Street Animal Rescue - $title")
            drawHeader()
        }

        private fun drawHeader() {
            val c = canvas ?: return
            val logoSize = 36
            runCatching {
                val logo = BitmapFactory.decodeResource(context.resources, R.drawable.ic_app_logo_art_1797045232473)
                if (logo != null) {
                    val dest = Rect(MARGIN.toInt(), y.toInt(), (MARGIN + logoSize).toInt(), (y + logoSize).toInt())
                    c.drawBitmap(logo, null, dest, null)
                    logo.recycle()
                }
            }
            val textX = MARGIN + logoSize + 12f
            c.drawText("Street Animal Rescue", textX, y + 15f, titlePaint)
            c.drawText("Report. Track. Refer. Rescue.  |  $title", textX, y + 30f, mutedPaint)
            y += logoSize + 12f
            c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
            y += 18f
        }

        fun ensureSpace(neededHeight: Float) {
            val doc = document ?: return
            val curPage = page ?: return
            if (y + neededHeight > PAGE_HEIGHT - MARGIN - 24f) {
                drawFooter()
                doc.finishPage(curPage)
                pageNumber++
                val next = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                page = next
                canvas = next.canvas
                y = MARGIN
                drawHeader()
            }
        }

        fun addSection(heading: String) {
            fallbackLines.add("=== $heading ===")
            val c = canvas ?: return
            ensureSpace(28f)
            y += 6f
            c.drawText(heading, MARGIN, y, sectionPaint)
            y += 6f
            c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
            y += 14f
        }

        fun addField(label: String, value: String) {
            fallbackLines.add("$label: ${value.ifBlank { "-" }}")
            val c = canvas ?: return
            val lines = wrapText(value.ifBlank { "-" }, PAGE_WIDTH - MARGIN * 2 - 135f, bodyPaint)
            ensureSpace(lines.size * 14f + 6f)
            canvas?.drawText("$label:", MARGIN, y, subtitlePaint)
            var lineY = y
            for (line in lines) {
                canvas?.drawText(line, MARGIN + 135f, lineY, bodyPaint)
                lineY += 14f
            }
            y = lineY + 3f
        }

        fun addParagraph(text: String) {
            fallbackLines.add(text)
            if (canvas == null) return
            val lines = wrapText(text, PAGE_WIDTH - MARGIN * 2, bodyPaint)
            ensureSpace(lines.size * 14f + 6f)
            for (line in lines) {
                canvas?.drawText(line, MARGIN, y, bodyPaint)
                y += 14f
            }
            y += 4f
        }

        fun addBitmapIfAvailable(path: String?) {
            if (path.isNullOrBlank()) return
            val file = File(path)
            if (!file.exists()) return
            if (canvas == null) return
            runCatching {
                val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return
                val maxW = 240f
                val maxH = 160f
                val ratio = minOf(maxW / bmp.width, maxH / bmp.height, 1f)
                val w = (bmp.width * ratio).toInt()
                val h = (bmp.height * ratio).toInt()
                ensureSpace(h + 18f)
                val dest = Rect(MARGIN.toInt(), y.toInt(), MARGIN.toInt() + w, y.toInt() + h)
                canvas?.drawBitmap(bmp, null, dest, null)
                bmp.recycle()
                y += h + 14f
            }
        }

        fun finishToFile(outputFile: File): File {
            outputFile.parentFile?.mkdirs()
            val doc = document
            val curPage = page
            if (doc != null && curPage != null) {
                drawFooter()
                doc.finishPage(curPage)
                FileOutputStream(outputFile).use { out ->
                    doc.writeTo(out)
                }
                doc.close()
            } else {
                writeMinimalPdf14(outputFile, fallbackLines)
            }
            return outputFile
        }

        private fun writeMinimalPdf14(outputFile: File, lines: List<String>) {
            val streamBuilder = StringBuilder("BT\n/F1 11 Tf\n40 790 Td\n15 TL\n")
            lines.take(45).forEach { raw ->
                val escaped = raw.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                streamBuilder.append("($escaped) Tj T*\n")
            }
            streamBuilder.append("ET\n")
            val contentBytes = streamBuilder.toString().toByteArray(Charsets.US_ASCII)

            val objects = listOf(
                "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
                "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
                "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
                "4 0 obj\n<< /Length ${contentBytes.size} >>\nstream\n${String(contentBytes, Charsets.US_ASCII)}endstream\nendobj\n",
                "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
            )
            val sb = StringBuilder("%PDF-1.4\n")
            val offsets = mutableListOf<Int>()
            for (obj in objects) {
                offsets.add(sb.length)
                sb.append(obj)
            }
            val xrefPos = sb.length
            sb.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
            for (off in offsets) {
                sb.append(String.format(java.util.Locale.US, "%010d 00000 n \n", off))
            }
            sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
            FileOutputStream(outputFile).use { it.write(sb.toString().toByteArray(Charsets.US_ASCII)) }
        }

        private fun drawFooter() {
            val footerY = PAGE_HEIGHT - 22f
            canvas?.drawText(
                "Generated ${Formatters.formatDateTime(System.currentTimeMillis())} • Page $pageNumber • Privacy-First Offline Record",
                MARGIN,
                footerY,
                mutedPaint
            )
        }

        private fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {
            val words = text.replace("\n", " \n ").split(" ")
            val lines = mutableListOf<String>()
            var current = StringBuilder()
            for (word in words) {
                if (word == "\n") {
                    lines.add(current.toString())
                    current = StringBuilder()
                    continue
                }
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) lines.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
            return if (lines.isEmpty()) listOf("-") else lines
        }
    }

    private fun createTempPdfFile(context: Context, namePrefix: String): File {
        val dir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
        return File(dir, "${namePrefix}_${System.currentTimeMillis()}.pdf")
    }

    fun generateSingleReportPdf(
        context: Context,
        report: AnimalReportEntity,
        referrals: List<ReferralWithDetails>,
        includeReporterContact: Boolean
    ): File {
        val writer = PdfWriter(context, "Animal Sighting Report")
        writer.addSection("Report ${report.reportCode}")
        writer.addField("Report ID", report.reportCode)
        writer.addField("Animal Type", report.animalType.displayName)
        writer.addField("Condition", report.condition.displayName)
        writer.addField("Emergency Priority", report.priority.displayName)
        writer.addField("Case Status", report.caseStatus.displayName)
        writer.addField("Sighting Date", "${Formatters.formatDate(report.sightingDateMillis)} at ${report.sightingTime}")
        writer.addField("Location", listOf(report.address, report.area, report.city).filter { it.isNotBlank() }.joinToString(", "))
        writer.addField("GPS Coordinates", Formatters.formatCoords(report.latitude, report.longitude))
        writer.addField("Observation", report.observation)
        writer.addField(
            "Reporter",
            if (includeReporterContact) "${report.reporterName} (${report.reporterContact})"
            else "${report.reporterName.ifBlank { "Anonymous" }} (Contact protected: ${Formatters.maskContact(report.reporterContact)})"
        )

        if (!report.photoPath.isNullOrBlank()) {
            writer.addSection("Animal Photograph")
            writer.addBitmapIfAvailable(report.photoPath)
        }

        writer.addSection("Referral Details")
        if (referrals.isEmpty()) {
            writer.addParagraph("No organization referrals recorded for this case yet.")
        } else {
            for (ref in referrals) {
                writer.addField("Referral ID", ref.referral.referralCode)
                writer.addField("Organization", ref.organization?.name ?: "Unknown Organization")
                writer.addField("Status", ref.referral.status.displayName)
                writer.addField("Referral Date", Formatters.formatDate(ref.referral.referralDateMillis))
                ref.referral.followUpDateMillis?.let {
                    writer.addField("Follow-up Date", Formatters.formatDate(it))
                }
                if (ref.referral.notes.isNotBlank()) {
                    writer.addField("Notes", ref.referral.notes)
                }
            }
        }

        writer.addSection("Animal Safety Notice")
        writer.addParagraph(context.getString(R.string.safety_reminder))
        return writer.finishToFile(createTempPdfFile(context, "report_${report.reportCode}"))
    }

    fun generateAllCasesPdf(context: Context, reports: List<AnimalReportEntity>): File {
        val writer = PdfWriter(context, "Complete Case Report (${reports.size} cases)")
        writer.addSection("Animal Rescue Case Log")
        if (reports.isEmpty()) {
            writer.addParagraph("No animal reports saved yet.")
        } else {
            for (r in reports) {
                writer.addField(r.reportCode, "${r.animalType.displayName} • ${r.condition.displayName} • ${r.priority.displayName} • ${r.caseStatus.displayName}")
                writer.addField("Location & Date", "${listOf(r.address, r.city).filter { it.isNotBlank() }.joinToString(", ")} (${Formatters.formatDate(r.sightingDateMillis)})")
                if (r.observation.isNotBlank()) writer.addField("Notes", r.observation)
                writer.y += 4f
            }
        }
        return writer.finishToFile(createTempPdfFile(context, "all_cases"))
    }

    fun generateReferralsPdf(context: Context, referrals: List<ReferralWithDetails>): File {
        val writer = PdfWriter(context, "Referral Report (${referrals.size} referrals)")
        writer.addSection("Rescue Referrals Summary")
        if (referrals.isEmpty()) {
            writer.addParagraph("No referrals recorded yet.")
        } else {
            for (item in referrals) {
                writer.addField(item.referral.referralCode, "Report: ${item.report?.reportCode ?: "-"} (${item.report?.animalType?.displayName ?: "-"})")
                writer.addField("Organization", item.organization?.name ?: "-")
                writer.addField("Status", item.referral.status.displayName)
                writer.addField("Dates", "Referred: ${Formatters.formatDate(item.referral.referralDateMillis)}" +
                    (item.referral.followUpDateMillis?.let { " | Follow-up: ${Formatters.formatDate(it)}" } ?: ""))
                if (item.referral.notes.isNotBlank()) writer.addField("Notes", item.referral.notes)
                writer.y += 4f
            }
        }
        return writer.finishToFile(createTempPdfFile(context, "referrals_report"))
    }

    fun generateOrganizationsPdf(context: Context, organizations: List<RescueOrganizationEntity>): File {
        val writer = PdfWriter(context, "Rescue Organization Directory")
        writer.addSection("Registered Rescue Organizations (${organizations.size})")
        if (organizations.isEmpty()) {
            writer.addParagraph("No rescue organizations added yet.")
        } else {
            for (org in organizations) {
                val badge = if (org.isDemoRecord) " [FICTIONAL DEMO]" else ""
                writer.addField(org.orgCode, "${org.name}$badge")
                writer.addField("Contact", "${org.contactPerson} • ${org.phone} • ${org.email}")
                writer.addField("Address", listOf(org.address, org.city).filter { it.isNotBlank() }.joinToString(", "))
                writer.addField("Services", org.servicesProvided)
                writer.y += 4f
            }
        }
        return writer.finishToFile(createTempPdfFile(context, "organizations_directory"))
    }

    fun generateMonthlySummaryPdf(
        context: Context,
        stats: DashboardStats,
        reports: List<AnimalReportEntity>
    ): File {
        val writer = PdfWriter(context, "Monthly Operations Summary")
        writer.addSection("Database-Driven Summary Statistics")
        writer.addField("Total Animal Reports", stats.totalReports.toString())
        writer.addField("Open Cases", stats.openCases.toString())
        writer.addField("Injured Animals", stats.injuredAnimals.toString())
        writer.addField("Sick Animals", stats.sickAnimals.toString())
        writer.addField("High/Critical Priority", stats.highPriorityCases.toString())
        writer.addField("Referred Cases", stats.referredCases.toString())
        writer.addField("In-Progress Cases", stats.inProgressCases.toString())
        writer.addField("Completed / Resolved", stats.completedCases.toString())
        writer.addField("Overdue Follow-ups", stats.overdueFollowUps.toString())

        writer.addSection("Breakdown by Animal Type")
        stats.animalTypeCounts.forEach { (type, count) ->
            writer.addField(type.displayName, count.toString())
        }

        writer.addSection("Breakdown by Case Status")
        stats.caseStatusCounts.forEach { (status, count) ->
            writer.addField(status.displayName, count.toString())
        }

        writer.addSection("Recent Cases Snapshot")
        reports.take(10).forEach { r ->
            writer.addField(r.reportCode, "${r.animalType.displayName} (${r.condition.displayName}) - ${r.caseStatus.displayName}")
        }
        return writer.finishToFile(createTempPdfFile(context, "monthly_summary"))
    }

    fun sharePdf(context: Context, pdfFile: File, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share PDF Report"))
        }
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
