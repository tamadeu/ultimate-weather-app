package dev.tamadeu.clima.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val PtBR: Locale = Locale("pt", "BR")

enum class Kind { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, STORM }

val wetKinds = setOf(Kind.DRIZZLE, Kind.RAIN, Kind.STORM)

fun kindOf(code: Int): Kind = when (code) {
    0 -> Kind.CLEAR
    1, 2 -> Kind.PARTLY
    3 -> Kind.CLOUDY
    45, 48 -> Kind.FOG
    51, 53, 55, 56, 57 -> Kind.DRIZZLE
    61, 63, 65, 66, 67, 80, 81, 82 -> Kind.RAIN
    71, 73, 75, 77, 85, 86 -> Kind.SNOW
    95, 96, 99 -> Kind.STORM
    else -> Kind.CLOUDY
}

fun describe(code: Int, day: Boolean = true): String = when (code) {
    0 -> if (day) "Ensolarado" else "Céu limpo"
    1 -> if (day) "Predomínio de sol" else "Poucas nuvens"
    2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Neblina"
    51 -> "Garoa fraca"
    53 -> "Garoa"
    55 -> "Garoa forte"
    56, 57 -> "Garoa congelante"
    61 -> "Chuva fraca"
    63 -> "Chuva"
    65 -> "Chuva forte"
    66, 67 -> "Chuva congelante"
    71 -> "Neve fraca"
    73 -> "Neve"
    75 -> "Neve forte"
    77 -> "Grãos de neve"
    80 -> "Pancadas de chuva fracas"
    81 -> "Pancadas de chuva"
    82 -> "Pancadas fortes"
    85, 86 -> "Pancadas de neve"
    95 -> "Trovoada"
    96, 99 -> "Trovoada com granizo"
    else -> "—"
}

/** Cores de topo e base do céu para cada tipo de tempo, de dia e de noite. */
fun sky(kind: Kind, day: Boolean): Pair<Color, Color> = when (kind) {
    Kind.CLEAR -> if (day) Color(0xFF2E7CD6) to Color(0xFF7DB9EE) else Color(0xFF0B1633) to Color(0xFF29386A)
    Kind.PARTLY -> if (day) Color(0xFF4A84C4) to Color(0xFF93B6D8) else Color(0xFF172241) to Color(0xFF3B4869)
    Kind.CLOUDY -> if (day) Color(0xFF5F7485) to Color(0xFF9BA9B4) else Color(0xFF1E252D) to Color(0xFF3E4752)
    Kind.FOG -> if (day) Color(0xFF7D8890) to Color(0xFFB2BAC0) else Color(0xFF2A2F35) to Color(0xFF4B5159)
    Kind.DRIZZLE, Kind.RAIN -> if (day) Color(0xFF46596B) to Color(0xFF7D8D9B) else Color(0xFF141C26) to Color(0xFF2E3B49)
    Kind.SNOW -> if (day) Color(0xFF7A91AB) to Color(0xFFC3CFDD) else Color(0xFF2A3446) to Color(0xFF56637B)
    Kind.STORM -> if (day) Color(0xFF2D3540) to Color(0xFF5A626F) else Color(0xFF0F1218) to Color(0xFF2B303B)
}

private val tempStops = listOf(
    -5.0 to Color(0xFF5AC8FA),
    10.0 to Color(0xFF64D2B4),
    18.0 to Color(0xFFA8E063),
    24.0 to Color(0xFFFFD60A),
    30.0 to Color(0xFFFF9F0A),
    36.0 to Color(0xFFFF453A),
)

fun tempColor(t: Double): Color {
    if (t <= tempStops.first().first) return tempStops.first().second
    for (i in 1 until tempStops.size) {
        val (t1, c1) = tempStops[i]
        if (t <= t1) {
            val (t0, c0) = tempStops[i - 1]
            return lerp(c0, c1, ((t - t0) / (t1 - t0)).toFloat())
        }
    }
    return tempStops.last().second
}

fun deg(v: Double?) = if (v == null) "--" else "${v.roundToInt()}°"

fun uvLabel(uv: Double) = when {
    uv < 3 -> "Baixo"
    uv < 6 -> "Moderado"
    uv < 8 -> "Alto"
    uv < 11 -> "Muito alto"
    else -> "Extremo"
}

fun compass(d: Double): String =
    listOf("N", "NE", "L", "SE", "S", "SO", "O", "NO")[(((d % 360) + 360) % 360 / 45.0).roundToInt() % 8]

fun dayName(iso: String, index: Int): String {
    if (index == 0) return "Hoje"
    return runCatching {
        LocalDate.parse(iso).dayOfWeek.getDisplayName(TextStyle.SHORT, PtBR)
            .removeSuffix(".").replaceFirstChar { it.uppercase() }
    }.getOrDefault(iso)
}

