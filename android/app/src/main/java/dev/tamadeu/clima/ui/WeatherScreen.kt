package dev.tamadeu.clima.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tamadeu.clima.data.Forecast
import dev.tamadeu.clima.data.Place
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val Faint = Color.White.copy(alpha = 0.62f)
private val CardBg = Color.Black.copy(alpha = 0.16f)
private val CardShape = RoundedCornerShape(18.dp)

@Composable
fun WeatherPage(place: Place, load: Load?, onRetry: () -> Unit) {
    val f = (load as? Load.Ok)?.f
    val code = f?.current?.code ?: 2
    val day = (f?.current?.isDay ?: 1) == 1
    val kind = kindOf(code)
    val (top, bottom) = sky(kind, day)
    val topC by animateColorAsState(top, tween(800), label = "top")
    val botC by animateColorAsState(bottom, tween(800), label = "bottom")

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topC, botC)))
    ) {
        SkyLayer(kind, day)
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            when {
                f != null -> PageContent(place, f)
                load is Load.Err -> Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(place.name, fontSize = 28.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(load.msg, color = Faint, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = onRetry) { Text("Tentar de novo", color = Color.White) }
                }
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun PageContent(place: Place, f: Forecast) {
    val c = f.current
    val day = c.isDay == 1
    val h = f.hourly
    val d = f.daily
    val now = runCatching { LocalDateTime.parse(c.time).truncatedTo(ChronoUnit.HOURS) }.getOrNull()
    val start = (if (now == null) 0 else h.time.indexOfFirst {
        runCatching { !LocalDateTime.parse(it).isBefore(now) }.getOrDefault(false)
    }).coerceAtLeast(0)
    val uri = LocalUriHandler.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 90.dp)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // ----- topo -----
        Spacer(Modifier.height(36.dp))
        if (place.isCurrent) {
            Text("MINHA LOCALIZAÇÃO", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Faint, letterSpacing = 1.sp)
        }
        Text(place.name, fontSize = 34.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            deg(c.temp), fontSize = 100.sp, fontWeight = FontWeight.Thin,
            lineHeight = 104.sp, modifier = Modifier.padding(start = 24.dp),
        )
        Text(describe(c.code, day), fontSize = 20.sp, fontWeight = FontWeight.Medium)
        Text(
            "Máx.: ${deg(d.max.getOrNull(0))}   Mín.: ${deg(d.min.getOrNull(0))}",
            fontSize = 20.sp, fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(40.dp))

        // ----- próximas horas -----
        GlassCard {
            Text(summary(f, start), fontSize = 15.sp)
            HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Color.White.copy(alpha = 0.18f))
            val end = min(start + 25, h.time.size)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items((start until end).toList()) { i ->
                    Column(Modifier.width(54.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (i == start) "Agora" else "${hourOf(h.time[i])}h",
                            fontSize = 15.sp, fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(8.dp))
                        WxIcon(h.code.getOrNull(i) ?: 0, (h.isDay.getOrNull(i) ?: 1) == 1)
                        val p = h.prob.getOrNull(i) ?: 0
                        Text(
                            if (p >= 20) "$p%" else " ",
                            fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8ED1FF),
                        )
                        Text(
                            if (i == start) deg(c.temp) else deg(h.temp.getOrNull(i)),
                            fontSize = 18.sp, fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ----- 10 dias -----
        val days = d.time.indices.filter { d.max.getOrNull(it) != null && d.min.getOrNull(it) != null }
        if (days.isNotEmpty()) {
            val gMin = days.minOf { d.min[it]!! }
            val gMax = days.maxOf { d.max[it]!! }
            GlassCard(title = "Previsão para ${days.size} dias") {
                days.forEachIndexed { n, i ->
                    if (n > 0) HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(dayName(d.time[i], i), Modifier.width(58.dp), fontSize = 18.sp, fontWeight = FontWeight.Medium)
                        Column(Modifier.width(38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            WxIcon(d.code.getOrNull(i) ?: 0, true, 24.dp)
                            val p = d.prob.getOrNull(i) ?: 0
                            if (p >= 20) Text("$p%", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8ED1FF))
                        }
                        Text(deg(d.min[i]), Modifier.width(44.dp), color = Faint, fontSize = 18.sp, textAlign = TextAlign.End)
                        RangeBar(
                            d.min[i]!!, d.max[i]!!, gMin, gMax,
                            dot = if (i == 0) c.temp else null,
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp).height(5.dp),
                        )
                        Text(deg(d.max[i]), Modifier.width(40.dp), fontSize = 18.sp, textAlign = TextAlign.End)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // ----- detalhes -----
        val uv = d.uv.getOrNull(0) ?: 0.0
        val feelsNote = when {
            c.feels < c.temp - 1 -> "O vento faz parecer mais frio."
            c.feels > c.temp + 1 -> "A umidade faz parecer mais quente."
            else -> "Parecida com a temperatura real."
        }
        val tiles = listOf(
            Triple("Sensação térmica", deg(c.feels), feelsNote),
            Triple("Umidade", "${c.humidity}%", if (c.humidity >= 80) "Ar bem úmido agora." else if (c.humidity <= 30) "Ar seco. Beba água." else "Confortável."),
            Triple("Vento", "${c.wind.roundToInt()} km/h", "Direção ${compass(c.windDir)} · rajadas de ${c.gusts.roundToInt()} km/h"),
            Triple("Índice UV", "${uv.roundToInt()}", "${uvLabel(uv)} (máximo de hoje)"),
            Triple("Nascer do sol", clock(d.sunrise.getOrNull(0)), "Pôr do sol: ${clock(d.sunset.getOrNull(0))}"),
            Triple("Precipitação", "${"%.1f".format(PtBR, c.precipitation)} mm", "Chance de chuva hoje: ${d.prob.getOrNull(0) ?: 0}%"),
            Triple("Pressão", "${c.pressure.roundToInt()} hPa", "Ao nível do mar."),
            Triple(
                "Amanhã", "${deg(d.max.getOrNull(1))} / ${deg(d.min.getOrNull(1))}",
                d.code.getOrNull(1)?.let { describe(it) } ?: "",
            ),
        )
        tiles.chunked(2).forEach { row ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { (t, v, s) -> Tile(t, v, s, Modifier.weight(1f).fillMaxHeight()) }
            }
            Spacer(Modifier.height(12.dp))
        }

        Text(
            "Atualizado às ${clock(c.time)} · Dados do tempo por Open-Meteo.com",
            fontSize = 12.sp, color = Faint, textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(vertical = 8.dp)
                .clickable { runCatching { uri.openUri("https://open-meteo.com/") } },
        )
    }
}

internal fun summary(f: Forecast, start: Int): String {
    val c = f.current
    val h = f.hourly
    fun at(i: Int): String {
        val hr = hourOf(h.time[i])
        return if (hr <= 1) "da ${hr}h" else "das ${hr}h"
    }
    val next = (start until min(start + 12, h.time.size))
    val parts = mutableListOf<String>()
    if (kindOf(c.code) in wetKinds) {
        val stop = next.firstOrNull { (h.prob.getOrNull(it) ?: 0) < 30 }
        parts += if (stop != null) "Chuva até por volta ${at(stop)}." else "Chuva nas próximas horas."
    } else {
        val rain = next.firstOrNull { (h.prob.getOrNull(it) ?: 0) >= 50 }
        parts += if (rain != null) "Chuva provável por volta ${at(rain)}."
        else "${describe(c.code, c.isDay == 1)} no momento, sem chuva à vista."
    }
    f.daily.max.getOrNull(0)?.let { parts += "Máxima de ${deg(it)} hoje." }
    if (c.gusts >= 40) parts += "Rajadas de até ${c.gusts.roundToInt()} km/h."
    return parts.joinToString(" ")
}

@Composable
private fun GlassCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardBg)
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), CardShape)
            .padding(14.dp)
    ) {
        if (title != null) {
            Text(title.uppercase(PtBR), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Faint, letterSpacing = 0.5.sp)
            HorizontalDivider(Modifier.padding(top = 10.dp), color = Color.White.copy(alpha = 0.18f))
        }
        content()
    }
}

