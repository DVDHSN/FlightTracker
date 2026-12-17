package com.example.ui.map

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material3.MaterialTheme
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.TrackPoint
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val MINI_SRC_RINGS = "mini-rings-src"
private const val MINI_SRC_TRAIL = "mini-trail-src"
private const val MINI_SRC_TRAIL_FWD = "mini-trail-fwd-src"
private const val MINI_SRC_AIRPORTS = "mini-airports-src"
private const val MINI_SRC_AIRCRAFT = "mini-aircraft-src"
private const val MINI_SRC_FOCUS = "mini-focus-src"

private const val MINI_LYR_RINGS = "mini-rings-lyr"
private const val MINI_LYR_TRAIL = "mini-trail-lyr"
private const val MINI_LYR_TRAIL_FWD = "mini-trail-fwd-lyr"
private const val MINI_LYR_AIRPORTS = "mini-airports-lyr"
private const val MINI_LYR_AIRCRAFT_DOTS = "mini-aircraft-dots-lyr"
private const val MINI_LYR_FOCUS = "mini-focus-lyr"
private const val MINI_IMG_FOCUS = "mini_plane_focus"
private const val MINI_IMG_SPEC_LOW = "mini_plane_spec_low"
private const val MINI_IMG_SPEC_MID = "mini_plane_spec_mid"

private data class MiniMapPayload(
    val ringsFc: FeatureCollection?,
    val apFc: FeatureCollection,
    val dotsFc: FeatureCollection,
    val focusFc: FeatureCollection,
    val pastFc: FeatureCollection?,
    val fwdFc: FeatureCollection?
)

/**
 * TextureView-backed MapLibre + OpenFreeMap mini-map for embedded cards, previews,
 * Saved Region thumbnails, Airport approach/runway previews, Aircraft snapshot headers,
 * and Flight Trail Playback.
 */