/** "2026-12-14T15:00" -> 15 */
fun hourOf(iso: String): Int = iso.substring(11, 13).toIntOrNull() ?: 0

fun clock(iso: String?): String = iso?.takeIf { it.length >= 16 }?.substring(11, 16) ?: "--:--"

// ---------- ícones desenhados ----------

@Composable
fun WxIcon(code: Int, day: Boolean, size: Dp = 28.dp, modifier: Modifier = Modifier) {
    val kind = kindOf(code)
    Canvas(
        modifier
            .size(size)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) { drawWx(kind, day) }
}

private val Sun = Color(0xFFFFD54A)
private val Moon = Color(0xFFF1EEDF)
private val Drop = Color(0xFF6CC4FF)

private fun DrawScope.sun(c: Offset, r: Float) {
    val w = size.width
    for (i in 0 until 8) {
        val a = Math.toRadians(i * 45.0)
        val dx = cos(a).toFloat()
        val dy = sin(a).toFloat()
        drawLine(
            Sun, Offset(c.x + dx * r * 1.35f, c.y + dy * r * 1.35f),
            Offset(c.x + dx * r * 1.75f, c.y + dy * r * 1.75f),
            strokeWidth = w * 0.06f, cap = StrokeCap.Round,
        )
    }
    drawCircle(Sun, r, c)
}

private fun DrawScope.moon(c: Offset, r: Float) {
    drawCircle(Moon, r, c)
    drawCircle(Color.Black, r * 0.85f, Offset(c.x + r * 0.5f, c.y - r * 0.35f), blendMode = BlendMode.Clear)
}

private fun DrawScope.cloud(dy: Float, color: Color = Color.White) {
    val w = size.width
    drawCircle(color, w * 0.17f, Offset(w * 0.36f, w * 0.52f + dy))
    drawCircle(color, w * 0.21f, Offset(w * 0.56f, w * 0.44f + dy))
    drawCircle(color, w * 0.13f, Offset(w * 0.73f, w * 0.57f + dy))
    drawRoundRect(
        color, Offset(w * 0.16f, w * 0.5f + dy), Size(w * 0.7f, w * 0.22f),
        CornerRadius(w * 0.11f),
    )
}

internal fun DrawScope.drawWx(kind: Kind, day: Boolean) {
    val w = size.width
    when (kind) {
        Kind.CLEAR -> if (day) sun(center, w * 0.22f) else moon(center, w * 0.3f)
        Kind.PARTLY -> {
            if (day) sun(Offset(w * 0.66f, w * 0.34f), w * 0.15f)
            else moon(Offset(w * 0.64f, w * 0.32f), w * 0.2f)
            cloud(w * 0.08f)
        }
        Kind.CLOUDY -> cloud(0f)
        Kind.FOG -> {
            cloud(-w * 0.12f)
            listOf(0.8f, 0.92f).forEach { y ->
                drawLine(
                    Color.White.copy(alpha = 0.75f), Offset(w * 0.18f, w * y), Offset(w * 0.82f, w * y),
                    strokeWidth = w * 0.06f, cap = StrokeCap.Round,
                )
            }
        }
        Kind.DRIZZLE, Kind.RAIN -> {
            cloud(-w * 0.12f)
            val len = if (kind == Kind.RAIN) 0.18f else 0.09f
            listOf(0.36f, 0.54f, 0.72f).forEach { x ->
                drawLine(
                    Drop, Offset(w * x, w * 0.74f), Offset(w * (x - len * 0.3f), w * (0.74f + len)),
                    strokeWidth = w * 0.06f, cap = StrokeCap.Round,
                )
            }
        }
        Kind.SNOW -> {
            cloud(-w * 0.12f)
            listOf(0.34f to 0.8f, 0.52f to 0.9f, 0.7f to 0.8f, 0.44f to 0.98f, 0.62f to 0.98f).forEach { (x, y) ->
                drawCircle(Color.White, w * 0.045f, Offset(w * x, w * y))
            }
        }
        Kind.STORM -> {
            cloud(-w * 0.14f, Color(0xFFD9DEE5))
            val p = Path().apply {
                moveTo(w * 0.54f, w * 0.62f)
                lineTo(w * 0.40f, w * 0.82f)
                lineTo(w * 0.51f, w * 0.82f)
                lineTo(w * 0.44f, w * 0.99f)
                lineTo(w * 0.64f, w * 0.75f)
                lineTo(w * 0.53f, w * 0.75f)
                lineTo(w * 0.61f, w * 0.62f)
                close()
            }
            drawPath(p, Sun)
        }
    }
}
