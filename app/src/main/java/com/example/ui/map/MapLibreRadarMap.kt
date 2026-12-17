package com.example.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Gravity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material3.MaterialTheme
import com.example.data.repository.BoundingBox
import com.example.domain.model.AircraftState
import com.example.domain.model.Airport
import com.example.domain.model.FlightRoute
import com.example.domain.model.TrackPoint
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class CameraCommand(
    val id: Long,
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Float,
    val bearing: Double? = null,
    val tilt: Double? = null
)

private const val SRC_RINGS = "skytrace-rings-src"
private const val SRC_WATCH_RING = "skytrace-watch-ring-src"
private const val SRC_AIRPORTS = "skytrace-airports-src"
private const val SRC_ROUTE_ARC = "skytrace-route-arc-src"
private const val SRC_ROUTE_ENDPOINTS = "skytrace-route-endpoints-src"
private const val SRC_TRAIL_PAST = "skytrace-trail-past-src"
private const val SRC_TRAIL_FWD = "skytrace-trail-fwd-src"
private const val SRC_MEASURE = "skytrace-measure-src"
private const val SRC_MEASURE_PTS = "skytrace-measure-pts-src"
private const val SRC_AIRCRAFT = "skytrace-aircraft-src"
private const val SRC_AIRCRAFT_UNCLUSTERED = "skytrace-aircraft-raw-src"
private const val SRC_SELECTED = "skytrace-selected-src"

private const val LYR_RINGS = "skytrace-rings-lyr"
private const val LYR_WATCH_RING = "skytrace-watch-ring-lyr"
private const val LYR_AIRPORTS_CIRCLE = "skytrace-airports-circle-lyr"
private const val LYR_AIRPORTS_LABEL = "skytrace-airports-label-lyr"
private const val LYR_ROUTE_ARC = "skytrace-route-arc-lyr"
private const val LYR_ROUTE_ENDPOINTS = "skytrace-route-endpoints-lyr"
private const val LYR_ROUTE_ENDPOINT_LABELS = "skytrace-route-endpoint-labels-lyr"
private const val LYR_TRAIL_PAST = "skytrace-trail-past-lyr"
private const val LYR_TRAIL_FWD = "skytrace-trail-fwd-lyr"
private const val LYR_MEASURE_LINE = "skytrace-measure-line-lyr"
private const val LYR_MEASURE_PTS = "skytrace-measure-pts-lyr"
private const val LYR_CLUSTERS_CIRCLE = "skytrace-clusters-circle-lyr"
private const val LYR_CLUSTERS_COUNT = "skytrace-clusters-count-lyr"
private const val LYR_AIRCRAFT_SYMBOL = "skytrace-aircraft-symbol-lyr"
private const val LYR_AIRCRAFT_LABEL = "skytrace-aircraft-label-lyr"
private const val LYR_AIRCRAFT_RAW_SYMBOL = "skytrace-aircraft-raw-symbol-lyr"
private const val LYR_AIRCRAFT_RAW_LABEL = "skytrace-aircraft-raw-label-lyr"
private const val LYR_SELECTED = "skytrace-selected-lyr"

private const val IMG_PLANE_WHITE = "plane_white"
private const val IMG_PLANE_SILVER = "plane_silver"
private const val IMG_PLANE_ZINC = "plane_zinc"
private const val IMG_PLANE_GROUND = "plane_ground"
private const val IMG_PLANE_SELECTED = "plane_selected"
private const val IMG_PLANE_SPEC_LOW = "plane_spec_low"
private const val IMG_PLANE_SPEC_MID = "plane_spec_mid"
private const val IMG_PLANE_SPEC_HIGH = "plane_spec_high"
private const val IMG_PLANE_ALERT = "plane_alert"

