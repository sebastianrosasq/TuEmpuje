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

class SavedOpportunitiesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val total = withContext(Dispatchers.IO) { SavedDatabase.get(context).saved().countAll() }
        provideContent { SavedOpportunitiesContent(total) }
    }
}

@Composable
private fun SavedOpportunitiesContent(total: Int) {
    Column(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFF12352F))).padding(16.dp).clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.Start,
    ) {
        Text("TUEMPUJE", style = TextStyle(fontWeight = FontWeight.Bold))
        Text(if (total == 1) "1 oportunidad guardada" else "$total oportunidades guardadas")
        Text("Toca para continuar explorando")
    }
}

class SavedOpportunitiesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SavedOpportunitiesWidget()
}
