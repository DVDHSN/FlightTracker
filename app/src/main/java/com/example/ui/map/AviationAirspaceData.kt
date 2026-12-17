package com.example.ui.map

data class NavAidFix(
    val ident: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val kind: String // "VOR" or "FIX"
)

data class AirspaceSector(
    val name: String,
    val airspaceClass: String,
    val centerLat: Double,
    val centerLon: Double,
    val radiusNm: Double
)

object AviationAirspaceData {
    val globalNavaids: List<NavAidFix> = listOf(
        NavAidFix("LAM", "Lambourne VOR", 51.6461, 0.1517, "VOR"),
        NavAidFix("BIG", "Biggin VOR", 51.3308, 0.0347, "VOR"),
        NavAidFix("OCK", "Ockham VOR", 51.3050, -0.4472, "VOR"),
        NavAidFix("BNN", "Bovingdon VOR", 51.7261, -0.5497, "VOR"),
        NavAidFix("DET", "Detling VOR", 51.3039, 0.5972, "VOR"),
        NavAidFix("CPT", "Compton VOR", 51.4917, -1.2197, "VOR"),
        NavAidFix("SFD", "Seaford VOR", 50.7606, 0.1219, "VOR"),
        NavAidFix("DVR", "Dover VOR", 51.1625, 1.3592, "VOR"),
        NavAidFix("CLN", "Clacton VOR", 51.8486, 1.1475, "VOR"),
        NavAidFix("SPL", "Schiphol VOR", 52.3322, 4.7056, "VOR"),
        NavAidFix("PGS", "Paris Charles de Gaulle VOR", 49.0197, 2.5572, "VOR"),
        NavAidFix("FFM", "Frankfurt VOR", 50.0536, 8.6372, "VOR"),
        NavAidFix("KLO", "Kloten VOR", 47.4581, 8.5453, "VOR"),
        NavAidFix("JFK", "Kennedy VOR", 40.6328, -73.7714, "VOR"),
        NavAidFix("LAX", "Los Angeles VOR", 33.9331, -118.4320, "VOR"),
        NavAidFix("DXB", "Dubai VOR", 25.2508, 55.3578, "VOR"),
        NavAidFix("SIN", "Sinjon VOR", 1.2231, 103.8542, "VOR"),
        NavAidFix("HND", "Haneda VOR", 35.5567, 139.7764, "VOR")
    )

    val tmaSectors: List<AirspaceSector> = listOf(
        AirspaceSector("LONDON TMA", "A", 51.48, -0.15, 38.0),
        AirspaceSector("PARIS TMA", "A", 48.95, 2.48, 35.0),
        AirspaceSector("AMSTERDAM TMA", "A", 52.31, 4.77, 30.0),
        AirspaceSector("FRANKFURT TMA", "C", 50.04, 8.56, 32.0),
        AirspaceSector("NY CLASS B", "B", 40.68, -73.92, 30.0),
        AirspaceSector("LA CLASS B", "B", 33.94, -118.40, 28.0),
        AirspaceSector("DUBAI TMA", "C", 25.25, 55.37, 30.0),
        AirspaceSector("SINGAPORE TMA", "C", 1.36, 103.99, 28.0),
        AirspaceSector("TOKYO TMA", "C", 35.60, 139.85, 34.0)
    )
}