@Composable
fun MapLibreRadarMap(
    initialCamera: MapCameraState,
    cameraCommand: CameraCommand?,
    aircraftList: List<AircraftState>,
    airports: List<Airport>,
    selectedAircraft: AircraftState?,
    selectedTrack: List<TrackPoint>,
    selectedRoute: FlightRoute? = null,
    showFlightTrails: Boolean,
    showDistanceRings: Boolean,
    showFlightLabels: Boolean,
    aircraftClusteringEnabled: Boolean = true,
    radarSpectrumEnabled: Boolean,
    terrain3dEnabled: Boolean,
    overheadWatchEnabled: Boolean,
    overheadWatchRadiusNm: Int,
    measureMode: Boolean,
    measurePoints: List<LatLon>,
    ringCenter: LatLon,
    onCameraIdle: (lat: Double, lon: Double, zoom: Float, bearing: Double, bounds: BoundingBox) -> Unit,
    onUserPanGesture: () -> Unit,
    onSelectAircraftIcao: (String?) -> Unit,
    onSelectAirportIata: (String) -> Unit,
    onZoomIntoCluster: (Double, Double, Double) -> Unit,
    onAddMeasurePoint: (LatLon) -> Unit,
    isInPipMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val isDarkTheme = LocalIsDarkTheme.current

    remember { MapLibre.getInstance(context.applicationContext) }

    val currentSelected by rememberUpdatedState(selectedAircraft)
    val currentMeasureMode by rememberUpdatedState(measureMode)
    val currentOnCameraIdle by rememberUpdatedState(onCameraIdle)
    val currentOnUserPan by rememberUpdatedState(onUserPanGesture)
    val currentOnSelectIcao by rememberUpdatedState(onSelectAircraftIcao)
    val currentOnSelectAirport by rememberUpdatedState(onSelectAirportIata)
    val currentOnZoomCluster by rememberUpdatedState(onZoomIntoCluster)
    val currentOnAddMeasurePoint by rememberUpdatedState(onAddMeasurePoint)

    val mapView = remember {
        MapView(context).apply {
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

    // Initialize MapLibreMap + OpenFreeMap Dark Radar Style once
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            mapRef = map
            map.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = !isInPipMode
                attributionGravity = Gravity.TOP or Gravity.END
                setAttributionMargins(
                    0,
                    with(density) { 126.dp.roundToPx() },
                    with(density) { 16.dp.roundToPx() },
                    0
                )
                setAttributionTintColor(0xFF71717A.toInt())
                isTiltGesturesEnabled = true
                isRotateGesturesEnabled = true
            }
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(initialCamera.centerLat, initialCamera.centerLon))
                .zoom(initialCamera.zoom.toDouble())
                .tilt(if (terrain3dEnabled) 42.0 else 0.0)
                .build()

            map.addOnCameraMoveStartedListener { reason ->
                if (!isDisposed && reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    currentOnUserPan()
                }
            }

            map.addOnCameraIdleListener {
                if (isDisposed) return@addOnCameraIdleListener
                runCatching {
                    val pos = map.cameraPosition
                    val target = pos.target ?: return@runCatching
                    val region = map.projection.visibleRegion.latLngBounds
                    val bounds = BoundingBox(
                        laMin = region.latitudeSouth,
                        loMin = region.longitudeWest,
                        laMax = region.latitudeNorth,
                        loMax = region.longitudeEast
                    )
                    currentOnCameraIdle(target.latitude, target.longitude, pos.zoom.toFloat(), pos.bearing, bounds)
                }
            }

            map.addOnMapLongClickListener { latLng ->
                currentOnAddMeasurePoint(LatLon(latLng.latitude, latLng.longitude))
                true
            }

            val hitHalfPx = with(density) { 26.dp.toPx() }
            map.addOnMapClickListener { latLng ->
                if (currentMeasureMode) {
                    currentOnAddMeasurePoint(LatLon(latLng.latitude, latLng.longitude))
                    return@addOnMapClickListener true
                }

                val pt = map.projection.toScreenLocation(latLng)
                val box = RectF(pt.x - hitHalfPx, pt.y - hitHalfPx, pt.x + hitHalfPx, pt.y + hitHalfPx)

                // 1. Selected aircraft
                val selectedHits = map.queryRenderedFeatures(box, LYR_SELECTED)
                if (selectedHits.isNotEmpty()) {
                    val icao = selectedHits.first().getStringProperty("icao24")
                    if (!icao.isNullOrEmpty()) {
                        currentOnSelectIcao(icao)
                        return@addOnMapClickListener true
                    }
                }

                // 2. Aircraft (clustered individual or unclustered raw layer)
                val acHits = map.queryRenderedFeatures(box, LYR_AIRCRAFT_SYMBOL, LYR_AIRCRAFT_RAW_SYMBOL)
                if (acHits.isNotEmpty()) {
                    val icao = acHits.first().getStringProperty("icao24")
                    if (!icao.isNullOrEmpty()) {
                        currentOnSelectIcao(icao)
                        return@addOnMapClickListener true
                    }
                }

                // 3. Airport markers & labels
                val airportHits = map.queryRenderedFeatures(box, LYR_AIRPORTS_CIRCLE, LYR_AIRPORTS_LABEL)
                if (airportHits.isNotEmpty()) {
                    val hit = airportHits.first()
                    val code = hit.getStringProperty("code")?.takeIf { it.isNotEmpty() }
                        ?: hit.getStringProperty("iata")
                    if (!code.isNullOrEmpty()) {
                        currentOnSelectAirport(code)
                        return@addOnMapClickListener true
                    }
                }

                // 4. Cluster bubble -> zoom in
                val clusterHits = map.queryRenderedFeatures(box, LYR_CLUSTERS_CIRCLE)
                if (clusterHits.isNotEmpty()) {
                    val geom = clusterHits.first().geometry() as? Point
                    if (geom != null) {
                        val nextZoom = (map.cameraPosition.zoom + 2.0).coerceAtMost(9.0)
                        currentOnZoomCluster(geom.latitude(), geom.longitude(), nextZoom)
                        return@addOnMapClickListener true
                    }
                }

                if (currentSelected != null) {
                    currentOnSelectIcao(null)
                }
                true
            }
        }
    }

    // Load and reload MapLibre style & overlay layers whenever dark/light theme changes
    LaunchedEffect(mapRef, isDarkTheme) {
        if (isDisposed) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        loadedStyle = null
        runCatching {
            map.uiSettings.setAttributionTintColor(
                if (isDarkTheme) 0xFF71717A.toInt() else 0xFF64748B.toInt()
            )
            map.setStyle(Style.Builder().fromJson(OpenFreeMapStyle.styleJson(isDarkTheme))) { style ->
                if (!isDisposed) {
                    setupSkyTraceOverlayLayers(style, density.density, isDarkTheme)
                    loadedStyle = style
                }
            }
        }
    }

    // Sync attribution visibility when entering/exiting Picture-in-Picture mode
    LaunchedEffect(mapRef, isInPipMode) {
        if (isDisposed) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        runCatching {
            map.uiSettings.isAttributionEnabled = !isInPipMode
        }
    }

    // Apply programmatic camera commands (zoom +/-, recenter, follow, track-up bearing, 3D tilt)
    LaunchedEffect(mapRef, cameraCommand?.id) {
        if (isDisposed) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        val cmd = cameraCommand ?: return@LaunchedEffect
        runCatching {
            val builder = CameraPosition.Builder(map.cameraPosition)
                .target(LatLng(cmd.centerLat, cmd.centerLon))
                .zoom(cmd.zoom.toDouble())
            cmd.bearing?.let { builder.bearing(it) }
            cmd.tilt?.let { builder.tilt(it) }
            map.animateCamera(CameraUpdateFactory.newCameraPosition(builder.build()), 420)
        }
    }

    // Update 3D Buildings & Tilt perspective
    LaunchedEffect(mapRef, loadedStyle, terrain3dEnabled) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        runCatching {
            style.getLayer("buildings_3d")?.setProperties(
                PropertyFactory.visibility(if (terrain3dEnabled) Property.VISIBLE else Property.NONE)
            )
            val map = mapRef ?: return@runCatching
            val currentTilt = map.cameraPosition.tilt
            val targetTilt = if (terrain3dEnabled) 42.0 else 0.0
            if (kotlin.math.abs(currentTilt - targetTilt) > 2.0) {
                val pos = CameraPosition.Builder(map.cameraPosition).tilt(targetTilt).build()
                map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 450)
            }
        }
    }

    // Update Aircraft GeoJSON Sources on Default dispatcher (switching cleanly between clustered & raw sources)
    LaunchedEffect(loadedStyle, aircraftList, selectedAircraft, radarSpectrumEnabled, aircraftClusteringEnabled) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        val selectedId = selectedAircraft?.icao24

        val (unclusteredFc, selectedFc) = withContext(Dispatchers.Default) {
            val unclusteredFeatures = ArrayList<Feature>(aircraftList.size)
            val selectedFeatures = ArrayList<Feature>(1)

            for (i in aircraftList.indices) {
                val ac = aircraftList[i]
                val pt = Point.fromLngLat(ac.longitude, ac.latitude)
                val feature = Feature.fromGeometry(pt).apply {
                    addStringProperty("icao24", ac.icao24)
                    addStringProperty("callsign", ac.displayCallsign)
                    addNumberProperty("heading", ac.trueTrackDeg ?: 0.0)
                    val alt = ac.effectiveAltitudeMeters ?: 0.0
                    val iconName = when {
                        ac.icao24 == selectedId -> IMG_PLANE_SELECTED
                        ac.isEmergencySquawk -> IMG_PLANE_ALERT
                        ac.onGround -> IMG_PLANE_GROUND
                        radarSpectrumEnabled -> when {
                            alt > 8500.0 -> IMG_PLANE_SPEC_HIGH
                            alt > 3000.0 -> IMG_PLANE_SPEC_MID
                            else -> IMG_PLANE_SPEC_LOW
                        }
                        alt > 8000.0 -> IMG_PLANE_WHITE
                        alt > 3000.0 -> IMG_PLANE_SILVER
                        else -> IMG_PLANE_ZINC
                    }
                    addStringProperty("icon", iconName)
                }
                if (ac.icao24 == selectedId) {
                    selectedFeatures.add(feature)
                } else {
                    unclusteredFeatures.add(feature)
                }
            }
            FeatureCollection.fromFeatures(unclusteredFeatures) to FeatureCollection.fromFeatures(selectedFeatures)
        }

        if (isDisposed) return@LaunchedEffect
        runCatching {
            val emptyFc = FeatureCollection.fromFeatures(emptyList())
            val clusteredVis = if (aircraftClusteringEnabled) Property.VISIBLE else Property.NONE
            val rawVis = if (!aircraftClusteringEnabled) Property.VISIBLE else Property.NONE

            if (aircraftClusteringEnabled) {
                style.getSourceAs<GeoJsonSource>(SRC_AIRCRAFT)?.setGeoJson(unclusteredFc)
                style.getSourceAs<GeoJsonSource>(SRC_AIRCRAFT_UNCLUSTERED)?.setGeoJson(emptyFc)
            } else {
                style.getSourceAs<GeoJsonSource>(SRC_AIRCRAFT_UNCLUSTERED)?.setGeoJson(unclusteredFc)
                style.getSourceAs<GeoJsonSource>(SRC_AIRCRAFT)?.setGeoJson(emptyFc)
            }

            style.getLayer(LYR_CLUSTERS_CIRCLE)?.setProperties(PropertyFactory.visibility(clusteredVis))
            style.getLayer(LYR_CLUSTERS_COUNT)?.setProperties(PropertyFactory.visibility(clusteredVis))
            style.getLayer(LYR_AIRCRAFT_SYMBOL)?.setProperties(PropertyFactory.visibility(clusteredVis))
            style.getLayer(LYR_AIRCRAFT_RAW_SYMBOL)?.setProperties(PropertyFactory.visibility(rawVis))

            style.getSourceAs<GeoJsonSource>(SRC_SELECTED)?.setGeoJson(selectedFc)
        }
    }

    // Update Airports Source on Default dispatcher
    LaunchedEffect(loadedStyle, airports, isDarkTheme) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        val majorStroke = if (isDarkTheme) "#FAFAFA" else "#0F172A"
        val minorStroke = if (isDarkTheme) "#71717A" else "#64748B"
        val majorLabel = if (isDarkTheme) "#A1A1AA" else "#0F172A"
        val minorLabel = if (isDarkTheme) "#71717A" else "#475569"
        val fc = withContext(Dispatchers.Default) {
            val features = airports.map { ap ->
                val isMajor = ap.isMajorHub || ap.airportTier == 1
                Feature.fromGeometry(Point.fromLngLat(ap.longitude, ap.latitude)).apply {
                    addStringProperty("code", ap.displayCode)
                    addStringProperty("iata", ap.iata)
                    addNumberProperty("major", if (isMajor) 1 else 0)
                    addStringProperty("strokeColor", if (isMajor) majorStroke else minorStroke)
                    addStringProperty("labelColor", if (isMajor) majorLabel else minorLabel)
                }
            }
            FeatureCollection.fromFeatures(features)
        }
        if (isDisposed) return@LaunchedEffect
        runCatching {
            style.getSourceAs<GeoJsonSource>(SRC_AIRPORTS)?.setGeoJson(fc)
        }
    }

    // Update Selected Flight Great-Circle Route Arc & Endpoint Markers
    LaunchedEffect(loadedStyle, selectedRoute, selectedAircraft) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        val route = selectedRoute
        if (route == null) {
            runCatching {
                val empty = FeatureCollection.fromFeatures(emptyList())
                style.getLayer(LYR_ROUTE_ARC)?.setProperties(PropertyFactory.visibility(Property.NONE))
                style.getLayer(LYR_ROUTE_ENDPOINTS)?.setProperties(PropertyFactory.visibility(Property.NONE))
                style.getLayer(LYR_ROUTE_ENDPOINT_LABELS)?.setProperties(PropertyFactory.visibility(Property.NONE))
                style.getSourceAs<GeoJsonSource>(SRC_ROUTE_ARC)?.setGeoJson(empty)
                style.getSourceAs<GeoJsonSource>(SRC_ROUTE_ENDPOINTS)?.setGeoJson(empty)
            }
            return@LaunchedEffect
        }

        val (arcFc, endpointsFc, hasArc, hasEndpoints) = withContext(Dispatchers.Default) {
            val endpointFeatures = ArrayList<Feature>(2)
            val orig = route.origin
            val dest = route.destination

            if (orig != null && orig.hasCoordinates) {
                endpointFeatures.add(
                    Feature.fromGeometry(Point.fromLngLat(orig.longitude!!, orig.latitude!!)).apply {
                        addStringProperty("code", orig.primaryCode)
                    }
                )
            }
            if (dest != null && dest.hasCoordinates) {
                endpointFeatures.add(
                    Feature.fromGeometry(Point.fromLngLat(dest.longitude!!, dest.latitude!!)).apply {
                        addStringProperty("code", dest.primaryCode)
                    }
                )
            }

            val arcFeatures = when {
                orig != null && orig.hasCoordinates && dest != null && dest.hasCoordinates -> {
                    val pts = buildGreatCircleArc(
                        LatLon(orig.latitude!!, orig.longitude!!),
                        LatLon(dest.latitude!!, dest.longitude!!),
                        steps = 48
                    )
                    listOf(Feature.fromGeometry(LineString.fromLngLats(pts)))
                }
                orig != null && orig.hasCoordinates && selectedAircraft != null -> {
                    val pts = buildGreatCircleArc(
                        LatLon(orig.latitude!!, orig.longitude!!),
                        LatLon(selectedAircraft.latitude, selectedAircraft.longitude),
                        steps = 32
                    )
                    listOf(Feature.fromGeometry(LineString.fromLngLats(pts)))
                }
                dest != null && dest.hasCoordinates && selectedAircraft != null -> {
                    val pts = buildGreatCircleArc(
                        LatLon(selectedAircraft.latitude, selectedAircraft.longitude),
                        LatLon(dest.latitude!!, dest.longitude!!),
                        steps = 32
                    )
                    listOf(Feature.fromGeometry(LineString.fromLngLats(pts)))
                }
                else -> emptyList()
            }

            QuadTuple(
                FeatureCollection.fromFeatures(arcFeatures),
                FeatureCollection.fromFeatures(endpointFeatures),
                arcFeatures.isNotEmpty(),
                endpointFeatures.isNotEmpty()
            )
        }

        if (isDisposed) return@LaunchedEffect
        runCatching {
            style.getLayer(LYR_ROUTE_ARC)?.setProperties(
                PropertyFactory.visibility(if (hasArc) Property.VISIBLE else Property.NONE)
            )
            style.getLayer(LYR_ROUTE_ENDPOINTS)?.setProperties(
                PropertyFactory.visibility(if (hasEndpoints) Property.VISIBLE else Property.NONE)
            )
            style.getLayer(LYR_ROUTE_ENDPOINT_LABELS)?.setProperties(
                PropertyFactory.visibility(if (hasEndpoints) Property.VISIBLE else Property.NONE)
            )
            style.getSourceAs<GeoJsonSource>(SRC_ROUTE_ARC)?.setGeoJson(arcFc)
            style.getSourceAs<GeoJsonSource>(SRC_ROUTE_ENDPOINTS)?.setGeoJson(endpointsFc)
        }
    }

    // Update Selected Flight Trail Source on Default dispatcher
    LaunchedEffect(loadedStyle, selectedAircraft, selectedTrack, showFlightTrails, radarSpectrumEnabled, isDarkTheme) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        val vis = if (showFlightTrails && selectedAircraft != null) Property.VISIBLE else Property.NONE
        val primaryAccent = if (isDarkTheme) "#FF4D2E" else "#E53E1A"
        val trailColor = if (radarSpectrumEnabled && selectedAircraft != null) {
            val alt = selectedAircraft.effectiveAltitudeMeters ?: 0.0
            when {
                selectedAircraft.onGround -> if (isDarkTheme) "#71717A" else "#94A3B8"
                alt > 8500.0 -> primaryAccent
                alt > 3000.0 -> if (isDarkTheme) "#A78BFA" else "#7C3AED"
                else -> if (isDarkTheme) "#38BDF8" else "#0284C7"
            }
        } else {
            primaryAccent
        }

        if (!showFlightTrails || selectedAircraft == null) {
            runCatching {
                style.getLayer(LYR_TRAIL_PAST)?.setProperties(PropertyFactory.visibility(vis))
                style.getLayer(LYR_TRAIL_FWD)?.setProperties(PropertyFactory.visibility(vis))
                val empty = FeatureCollection.fromFeatures(emptyList())
                style.getSourceAs<GeoJsonSource>(SRC_TRAIL_PAST)?.setGeoJson(empty)
                style.getSourceAs<GeoJsonSource>(SRC_TRAIL_FWD)?.setGeoJson(empty)
            }
            return@LaunchedEffect
        }

        val (pastFc, fwdFc) = withContext(Dispatchers.Default) {
            val pastPts = ArrayList<Point>(selectedTrack.size + 2)
            if (selectedTrack.size >= 2) {
                selectedTrack.forEach { tp -> pastPts.add(Point.fromLngLat(tp.longitude, tp.latitude)) }
                pastPts.add(Point.fromLngLat(selectedAircraft.longitude, selectedAircraft.latitude))
            } else if (selectedAircraft.trueTrackDeg != null) {
                val backPt = destinationPoint(
                    selectedAircraft.latitude,
                    selectedAircraft.longitude,
                    (selectedAircraft.trueTrackDeg + 180.0) % 360.0,
                    45.0
                )
                pastPts.add(Point.fromLngLat(backPt.lon, backPt.lat))
                pastPts.add(Point.fromLngLat(selectedAircraft.longitude, selectedAircraft.latitude))
            }
            val pastFeatures = if (pastPts.size >= 2) {
                listOf(Feature.fromGeometry(LineString.fromLngLats(pastPts)))
            } else {
                emptyList()
            }

            val fwdFeatures = if (selectedAircraft.trueTrackDeg != null && !selectedAircraft.onGround) {
                val fwdEnd = destinationPoint(
                    selectedAircraft.latitude,
                    selectedAircraft.longitude,
                    selectedAircraft.trueTrackDeg,
                    60.0
                )
                listOf(
                    Feature.fromGeometry(
                        LineString.fromLngLats(
                            listOf(
                                Point.fromLngLat(selectedAircraft.longitude, selectedAircraft.latitude),
                                Point.fromLngLat(fwdEnd.lon, fwdEnd.lat)
                            )
                        )
                    )
                )
            } else {
                emptyList()
            }
            FeatureCollection.fromFeatures(pastFeatures) to FeatureCollection.fromFeatures(fwdFeatures)
        }

        if (isDisposed) return@LaunchedEffect
        runCatching {
            style.getLayer(LYR_TRAIL_PAST)?.setProperties(
                PropertyFactory.visibility(vis),
                PropertyFactory.lineColor(trailColor)
            )
            style.getLayer(LYR_TRAIL_FWD)?.setProperties(
                PropertyFactory.visibility(vis),
                PropertyFactory.lineColor(trailColor)
            )
            style.getSourceAs<GeoJsonSource>(SRC_TRAIL_PAST)?.setGeoJson(pastFc)
            style.getSourceAs<GeoJsonSource>(SRC_TRAIL_FWD)?.setGeoJson(fwdFc)
        }
    }

    // Quantized Ring Center key so tiny camera micro-movements don't trigger trig ring rebuilds
    val ringLatQ = (ringCenter.lat * 40.0).roundToInt()
    val ringLonQ = (ringCenter.lon * 40.0).roundToInt()

    // Update Distance Rings & Overhead Watch Ring on Default dispatcher
    LaunchedEffect(loadedStyle, ringLatQ, ringLonQ, showDistanceRings, overheadWatchEnabled, overheadWatchRadiusNm) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        val (ringsFc, watchFc) = withContext(Dispatchers.Default) {
            val rFc = if (showDistanceRings) {
                val ringFeatures = listOf(50.0, 100.0, 180.0).map { nm ->
                    Feature.fromGeometry(LineString.fromLngLats(buildCirclePoints(ringCenter.lat, ringCenter.lon, nm)))
                }
                FeatureCollection.fromFeatures(ringFeatures)
            } else null

            val wFc = if (overheadWatchEnabled) {
                val watchPts = buildCirclePoints(ringCenter.lat, ringCenter.lon, overheadWatchRadiusNm.toDouble())
                FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(LineString.fromLngLats(watchPts))))
            } else null

            rFc to wFc
        }

        if (isDisposed) return@LaunchedEffect
        runCatching {
            style.getLayer(LYR_RINGS)?.setProperties(
                PropertyFactory.visibility(if (showDistanceRings) Property.VISIBLE else Property.NONE)
            )
            ringsFc?.let { style.getSourceAs<GeoJsonSource>(SRC_RINGS)?.setGeoJson(it) }

            style.getLayer(LYR_WATCH_RING)?.setProperties(
                PropertyFactory.visibility(if (overheadWatchEnabled) Property.VISIBLE else Property.NONE)
            )
            watchFc?.let { style.getSourceAs<GeoJsonSource>(SRC_WATCH_RING)?.setGeoJson(it) }
        }
    }

    // Update Great-Circle Measure Arc & Points on Default dispatcher
    LaunchedEffect(loadedStyle, measurePoints) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        val (ptsFc, lineFc) = withContext(Dispatchers.Default) {
            val ptFeatures = measurePoints.mapIndexed { idx, ll ->
                Feature.fromGeometry(Point.fromLngLat(ll.lon, ll.lat)).apply {
                    addStringProperty("label", if (idx == 0) "A" else "B")
                }
            }
            val lineFeatures = if (measurePoints.size >= 2) {
                val arcPts = buildGreatCircleArc(measurePoints[0], measurePoints[1], steps = 36)
                listOf(Feature.fromGeometry(LineString.fromLngLats(arcPts)))
            } else {
                emptyList()
            }
            FeatureCollection.fromFeatures(ptFeatures) to FeatureCollection.fromFeatures(lineFeatures)
        }
        if (isDisposed) return@LaunchedEffect
        runCatching {
            style.getSourceAs<GeoJsonSource>(SRC_MEASURE_PTS)?.setGeoJson(ptsFc)
            style.getSourceAs<GeoJsonSource>(SRC_MEASURE)?.setGeoJson(lineFc)
        }
    }

    // Update Flight Labels Layer Visibility for both clustered and unclustered layers
    LaunchedEffect(loadedStyle, showFlightLabels, aircraftClusteringEnabled) {
        if (isDisposed) return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        runCatching {
            style.getLayer(LYR_AIRCRAFT_LABEL)?.setProperties(
                PropertyFactory.visibility(
                    if (showFlightLabels && aircraftClusteringEnabled) Property.VISIBLE else Property.NONE
                )
            )
            style.getLayer(LYR_AIRCRAFT_RAW_LABEL)?.setProperties(
                PropertyFactory.visibility(
                    if (showFlightLabels && !aircraftClusteringEnabled) Property.VISIBLE else Property.NONE
                )
            )
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .semantics { contentDescription = "Live worldwide OpenFreeMap aircraft radar" }
    )
}

