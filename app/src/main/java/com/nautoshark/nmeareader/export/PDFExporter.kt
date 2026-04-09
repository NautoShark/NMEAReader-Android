package com.nautoshark.nmeareader.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.nautoshark.nmeareader.model.NMEAMessage
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PDFExporter {

    fun export(messages: List<NMEAMessage>): ByteArray {
        val pageWidth = 612
        val pageHeight = 792
        val margin = 50f
        val lineHeight = 14f

        val titlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 16f
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 9f
            isAntiAlias = true
            color = 0xFF555555.toInt()
        }
        val bodyPaint = Paint().apply {
            typeface = Typeface.MONOSPACE
            textSize = 7f
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            typeface = Typeface.DEFAULT
            textSize = 10f
            isAntiAlias = true
            color = 0xFF555555.toInt()
        }
        val linePaint = Paint().apply {
            color = 0xFF888888.toInt()
            strokeWidth = 0.5f
        }

        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val exportDate = SimpleDateFormat("MMM d, yyyy h:mm:ss a", Locale.getDefault()).format(Date())

        val document = PdfDocument()
        var pageNum = 0
        var canvas: Canvas? = null
        var currentPage: PdfDocument.Page? = null
        var currentY = 0f

        fun startNewPage() {
            currentPage?.let { document.finishPage(it) }
            pageNum++
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = document.startPage(pageInfo)
            currentPage = page
            canvas = page.canvas
            currentY = margin

            // Title
            canvas?.drawText("NMEA Reader Export", margin, currentY + 16f, titlePaint)
            currentY += 28f

            // Subtitle
            canvas?.drawText("Exported: $exportDate | ${messages.size} messages", margin, currentY + 10f, subtitlePaint)
            currentY += 24f

            // Separator
            canvas?.drawLine(margin, currentY, pageWidth - margin, currentY, linePaint)
            currentY += 16f
        }

        fun ensureSpace(height: Float) {
            if (currentY + height > pageHeight - margin) {
                startNewPage()
            }
        }

        startNewPage()

        // Column header
        canvas?.drawText("Time        Type  Talker CK   Sentence", margin, currentY, headerPaint)
        currentY += lineHeight + 4f

        for (message in messages) {
            ensureSpace(lineHeight)

            val timestamp = timeFormat.format(message.timestamp)
            val ck = when (message.isChecksumValid) {
                true -> "OK"
                false -> "FAIL"
                null -> "--"
            }

            val maxRawLength = 80
            val rawText = if (message.rawText.length > maxRawLength)
                message.rawText.take(maxRawLength) + "..."
            else
                message.rawText

            val lineText = timestamp.padEnd(11) + " " +
                    message.sentenceType.padEnd(5) + " " +
                    message.talkerId.padEnd(6) + " " +
                    ck.padEnd(4) + " " +
                    rawText

            canvas?.drawText(lineText, margin, currentY, bodyPaint)
            currentY += lineHeight
        }

        currentPage?.let { document.finishPage(it) }

        val baos = ByteArrayOutputStream()
        document.writeTo(baos)
        document.close()

        return baos.toByteArray()
    }

    fun exportToStream(messages: List<NMEAMessage>, outputStream: OutputStream) {
        outputStream.write(export(messages))
    }
}
