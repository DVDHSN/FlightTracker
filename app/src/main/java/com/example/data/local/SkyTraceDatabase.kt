package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AirportEntity::class,
        SavedAircraftEntity::class,
        SavedAirportEntity::class,
        SavedRegionEntity::class,
        RecentSearchEntity::class,
        RecentlyViewedEntity::class,
        CachedAircraftEntity::class,
        AircraftMetadataEntity::class,
        MetarCacheEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SkyTraceDatabase : RoomDatabase() {
    abstract fun airportDao(): AirportDao
    abstract fun savedDao(): SavedDao
    abstract fun cachedAircraftDao(): CachedAircraftDao
    abstract fun aircraftMetadataDao(): AircraftMetadataDao
    abstract fun metarDao(): MetarDao

    companion object {
        @Volatile
        private var INSTANCE: SkyTraceDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS aircraft_metadata (
                        icao24 TEXT NOT NULL PRIMARY KEY,
                        registration TEXT,
                        typeCode TEXT,
                        modelName TEXT,
                        manufacturer TEXT,
                        operatorName TEXT,
                        operatorCode TEXT,
                        photoUrl TEXT,
                        photoCredit TEXT,
                        fetchedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS metar_cache (
                        icaoId TEXT NOT NULL PRIMARY KEY,
                        rawOb TEXT NOT NULL,
                        flightCategory TEXT,
                        tempC REAL,
                        dewpointC REAL,
                        windDirDeg INTEGER,
                        windSpeedKt INTEGER,
                        windGustKt INTEGER,
                        visibilityStr TEXT,
                        altimeterHpa REAL,
                        wxString TEXT,
                        obsTimeSec INTEGER,
                        fetchedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS airports")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS airports (
                        code TEXT NOT NULL PRIMARY KEY,
                        iata TEXT NOT NULL,
                        icao TEXT NOT NULL,
                        name TEXT NOT NULL,
                        city TEXT NOT NULL,
                        country TEXT NOT NULL,
                        latitude REAL NOT NULL,
                        longitude REAL NOT NULL,
                        runwayHeadingDeg REAL NOT NULL,
                        isMajorHub INTEGER NOT NULL,
                        airportTier INTEGER NOT NULL DEFAULT 3
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): SkyTraceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SkyTraceDatabase::class.java,
                    "skytrace_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(true)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object AirportSeedData {
    private fun ap(
        iata: String,
        icao: String,
        name: String,
        city: String,
        country: String,
        latitude: Double,
        longitude: Double,
        runwayHeadingDeg: Float,
        isMajorHub: Boolean
    ) = AirportEntity(
        code = iata.ifBlank { icao },
        iata = iata,
        icao = icao,
        name = name,
        city = city,
        country = country,
        latitude = latitude,
        longitude = longitude,
        runwayHeadingDeg = runwayHeadingDeg,
        isMajorHub = isMajorHub,
        airportTier = if (isMajorHub) 1 else 2
    )

    val worldwideAirports = listOf(
        // United Kingdom & Western Europe (Default radar region)
        ap("LHR", "EGLL", "London Heathrow", "London", "United Kingdom", 51.4700, -0.4543, 90f, true),
        ap("LGW", "EGKK", "Gatwick", "London", "United Kingdom", 51.1537, -0.1821, 80f, true),
        ap("LCY", "EGLC", "London City", "London", "United Kingdom", 51.5053, 0.0553, 93f, false),
        ap("STN", "EGSS", "Stansted", "London", "United Kingdom", 51.8860, 0.2389, 44f, false),
        ap("LTN", "EGGW", "Luton", "London", "United Kingdom", 51.8747, -0.3683, 76f, false),
        ap("MAN", "EGCC", "Manchester", "Manchester", "United Kingdom", 53.3537, -2.2750, 52f, true),
        ap("EDI", "EGPH", "Edinburgh", "Edinburgh", "United Kingdom", 55.9508, -3.3615, 62f, false),
        ap("BHX", "EGBB", "Birmingham", "Birmingham", "United Kingdom", 52.4539, -1.7480, 148f, false),
        ap("DUB", "EIDW", "Dublin", "Dublin", "Ireland", 53.4213, -6.2701, 100f, true),
        ap("CDG", "LFPG", "Charles de Gaulle", "Paris", "France", 49.0097, 2.5479, 86f, true),
        ap("ORY", "LFPO", "Paris Orly", "Paris", "France", 48.7233, 2.3794, 62f, false),
        ap("AMS", "EHAM", "Amsterdam Schiphol", "Amsterdam", "Netherlands", 52.3105, 4.7683, 180f, true),
        ap("FRA", "EDDF", "Frankfurt", "Frankfurt", "Germany", 50.0379, 8.5622, 70f, true),
        ap("MUC", "EDDM", "Munich", "Munich", "Germany", 48.3537, 11.7750, 82f, true),
        ap("BER", "EDDB", "Berlin Brandenburg", "Berlin", "Germany", 52.3667, 13.5033, 70f, false),
        ap("ZRH", "LSZH", "Zurich Airport", "Zurich", "Switzerland", 47.4647, 8.5492, 140f, true),
        ap("GVA", "LSGG", "Geneva", "Geneva", "Switzerland", 46.2381, 6.1089, 45f, false),
        ap("BRU", "EBBR", "Brussels", "Brussels", "Belgium", 50.9014, 4.4844, 70f, false),
        ap("MAD", "LEMD", "Adolfo Suárez Madrid-Barajas", "Madrid", "Spain", 40.4983, -3.5676, 145f, true),
        ap("BCN", "LEBL", "Barcelona-El Prat", "Barcelona", "Spain", 41.2974, 2.0833, 68f, true),
        ap("FCO", "LIRF", "Rome Fiumicino", "Rome", "Italy", 41.8003, 12.2389, 160f, true),
        ap("MXP", "LIMC", "Milan Malpensa", "Milan", "Italy", 45.6301, 8.7255, 168f, false),
        ap("LIS", "LPPT", "Humberto Delgado", "Lisbon", "Portugal", 38.7742, -9.1342, 28f, true),
        ap("CPH", "EKCH", "Copenhagen", "Copenhagen", "Denmark", 55.6180, 12.6508, 40f, true),
        ap("OSL", "ENGM", "Oslo Gardermoen", "Oslo", "Norway", 60.1976, 11.1004, 14f, true),
        ap("ARN", "ESSA", "Stockholm Arlanda", "Stockholm", "Sweden", 59.6519, 17.9186, 10f, true),
        ap("VIE", "LOWW", "Vienna International", "Vienna", "Austria", 48.1103, 16.5697, 112f, false),
        ap("ATH", "LGAV", "Athens International", "Athens", "Greece", 37.9364, 23.9445, 34f, false),
        ap("IST", "LTFM", "Istanbul Airport", "Istanbul", "Turkey", 41.2753, 28.7519, 170f, true),

        // Middle East & Africa
        ap("DXB", "OMDB", "Dubai International", "Dubai", "UAE", 25.2532, 55.3657, 120f, true),
        ap("DOH", "OTHH", "Hamad International", "Doha", "Qatar", 25.2731, 51.6081, 160f, true),
        ap("AUH", "OMAA", "Zayed International", "Abu Dhabi", "UAE", 24.4330, 54.6511, 130f, false),
        ap("RUH", "OERK", "King Khalid International", "Riyadh", "Saudi Arabia", 24.9576, 46.6988, 150f, false),
        ap("CAI", "HECA", "Cairo International", "Cairo", "Egypt", 30.1219, 31.4056, 52f, true),
        ap("JNB", "FAOR", "O. R. Tambo International", "Johannesburg", "South Africa", -26.1392, 28.2460, 32f, true),
        ap("ADD", "HAAB", "Bole International", "Addis Ababa", "Ethiopia", 8.9779, 38.7993, 72f, true),
        ap("CMN", "GMMN", "Mohammed V", "Casablanca", "Morocco", 33.3675, -7.5899, 168f, false),

        // Asia-Pacific
        ap("SIN", "WSSS", "Singapore Changi", "Singapore", "Singapore", 1.3644, 103.9915, 22f, true),
        ap("KUL", "WMKK", "Kuala Lumpur International", "Kuala Lumpur", "Malaysia", 2.7456, 101.7072, 144f, true),
        ap("BKK", "VTBS", "Suvarnabhumi", "Bangkok", "Thailand", 13.6900, 100.7501, 12f, true),
        ap("HKG", "VHHH", "Hong Kong International", "Hong Kong", "China", 22.3080, 113.9185, 74f, true),
        ap("PEK", "ZBAA", "Beijing Capital", "Beijing", "China", 40.0799, 116.6031, 180f, true),
        ap("PVG", "ZSPD", "Shanghai Pudong", "Shanghai", "China", 31.1443, 121.8083, 168f, true),
        ap("HND", "RJTT", "Tokyo Haneda", "Tokyo", "Japan", 35.5494, 139.7798, 160f, true),
        ap("NRT", "RJAA", "Tokyo Narita", "Tokyo", "Japan", 35.7720, 140.3929, 155f, true),
        ap("ICN", "RKSI", "Incheon International", "Seoul", "South Korea", 37.4602, 126.4407, 152f, true),
        ap("TPE", "RCTP", "Taiwan Taoyuan", "Taipei", "Taiwan", 25.0797, 121.2342, 52f, true),
        ap("DEL", "VIDP", "Indira Gandhi International", "New Delhi", "India", 28.5562, 77.1000, 108f, true),
        ap("BOM", "VABB", "Chhatrapati Shivaji Maharaj", "Mumbai", "India", 19.0896, 72.8656, 90f, true),
        ap("CGK", "WIII", "Soekarno-Hatta", "Jakarta", "Indonesia", -6.1256, 106.6559, 68f, true),
        ap("SYD", "YSSY", "Sydney Kingsford Smith", "Sydney", "Australia", -33.9399, 151.1753, 158f, true),
        ap("MEL", "YMML", "Melbourne Airport", "Melbourne", "Australia", -37.6690, 144.8410, 160f, true),
        ap("AKL", "NZAA", "Auckland Airport", "Auckland", "New Zealand", -37.0082, 174.7850, 50f, true),

        // North & South America
        ap("JFK", "KJFK", "John F. Kennedy", "New York", "United States", 40.6413, -73.7781, 44f, true),
        ap("EWR", "KEWR", "Newark Liberty", "Newark", "United States", 40.6895, -74.1745, 38f, true),
        ap("LGA", "KLGA", "LaGuardia", "New York", "United States", 40.7769, -73.8740, 44f, false),
        ap("ATL", "KATL", "Hartsfield-Jackson", "Atlanta", "United States", 33.6407, -84.4277, 90f, true),
        ap("ORD", "KORD", "O'Hare International", "Chicago", "United States", 41.9742, -87.9073, 94f, true),
        ap("DFW", "KDFW", "Dallas Fort Worth", "Dallas", "United States", 32.8998, -97.0403, 175f, true),
        ap("LAX", "KLAX", "Los Angeles International", "Los Angeles", "United States", 33.9416, -118.4085, 70f, true),
        ap("SFO", "KSFO", "San Francisco International", "San Francisco", "United States", 37.6213, -122.3790, 102f, true),
        ap("MIA", "KMIA", "Miami International", "Miami", "United States", 25.7959, -80.2870, 90f, true),
        ap("SEA", "KSEA", "Seattle-Tacoma", "Seattle", "United States", 47.4502, -122.3088, 162f, false),
        ap("YYZ", "CYYZ", "Toronto Pearson", "Toronto", "Canada", 43.6777, -79.6248, 56f, true),
        ap("YVR", "CYVR", "Vancouver International", "Vancouver", "Canada", 49.1967, -123.1815, 80f, false),
        ap("MEX", "MMMX", "Mexico City Benito Juárez", "Mexico City", "Mexico", 19.4361, -99.0719, 50f, true),
        ap("GRU", "SBGR", "São Paulo-Guarulhos", "São Paulo", "Brazil", -23.4356, -46.4731, 94f, true),
        ap("BOG", "SKBO", "El Dorado International", "Bogotá", "Colombia", 4.7016, -74.1469, 132f, true),
        ap("SCL", "SCEL", "Arturo Merino Benítez", "Santiago", "Chile", -33.3930, -70.7858, 172f, false)
    )

    val defaultRegions = listOf(
        SavedRegionEntity(
            id = "english_channel",
            name = "English Channel",
            centerLat = 50.85,
            centerLon = 0.25,
            zoom = 5.8f,
            savedAtMillis = 1L
        )
    )
}