@Composable
private fun Tile(title: String, value: String, sub: String, modifier: Modifier) {
    Column(
        modifier
            .clip(CardShape)
            .background(CardBg)
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), CardShape)
            .heightIn(min = 130.dp)
            .padding(14.dp)
    ) {
        Text(title.uppercase(PtBR), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Faint, letterSpacing = 0.5.sp)
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 30.sp, fontWeight = FontWeight.Normal)
        Spacer(Modifier.weight(1f))
        Text(sub, fontSize = 13.sp)
    }
}

@Composable
private fun RangeBar(lo: Double, hi: Double, gMin: Double, gMax: Double, dot: Double?, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.height / 2
        val span = (gMax - gMin).coerceAtLeast(1.0)
        drawRoundRect(Color.Black.copy(alpha = 0.22f), cornerRadius = CornerRadius(r))
        val x0 = ((lo - gMin) / span * size.width).toFloat()
        val x1 = ((hi - gMin) / span * size.width).toFloat().coerceAtLeast(x0 + size.height)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(tempColor(lo), tempColor(hi)), startX = x0, endX = x1),
            topLeft = Offset(x0, 0f),
            size = Size(x1 - x0, size.height),
            cornerRadius = CornerRadius(r),
        )
        if (dot != null) {
            val x = ((dot - gMin) / span * size.width).toFloat().coerceIn(x0, x1)
            drawCircle(Color.Black.copy(alpha = 0.35f), r * 1.9f, Offset(x, r))
            drawCircle(Color.White, r * 1.4f, Offset(x, r))
        }
    }
}