@Composable
fun MapLibreMiniMap(
    centerLat: Double,
    centerLon: Double,
    zoom: Float,
    modifier: Modifier = Modifier,
    focusAircraft: AircraftState? = null,
    nearbyAircraft: List<AircraftState> = emptyList(),
    focusAirport: Airport? = null,
    trailPoints: List<TrackPoint> = emptyList(),
    showRings: Boolean = true,
    ringRadiusNm: Double = 25.0,
    showTrail: Boolean = true,
    showLabel: Boolean = false,
    radarSpectrumEnabled: Boolean = false,
    terrain3dEnabled: Boolean = false,
    interactive: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val isDarkTheme = LocalIsDarkTheme.current

    remember { MapLibre.getInstance(context.applicationContext) }

    val mapView = remember {
        val options = MapLibreMapOptions.createFromAttributes(context)
            .textureMode(true)
        MapView(context, options).apply {
            onCreate(null)
        }
    }

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }
    var isDisposed by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            if (isDisposed) return@LifecycleEventObserver
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    Lifecycle.Event.ON_DESTROY -> {
                        isDisposed = true
                        loadedStyle = null
                        mapRef = null
                        mapView.onDestroy()
                    }
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isDisposed = true
            loadedStyle = null
            mapRef = null
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            if (isDisposed) return@getMapAsync
            mapRef = map
            map.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = false
                isScrollGesturesEnabled = interactive
                isZoomGesturesEnabled = interactive
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = interactive
                isDoubleTapGesturesEnabled = interactive
            }
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(centerLat, centerLon))
                .zoom(zoom.toDouble())
                .tilt(if (terrain3dEnabled) 40.0 else 0.0)
                .build()
        }
    }

    LaunchedEffect(mapRef, isDarkTheme) {
        if (isDisposed) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        loadedStyle = null
        val accentInt = if (isDarkTheme) 0xFFFF4D2E.toInt() else 0xFFE53E1A.toInt()
        val accentHex = if (isDarkTheme) "#FF4D2E" else "#E53E1A"
        val specLowInt = if (isDarkTheme) 0xFF38BDF8.toInt() else 0xFF0284C7.toInt()
        val specMidInt = if (isDarkTheme) 0xFFA78BFA.toInt() else 0xFF7C3AED.toInt()
        val primaryHex = if (isDarkTheme) "#FAFAFA" else "#0F172A"
        val haloHex = if (isDarkTheme) "#09090B" else "#F4F6F8"
        val contrastFillHex = if (isDarkTheme) "#09090B" else "#FFFFFF"
        val ringHex = if (isDarkTheme) "#2A2A32" else "#94A3B8"

        map.setStyle(Style.Builder().fromJson(OpenFreeMapStyle.styleJson(isDarkTheme))) { style ->
            if (isDisposed) return@setStyle
            style.addImage(MINI_IMG_FOCUS, SkyTraceSpriteCache.getPlaneBitmap(density.density, accentInt, selected = true))
            style.addImage(MINI_IMG_SPEC_LOW, SkyTraceSpriteCache.getPlaneBitmap(density.density, specLowInt, selected = true))
            style.addImage(MINI_IMG_SPEC_MID, SkyTraceSpriteCache.getPlaneBitmap(density.density, specMidInt, selected = true))

            style.addSource(GeoJsonSource(MINI_SRC_RINGS))
            style.addLayer(
                LineLayer(MINI_LYR_RINGS, MINI_SRC_RINGS).withProperties(
                    PropertyFactory.lineColor(ringHex),
                    PropertyFactory.lineWidth(1.0f),
                    PropertyFactory.lineDasharray(arrayOf(3f, 3f)),
                    PropertyFactory.lineOpacity(if (isDarkTheme) 0.85f else 0.55f)
                )
            )

            style.addSource(GeoJsonSource(MINI_SRC_AIRPORTS))
            style.addLayer(
                CircleLayer(MINI_LYR_AIRPORTS, MINI_SRC_AIRPORTS).withProperties(
                    PropertyFactory.circleRadius(4.2f),
                    PropertyFactory.circleColor(contrastFillHex),
                    PropertyFactory.circleStrokeColor(primaryHex),
                    PropertyFactory.circleStrokeWidth(1.4f)
                )
            )

            style.addSource(GeoJsonSource(MINI_SRC_TRAIL))
            style.addLayer(
                LineLayer(MINI_LYR_TRAIL, MINI_SRC_TRAIL).withProperties(
                    PropertyFactory.lineColor(accentHex),
                    PropertyFactory.lineWidth(2.0f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
                )
            )

            style.addSource(GeoJsonSource(MINI_SRC_TRAIL_FWD))
            style.addLayer(
                LineLayer(MINI_LYR_TRAIL_FWD, MINI_SRC_TRAIL_FWD).withProperties(
                    PropertyFactory.lineColor(accentHex),
                    PropertyFactory.lineWidth(1.3f),
                    PropertyFactory.lineOpacity(0.55f),
                    PropertyFactory.lineDasharray(arrayOf(3f, 3f))
                )
            )

            style.addSource(GeoJsonSource(MINI_SRC_AIRCRAFT))
            style.addLayer(
                CircleLayer(MINI_LYR_AIRCRAFT_DOTS, MINI_SRC_AIRCRAFT).withProperties(
                    PropertyFactory.circleRadius(3.2f),
                    PropertyFactory.circleColor(Expression.get("dotColor")),
                    PropertyFactory.circleStrokeColor(contrastFillHex),
                    PropertyFactory.circleStrokeWidth(1.0f)
                )
            )

            style.addSource(GeoJsonSource(MINI_SRC_FOCUS))
            style.addLayer(
                SymbolLayer(MINI_LYR_FOCUS, MINI_SRC_FOCUS).withProperties(
                    PropertyFactory.iconImage(Expression.get("icon")),
                    PropertyFactory.iconRotate(Expression.get("heading")),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true),
                    PropertyFactory.iconSize(0.95f),
                    PropertyFactory.textField(Expression.get("label")),
                    PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
                    PropertyFactory.textSize(10f),
                    PropertyFactory.textOffset(arrayOf(1.4f, 0f)),
                    PropertyFactory.textAnchor(Property.TEXT_ANCHOR_LEFT),
                    PropertyFactory.textColor(primaryHex),
                    PropertyFactory.textHaloColor(haloHex),
                    PropertyFactory.textHaloWidth(1.6f),
                    PropertyFactory.textAllowOverlap(true)
                )
            )
            if (!isDisposed) {
                loadedStyle = style
            }
        }
    }

    LaunchedEffect(mapRef, centerLat, centerLon, zoom, terrain3dEnabled) {
        if (isDisposed) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        runCatching {
            val targetPos = CameraPosition.Builder()
                .target(LatLng(centerLat, centerLon))
                .zoom(zoom.toDouble())
                .tilt(if (terrain3dEnabled) 40.0 else 0.0)
                .build()
            if (!interactive && trailPoints.size >= 2) {
                map.animateCamera(CameraUpdateFactory.newCameraPosition(targetPos), 360)
            } else {
                map.moveCamera(CameraUpdateFactory.newCameraPosition(targetPos))
            }
        }
    }

    LaunchedEffect(loadedStyle, terrain3dEnabled) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        runCatching {
            style.getLayer("buildings_3d")?.setProperties(
                PropertyFactory.visibility(if (terrain3dEnabled) Property.VISIBLE else Property.NONE)
            )
        }
    }

    LaunchedEffect(
        loadedStyle,
        centerLat,
        centerLon,
        focusAircraft,
        nearbyAircraft,
        focusAirport,
        trailPoints,
        showRings,
        ringRadiusNm,
        showTrail,
        showLabel,
        radarSpectrumEnabled,
        isDarkTheme
    ) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect

        val trailVisible = showTrail && (trailPoints.size >= 2 || focusAircraft?.trueTrackDeg != null)
        val primaryDotHex = if (isDarkTheme) "#FAFAFA" else "#0F172A"
        val accentDotHex = if (isDarkTheme) "#FF4D2E" else "#E53E1A"
        val specMidHex = if (isDarkTheme) "#A78BFA" else "#7C3AED"
        val specLowHex = if (isDarkTheme) "#38BDF8" else "#0284C7"

        val (ringsFc, apFc, dotsFc, focusFc, trailPastFc, trailFwdFc) = withContext(Dispatchers.Default) {
            val rFc = if (showRings) {
                val ringCenterLat = focusAirport?.latitude ?: focusAircraft?.latitude ?: centerLat
                val ringCenterLon = focusAirport?.longitude ?: focusAircraft?.longitude ?: centerLon
                val rings = listOf(ringRadiusNm * 0.5, ringRadiusNm).map { nm ->
                    Feature.fromGeometry(LineString.fromLngLats(buildCirclePoints(ringCenterLat, ringCenterLon, nm, steps = 48)))
                }
                FeatureCollection.fromFeatures(rings)
            } else null

            val apFeatures = focusAirport?.let {
                listOf(Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)))
            }.orEmpty()

            val dotFeatures = nearbyAircraft.take(50).mapIndexed { idx, ac ->
                val alt = ac.effectiveAltitudeMeters ?: 0.0
                val dotColor = when {
                    ac.isEmergencySquawk -> accentDotHex
                    radarSpectrumEnabled && alt > 8500 -> primaryDotHex
                    radarSpectrumEnabled && alt > 3000 -> specMidHex
                    radarSpectrumEnabled -> specLowHex
                    idx == 0 && focusAircraft == null -> accentDotHex
                    else -> primaryDotHex
                }
                Feature.fromGeometry(Point.fromLngLat(ac.longitude, ac.latitude)).apply {
                    addStringProperty("dotColor", dotColor)
                }
            }

            val focusFeatures = focusAircraft?.let { ac ->
                val alt = ac.effectiveAltitudeMeters ?: 0.0
                val icon = when {
                    !radarSpectrumEnabled -> MINI_IMG_FOCUS
                    alt > 8500.0 -> MINI_IMG_FOCUS
                    alt > 3000.0 -> MINI_IMG_SPEC_MID
                    else -> MINI_IMG_SPEC_LOW
                }
                listOf(
                    Feature.fromGeometry(Point.fromLngLat(ac.longitude, ac.latitude)).apply {
                        addStringProperty("icon", icon)
                        addNumberProperty("heading", ac.trueTrackDeg ?: 0.0)
                        addStringProperty("label", if (showLabel) ac.displayCallsign else "")
                    }
                )
            }.orEmpty()

            var pastFc: FeatureCollection? = null
            var fwdFc: FeatureCollection? = null
            if (trailVisible) {
                val pastPts = ArrayList<Point>(minOf(100, trailPoints.size) + 2)
                if (trailPoints.size >= 2) {
                    val step = (trailPoints.size / 90).coerceAtLeast(1)
                    var i = 0
                    while (i < trailPoints.size) {
                        val tp = trailPoints[i]
                        pastPts.add(Point.fromLngLat(tp.longitude, tp.latitude))
                        i += step
                    }
                    if (step > 1) {
                        val lastTp = trailPoints.last()
                        pastPts.add(Point.fromLngLat(lastTp.longitude, lastTp.latitude))
                    }
                    if (focusAircraft != null) {
                        pastPts.add(Point.fromLngLat(focusAircraft.longitude, focusAircraft.latitude))
                    }
                } else if (focusAircraft?.trueTrackDeg != null) {
                    val back = destinationPoint(
                        focusAircraft.latitude,
                        focusAircraft.longitude,
                        (focusAircraft.trueTrackDeg + 180.0) % 360.0,
                        22.0
                    )
                    pastPts.add(Point.fromLngLat(back.lon, back.lat))
                    pastPts.add(Point.fromLngLat(focusAircraft.longitude, focusAircraft.latitude))
                }
                pastFc = if (pastPts.size >= 2) {
                    FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(LineString.fromLngLats(pastPts))))
                } else FeatureCollection.fromFeatures(emptyList())

                val fwdList = if (focusAircraft != null && focusAircraft.trueTrackDeg != null && !focusAircraft.onGround) {
                    val fwd = destinationPoint(focusAircraft.latitude, focusAircraft.longitude, focusAircraft.trueTrackDeg, 26.0)
                    listOf(
                        Feature.fromGeometry(
                            LineString.fromLngLats(
                                listOf(
                                    Point.fromLngLat(focusAircraft.longitude, focusAircraft.latitude),
                                    Point.fromLngLat(fwd.lon, fwd.lat)
                                )
                            )
                        )
                    )
                } else emptyList()
                fwdFc = FeatureCollection.fromFeatures(fwdList)
            }

            MiniMapPayload(
                ringsFc = rFc,
                apFc = FeatureCollection.fromFeatures(apFeatures),
                dotsFc = FeatureCollection.fromFeatures(dotFeatures),
                focusFc = FeatureCollection.fromFeatures(focusFeatures),
                pastFc = pastFc,
                fwdFc = fwdFc
            )
        }

        if (isDisposed) return@LaunchedEffect
        runCatching {
            style.getLayer(MINI_LYR_RINGS)?.setProperties(
                PropertyFactory.visibility(if (showRings) Property.VISIBLE else Property.NONE)
            )
            ringsFc?.let { style.getSourceAs<GeoJsonSource>(MINI_SRC_RINGS)?.setGeoJson(it) }
            style.getSourceAs<GeoJsonSource>(MINI_SRC_AIRPORTS)?.setGeoJson(apFc)
            style.getSourceAs<GeoJsonSource>(MINI_SRC_AIRCRAFT)?.setGeoJson(dotsFc)
            style.getSourceAs<GeoJsonSource>(MINI_SRC_FOCUS)?.setGeoJson(focusFc)

            style.getLayer(MINI_LYR_TRAIL)?.setProperties(
                PropertyFactory.visibility(if (trailVisible) Property.VISIBLE else Property.NONE)
            )
            style.getLayer(MINI_LYR_TRAIL_FWD)?.setProperties(
                PropertyFactory.visibility(if (trailVisible) Property.VISIBLE else Property.NONE)
            )
            trailPastFc?.let { style.getSourceAs<GeoJsonSource>(MINI_SRC_TRAIL)?.setGeoJson(it) }
            trailFwdFc?.let { style.getSourceAs<GeoJsonSource>(MINI_SRC_TRAIL_FWD)?.setGeoJson(it) }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier.background(MaterialTheme.colorScheme.background)
    )
}
