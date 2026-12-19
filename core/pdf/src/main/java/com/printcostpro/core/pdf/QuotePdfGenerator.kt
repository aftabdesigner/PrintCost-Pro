package com.printcostpro.core.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.printcostpro.core.common.di.IoDispatcher
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.ShopProfile
import com.printcostpro.core.common.quote.CustomerPdfLayout
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class PdfQuoteRequest(
    val job: QuoteJob,
    val shop: ShopProfile,
    val currencySymbol: String,
    val isPro: Boolean,
    val lineItems: List<Pair<String, String>> = emptyList(),
    val paper: String = "A4",
)

@Singleton
class QuotePdfGenerator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bitmapDecodeHelper: BitmapDecodeHelper,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    suspend fun generate(request: PdfQuoteRequest): Result<Uri> = withContext(io) {
        try {
            val content = CustomerPdfLayout.content(
                job = request.job,
                shop = request.shop,
                currencySymbol = request.currencySymbol,
                isPro = request.isPro,
                paper = request.paper,
            )
            val leaks = CustomerPdfLayout.privateLeaks(content, request.job)
            if (leaks.isNotEmpty()) {
                return@withContext Result.failure(IllegalStateException("Customer PDF leaked private fields."))
            }
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(content.page.width, content.page.height, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            val titlePaint = Paint().apply {
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
                color = 0xFF111413.toInt()
            }
            val bodyPaint = Paint().apply {
                textSize = 12f
                isAntiAlias = true
                color = 0xFF111413.toInt()
            }
            val mutedPaint = Paint().apply {
                textSize = 10f
                color = 0xFF555555.toInt()
                isAntiAlias = true
            }
            val accentPaint = Paint(titlePaint).apply {
                color = 0xFF193FEB.toInt()
                textSize = 16f
            }

            var y = 48f
            drawBrandMark(canvas, 40f, 28f, 28f)
            canvas.drawText(content.shopName, 76f, y, titlePaint)
            canvas.drawText("QUOTE", content.page.width - 120f, y, accentPaint)
            y += 18f
            canvas.drawText(content.quoteNumber, content.page.width - 160f, y, mutedPaint)
            y += 14f
            canvas.drawText(content.dateLabel, content.page.width - 160f, y, mutedPaint)
            y += 14f
            canvas.drawText(content.validUntilLabel, content.page.width - 180f, y, mutedPaint)
            y = 78f
            content.shopLines.forEach { line ->
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 16f
            }

            y += 12f
            canvas.drawText("Bill to  ${content.customerName}", 40f, y, bodyPaint)
            y += 16f
            if (content.customerContact.isNotBlank()) {
                canvas.drawText(content.customerContact, 40f, y, bodyPaint)
                y += 16f
            }
            canvas.drawText(content.methodLabel, 40f, y, bodyPaint)
            y += 24f

            val unitX = 300f
            val qtyX = 380f
            val amountX = 470f
            canvas.drawText("Description", 40f, y, mutedPaint)
            canvas.drawText("Unit price", unitX, y, mutedPaint)
            canvas.drawText("Qty", qtyX, y, mutedPaint)
            canvas.drawText("Amount", amountX, y, mutedPaint)
            y += 16f
            canvas.drawText(content.description.take(28), 40f, y, bodyPaint)
            canvas.drawText(content.money(content.unitPrice), unitX, y, bodyPaint)
            canvas.drawText(content.quantity.toString(), qtyX, y, bodyPaint)
            canvas.drawText(content.money(content.amount), amountX, y, bodyPaint)
            y += 24f

            canvas.drawText("Subtotal", 40f, y, bodyPaint)
            canvas.drawText(content.money(content.subtotal), amountX, y, bodyPaint)
            y += 16f
            if (content.discount > 0.0) {
                canvas.drawText("Discount", 40f, y, bodyPaint)
                canvas.drawText(content.money(content.discount), amountX, y, bodyPaint)
                y += 16f
            }
            canvas.drawText("Tax (${"%.2f".format(content.taxPercent)}%)", 40f, y, bodyPaint)
            canvas.drawText(content.money(content.tax), amountX, y, bodyPaint)
            y += 20f
            canvas.drawText("Total", 40f, y, titlePaint.apply { textSize = 14f })
            canvas.drawText(content.money(content.total), amountX, y, titlePaint)
            y += 28f

            if (request.isPro) {
                val logo = bitmapDecodeHelper.decodeSampled(context, request.shop.logoUri, 96, 96)
                if (logo != null) {
                    canvas.drawBitmap(logo, (content.page.width - 136).toFloat(), 36f, null)
                    logo.recycle()
                }
            }

            val photo = bitmapDecodeHelper.decodeSampled(context, request.job.photoUri, 220, 220)
            if (photo != null && y + photo.height < content.page.contentBottom) {
                canvas.drawText("Design preview", 40f, y, bodyPaint)
                y += 8f
                canvas.drawBitmap(photo, 40f, y, null)
                y += photo.height + 16f
                photo.recycle()
            } else {
                photo?.recycle()
            }

            if (request.job.notes.isNotBlank()) {
                canvas.drawText("Notes", 40f, y, titlePaint.apply { textSize = 14f })
                y += 18f
                wrap(request.job.notes, 80).forEach { line ->
                    if (y < content.page.contentBottom) {
                        canvas.drawText(line, 40f, y, bodyPaint)
                        y += 14f
                    }
                }
            }

            canvas.drawText(content.footer.take(90), 40f, content.page.footerY, mutedPaint)

            document.finishPage(page)
            val dir = File(context.cacheDir, "quotes").apply { mkdirs() }
            val file = File(dir, "quote_${request.job.id}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { out -> document.writeTo(out) }
            document.close()
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            Result.success(uri)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Result.failure(e)
        }
    }

    private fun drawBrandMark(canvas: Canvas, x: Float, y: Float, size: Float) {
        val drawable = ContextCompat.getDrawable(context, R.drawable.pressquote_foreground) ?: return
        val px = size.toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val markCanvas = Canvas(bitmap)
        val background = Paint().apply {
            color = 0xFF193FEB.toInt()
            isAntiAlias = true
        }
        markCanvas.drawRoundRect(0f, 0f, size, size, 6f, 6f, background)
        drawable.setBounds(0, 0, px, px)
        drawable.draw(markCanvas)
        canvas.drawBitmap(bitmap, x, y, null)
        bitmap.recycle()
    }

    private fun wrap(text: String, width: Int): List<String> {
        if (text.length <= width) return listOf(text)
        return text.chunked(width)
    }
}