private fun setupSkyTraceOverlayLayers(style: Style, density: Float, isDarkTheme: Boolean) {
    val accentColorInt = if (isDarkTheme) 0xFFFF4D2E.toInt() else 0xFFE53E1A.toInt()
    val accentHex = if (isDarkTheme) "#FF4D2E" else "#E53E1A"
    val primaryHex = if (isDarkTheme) "#FAFAFA" else "#0F172A"
    val secondaryLabelHex = if (isDarkTheme) "#A1A1AA" else "#334155"
    val haloHex = if (isDarkTheme) "#09090B" else "#F4F6F8"
    val fillContrastHex = if (isDarkTheme) "#09090B" else "#FFFFFF"
    val clusterFillHex = if (isDarkTheme) "#16161A" else "#FFFFFF"
    val ringHex = if (isDarkTheme) "#343744" else "#94A3B8"

    // Register crisp vector-drawn plane sprites from cached sprite atlas
    style.addImage(
        IMG_PLANE_WHITE,
        SkyTraceSpriteCache.getPlaneBitmap(density, if (isDarkTheme) 0xFFFAFAFA.toInt() else 0xFF0F172A.toInt(), selected = false)
    )
    style.addImage(
        IMG_PLANE_SILVER,
        SkyTraceSpriteCache.getPlaneBitmap(density, if (isDarkTheme) 0xFFD4D4D8.toInt() else 0xFF334155.toInt(), selected = false)
    )
    style.addImage(
        IMG_PLANE_ZINC,
        SkyTraceSpriteCache.getPlaneBitmap(density, if (isDarkTheme) 0xFFA1A1AA.toInt() else 0xFF64748B.toInt(), selected = false)
    )
    style.addImage(
        IMG_PLANE_GROUND,
        SkyTraceSpriteCache.getPlaneBitmap(density, if (isDarkTheme) 0xFF71717A.toInt() else 0xFF94A3B8.toInt(), selected = false)
    )
    style.addImage(IMG_PLANE_SELECTED, SkyTraceSpriteCache.getPlaneBitmap(density, accentColorInt, selected = true))
    style.addImage(
        IMG_PLANE_SPEC_LOW,
        SkyTraceSpriteCache.getPlaneBitmap(density, if (isDarkTheme) 0xFF38BDF8.toInt() else 0xFF0284C7.toInt(), selected = false)
    )
    style.addImage(
        IMG_PLANE_SPEC_MID,
        SkyTraceSpriteCache.getPlaneBitmap(density, if (isDarkTheme) 0xFFA78BFA.toInt() else 0xFF7C3AED.toInt(), selected = false)
    )
    style.addImage(
        IMG_PLANE_SPEC_HIGH,
        SkyTraceSpriteCache.getPlaneBitmap(density, if (isDarkTheme) 0xFFFAFAFA.toInt() else 0xFF0F172A.toInt(), selected = false)
    )
    style.addImage(IMG_PLANE_ALERT, SkyTraceSpriteCache.getPlaneBitmap(density, accentColorInt, selected = true))

    // 1. Distance Rings + Overhead Watch Ring
    style.addSource(GeoJsonSource(SRC_RINGS))
    style.addLayer(
        LineLayer(LYR_RINGS, SRC_RINGS).withProperties(
            PropertyFactory.lineColor(ringHex),
            PropertyFactory.lineWidth(1.0f),
            PropertyFactory.lineDasharray(arrayOf(4f, 4f)),
            PropertyFactory.lineOpacity(if (isDarkTheme) 0.75f else 0.5f)
        )
    )
    style.addSource(GeoJsonSource(SRC_WATCH_RING))
    style.addLayer(
        LineLayer(LYR_WATCH_RING, SRC_WATCH_RING).withProperties(
            PropertyFactory.lineColor(accentHex),
            PropertyFactory.lineWidth(1.3f),
            PropertyFactory.lineDasharray(arrayOf(5f, 3f)),
            PropertyFactory.lineOpacity(0.65f)
        )
    )

    // 2. Airports
    style.addSource(GeoJsonSource(SRC_AIRPORTS))
    style.addLayer(
        CircleLayer(LYR_AIRPORTS_CIRCLE, SRC_AIRPORTS).withProperties(
            PropertyFactory.circleRadius(
                Expression.match(Expression.get("major"), Expression.literal(1), Expression.literal(4.5f), Expression.literal(3.4f))
            ),
            PropertyFactory.circleColor(fillContrastHex),
            PropertyFactory.circleStrokeWidth(1.5f),
            PropertyFactory.circleStrokeColor(Expression.get("strokeColor"))
        ).apply {
            minZoom = 3.2f
        }
    )
    style.addLayer(
        SymbolLayer(LYR_AIRPORTS_LABEL, SRC_AIRPORTS).withProperties(
            PropertyFactory.textField(Expression.get("code")),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
            PropertyFactory.textSize(10f),
            PropertyFactory.textOffset(arrayOf(0.9f, 0f)),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_LEFT),
            PropertyFactory.textColor(Expression.get("labelColor")),
            PropertyFactory.textHaloColor(haloHex),
            PropertyFactory.textHaloWidth(1.4f),
            PropertyFactory.textOptional(true)
        ).apply {
            minZoom = 3.8f
        }
    )

    // 2b. Selected Flight Great-Circle Route Overlay
    style.addSource(GeoJsonSource(SRC_ROUTE_ARC))
    style.addLayer(
        LineLayer(LYR_ROUTE_ARC, SRC_ROUTE_ARC).withProperties(
            PropertyFactory.lineColor(primaryHex),
            PropertyFactory.lineWidth(1.6f),
            PropertyFactory.lineOpacity(0.58f),
            PropertyFactory.lineDasharray(arrayOf(5f, 4f)),
            PropertyFactory.visibility(Property.NONE)
        )
    )
    style.addSource(GeoJsonSource(SRC_ROUTE_ENDPOINTS))
    style.addLayer(
        CircleLayer(LYR_ROUTE_ENDPOINTS, SRC_ROUTE_ENDPOINTS).withProperties(
            PropertyFactory.circleRadius(5.0f),
            PropertyFactory.circleColor(fillContrastHex),
            PropertyFactory.circleStrokeColor(primaryHex),
            PropertyFactory.circleStrokeWidth(1.6f),
            PropertyFactory.visibility(Property.NONE)
        )
    )
    style.addLayer(
        SymbolLayer(LYR_ROUTE_ENDPOINT_LABELS, SRC_ROUTE_ENDPOINTS).withProperties(
            PropertyFactory.textField(Expression.get("code")),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
            PropertyFactory.textSize(10.5f),
            PropertyFactory.textOffset(arrayOf(0f, -1.2f)),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_BOTTOM),
            PropertyFactory.textColor(primaryHex),
            PropertyFactory.textHaloColor(haloHex),
            PropertyFactory.textHaloWidth(1.6f),
            PropertyFactory.textAllowOverlap(true),
            PropertyFactory.visibility(Property.NONE)
        )
    )

    // 3. Selected Aircraft Flight Trail (Past solid + Forward dashed)
    style.addSource(GeoJsonSource(SRC_TRAIL_PAST))
    style.addLayer(
        LineLayer(LYR_TRAIL_PAST, SRC_TRAIL_PAST).withProperties(
            PropertyFactory.lineColor(accentHex),
            PropertyFactory.lineWidth(2.2f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
        )
    )
    style.addSource(GeoJsonSource(SRC_TRAIL_FWD))
    style.addLayer(
        LineLayer(LYR_TRAIL_FWD, SRC_TRAIL_FWD).withProperties(
            PropertyFactory.lineColor(accentHex),
            PropertyFactory.lineWidth(1.4f),
            PropertyFactory.lineOpacity(0.55f),
            PropertyFactory.lineDasharray(arrayOf(4f, 4f))
        )
    )

    // 4. Great-Circle Measure Arc & Anchor Points
    style.addSource(GeoJsonSource(SRC_MEASURE))
    style.addLayer(
        LineLayer(LYR_MEASURE_LINE, SRC_MEASURE).withProperties(
            PropertyFactory.lineColor(primaryHex),
            PropertyFactory.lineWidth(1.8f),
            PropertyFactory.lineDasharray(arrayOf(4f, 3f))
        )
    )
    style.addSource(GeoJsonSource(SRC_MEASURE_PTS))
    style.addLayer(
        CircleLayer(LYR_MEASURE_PTS, SRC_MEASURE_PTS).withProperties(
            PropertyFactory.circleRadius(5.5f),
            PropertyFactory.circleColor(accentHex),
            PropertyFactory.circleStrokeColor(fillContrastHex),
            PropertyFactory.circleStrokeWidth(1.5f)
        )
    )

    // 5. Clustered Aircraft Source & Layers
    style.addSource(
        GeoJsonSource(
            SRC_AIRCRAFT,
            GeoJsonOptions()
                .withCluster(true)
                .withClusterMaxZoom(4)
                .withClusterRadius(46)
        )
    )
    style.addLayer(
        CircleLayer(LYR_CLUSTERS_CIRCLE, SRC_AIRCRAFT)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.circleColor(clusterFillHex),
                PropertyFactory.circleRadius(14f),
                PropertyFactory.circleStrokeColor(primaryHex),
                PropertyFactory.circleStrokeWidth(1.25f)
            )
    )
    style.addLayer(
        SymbolLayer(LYR_CLUSTERS_COUNT, SRC_AIRCRAFT)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.textField(Expression.toString(Expression.get("point_count"))),
                PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
                PropertyFactory.textSize(10.5f),
                PropertyFactory.textColor(primaryHex),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true)
            )
    )
    style.addLayer(
        SymbolLayer(LYR_AIRCRAFT_SYMBOL, SRC_AIRCRAFT)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.iconImage(Expression.get("icon")),
                PropertyFactory.iconRotate(Expression.get("heading")),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconSize(0.88f)
            )
    )
    style.addLayer(
        SymbolLayer(LYR_AIRCRAFT_LABEL, SRC_AIRCRAFT)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.textField(Expression.get("callsign")),
                PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
                PropertyFactory.textSize(9.5f),
                PropertyFactory.textOffset(arrayOf(1.1f, 0f)),
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_LEFT),
                PropertyFactory.textColor(secondaryLabelHex),
                PropertyFactory.textHaloColor(haloHex),
                PropertyFactory.textHaloWidth(1.3f),
                PropertyFactory.textOptional(true)
            ).apply {
                minZoom = 5.2f
            }
    )

    // 5b. Unclustered Raw Aircraft Source & Layers (shown when clustering is toggled off)
    style.addSource(GeoJsonSource(SRC_AIRCRAFT_UNCLUSTERED))
    style.addLayer(
        SymbolLayer(LYR_AIRCRAFT_RAW_SYMBOL, SRC_AIRCRAFT_UNCLUSTERED).withProperties(
            PropertyFactory.iconImage(Expression.get("icon")),
            PropertyFactory.iconRotate(Expression.get("heading")),
            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
            PropertyFactory.iconSize(0.88f),
            PropertyFactory.visibility(Property.NONE)
        )
    )
    style.addLayer(
        SymbolLayer(LYR_AIRCRAFT_RAW_LABEL, SRC_AIRCRAFT_UNCLUSTERED).withProperties(
            PropertyFactory.textField(Expression.get("callsign")),
            PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
            PropertyFactory.textSize(9.5f),
            PropertyFactory.textOffset(arrayOf(1.1f, 0f)),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_LEFT),
            PropertyFactory.textColor(secondaryLabelHex),
            PropertyFactory.textHaloColor(haloHex),
            PropertyFactory.textHaloWidth(1.3f),
            PropertyFactory.textOptional(true),
            PropertyFactory.visibility(Property.NONE)
        ).apply {
            minZoom = 5.2f
        }
    )

    // 6. Highlighted Selected Aircraft Layer (always rendered on top)
    style.addSource(GeoJsonSource(SRC_SELECTED))
    style.addLayer(
        SymbolLayer(LYR_SELECTED, SRC_SELECTED).withProperties(
            PropertyFactory.iconImage(IMG_PLANE_SELECTED),
            PropertyFactory.iconRotate(Expression.get("heading")),
            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
            PropertyFactory.iconSize(1.0f),
            PropertyFactory.textField(Expression.get("callsign")),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
            PropertyFactory.textSize(10.5f),
            PropertyFactory.textOffset(arrayOf(1.6f, 0f)),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_LEFT),
            PropertyFactory.textColor(primaryHex),
            PropertyFactory.textHaloColor(haloHex),
            PropertyFactory.textHaloWidth(1.8f),
            PropertyFactory.textAllowOverlap(true)
        )
    )
}

