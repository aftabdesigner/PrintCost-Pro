package com.printcostpro.core.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.ContextCompat
import android.net.Uri
import androidx.core.content.FileProvider
import com.printcostpro.core.pdf.R
import com.printcostpro.core.common.di.IoDispatcher
import com.printcostpro.core.common.model.QuoteJob
import com.printcostpro.core.common.model.ShopProfile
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
            val document = PdfDocument()
            val letter = request.paper.equals("Letter", ignoreCase = true)
            val pageInfo = PdfDocument.PageInfo.Builder(if (letter) 612 else 595, if (letter) 792 else 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            val titlePaint = Paint().apply {
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                textSize = 12f
                isAntiAlias = true
            }
            val mutedPaint = Paint().apply {
                textSize = 10f
                color = 0xFF555555.toInt()
                isAntiAlias = true
            }

            var y = 48f
            val branded = request.isPro
            val headerName = if (branded) request.shop.shopName.ifBlank { "PressQuote" } else "PressQuote"
            drawBrandMark(canvas, 40f, 28f, 28f)
            canvas.drawText(headerName, 76f, y, titlePaint)
            y += 22f
            if (branded) {
                listOf(
                    request.shop.contactName,
                    request.shop.phone,
                    request.shop.email,
                    request.shop.address,
                ).filter { it.isNotBlank() }.forEach { line ->
                    canvas.drawText(line, 40f, y, bodyPaint)
                    y += 16f
                }
                val logo = bitmapDecodeHelper.decodeSampled(context, request.shop.logoUri, 96, 96)
                if (logo != null) {
                    canvas.drawBitmap(logo, 460f, 36f, null)
                    logo.recycle()
                }
            } else {
                canvas.drawText("Upgrade to Pro for custom shop branding on this quote.", 40f, y, mutedPaint)
                y += 16f
            }

            y += 12f
            canvas.drawText("Customer: ${request.job.customerName.ifBlank { "Walk-in" }}", 40f, y, bodyPaint)
            y += 16f
            if (request.job.customerContact.isNotBlank()) {
                canvas.drawText("Contact: ${request.job.customerContact}", 40f, y, bodyPaint)
                y += 16f
            }
            canvas.drawText("Method: ${request.job.mode.name.replace('_', ' ')}", 40f, y, bodyPaint)
            y += 16f
            canvas.drawText("Quantity: ${request.job.quantity}", 40f, y, bodyPaint)
            y += 24f

            canvas.drawText("QUOTE", 40f, y, titlePaint.apply { textSize = 14f })
            y += 20f
            val symbol = request.currencySymbol.ifBlank { "$" }
            val unitPrice = if (request.job.quantity > 0) request.job.suggestedPrice / request.job.quantity else request.job.suggestedPrice
            canvas.drawText("Description", 40f, y, bodyPaint)
            canvas.drawText("Qty", 300f, y, bodyPaint)
            canvas.drawText("Amount", 400f, y, bodyPaint)
            y += 16f
            canvas.drawText(request.job.mode.name.replace('_', ' '), 40f, y, bodyPaint)
            canvas.drawText(request.job.quantity.toString(), 300f, y, bodyPaint)
            canvas.drawText(money(request.job.suggestedPrice, symbol), 400f, y, bodyPaint)
            y += 16f
            canvas.drawText("Unit price ${money(unitPrice, symbol)}", 40f, y, mutedPaint)
            y += 16f

            val amounts = com.printcostpro.core.common.quote.QuoteMath.amounts(
                subtotal = request.job.suggestedPrice,
                taxPercent = request.job.taxPercent,
                discount = request.job.discount,
                discountIsPercent = request.job.discountIsPercent,
            )
            y += 8f
            canvas.drawText("Subtotal", 40f, y, bodyPaint)
            canvas.drawText(money(amounts.subtotal, symbol), 400f, y, bodyPaint)
            y += 16f
            if (amounts.discount > 0.0) {
                canvas.drawText("Discount", 40f, y, bodyPaint)
                canvas.drawText(money(amounts.discount, symbol), 400f, y, bodyPaint)
                y += 16f
            }
            canvas.drawText("Tax (${"%.2f".format(request.job.taxPercent)}%)", 40f, y, bodyPaint)
            canvas.drawText(money(amounts.tax, symbol), 400f, y, bodyPaint)
            y += 20f
            canvas.drawText("Amount due", 40f, y, titlePaint.apply { textSize = 14f })
            canvas.drawText(money(amounts.total, symbol), 400f, y, titlePaint)
            y += 28f

            val photo = bitmapDecodeHelper.decodeSampled(context, request.job.photoUri, 220, 220)
            if (photo != null) {
                canvas.drawText("Design preview", 40f, y, bodyPaint)
                y += 8f
                canvas.drawBitmap(photo, 40f, y, null)
                y += photo.height + 16f
                photo.recycle()
            }

            if (request.job.notes.isNotBlank()) {
                canvas.drawText("Notes", 40f, y, titlePaint.apply { textSize = 14f })
                y += 18f
                wrap(request.job.notes, 80).forEach { line ->
                    canvas.drawText(line, 40f, y, bodyPaint)
                    y += 14f
                }
            }

            if (!branded) {
                canvas.drawText(
                    "Created with PressQuote",
                    40f,
                    800f,
                    mutedPaint,
                )
            } else if (request.shop.notes.isNotBlank()) {
                canvas.drawText(request.shop.notes.take(90), 40f, 800f, mutedPaint)
            }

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

    private fun money(amount: Double, symbol: String): String {
        return "$symbol${"%.2f".format(amount)}"
    }

    private fun wrap(text: String, width: Int): List<String> {
        if (text.length <= width) return listOf(text)
        return text.chunked(width)
    }
}
