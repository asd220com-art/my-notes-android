package com.mynotes.app.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.mynotes.app.data.db.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports a Note to a clean A4 PDF file using native Android PdfDocument
 * with full Arabic RTL shaping via StaticLayout.
 */
object PdfExporter {
    private const val PAGE_WIDTH = 595   // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842  // A4 height
    private const val MARGIN = 44
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    suspend fun exportNoteToPdf(
        context: Context,
        note: Note,
        isArabic: Boolean
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "shared").apply { if (!exists()) mkdirs() }
            val safeName = note.title.ifBlank { "note" }
                .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
                .take(32)
            val outFile = File(exportDir, "$safeName.pdf")

            val pdf = PdfDocument()
            var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            var canvas: Canvas = page.canvas
            var cursorY = MARGIN.toFloat()

            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#15868C")
                strokeWidth = 2f
            }

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1D2024")
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#666C73")
                textSize = 11f
            }

            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#22262A")
                textSize = 13.5f
            }

            val dirHeuristic = if (isArabic) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
            val align = Layout.Alignment.ALIGN_NORMAL

            fun newPage() {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                cursorY = MARGIN.toFloat()
            }

            fun drawStaticText(text: String, paint: TextPaint, spacingAfter: Float = 10f) {
                if (text.isBlank()) return
                val layout = StaticLayout.Builder
                    .obtain(text, 0, text.length, paint, CONTENT_WIDTH)
                    .setAlignment(align)
                    .setTextDirection(dirHeuristic)
                    .setLineSpacing(4f, 1.18f)
                    .build()

                if (cursorY + layout.height > PAGE_HEIGHT - MARGIN && cursorY > MARGIN + 10f) {
                    newPage()
                }
                canvas.save()
                canvas.translate(MARGIN.toFloat(), cursorY)
                layout.draw(canvas)
                canvas.restore()
                cursorY += layout.height + spacingAfter
            }

            // Header title
            if (note.title.isNotBlank()) {
                drawStaticText(note.title, titlePaint, spacingAfter = 6f)
            }

            // Date metadata
            val dateFormat = SimpleDateFormat("d MMMM yyyy • h:mm a", if (isArabic) Locale("ar", "EG") else Locale.US)
            val dateText = dateFormat.format(Date(note.updatedAt))
            drawStaticText(dateText, metaPaint, spacingAfter = 10f)

            // Accent divider line
            canvas.drawLine(MARGIN.toFloat(), cursorY, (PAGE_WIDTH - MARGIN).toFloat(), cursorY, accentPaint)
            cursorY += 16f

            // Content
            if (note.type == "list") {
                note.items.filter { it.text.isNotBlank() }.forEach { item ->
                    val prefix = if (item.done) "☑  " else "☐  "
                    val itemPaint = TextPaint(bodyPaint).apply {
                        if (item.done) {
                            color = Color.parseColor("#666C73")
                            isStrikeThruText = true
                        }
                    }
                    drawStaticText(prefix + item.text, itemPaint, spacingAfter = 6f)
                }
            } else {
                val parts = if (note.parts.isNotEmpty()) note.parts else emptyList()
                if (parts.isNotEmpty()) {
                    parts.forEach { part ->
                        if (part.type == "text") {
                            drawStaticText(part.value, bodyPaint, spacingAfter = 10f)
                        } else if (part.type == "img" && part.src.isNotBlank()) {
                            val imgFile = File(part.src)
                            if (imgFile.exists()) {
                                val bmp = BitmapFactory.decodeFile(imgFile.absolutePath)
                                if (bmp != null) {
                                    val targetW = (CONTENT_WIDTH * (part.widthPercent / 100f)).toInt()
                                        .coerceIn(120, CONTENT_WIDTH)
                                    val ratio = bmp.height.toFloat() / bmp.width.toFloat().coerceAtLeast(1f)
                                    val targetH = (targetW * ratio).toInt()
                                        .coerceAtMost(PAGE_HEIGHT - MARGIN * 2 - 40)
                                    if (cursorY + targetH > PAGE_HEIGHT - MARGIN) {
                                        newPage()
                                    }
                                    val left = MARGIN + (CONTENT_WIDTH - targetW) / 2
                                    val dst = Rect(left, cursorY.toInt(), left + targetW, cursorY.toInt() + targetH)
                                    canvas.drawBitmap(bmp, null, dst, null)
                                    bmp.recycle()
                                    cursorY += targetH + 12f
                                }
                            }
                        }
                    }
                } else {
                    drawStaticText(note.body, bodyPaint, spacingAfter = 10f)
                }
            }

            // Voice recordings summary footer if any
            if (note.recordings.isNotEmpty()) {
                cursorY += 6f
                val recTitle = if (isArabic) "التسجيلات الصوتية المرفقة (${note.recordings.size}):" else "Attached voice recordings (${note.recordings.size}):"
                drawStaticText(recTitle, metaPaint, spacingAfter = 4f)
                note.recordings.forEach { rec ->
                    drawStaticText("• ${rec.name}", metaPaint, spacingAfter = 2f)
                }
            }

            pdf.finishPage(page)
            FileOutputStream(outFile).use { pdf.writeTo(it) }
            pdf.close()
            outFile
        }
    }
}
