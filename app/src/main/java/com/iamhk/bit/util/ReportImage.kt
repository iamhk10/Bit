package com.iamhk.bit.util

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.iamhk.bit.data.BitData
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Stats
import com.iamhk.bit.data.TxType
import com.iamhk.bit.ui.lock.Lock
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** Draws shareable report cards (JPG) with the plain Android canvas — no screen capture needed. */
object ReportImage {
    private const val W = 1080
    private const val PAD = 64f
    private const val BG = 0xFF000000.toInt()
    private const val CARD = 0xFF16171A.toInt()
    private const val CARD2 = 0xFF101113.toInt()
    private const val TXT = 0xFFF5F5F6.toInt()
    private const val DIM = 0xFF9B9CA5.toInt()
    private const val MINT = 0xFF2BE0AE.toInt()
    private const val RED = 0xFFFF5470.toInt()

    private val serif = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    private val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)

    private fun p(size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = if (bold) serifBold else serif
        textAlign = align
    }

    /** Text that shrinks until it fits maxW. */
    private fun fit(c: Canvas, text: String, x: Float, y: Float, maxW: Float, size: Float, color: Int, bold: Boolean, align: Paint.Align) {
        val paint = p(size, color, bold, align)
        while (paint.measureText(text) > maxW && paint.textSize > 18f) paint.textSize -= 2f
        c.drawText(text, x, y, paint)
    }

    private fun box(c: Canvas, r: RectF, radius: Float, color: Int) {
        c.drawRoundRect(r, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun gradBox(c: Canvas, r: RectF, radius: Float, a: Int, b: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(r.left, r.top, r.right, r.bottom, a, b, Shader.TileMode.CLAMP) }
        c.drawRoundRect(r, radius, radius, paint)
    }

    private fun money(v: Double, decimals: Int = 2) = Fmt.grouped(v, decimals)

    private fun header(c: Canvas, kind: String, title: String) {
        gradBox(c, RectF(PAD, PAD, PAD + 96, PAD + 96), 30f, MINT, 0xFF7EF3D2.toInt())
        c.drawText("B", PAD + 48, PAD + 70, p(64f, Color.BLACK, true, Paint.Align.CENTER))
        c.drawText("Bit", PAD + 120, PAD + 66, p(52f, TXT, true))
        c.drawText(kind, W - PAD, PAD + 64, p(34f, DIM, false, Paint.Align.RIGHT))
        c.drawText(title, PAD, 270f, p(86f, TXT, true))
        val sub = (if (Prefs.name.isNotBlank()) Prefs.name + "  ·  " else "") + "Amounts in " + Prefs.currency
        c.drawText(sub, PAD, 326f, p(34f, DIM))
    }

    private fun footer(c: Canvas, h: Int) {
        c.drawText("Made with Bit  ·  " + LocalDate.now(), W / 2f, h - 56f, p(28f, DIM, false, Paint.Align.CENTER))
    }

    fun month(d: BitData, ym: YearMonth): Bitmap {
        val start = Tm.monthStart(ym)
        val end = Tm.monthEnd(ym)
        val t = Stats.totals(d, start, end)
        val cats = Stats.byCategory(d, start, end, TxType.EXPENSE).take(5)
        val catSum = Stats.byCategory(d, start, end, TxType.EXPENSE).sumOf { it.total }
        val h = 880 + (if (cats.isEmpty()) 0 else 110 + cats.size * 112) + 120
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(BG)
        header(c, "Monthly report", Tm.monthName(ym.monthValue) + " " + ym.year)

        val bw = (W - PAD * 2 - 32) / 2
        val ir = RectF(PAD, 380f, PAD + bw, 620f)
        val er = RectF(PAD + bw + 32, 380f, W - PAD, 620f)
        gradBox(c, ir, 54f, MINT, 0xFF7EF3D2.toInt())
        gradBox(c, er, 54f, 0xFFF2F2F4.toInt(), 0xFF9A9AA2.toInt())
        c.drawText("Income", ir.left + 36, ir.top + 70, p(38f, Color.BLACK, true))
        c.drawText("Expenses", er.left + 36, er.top + 70, p(38f, Color.BLACK, true))
        fit(c, money(t.income), ir.left + 36, ir.top + 170, bw - 72, 52f, Color.BLACK, true, Paint.Align.LEFT)
        fit(c, money(t.expense), er.left + 36, er.top + 170, bw - 72, 52f, Color.BLACK, true, Paint.Align.LEFT)

        val nr = RectF(PAD, 660f, W - PAD, 830f)
        box(c, nr, 48f, CARD)
        c.drawText("Balance this month", nr.left + 40, nr.top + 68, p(38f, TXT, true))
        val rate = when {
            t.income > 0 && t.expense <= t.income -> "Saved " + ((t.income - t.expense) / t.income * 100).toInt() + "% of income"
            t.income > 0 -> "Spent " + (t.expense / t.income * 100).toInt() + "% of income"
            else -> "No income recorded"
        }
        c.drawText(rate, nr.left + 40, nr.top + 122, p(30f, DIM))
        fit(c, (if (t.net > 0) "+" else "") + money(t.net), nr.right - 40, nr.top + 100, 520f, 54f, if (t.net >= 0) MINT else RED, true, Paint.Align.RIGHT)

        if (cats.isNotEmpty()) {
            var y = 930f
            c.drawText("Top spending", PAD, y, p(44f, TXT, true))
            y += 40f
            cats.forEach { ct ->
                val cat = ct.categoryId?.let { d.categoryMap[it] }
                val col = cat?.color ?: 0xFF7C8AA0.toInt()
                val rr = RectF(PAD, y, W - PAD, y + 96)
                box(c, rr, 32f, CARD2)
                c.drawCircle(rr.left + 44, rr.centerY(), 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col or 0xFF000000.toInt() })
                fit(c, cat?.name ?: "Uncategorised", rr.left + 82, rr.centerY() + 13, 400f, 36f, TXT, true, Paint.Align.LEFT)
                val pct = if (catSum > 0) (ct.total / catSum * 100).toInt() else 0
                c.drawText("$pct%", rr.right - 300, rr.centerY() + 11, p(30f, DIM, false, Paint.Align.RIGHT))
                fit(c, money(ct.total, 0), rr.right - 36, rr.centerY() + 13, 240f, 36f, TXT, true, Paint.Align.RIGHT)
                y += 112f
            }
        }
        footer(c, h)
        return bmp
    }

    fun year(d: BitData, year: Int): Bitmap {
        val rowH = 96f
        val top = 410f
        val h = (top + 70 + rowH * 12 + 2 * rowH + 140).toInt()
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(BG)
        header(c, "Yearly report", year.toString())

        val colI = 650f
        val colE = W - PAD - 36
        c.drawText("Month", PAD + 36, top, p(32f, DIM, true))
        c.drawText("Income", colI, top, p(32f, DIM, true, Paint.Align.RIGHT))
        c.drawText("Expenses", colE, top, p(32f, DIM, true, Paint.Align.RIGHT))
        var y = top + 30f
        var ti = 0.0
        var te = 0.0
        for (m in 1..12) {
            val ym = YearMonth.of(year, m)
            val t = Stats.totals(d, Tm.monthStart(ym), Tm.monthEnd(ym))
            ti += t.income
            te += t.expense
            val r = RectF(PAD, y, W - PAD, y + rowH - 10)
            box(c, r, 28f, if (m % 2 == 1) CARD else CARD2)
            val by = r.centerY() + 13
            c.drawText(Tm.monthShort(m), r.left + 36, by, p(38f, TXT, true))
            if (t.income == 0.0 && t.expense == 0.0) {
                c.drawText("—", colI, by, p(36f, DIM, false, Paint.Align.RIGHT))
                c.drawText("—", colE, by, p(36f, DIM, false, Paint.Align.RIGHT))
            } else {
                fit(c, money(t.income, 0), colI, by, 250f, 36f, if (t.income > 0) MINT else DIM, true, Paint.Align.RIGHT)
                fit(c, money(t.expense, 0), colE, by, 270f, 36f, if (t.expense > 0) RED else DIM, true, Paint.Align.RIGHT)
            }
            y += rowH
        }
        y += 10f
        val tr = RectF(PAD, y, W - PAD, y + rowH + 10)
        gradBox(c, tr, 34f, 0xFF1F2A27.toInt(), 0xFF16171A.toInt())
        val ty = tr.centerY() + 14
        c.drawText("Total", tr.left + 36, ty, p(40f, TXT, true))
        fit(c, money(ti, 0), colI, ty, 250f, 38f, MINT, true, Paint.Align.RIGHT)
        fit(c, money(te, 0), colE, ty, 270f, 38f, RED, true, Paint.Align.RIGHT)
        y += rowH + 30f
        val net = ti - te
        c.drawText("Net for the year", PAD + 36, y + 40, p(36f, DIM, true))
        fit(c, (if (net > 0) "+" else "") + money(net, 0), W - PAD - 36, y + 42, 500f, 46f, if (net >= 0) MINT else RED, true, Paint.Align.RIGHT)
        footer(c, h)
        return bmp
    }

    private fun reportsDir(ctx: Context) = File(ctx.cacheDir, "reports").apply { mkdirs() }

    fun toCacheFile(ctx: Context, bmp: Bitmap, name: String): File {
        val dir = reportsDir(ctx)
        dir.listFiles()?.forEach { it.delete() }
        val f = File(dir, "$name.jpg")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 93, it) }
        return f
    }

    /** Saves to Pictures/Bit on Android 10+. Returns false when this needs the file picker instead (older Android). */
    fun saveToGallery(ctx: Context, bmp: Bitmap, name: String): Boolean? {
        if (Build.VERSION.SDK_INT < 29) return null
        return try {
            val cv = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$name.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Bit")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val res = ctx.contentResolver
            val uri = res.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv) ?: return false
            res.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.JPEG, 93, it) } ?: return false
            cv.clear()
            cv.put(MediaStore.Images.Media.IS_PENDING, 0)
            res.update(uri, cv, null, null)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun writeJpg(ctx: Context, uri: Uri, bmp: Bitmap): Boolean = try {
        ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.JPEG, 93, it) }
        true
    } catch (e: Exception) {
        false
    }

    /** Opens WhatsApp directly with the picture (or the normal share sheet when WhatsApp is missing / not requested). */
    fun share(ctx: Context, bmp: Bitmap, name: String, text: String, whatsapp: Boolean) {
        val f = toCacheFile(ctx, bmp, name)
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Lock.bypass = true
        if (whatsapp) {
            for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
                try {
                    ctx.startActivity(Intent(send).setPackage(pkg))
                    return
                } catch (e: Exception) {
                    // try next / fall back to chooser
                }
            }
        }
        ctx.startActivity(Intent.createChooser(send, "Share report"))
    }
}
