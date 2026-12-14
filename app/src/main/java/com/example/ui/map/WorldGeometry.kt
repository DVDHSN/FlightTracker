package com.example.ui.map

import androidx.compose.ui.geometry.Offset
import com.example.data.repository.BoundingBox
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

data class LatLon(val lat: Double, val lon: Double)

data class MapCameraState(
    val centerLat: Double = 51.35,
    val centerLon: Double = 0.25,
    val zoom: Float = 6.2f
)

object MercatorProjection {
    private const val TILE_BASE_PX = 256.0

    fun worldSizePx(zoom: Float): Double = TILE_BASE_PX * 2.0.pow(zoom.toDouble())

    fun latLonToWorldPx(lat: Double, lon: Double, zoom: Float): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val worldSize = worldSizePx(zoom)
        val x = ((lon + 180.0) / 360.0) * worldSize
        val latRad = Math.toRadians(clampedLat)
        val mercN = ln(tan(PI / 4.0 + latRad / 2.0))
        val y = (worldSize / 2.0) - (worldSize * mercN / (2.0 * PI))
        return x to y
    }

    fun worldPxToLatLon(worldX: Double, worldY: Double, zoom: Float): LatLon {
        val worldSize = worldSizePx(zoom)
        val wrappedX = ((worldX % worldSize) + worldSize) % worldSize
        val lon = (wrappedX / worldSize) * 360.0 - 180.0
        val mercN = (worldSize / 2.0 - worldY) * (2.0 * PI) / worldSize
        val latRad = 2.0 * atan(exp(mercN)) - PI / 2.0
        val lat = Math.toDegrees(latRad).coerceIn(-85.0511, 85.0511)
        return LatLon(lat, lon)
    }

    fun projectToScreen(
        lat: Double,
        lon: Double,
        camera: MapCameraState,
        widthPx: Float,
        heightPx: Float
    ): Offset {
        val (centerWx, centerWy) = latLonToWorldPx(camera.centerLat, camera.centerLon, camera.zoom)
        val (ptWx, ptWy) = latLonToWorldPx(lat, lon, camera.zoom)
        val worldSize = worldSizePx(camera.zoom)

        var dx = ptWx - centerWx
        if (dx > worldSize / 2.0) dx -= worldSize
        if (dx < -worldSize / 2.0) dx += worldSize

        val dy = ptWy - centerWy
        return Offset(
            x = (widthPx / 2f + dx.toFloat()),
            y = (heightPx / 2f + dy.toFloat())
        )
    }

    fun screenToLatLon(
        screenOffset: Offset,
        camera: MapCameraState,
        widthPx: Float,
        heightPx: Float
    ): LatLon {
        val (centerWx, centerWy) = latLonToWorldPx(camera.centerLat, camera.centerLon, camera.zoom)
        val wx = centerWx + (screenOffset.x - widthPx / 2f)
        val wy = centerWy + (screenOffset.y - heightPx / 2f)
        return worldPxToLatLon(wx, wy, camera.zoom)
    }

    fun visibleBounds(camera: MapCameraState, widthPx: Float, heightPx: Float): BoundingBox {
        val topLeft = screenToLatLon(Offset(0f, 0f), camera, widthPx, heightPx)
        val bottomRight = screenToLatLon(Offset(widthPx, heightPx), camera, widthPx, heightPx)
        return BoundingBox(
            laMin = minOf(topLeft.lat, bottomRight.lat),
            loMin = topLeft.lon,
            laMax = maxOf(topLeft.lat, bottomRight.lat),
            loMax = bottomRight.lon
        )
    }
}

/**
 * Simplified worldwide continent & major island vector polygons (lon, lat) for crisp
 * offline-capable monochrome radar map rendering across the entire globe.
 */
