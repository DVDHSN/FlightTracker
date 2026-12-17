package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.local.CachedAircraftEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.SkyTraceDatabase
import com.example.data.remote.OpenSkyApiService
import com.example.data.remote.OpenSkyParser
import com.example.domain.model.AircraftState
import com.example.domain.model.UnitFormatters
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class SkyTraceGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            val db = SkyTraceDatabase.getInstance(context)
            val prefs = PreferencesRepository(context).preferencesFlow.first()
            val cached = db.cachedAircraftDao().getCachedAircraftOnce().map { it.toDomain() }
            val savedCount = db.savedDao().getSavedAircraft().first().size
            val airborne = cached.filter { !it.onGround }
            val featured = airborne.firstOrNull() ?: cached.firstOrNull()
            WidgetSnapshot(
                totalCount = cached.size,
                airborneCount = airborne.size,
                savedCount = savedCount,
                featured = featured,
                preferences = prefs
            )
        }

        provideContent {
            SkyTraceWidgetContent(snapshot)
        }
    }
}

private data class WidgetSnapshot(
    val totalCount: Int,
    val airborneCount: Int,
    val savedCount: Int,
    val featured: AircraftState?,
    val preferences: UserPreferences
)

@Composable
private fun SkyTraceWidgetContent(snapshot: WidgetSnapshot) {
    val bgObsidian = ColorProvider(Color(0xFF09090B))
    val cardSurface = ColorProvider(Color(0xFF16161A))
    val white = ColorProvider(Color(0xFFFAFAFA))
    val zinc = ColorProvider(Color(0xFFA1A1AA))
    val orange = ColorProvider(Color(0xFFFF4D2E))

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgObsidian)
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Top
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FLIGHTTRACKER RADAR",
                style = TextStyle(
                    color = zinc,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .background(cardSurface)
                    .cornerRadius(999.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .clickable(actionRunCallback<RefreshWidgetAction>())
            ) {
                Text(
                    text = if (snapshot.totalCount > 0) "${snapshot.airborneCount} LIVE · ↻" else "SYNC ↻",
                    style = TextStyle(
                        color = orange,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        val ac = snapshot.featured
        if (ac != null) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(cardSurface)
                    .cornerRadius(12.dp)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ac.displayCallsign,
                        style = TextStyle(
                            color = white,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = ac.originCountry,
                        style = TextStyle(
                            color = zinc,
                            fontSize = 11.sp
                        )
                    )
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "${UnitFormatters.formatAltitude(ac.effectiveAltitudeMeters, snapshot.preferences.altitudeUnit, ac.onGround)} · " +
                        "${UnitFormatters.formatSpeed(ac.velocityMps, snapshot.preferences.speedUnit)} · " +
                        UnitFormatters.formatHeadingShort(ac.trueTrackDeg),
                    style = TextStyle(
                        color = zinc,
                        fontSize = 11.sp
                    )
                )
            }
        } else {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(cardSurface)
                    .cornerRadius(12.dp)
                    .padding(12.dp)
            ) {
                Text(
                    text = "Tap to open live radar · ${snapshot.savedCount} saved",
                    style = TextStyle(color = zinc, fontSize = 12.sp)
                )
            }
        }
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        withContext(Dispatchers.IO) {
            runCatching {
                val db = SkyTraceDatabase.getInstance(context)
                val resp = OpenSkyApiService.create().getStates(48.0, -4.0, 54.5, 4.5)
                if (resp.isSuccessful) {
                    val now = System.currentTimeMillis()
                    val parsed = OpenSkyParser.parseStatesResponse(resp.body()?.string().orEmpty()).take(150)
                    if (parsed.isNotEmpty()) {
                        db.cachedAircraftDao().upsertAll(parsed.map { CachedAircraftEntity.fromDomain(it, now) })
                    }
                }
            }
        }
        SkyTraceGlanceWidget().update(context, glanceId)
    }
}

class SkyTraceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SkyTraceGlanceWidget()
}

suspend fun updateAllSkyTraceWidgets(context: Context) {
    runCatching {
        val manager = GlanceAppWidgetManager(context)
        val ids = manager.getGlanceIds(SkyTraceGlanceWidget::class.java)
        val widget = SkyTraceGlanceWidget()
        ids.forEach { widget.update(context, it) }
    }
}
