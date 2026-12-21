package dev.tamadeu.clima.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.tamadeu.clima.data.Place
import dev.tamadeu.clima.data.Store
import dev.tamadeu.clima.ui.dayName
import dev.tamadeu.clima.ui.drawWx
import dev.tamadeu.clima.ui.kindOf
import dev.tamadeu.clima.ui.summary
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.min

data class DayRow(val name: String, val code: Int, val max: Double?, val min: Double?)

data class Snap(
    val place: Place,
    val temp: Double,
    val code: Int,
    val day: Boolean,
    val summary: String,
    val days: List<DayRow>,
)

/** Monta o que o widget mostra a partir da última previsão salva do primeiro local. */
object WidgetData {
    fun read(context: Context): Snap? {
        val store = Store(context)
        val p = store.places().firstOrNull() ?: return null
        val f = store.cached(p.id) ?: return null

        val zone = runCatching { ZoneId.of(f.timezone) }.getOrDefault(ZoneId.systemDefault())
        val now = LocalDateTime.now(zone).truncatedTo(ChronoUnit.HOURS)
        val h = f.hourly
        val idx = h.time.indexOfFirst { runCatching { !LocalDateTime.parse(it).isBefore(now) }.getOrDefault(false) }
        val fetched = runCatching { LocalDateTime.parse(f.current.time) }.getOrNull()
        // Se a última busca ficou velha, usa a previsão da hora atual em vez do "agora" antigo.
        val stale = idx >= 0 && (fetched == null || fetched.isBefore(now.minusHours(1)))

        val temp = if (stale) h.temp.getOrNull(idx) ?: f.current.temp else f.current.temp
        val code = if (stale) h.code.getOrNull(idx) ?: f.current.code else f.current.code
        val day = (if (stale) h.isDay.getOrNull(idx) ?: f.current.isDay else f.current.isDay) == 1

        val d = f.daily
        val start = d.time.indexOf(LocalDate.now(zone).toString()).coerceAtLeast(0)
        val days = (start until min(start + 4, d.time.size)).map { i ->
            DayRow(dayName(d.time[i], i - start), d.code.getOrNull(i) ?: 0, d.max.getOrNull(i), d.min.getOrNull(i))
        }
        return Snap(p, temp, code, day, summary(f, idx.coerceAtLeast(0)), days)
    }
}

// ---------- bitmaps (widgets só aceitam imagens prontas) ----------

private fun draw(px: Int, block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit): Bitmap {
    val image = ImageBitmap(px, px)
    CanvasDrawScope().draw(
        Density(1f), LayoutDirection.Ltr,
        androidx.compose.ui.graphics.Canvas(image),
        Size(px.toFloat(), px.toFloat()),
        block,
    )
    return image.asAndroidBitmap()
}

fun iconBitmap(code: Int, day: Boolean, px: Int = 96): Bitmap = draw(px) { drawWx(kindOf(code), day) }

fun pinBitmap(px: Int = 40): Bitmap = draw(px) {
    val w = size.width
    val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round)
    drawCircle(Color.White, w * 0.2f, Offset(w / 2, w * 0.38f), style = stroke)
    val tail = Path().apply {
        moveTo(w * 0.22f, w * 0.52f)
        lineTo(w / 2, w * 0.92f)
        lineTo(w * 0.78f, w * 0.52f)
    }
    drawPath(tail, Color.White, style = stroke)
}

fun gradientBitmap(top: Color, bottom: Color): Bitmap {
    val bmp = Bitmap.createBitmap(8, 128, Bitmap.Config.ARGB_8888)
    val paint = Paint().apply {
        shader = LinearGradient(0f, 0f, 0f, 128f, top.toArgb(), bottom.toArgb(), Shader.TileMode.CLAMP)
    }
    android.graphics.Canvas(bmp).drawRect(0f, 0f, 8f, 128f, paint)
    return bmp
}