object WorldLandmasses {
    val polygons: List<List<LatLon>> = listOf(
        // Great Britain
        listOf(
            LatLon(50.1, -5.6), LatLon(50.7, -3.5), LatLon(50.8, -1.0), LatLon(51.1, 1.4),
            LatLon(52.0, 1.6), LatLon(52.9, 1.7), LatLon(53.6, 0.1), LatLon(54.8, -1.2),
            LatLon(56.0, -2.5), LatLon(57.7, -1.8), LatLon(58.6, -3.1), LatLon(58.4, -5.1),
            LatLon(57.0, -6.0), LatLon(55.4, -5.6), LatLon(54.8, -4.5), LatLon(53.4, -3.1),
            LatLon(53.2, -4.5), LatLon(51.8, -5.2), LatLon(51.4, -3.2), LatLon(50.6, -4.9)
        ),
        // Ireland
        listOf(
            LatLon(51.5, -9.8), LatLon(52.2, -10.3), LatLon(53.5, -10.1), LatLon(54.4, -8.5),
            LatLon(55.2, -7.2), LatLon(55.2, -6.0), LatLon(54.2, -5.5), LatLon(53.3, -6.1),
            LatLon(52.2, -6.4), LatLon(51.8, -8.3)
        ),
        // Iceland
        listOf(
            LatLon(63.4, -20.2), LatLon(64.1, -22.7), LatLon(65.5, -24.3), LatLon(66.4, -22.5),
            LatLon(66.2, -15.5), LatLon(65.0, -13.6), LatLon(63.8, -16.5)
        ),
        // Continental Western & Central Europe + Iberia + Italy + Balkans
        listOf(
            LatLon(36.0, -5.6), LatLon(37.0, -8.9), LatLon(38.7, -9.5), LatLon(41.2, -8.7),
            LatLon(43.1, -9.2), LatLon(43.5, -5.5), LatLon(43.4, -1.8), LatLon(45.5, -1.2),
            LatLon(47.8, -4.6), LatLon(48.6, -4.7), LatLon(49.7, -1.9), LatLon(49.5, 0.1),
            LatLon(50.9, 1.6), LatLon(51.4, 3.4), LatLon(53.0, 4.7), LatLon(53.5, 7.1),
            LatLon(54.2, 8.8), LatLon(57.1, 8.6), LatLon(57.7, 10.6), LatLon(55.5, 10.7),
            LatLon(54.0, 11.2), LatLon(54.4, 14.5), LatLon(54.8, 18.4), LatLon(55.8, 21.1),
            LatLon(57.8, 22.0), LatLon(59.4, 24.7), LatLon(59.9, 30.2), LatLon(55.0, 32.0),
            LatLon(49.0, 35.0), LatLon(46.5, 31.0), LatLon(44.6, 28.6), LatLon(42.2, 27.9),
            LatLon(41.1, 29.0), LatLon(40.2, 26.2), LatLon(38.0, 23.7), LatLon(36.8, 22.5),
            LatLon(38.2, 20.5), LatLon(40.5, 19.4), LatLon(43.5, 16.4), LatLon(45.5, 13.8),
            LatLon(44.2, 12.6), LatLon(41.2, 16.8), LatLon(39.8, 18.3), LatLon(38.0, 15.6),
            LatLon(40.8, 14.1), LatLon(42.0, 12.0), LatLon(44.4, 8.9), LatLon(43.3, 5.4),
            LatLon(42.4, 3.2), LatLon(41.3, 2.1), LatLon(39.4, -0.3), LatLon(36.7, -2.5)
        ),
        // Scandinavia
        listOf(
            LatLon(55.4, 12.9), LatLon(57.7, 11.8), LatLon(59.0, 10.6), LatLon(58.0, 7.5),
            LatLon(60.4, 5.1), LatLon(62.5, 6.1), LatLon(64.5, 10.5), LatLon(68.0, 15.0),
            LatLon(70.5, 22.0), LatLon(71.1, 28.0), LatLon(69.8, 31.0), LatLon(66.5, 29.5),
            LatLon(65.0, 25.4), LatLon(61.5, 21.4), LatLon(60.1, 24.9), LatLon(60.6, 28.5),
            LatLon(63.8, 20.3), LatLon(60.6, 17.2), LatLon(59.3, 18.2), LatLon(56.2, 16.0)
        ),
        // Africa
        listOf(
            LatLon(35.8, -5.8), LatLon(36.8, 3.0), LatLon(37.2, 10.2), LatLon(32.9, 13.2),
            LatLon(31.2, 20.1), LatLon(31.5, 32.3), LatLon(27.0, 34.0), LatLon(22.0, 36.8),
            LatLon(15.6, 39.5), LatLon(11.8, 43.4), LatLon(11.8, 51.2), LatLon(4.5, 48.0),
            LatLon(-1.8, 41.5), LatLon(-6.8, 39.3), LatLon(-15.0, 40.7), LatLon(-25.9, 32.6),
            LatLon(-33.9, 25.6), LatLon(-34.4, 18.5), LatLon(-28.6, 16.4), LatLon(-17.0, 11.8),
            LatLon(-6.0, 12.3), LatLon(3.9, 9.4), LatLon(4.8, 5.5), LatLon(5.5, -0.2),
            LatLon(4.5, -7.7), LatLon(8.5, -13.2), LatLon(14.7, -17.5), LatLon(21.0, -17.0),
            LatLon(27.9, -13.1), LatLon(33.6, -7.6)
        ),
        // Madagascar
        listOf(
            LatLon(-12.0, 49.3), LatLon(-15.5, 50.4), LatLon(-25.0, 47.0), LatLon(-25.2, 44.1),
            LatLon(-19.0, 44.2), LatLon(-14.5, 47.6)
        ),
        // Eurasia / Middle East / India / SE Asia / East Asia
        listOf(
            LatLon(41.2, 29.2), LatLon(41.5, 41.5), LatLon(45.0, 38.0), LatLon(47.2, 39.5),
            LatLon(55.0, 38.0), LatLon(66.0, 42.0), LatLon(69.5, 60.0), LatLon(73.0, 82.0),
            LatLon(76.0, 105.0), LatLon(72.0, 130.0), LatLon(69.0, 165.0), LatLon(66.0, 179.0),
            LatLon(60.0, 165.0), LatLon(52.0, 157.0), LatLon(53.0, 141.0), LatLon(43.0, 132.0),
            LatLon(39.0, 128.0), LatLon(35.1, 129.0), LatLon(37.5, 126.5), LatLon(39.0, 121.5),
            LatLon(35.0, 119.5), LatLon(31.2, 121.8), LatLon(25.0, 119.0), LatLon(22.2, 114.2),
            LatLon(20.0, 106.5), LatLon(12.5, 109.4), LatLon(8.6, 105.0), LatLon(13.5, 100.6),
            LatLon(6.0, 102.5), LatLon(1.3, 103.8), LatLon(6.5, 100.0), LatLon(16.5, 96.2),
            LatLon(22.0, 91.5), LatLon(20.0, 86.5), LatLon(13.0, 80.3), LatLon(8.1, 77.5),
            LatLon(15.5, 73.8), LatLon(21.0, 72.5), LatLon(24.8, 67.0), LatLon(25.3, 56.4),
            LatLon(22.5, 59.8), LatLon(16.9, 54.0), LatLon(12.8, 45.0), LatLon(15.0, 42.5),
            LatLon(28.0, 34.8), LatLon(33.5, 35.4), LatLon(36.8, 35.8), LatLon(36.7, 27.5),
            LatLon(38.4, 26.8)
        ),
        // Japan (Honshu/Hokkaido/Kyushu simplified)
        listOf(
            LatLon(31.4, 130.6), LatLon(33.5, 133.5), LatLon(34.7, 138.8), LatLon(35.7, 140.9),
            LatLon(41.3, 141.4), LatLon(45.4, 141.9), LatLon(43.2, 145.6), LatLon(40.5, 139.8),
            LatLon(36.5, 136.6), LatLon(34.4, 131.0)
        ),
        // Sumatra / Java / Borneo simplified
        listOf(
            LatLon(5.5, 95.3), LatLon(1.0, 102.5), LatLon(-5.9, 105.9), LatLon(-7.8, 114.4),
            LatLon(-8.6, 114.0), LatLon(-6.2, 105.2), LatLon(-2.5, 100.5)
        ),
        listOf(
            LatLon(6.8, 117.2), LatLon(1.0, 118.8), LatLon(-3.5, 116.0), LatLon(-3.2, 111.0),
            LatLon(1.5, 109.2), LatLon(4.8, 114.8)
        ),
        // Australia
        listOf(
            LatLon(-12.5, 130.8), LatLon(-12.2, 136.8), LatLon(-15.5, 136.0), LatLon(-11.0, 142.5),
            LatLon(-18.5, 146.5), LatLon(-25.0, 153.2), LatLon(-33.9, 151.3), LatLon(-37.8, 149.9),
            LatLon(-38.5, 144.0), LatLon(-34.9, 138.5), LatLon(-32.0, 132.5), LatLon(-33.8, 121.8),
            LatLon(-34.4, 115.1), LatLon(-27.7, 114.1), LatLon(-21.8, 114.1), LatLon(-16.5, 122.8)
        ),
        // New Zealand
        listOf(
            LatLon(-34.4, 172.7), LatLon(-37.7, 178.5), LatLon(-41.5, 175.3), LatLon(-46.6, 168.4),
            LatLon(-44.0, 168.5), LatLon(-39.0, 173.8)
        ),
        // North America
        listOf(
            LatLon(71.3, -156.5), LatLon(70.0, -141.0), LatLon(69.5, -130.0), LatLon(68.0, -110.0),
            LatLon(63.0, -90.0), LatLon(59.0, -78.0), LatLon(62.5, -75.0), LatLon(58.5, -63.0),
            LatLon(52.0, -55.7), LatLon(46.8, -60.0), LatLon(43.5, -65.5), LatLon(42.3, -70.9),
            LatLon(40.7, -73.9), LatLon(35.2, -75.5), LatLon(25.8, -80.2), LatLon(24.7, -81.5),
            LatLon(29.9, -84.0), LatLon(29.0, -90.0), LatLon(26.0, -97.1), LatLon(21.5, -97.3),
            LatLon(21.2, -86.8), LatLon(16.0, -88.2), LatLon(14.5, -83.2), LatLon(9.5, -82.5),
            LatLon(8.5, -78.0), LatLon(7.5, -81.0), LatLon(14.5, -92.3), LatLon(18.5, -103.5),
            LatLon(23.0, -106.5), LatLon(31.5, -114.5), LatLon(23.0, -110.0), LatLon(32.5, -117.1),
            LatLon(37.7, -122.5), LatLon(48.4, -124.7), LatLon(55.0, -133.0), LatLon(60.0, -145.0),
            LatLon(55.5, -162.0), LatLon(64.5, -165.5), LatLon(68.5, -166.5)
        ),
        // Greenland
        listOf(
            LatLon(60.0, -44.0), LatLon(65.5, -37.0), LatLon(74.0, -19.0), LatLon(82.5, -24.0),
            LatLon(81.5, -55.0), LatLon(76.5, -69.0), LatLon(68.0, -53.0), LatLon(61.5, -49.0)
        ),
        // South America
        listOf(
            LatLon(11.0, -75.0), LatLon(12.2, -71.5), LatLon(10.5, -62.0), LatLon(6.0, -54.0),
            LatLon(1.5, -50.0), LatLon(-5.8, -35.2), LatLon(-13.0, -38.5), LatLon(-22.9, -43.2),
            LatLon(-33.5, -53.0), LatLon(-38.0, -57.5), LatLon(-46.0, -67.5), LatLon(-55.0, -67.5),
            LatLon(-53.0, -74.0), LatLon(-42.0, -74.2), LatLon(-33.0, -71.6), LatLon(-18.5, -70.5),
            LatLon(-12.0, -77.1), LatLon(-4.5, -81.3), LatLon(2.0, -78.8), LatLon(8.5, -77.3)
        )
    )
}