private data class QuadTuple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

internal object SkyTraceSpriteCache {
    private val cache = ConcurrentHashMap<String, Bitmap>()

    fun getPlaneBitmap(density: Float, fillColor: Int, selected: Boolean): Bitmap {
        val dBucket = (density * 10f).roundToInt()
        val key = "${dBucket}_${fillColor}_$selected"
        return cache.getOrPut(key) {
            createPlaneBitmap(density, fillColor, selected)
        }
    }
}

internal fun createPlaneBitmap(density: Float, fillColor: Int, selected: Boolean): Bitmap {
    val sizePx = ((if (selected) 44f else 26f) * density).toInt().coerceAtLeast(24)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    if (selected) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x2EFF4D2E
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, 18f * density, haloPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFF4D2E.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.3f * density
        }
        canvas.drawCircle(cx, cy, 12f * density, ringPaint)
    }

    val s = density * (if (selected) 1.05f else 0.92f)
    val path = Path().apply {
        moveTo(cx + 0f * s, cy - 10f * s)
        lineTo(cx + 2.2f * s, cy - 3f * s)
        lineTo(cx + 9f * s, cy + 1f * s)
        lineTo(cx + 9f * s, cy + 3f * s)
        lineTo(cx + 2.2f * s, cy + 1.5f * s)
        lineTo(cx + 2.2f * s, cy + 7f * s)
        lineTo(cx + 4.8f * s, cy + 9f * s)
        lineTo(cx + 4.8f * s, cy + 10.5f * s)
        lineTo(cx + 0f * s, cy + 9.5f * s)
        lineTo(cx - 4.8f * s, cy + 10.5f * s)
        lineTo(cx - 4.8f * s, cy + 9f * s)
        lineTo(cx - 2.2f * s, cy + 7f * s)
        lineTo(cx - 2.2f * s, cy + 1.5f * s)
        lineTo(cx - 9f * s, cy + 3f * s)
        lineTo(cx - 9f * s, cy + 1f * s)
        lineTo(cx - 2.2f * s, cy - 3f * s)
        close()
    }
    val planePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    canvas.drawPath(path, planePaint)
    return bitmap
}

