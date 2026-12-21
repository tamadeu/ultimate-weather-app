package dev.tamadeu.clima.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.tamadeu.clima.MainActivity
import dev.tamadeu.clima.ui.Kind
import dev.tamadeu.clima.ui.deg
import dev.tamadeu.clima.ui.kindOf
import dev.tamadeu.clima.ui.sky

class ClimaWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 48.dp),   // 2x1
            DpSize(110.dp, 110.dp),  // 2x2
            DpSize(250.dp, 48.dp),   // 4x1
            DpSize(250.dp, 110.dp),  // 4x2
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content(WidgetData.read(LocalContext.current)) }
    }
}

/** Um receiver por tamanho, pra aparecerem 4 opções separadas na lista de widgets. */
open class ClimaReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClimaWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RefreshWorker.schedule(context)
    }
}

class Widget2x1 : ClimaReceiver()
class Widget2x2 : ClimaReceiver()
class Widget4x1 : ClimaReceiver()
class Widget4x2 : ClimaReceiver()

private fun white(size: Int, weight: FontWeight = FontWeight.Normal, alpha: Float = 1f, align: TextAlign = TextAlign.Start) =
    TextStyle(
        color = ColorProvider(Color.White.copy(alpha = alpha)),
        fontSize = size.sp,
        fontWeight = weight,
        textAlign = align,
    )

@Composable
private fun Content(s: Snap?) {
    val size = LocalSize.current
    val wide = size.width >= 240.dp
    val tall = size.height >= 100.dp
    val (top, bottom) = if (s == null) sky(Kind.PARTLY, true) else sky(kindOf(s.code), s.day)

    Box(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(28.dp)
            .background(ImageProvider(gradientBitmap(top, bottom)))
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        when {
            s == null -> Text("Abra o Clima para carregar a previsão", style = white(13), maxLines = 2)
            wide && tall -> Large(s)
            wide -> Wide(s)
            tall -> Square(s)
            else -> Small(s)
        }
    }
}

@Composable
private fun Icon(code: Int, day: Boolean, dp: Int) {
    Image(ImageProvider(iconBitmap(code, day)), contentDescription = null, modifier = GlanceModifier.size(dp.dp))
}

@Composable
private fun PlaceLine(s: Snap) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(ImageProvider(pinBitmap()), contentDescription = null, modifier = GlanceModifier.size(13.dp))
        Spacer(GlanceModifier.width(3.dp))
        Text(s.place.name, style = white(13, alpha = 0.9f), maxLines = 1)
    }
}

/** 2x1: ícone, temperatura e local. */
@Composable
private fun Small(s: Snap) {
    Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Icon(s.code, s.day, 44)
        Spacer(GlanceModifier.width(8.dp))
        Column {
            Text(deg(s.temp), style = white(24, FontWeight.Bold), maxLines = 1)
            PlaceLine(s)
        }
    }
}

/** 2x2: ícone no canto, temperatura, resumo e local. */
@Composable
private fun Square(s: Snap) {
    Column(GlanceModifier.fillMaxSize().padding(vertical = 4.dp)) {
        Row(GlanceModifier.fillMaxWidth()) {
            Spacer(GlanceModifier.defaultWeight())
            Icon(s.code, s.day, 52)
        }
        Spacer(GlanceModifier.defaultWeight())
        Text(deg(s.temp), style = white(32, FontWeight.Bold), maxLines = 1)
        Text(s.summary, style = white(13), maxLines = 2)
        PlaceLine(s)
    }
}

/** 4x1: ícone, temperatura e local à esquerda, resumo à direita. */
@Composable
private fun Wide(s: Snap) {
    Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Icon(s.code, s.day, 48)
        Spacer(GlanceModifier.width(10.dp))
        Column {
            Text(deg(s.temp), style = white(26, FontWeight.Bold), maxLines = 1)
            PlaceLine(s)
        }
        Text(
            s.summary,
            modifier = GlanceModifier.defaultWeight().padding(start = 12.dp),
            style = white(14, align = TextAlign.End),
            maxLines = 2,
        )
    }
}

/** 4x2: o 2x2 à esquerda e os próximos 4 dias à direita. */
@Composable
private fun Large(s: Snap) {
    Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Column(GlanceModifier.defaultWeight().fillMaxHeight().padding(vertical = 4.dp)) {
            Row(GlanceModifier.fillMaxWidth()) {
                Spacer(GlanceModifier.defaultWeight())
                Icon(s.code, s.day, 52)
            }
            Spacer(GlanceModifier.defaultWeight())
            Text(deg(s.temp), style = white(32, FontWeight.Bold), maxLines = 1)
            Text(s.summary, style = white(13), maxLines = 2)
            PlaceLine(s)
        }
        Spacer(GlanceModifier.width(14.dp))
        Column(GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            s.days.forEach { d ->
                Row(
                    GlanceModifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(d.name, modifier = GlanceModifier.defaultWeight(), style = white(14, alpha = 0.8f), maxLines = 1)
                    Icon(d.code, true, 22)
                    Text(deg(d.max), modifier = GlanceModifier.width(38.dp), style = white(14, FontWeight.Medium, align = TextAlign.End), maxLines = 1)
                    Text(deg(d.min), modifier = GlanceModifier.width(34.dp), style = white(14, alpha = 0.7f, align = TextAlign.End), maxLines = 1)
                }
            }
        }
    }
}