/** Camada animada sutil: chuva, neve, estrelas ou brilho do sol. */
@Composable
private fun SkyLayer(kind: Kind, day: Boolean) {
    if (kind == Kind.CLOUDY || kind == Kind.FOG) return
    val wet = kind in wetKinds
    val tr = rememberInfiniteTransition(label = "sky")
    val t by tr.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(if (kind == Kind.SNOW) 9000 else if (wet) 1100 else 5000, easing = LinearEasing)),
        label = "t",
    )
    val seeds = remember {
        List(80) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), (1 + Random.nextInt(2)).toFloat(), Random.nextFloat()) }
    }
    Canvas(Modifier.fillMaxSize()) {
        when {
            wet -> {
                val len = if (kind == Kind.DRIZZLE) 14f else 30f
                val a = if (kind == Kind.DRIZZLE) 0.12f else 0.22f
                seeds.forEach { s ->
                    val y = ((s[1] + t * s[2]) % 1f) * (size.height + 60f) - 30f
                    val x = s[0] * size.width
                    drawLine(Color.White.copy(alpha = a), Offset(x, y), Offset(x - 6f, y + len), strokeWidth = 2f, cap = StrokeCap.Round)
                }
            }
            kind == Kind.SNOW -> seeds.forEach { s ->
                val y = ((s[1] + t * s[2]) % 1f) * size.height
                val x = s[0] * size.width + sin((t * s[2] + s[3]) * 2 * PI).toFloat() * 14f
                drawCircle(Color.White.copy(alpha = 0.6f), 2f + s[3] * 3f, Offset(x, y))
            }
            !day -> seeds.take(60).forEach { s ->
                val a = (0.35f + 0.35f * sin((t + s[3]) * 2 * PI).toFloat()).coerceIn(0f, 1f)
                drawCircle(Color.White.copy(alpha = a), 1f + s[2], Offset(s[0] * size.width, s[1] * size.height * 0.55f))
            }
            else -> {
                val c = Offset(size.width * 0.15f, size.height * 0.05f)
                val r = size.width * (0.85f + 0.05f * sin(t * 2 * PI).toFloat())
                drawCircle(Brush.radialGradient(listOf(Color(0x55FFF3C4), Color.Transparent), center = c, radius = r), r, c)
            }
        }
    }
}

@Composable
fun BottomBar(count: Int, page: Int, firstIsCurrent: Boolean, onList: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f))))
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.size(44.dp))
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (i in 0 until count.coerceAtMost(12)) {
                val alpha = if (i == page) 1f else 0.4f
                if (i == 0 && firstIsCurrent) {
                    Canvas(Modifier.padding(horizontal = 4.dp).size(10.dp)) {
                        val w = size.width
                        val p = Path().apply {
                            moveTo(w, 0f); lineTo(w * 0.55f, w); lineTo(w * 0.45f, w * 0.55f); lineTo(0f, w * 0.45f); close()
                        }
                        drawPath(p, Color.White.copy(alpha = alpha))
                    }
                } else {
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = alpha))
                    )
                }
            }
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onList),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(18.dp)) {
                val w = size.width
                listOf(0.2f, 0.5f, 0.8f).forEach { y ->
                    drawCircle(Color.White, w * 0.07f, Offset(w * 0.1f, w * y))
                    drawLine(Color.White, Offset(w * 0.3f, w * y), Offset(w, w * y), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                }
            }
        }
    }
}
