package pe.tuempuje.app.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.unit.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pe.tuempuje.app.MainActivity
import pe.tuempuje.app.data.SavedDatabase
import pe.tuempuje.app.data.SavedOpportunity
import androidx.glance.layout.Spacer
import androidx.glance.layout.height

class SavedOpportunitiesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (total, latest) = withContext(Dispatchers.IO) {
            val dao = SavedDatabase.get(context).saved()
            dao.countAll() to dao.latest(3)
        }
        provideContent { SavedOpportunitiesContent(total, latest) }
    }
}

private val Cream = ColorProvider(Color(0xFFF2F6FA))
private val Mint = ColorProvider(Color(0xFF8AD5C9))

/** Muestra las últimas guardadas con su pago: el widget sirve para retomar una decisión, no solo para contar. */
@Composable
private fun SavedOpportunitiesContent(total: Int, latest: List<SavedOpportunity>) {
    Column(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFF12352F))).padding(16.dp).clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.Top,
        horizontalAlignment = Alignment.Horizontal.Start,
    ) {
        Text("TUEMPUJE · GUARDADAS", style = TextStyle(fontWeight = FontWeight.Bold, color = Mint))
        if (latest.isEmpty()) {
            Text("Guarda oportunidades para retomarlas desde aquí", style = TextStyle(color = Cream))
        } else {
            latest.forEach { item ->
                Spacer(GlanceModifier.height(8.dp))
                Text(item.title, maxLines = 1, style = TextStyle(fontWeight = FontWeight.Bold, color = Cream))
                Text(listOf(item.pay, item.location).filter { it.isNotBlank() }.joinToString(" · "), maxLines = 1, style = TextStyle(color = Mint))
            }
            if (total > latest.size) {
                Spacer(GlanceModifier.height(8.dp))
                Text("y ${total - latest.size} más · toca para verlas", style = TextStyle(color = Cream))
            }
        }
    }
}

class SavedOpportunitiesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SavedOpportunitiesWidget()
}
