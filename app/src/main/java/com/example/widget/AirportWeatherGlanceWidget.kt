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
import com.example.data.local.AirportSeedData
import com.example.data.local.MetarCacheEntity
import com.example.data.local.SkyTraceDatabase
import com.example.data.remote.AviationEnrichmentApi
import com.example.data.remote.AviationParsers
import com.example.domain.model.Airport
import com.example.domain.model.MetarReport
import com.example.domain.model.RunwayWindResult
import com.example.domain.model.UnitFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class AirportWeatherGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            val db = SkyTraceDatabase.getInstance(context)
            val savedAirports = db.savedDao().getSavedAirports().first()
            val allAirports = db.airportDao().getAllAirports().first().map { it.toDomain() }
                .ifEmpty { AirportSeedData.worldwideAirports.map { it.toDomain() } }

            val targetCode = savedAirports.firstOrNull()?.iata
            val airport = allAirports.firstOrNull {
                targetCode != null && (it.displayCode == targetCode || it.iata == targetCode || it.icao == targetCode)
            }
                ?: allAirports.firstOrNull { it.icao == "EGLL" }
                ?: allAirports.first()

            val metar = db.metarDao().getByIcao(airport.icao.uppercase())?.toDomain()
            val runwayWind = UnitFormatters.computeRunwayWind(
                airport.runwayHeadingDeg,
                metar?.windDirDeg,
                metar?.windSpeedKt
            )

            val cached = db.cachedAircraftDao().getCachedAircraftOnce().map { it.toDomain() }
            val nearbyAirborne = cached.count { ac ->
                !ac.onGround && UnitFormatters.distanceNauticalMiles(
                    airport.latitude,
                    airport.longitude,
                    ac.latitude,
                    ac.longitude
                ) <= 30.0
            }

            AirportWidgetSnapshot(
                airport = airport,
                metar = metar,
                runwayWind = runwayWind,
                nearbyAirborneCount = nearbyAirborne
            )
        }

        provideContent {
            AirportWeatherWidgetContent(snapshot)
        }
    }
}

private data class AirportWidgetSnapshot(
    val airport: Airport,
    val metar: MetarReport?,
    val runwayWind: RunwayWindResult?,
    val nearbyAirborneCount: Int
)

@Composable
private fun AirportWeatherWidgetContent(snapshot: AirportWidgetSnapshot) {
    val bgObsidian = ColorProvider(Color(0xFF09090B))
    val cardSurface = ColorProvider(Color(0xFF16161A))
    val white = ColorProvider(Color(0xFFFAFAFA))
    val zinc = ColorProvider(Color(0xFFA1A1AA))
    val orange = ColorProvider(Color(0xFFFF4D2E))

    val cat = snapshot.metar?.flightCategory?.uppercase() ?: "METAR"
    val catColor = when (cat) {
        "VFR" -> ColorProvider(Color(0xFF34D399))
        "MVFR" -> ColorProvider(Color(0xFF38BDF8))
        "IFR" -> ColorProvider(Color(0xFFFBBF24))
        "LIFR" -> ColorProvider(Color(0xFFFF4D2E))
        else -> zinc
    }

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
                text = if (snapshot.airport.iata.isNotBlank()) "${snapshot.airport.icao} · ${snapshot.airport.iata}" else snapshot.airport.icao,
                style = TextStyle(
                    color = white,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .background(cardSurface)
                    .cornerRadius(999.dp)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = cat,
                    style = TextStyle(
                        color = catColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .background(cardSurface)
                    .cornerRadius(999.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .clickable(actionRunCallback<RefreshAirportWidgetAction>())
            ) {
                Text(
                    text = "↻",
                    style = TextStyle(
                        color = orange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        val metar = snapshot.metar
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(cardSurface)
                .cornerRadius(12.dp)
                .padding(10.dp)
        ) {
            if (metar != null) {
                val windText = buildString {
                    val dir = metar.windDirDeg?.let { "%03d°".format(it) } ?: "VRB"
                    val spd = metar.windSpeedKt?.let { "$it kt" } ?: "—"
                    append("Wind $dir $spd")
                    snapshot.runwayWind?.let { rw ->
                        val side = if (rw.crosswindSide.isNotEmpty()) " ${rw.crosswindSide}" else ""
                        append(" · ${rw.runwayIdent} XW ${rw.crosswindKt}kt$side")
                    }
                }
                Text(
                    text = windText,
                    style = TextStyle(color = white, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                val temp = metar.tempC?.let { "${it.roundToInt()}°C" } ?: "—"
                val qnh = metar.altimeterHpa?.let { "${it.roundToInt()} hPa" } ?: "—"
                val vis = metar.visibilityStr?.let { "${it}SM" } ?: "—"
                Text(
                    text = "$temp · $qnh · Vis $vis · ${snapshot.nearbyAirborneCount} airborne",
                    style = TextStyle(color = zinc, fontSize = 10.sp)
                )
            } else {
                Text(
                    text = "${snapshot.airport.city} · ${snapshot.nearbyAirborneCount} nearby airborne",
                    style = TextStyle(color = white, fontSize = 11.sp)
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Text(
                    text = "Tap ↻ to load live METAR weather",
                    style = TextStyle(color = zinc, fontSize = 10.sp)
                )
            }
        }
    }
}

class RefreshAirportWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        withContext(Dispatchers.IO) {
            runCatching {
                val db = SkyTraceDatabase.getInstance(context)
                val savedAirports = db.savedDao().getSavedAirports().first()
                val allAirports = db.airportDao().getAllAirports().first().map { it.toDomain() }
                    .ifEmpty { AirportSeedData.worldwideAirports.map { it.toDomain() } }
                val targetCode = savedAirports.firstOrNull()?.iata
                val airport = allAirports.firstOrNull {
                    targetCode != null && (it.displayCode == targetCode || it.iata == targetCode || it.icao == targetCode)
                }
                    ?: allAirports.firstOrNull { it.icao == "EGLL" }
                    ?: allAirports.first()

                val resp = AviationEnrichmentApi.create().getMetar(airport.icao)
                if (resp.isSuccessful) {
                    val parsed = AviationParsers.parseMetarResponse(resp.body()?.string().orEmpty())
                    parsed.firstOrNull()?.let { report ->
                        db.metarDao().upsert(MetarCacheEntity.fromDomain(report.copy(fetchedAtMillis = System.currentTimeMillis())))
                    }
                }
            }
        }
        AirportWeatherGlanceWidget().update(context, glanceId)
    }
}

class AirportWeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AirportWeatherGlanceWidget()
}

suspend fun updateAllAirportWidgets(context: Context) {
    runCatching {
        val manager = GlanceAppWidgetManager(context)
        val ids = manager.getGlanceIds(AirportWeatherGlanceWidget::class.java)
        val widget = AirportWeatherGlanceWidget()
        ids.forEach { widget.update(context, it) }
    }
}