internal fun buildCirclePoints(centerLat: Double, centerLon: Double, radiusNm: Double, steps: Int = 64): List<Point> {
    val pts = ArrayList<Point>(steps + 1)
    for (i in 0..steps) {
        val bearing = (i.toDouble() / steps.toDouble()) * 360.0
        val p = destinationPoint(centerLat, centerLon, bearing, radiusNm)
        pts.add(Point.fromLngLat(p.lon, p.lat))
    }
    return pts
}

internal fun buildGreatCircleArc(a: LatLon, b: LatLon, steps: Int = 36): List<Point> {
    val lat1 = Math.toRadians(a.lat)
    val lon1 = Math.toRadians(a.lon)
    val lat2 = Math.toRadians(b.lat)
    val lon2 = Math.toRadians(b.lon)
    val d = 2.0 * asin(
        kotlin.math.sqrt(
            sin((lat2 - lat1) / 2.0).let { it * it } +
                cos(lat1) * cos(lat2) * sin((lon2 - lon1) / 2.0).let { it * it }
        )
    )
    if (d < 1e-6) return listOf(Point.fromLngLat(a.lon, a.lat), Point.fromLngLat(b.lon, b.lat))

    val pts = ArrayList<Point>(steps + 1)
    for (i in 0..steps) {
        val f = i.toDouble() / steps.toDouble()
        val coeffA = sin((1.0 - f) * d) / sin(d)
        val coeffB = sin(f * d) / sin(d)
        val x = coeffA * cos(lat1) * cos(lon1) + coeffB * cos(lat2) * cos(lon2)
        val y = coeffA * cos(lat1) * sin(lon1) + coeffB * cos(lat2) * sin(lon2)
        val z = coeffA * sin(lat1) + coeffB * sin(lat2)
        val lat = Math.toDegrees(atan2(z, kotlin.math.sqrt(x * x + y * y)))
        val lon = Math.toDegrees(atan2(y, x))
        pts.add(Point.fromLngLat(lon, lat))
    }
    return pts
}

internal fun destinationPoint(lat: Double, lon: Double, bearingDeg: Double, distanceNm: Double): LatLon {
    val earthRadiusNm = 3440.065
    val d = distanceNm / earthRadiusNm
    val brng = Math.toRadians(bearingDeg)
    val lat1 = Math.toRadians(lat)
    val lon1 = Math.toRadians(lon)

    val lat2 = asin(sin(lat1) * cos(d) + cos(lat1) * sin(d) * cos(brng))
    val lon2 = lon1 + atan2(sin(brng) * sin(d) * cos(lat1), cos(d) - sin(lat1) * sin(lat2))
    val degLon = ((Math.toDegrees(lon2) + 540.0) % 360.0) - 180.0
    return LatLon(Math.toDegrees(lat2).coerceIn(-85.0, 85.0), degLon)
}
