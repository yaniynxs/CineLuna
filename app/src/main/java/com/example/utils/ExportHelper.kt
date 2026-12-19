package com.example.utils

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.SightingLogEntity
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object ExportHelper {

    fun exportLogsToCsv(logs: List<SightingLogEntity>): String {
        val sb = StringBuilder()
        sb.append("ID,Date (Gregorian),Hijri Month / Date,Latitude,Longitude,Altitude (°),Azimuth (°),Elongation (°),Sighted,Weather Status,Notes\n")
        for (log in logs) {
            val date = escapeCsv(log.dateString)
            val hijri = escapeCsv(log.hijriMonth)
            val lat = log.latitude
            val lng = log.longitude
            val alt = log.altitude
            val az = log.azimuth
            val el = log.elongation
            val sighted = if (log.sighted) "SIGHTED" else "NOT SIGHTED"
            val weather = if (log.isCloudy) "Cloudy" else "Clear Sky"
            val notes = escapeCsv(log.notes)
            sb.append("${log.id},$date,$hijri,$lat,$lng,$alt,$az,$el,$sighted,$weather,$notes\n")
        }
        return sb.toString()
    }

    fun escapeCsv(value: String): String {
        val normalized = value.replace("\u0000", "")
        val trimmedLeading = normalized.trimStart()
        val neutralized = if (trimmedLeading.isNotEmpty() && trimmedLeading[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$normalized"
        } else {
            normalized
        }
        if (neutralized.contains(",") || neutralized.contains("\"") || neutralized.contains("\n") || neutralized.contains("\r") || neutralized != value) {
            return "\"${neutralized.replace("\"", "\"\"")}\""
        }
        return neutralized
    }

    fun generatePdfBytes(logs: List<SightingLogEntity>, startYear: Int, endYear: Int): ByteArray {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 width
        val pageHeight = 842 // A4 height
        
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        // Paints matching AppColors of light green palette
        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F7643") // AppColors.Primary
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#4B5563") // AppColors.TextSecondary
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val metaPaint = Paint().apply {
            color = Color.parseColor("#8A93A0") // AppColors.TextMuted
            textSize = 9f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        val textPaint = Paint().apply {
            color = Color.parseColor("#111827") // AppColors.TextPrimary
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val boldTextPaint = Paint().apply {
            color = Color.parseColor("#111827") // AppColors.TextPrimary
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#0F7643") // AppColors.Primary
            style = Paint.Style.FILL
        }

        val zebraBgPaint = Paint().apply {
            color = Color.parseColor("#F4FAF6") // AppColors.Background
            style = Paint.Style.FILL
        }

        val borderPaint = Paint().apply {
            color = Color.parseColor("#D1E7DD") // AppColors.Border
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
        }

        val successPaint = Paint().apply {
            color = Color.parseColor("#10B981") // AppColors.Success
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val dangerPaint = Paint().apply {
            color = Color.parseColor("#EF4444") // AppColors.Danger
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // --- DRAW HEADER ON FIRST PAGE ---
        var y = 50f
        
        canvas.drawText("CINELUNA", 50f, y + 20f, titlePaint)
        y += 24f
        canvas.drawText("Crescent Moon Sighting History Report", 50f, y, subtitlePaint)
        y += 16f
        
        val dateGenerated = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        canvas.drawText("Filter Range: $startYear - $endYear  |  Records Found: ${logs.size}  |  Generated: $dateGenerated UTC", 50f, y, metaPaint)
        y += 12f
        
        // Draw elegant thin green divider
        canvas.drawLine(50f, y, pageWidth - 50f, y, borderPaint)
        y += 25f

        // Let's define the table layout
        val leftMargin = 50f
        val rightMargin = pageWidth - 50f
        
        // Column definitions:
        // No, Date, Hijri Month, Sighted, Alt/Az/Elong, Weather/Notes
        val colWidths = floatArrayOf(25f, 75f, 100f, 75f, 100f, 120f)
        val colHeaders = arrayOf("#", "Gregorian Date", "Hijri Month", "Status", "Astronomy (Alt/Az/El)", "Notes")

        fun drawTableHeader(currentY: Float) {
            // Draw background bar
            canvas.drawRect(leftMargin, currentY, rightMargin, currentY + 20f, headerBgPaint)
            
            // Make sure to use Color.WHITE for backward compatibility with minSdk 24
            headerPaint.color = Color.WHITE
            
            var currentX = leftMargin
            for (i in colHeaders.indices) {
                // Draw text center-left aligned within each column
                canvas.drawText(colHeaders[i], currentX + 4f, currentY + 13f, headerPaint)
                currentX += colWidths[i]
            }
        }

        drawTableHeader(y)
        y += 20f

        val rowHeight = 22f

        for (idx in logs.indices) {
            val log = logs[idx]
            
            // Page limit check: if we exceed page boundaries, finish page and start new one
            if (y + rowHeight > pageHeight - 50f) {
                pdfDocument.finishPage(page)
                
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                
                // Draw a mini-header on consecutive pages
                y = 40f
                canvas.drawText("CINELUNA - Sighting Logs (Page $pageNumber)", 50f, y, subtitlePaint)
                y += 15f
                canvas.drawLine(50f, y, pageWidth - 50f, y, borderPaint)
                y += 15f
                
                drawTableHeader(y)
                y += 20f
            }

            // Draw Zebra background
            if (idx % 2 == 1) {
                canvas.drawRect(leftMargin, y, rightMargin, y + rowHeight, zebraBgPaint)
            }
            
            // Draw thin cell border line underneath
            canvas.drawLine(leftMargin, y + rowHeight, rightMargin, y + rowHeight, borderPaint)

            // Draw cells
            var currentX = leftMargin
            
            // 1. Index
            canvas.drawText((idx + 1).toString(), currentX + 4f, y + 14f, textPaint)
            currentX += colWidths[0]

            // 2. Gregorian Date
            canvas.drawText(log.dateString, currentX + 4f, y + 14f, boldTextPaint)
            currentX += colWidths[1]

            // 3. Hijri Month
            val hijriTruncated = if (log.hijriMonth.length > 20) log.hijriMonth.take(18) + ".." else log.hijriMonth
            canvas.drawText(hijriTruncated, currentX + 4f, y + 14f, textPaint)
            currentX += colWidths[2]

            // 4. Status (Sighted/Not Sighted)
            val statusText = if (log.sighted) "SIGHTED" else "NOT SEEN"
            val statusPaint = if (log.sighted) successPaint else dangerPaint
            canvas.drawText(statusText, currentX + 4f, y + 14f, statusPaint)
            currentX += colWidths[3]

            // 5. Astronomy
            val astroStr = "${String.format(Locale.US, "%.1f", log.altitude)}°/ ${String.format(Locale.US, "%.1f", log.azimuth)}°/ ${String.format(Locale.US, "%.1f", log.elongation)}°"
            canvas.drawText(astroStr, currentX + 4f, y + 14f, textPaint)
            currentX += colWidths[4]

            // 6. Notes / Weather
            val weatherStr = if (log.isCloudy) "[Cloudy]" else "[Clear]"
            val combinedNotes = "$weatherStr ${log.notes}".trim()
            val notesTruncated = if (combinedNotes.length > 26) combinedNotes.take(24) + "..." else combinedNotes
            canvas.drawText(notesTruncated, currentX + 4f, y + 14f, textPaint)
            
            y += rowHeight
        }

        // Draw last page footer
        val footerPaint = Paint().apply {
            color = Color.parseColor("#8A93A0") // AppColors.TextMuted
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        canvas.drawText("CineLuna - End of Report. Confirmed astronomical coordinates. Page $pageNumber of $pageNumber.", 50f, pageHeight - 35f, footerPaint)

        pdfDocument.finishPage(page)

        val outputStream = ByteArrayOutputStream()
        try {
            pdfDocument.writeTo(outputStream)
        } finally {
            pdfDocument.close()
        }
        return outputStream.toByteArray()
    }

    fun generateCalendarComparisonPdfBytes(): ByteArray {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 width
        val pageHeight = 842 // A4 height
        
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        // Set up paints
        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F7643") // AppColors.Primary (Deep Green)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        
        val sectionTitlePaint = Paint().apply {
            color = Color.parseColor("#1E3A8A") // Dark Blue for subheadings
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val textPaint = Paint().apply {
            color = Color.parseColor("#1F2937") // Charcoal
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val boldTextPaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#0F7643") // Primary color
            style = Paint.Style.FILL
        }

        val borderPaint = Paint().apply {
            color = Color.parseColor("#D1E7DD")
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
        }

        val zebraBgPaint = Paint().apply {
            color = Color.parseColor("#F4FAF6")
            style = Paint.Style.FILL
        }

        val metaPaint = Paint().apply {
            color = Color.parseColor("#8A93A0")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        // Helper to draw text with word-wrapping
        fun drawWrappedText(text: String, x: Float, startY: Float, width: Float, paint: Paint, lineSpacing: Float = 4f): Float {
            var y = startY
            val words = text.split(" ")
            val currentLine = StringBuilder()
            for (word in words) {
                val testLine = if (currentLine.isEmpty()) word else "${currentLine} $word"
                val measure = paint.measureText(testLine)
                if (measure > width) {
                    canvas.drawText(currentLine.toString(), x, y, paint)
                    y += paint.textSize + lineSpacing
                    currentLine.setLength(0)
                    currentLine.append(word)
                } else {
                    currentLine.append(if (currentLine.isEmpty()) word else " $word")
                }
            }
            if (currentLine.isNotEmpty()) {
                canvas.drawText(currentLine.toString(), x, y, paint)
                y += paint.textSize + lineSpacing
            }
            return y
        }

        var y = 50f
        val leftMargin = 50f
        val rightMargin = pageWidth - 50f
        val contentWidth = rightMargin - leftMargin

        // HEADER
        canvas.drawText("CINELUNA - CALENDAR COMPARATIVE ANALYSIS", leftMargin, y + 20f, titlePaint)
        y += 24f
        canvas.drawText("A Scientific and Historical Review of Lunar and Solar Calendars", leftMargin, y, sectionTitlePaint)
        y += 16f
        
        val dateGenerated = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        canvas.drawText("Document Version: 1.1.0  |  Subject: Comparative Astronomy  |  Generated: $dateGenerated UTC", leftMargin, y, metaPaint)
        y += 12f
        
        canvas.drawLine(leftMargin, y, rightMargin, y, borderPaint)
        y += 20f

        // 1. INTRODUCTION
        y = drawWrappedText(
            "This analysis examines the astronomical foundations, structural architectures, and historical trajectories of the Islamic Hijri calendar and the Gregorian calendar. While both systems serve to organize human activity, they are mathematically distinct—one is locked to the moon's phase cycle, and the other to the Earth's orbit around the sun.",
            leftMargin, y, contentWidth, textPaint
        )
        y += 12f

        // 2. THE HIJRI CALENDAR
        canvas.drawText("1. THE HIJRI CALENDAR (ISLAMIC LUNAR)", leftMargin, y, sectionTitlePaint)
        y += 15f
        
        val hijriHistory = "• History & Origin: The Hijri calendar was formally established in 622 CE by Caliph Umar ibn al-Khattab. Its epoch (Year 1 AH) begins with the Hijrah—the migration of the Prophet Muhammad from Mecca to Medina. Rather than creating a new system, it structured pre-existing Arabian custom by forbidding intercalation (Nasi'), thus keeping the month cycle purely lunar in compliance with theological decrees."
        y = drawWrappedText(hijriHistory, leftMargin, y, contentWidth, textPaint)
        y += 6f

        val hijriMechanics = "• Astronomical Mechanics: Each month is strictly aligned with the moon's synodic cycle (the period between two consecutive new moons, lasting approximately 29.53059 days). A typical Hijri year comprises 12 lunar months, resulting in a year of 354 or 355 days. Because it is ~11 days shorter than the solar year, the calendar drifts backward through the seasons over a 33-year cycle."
        y = drawWrappedText(hijriMechanics, leftMargin, y, contentWidth, textPaint)
        y += 6f

        val hijriTradition = "• Sighting Tradition: Unlike mathematical tabular systems, the observational Hijri calendar relies on physical or calculated sightings of the new crescent moon (Hilal) at sunset on the 29th day of each month. This links Islamic liturgy intimately with practical observational astronomy."
        y = drawWrappedText(hijriTradition, leftMargin, y, contentWidth, textPaint)
        y += 18f

        // 3. THE GREGORIAN CALENDAR
        canvas.drawText("2. THE GREGORIAN CALENDAR (SOLAR)", leftMargin, y, sectionTitlePaint)
        y += 15f

        val gregorianHistory = "• History & Origin: Introduced in October 1582 CE by Pope Gregory XIII, this calendar reformed the ancient Julian calendar (originally devised by Julius Caesar in 46 BCE). The reform was necessary because the Julian year was slightly too long (~11 minutes), causing the spring equinox to drift backward, which affected the calculation of Easter."
        y = drawWrappedText(gregorianHistory, leftMargin, y, contentWidth, textPaint)
        y += 6f

        val gregorianMechanics = "• Astronomical Mechanics: The Gregorian calendar is locked to the tropical solar year (the time taken for Earth to complete one orbit around the Sun, roughly 365.24219 days). A year is structured with 365 days, with a leap day inserted on February 29 every 4 years. To maintain accuracy over centuries, years divisible by 100 are not leap years unless they are also divisible by 400."
        y = drawWrappedText(gregorianMechanics, leftMargin, y, contentWidth, textPaint)
        y += 18f

        // Page break logic (Start page 2 for the table and summary)
        pdfDocument.finishPage(page)
        
        pageNumber++
        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        page = pdfDocument.startPage(pageInfo)
        canvas = page.canvas
        
        y = 50f
        canvas.drawText("CINELUNA - CALENDAR COMPARATIVE ANALYSIS (Page $pageNumber)", leftMargin, y, sectionTitlePaint)
        y += 15f
        canvas.drawLine(leftMargin, y, rightMargin, y, borderPaint)
        y += 20f

        // 4. COMPARISON TABLE
        canvas.drawText("3. SYSTEM CONTEXTUAL COMPARISON", leftMargin, y, sectionTitlePaint)
        y += 15f

        val tableCols = floatArrayOf(120f, 185f, 190f)
        val headers = arrayOf("Characteristic", "Hijri Calendar (Lunar)", "Gregorian Calendar (Solar)")
        
        // Draw Table Header
        canvas.drawRect(leftMargin, y, rightMargin, y + 20f, headerBgPaint)
        var tempX = leftMargin
        for (i in headers.indices) {
            canvas.drawText(headers[i], tempX + 6f, y + 13f, headerPaint)
            tempX += tableCols[i]
        }
        y += 20f

        val tableData = listOf(
            arrayOf("Astronomical Basis", "Synodic Lunar Cycle (~29.53 days)", "Tropical Solar Year (~365.24 days)"),
            arrayOf("Yearly Duration", "354 or 355 Days (purely lunar)", "365 or 366 Days (purely solar)"),
            arrayOf("Monthly Duration", "29 or 30 Days (observational/computed)", "28, 29, 30, or 31 Days (fixed mathematical)"),
            arrayOf("Seasonal Alignment", "Drifts dynamically through all four seasons", "Strictly locked to solstices & equinoxes"),
            arrayOf("Historical Epoch", "622 CE (Prophetic Hijrah from Mecca)", "1 CE (Calculated Birth of Jesus Christ)"),
            arrayOf("Leap Year Rule", "Intercalary day added to 12th month (Dhu al-Hijjah)", "Intercalary day added to 2nd month (February)"),
            arrayOf("Month Transition", "Sunset of the 29th day after Hilal sighting", "Midnight on a predetermined mathematical date")
        )

        for (idx in tableData.indices) {
            val row = tableData[idx]
            
            // Zebra striping
            if (idx % 2 == 1) {
                canvas.drawRect(leftMargin, y, rightMargin, y + 24f, zebraBgPaint)
            }
            canvas.drawLine(leftMargin, y + 24f, rightMargin, y + 24f, borderPaint)

            var cellX = leftMargin
            
            // Draw column borders and cell text
            for (c in row.indices) {
                canvas.drawLine(cellX, y, cellX, y + 24f, borderPaint)
                val paintToUse = if (c == 0) boldTextPaint else textPaint
                
                // Truncate/wrap cell text if too long
                val maxCellWidth = tableCols[c] - 12f
                val cellText = row[c]
                val measured = paintToUse.measureText(cellText)
                if (measured > maxCellWidth) {
                    val part1 = cellText.take(24) + "..."
                    canvas.drawText(part1, cellX + 6f, y + 15f, paintToUse)
                } else {
                    canvas.drawText(cellText, cellX + 6f, y + 15f, paintToUse)
                }
                
                cellX += tableCols[c]
            }
            canvas.drawLine(rightMargin, y, rightMargin, y + 24f, borderPaint)
            y += 24f
        }
        y += 25f

        // 5. CONCLUSION & INTEGRATION IN CINELUNA
        canvas.drawText("4. SCIENTIFIC HARMONY", leftMargin, y, sectionTitlePaint)
        y += 15f

        val conclusionText = "CineLuna operates as a bridge between these two distinct chronological worlds. By utilizing advanced topocentric algorithms (Yallop, Odeh, and astronomical ephemerides), the application calculates exactly how the observational lunar cycle intersects with the modern Gregorian calendar. This allows observers to prepare physically and technologically for Hijri sighting eves while organizing their schedules relative to the civil Gregorian grid."
        y = drawWrappedText(conclusionText, leftMargin, y, contentWidth, textPaint)

        // Footer
        val footerPaint = Paint().apply {
            color = Color.parseColor("#8A93A0")
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        canvas.drawText("CineLuna - Academic Comparative Review. Compiled for educational distribution. Page $pageNumber of $pageNumber.", leftMargin, pageHeight - 35f, footerPaint)

        pdfDocument.finishPage(page)

        val outputStream = ByteArrayOutputStream()
        try {
            pdfDocument.writeTo(outputStream)
        } finally {
            pdfDocument.close()
        }
        return outputStream.toByteArray()
    }

    fun exportMonthlyReportsToCsv(startYear: Int, endYear: Int, latitude: Double, longitude: Double): String {
        val sb = StringBuilder()
        sb.append("Hijri Year,Hijri Month Index,Hijri Month Name,Gregorian Date (29th Sighting Eve),Observer Latitude,Observer Longitude,Sunset Time (Local),Moonset Time (Local),Lag Time (Minutes),Moon Altitude at Sunset (°),Moon Azimuth at Sunset (°),Elongation (°),Illumination (%),Moon Age (Hours),Visibility Code,Visibility Description,Theological Status,Sighting Priority\n")

        val sYear = minOf(startYear, endYear)
        val eYear = maxOf(startYear, endYear)

        val calendar = java.util.Calendar.getInstance()
        
        for (year in sYear..eYear) {
            val daysInYear = if (isGregorianLeapYear(year)) 366 else 365
            for (dayOfYear in 1..daysInYear) {
                calendar.set(java.util.Calendar.YEAR, year)
                calendar.set(java.util.Calendar.DAY_OF_YEAR, dayOfYear)
                val month = calendar.get(java.util.Calendar.MONTH) + 1
                val day = calendar.get(java.util.Calendar.DAY_OF_MONTH)

                val tabularHijri = HijriAstronomyCalculator.getTabularHijriDate(year, month, day)
                
                if (tabularHijri.day == 29) {
                    val pos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(year, month, day, latitude, longitude)
                    val reportDetails = com.example.ui.MonthlyReportDatabase.reports.firstOrNull { it.index == tabularHijri.month }
                    val theologicalStatus = reportDetails?.sacredLabel ?: "STANDARD"
                    val sightingPriority = reportDetails?.sightingPriority ?: "NORMAL"
                    
                    val dateStr = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, day)
                    val hijriMonthName = escapeCsv(tabularHijri.monthName)
                    val visDesc = escapeCsv(pos.visibilityDescription)
                    
                    sb.append("${tabularHijri.year},")
                    sb.append("${tabularHijri.month},")
                    sb.append("$hijriMonthName,")
                    sb.append("$dateStr,")
                    sb.append("$latitude,")
                    sb.append("$longitude,")
                    sb.append("${pos.sunsetTimeStr},")
                    sb.append("${pos.moonsetTimeStr},")
                    sb.append("${pos.lagTimeMinutes},")
                    sb.append("${pos.altitude},")
                    sb.append("${pos.azimuth},")
                    sb.append("${pos.elongation},")
                    sb.append("${pos.illumination},")
                    sb.append("${pos.moonAgeHours},")
                    sb.append("${pos.visibilityCode},")
                    sb.append("$visDesc,")
                    sb.append("$theologicalStatus,")
                    sb.append("$sightingPriority\n")
                }
            }
        }
        return sb.toString()
    }

    private fun isGregorianLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }

    /**
     * Sends the PDF bytes directly to the Android PrintManager spooler,
     * allowing the user to select physical/network printers or "Save as PDF".
     */
    fun printPdfDocument(context: android.content.Context, documentName: String, pdfBytes: ByteArray) {
        val printManager = context.getSystemService(android.content.Context.PRINT_SERVICE) as? android.print.PrintManager
        if (printManager != null) {
            val adapter = object : android.print.PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: android.print.PrintAttributes?,
                    newAttributes: android.print.PrintAttributes?,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: android.os.Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = android.print.PrintDocumentInfo.Builder(documentName)
                        .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(android.print.PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out android.print.PageRange>?,
                    destination: android.os.ParcelFileDescriptor?,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    if (destination == null) {
                        callback?.onWriteFailed("Print output destination is null")
                        return
                    }
                    try {
                        java.io.FileOutputStream(destination.fileDescriptor).use { output ->
                            output.write(pdfBytes)
                            output.flush()
                        }
                        callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.localizedMessage ?: "Failed writing print document")
                    }
                }
            }
            printManager.print(documentName, adapter, android.print.PrintAttributes.Builder().build())
        }
    }
}
