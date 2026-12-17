package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AirportCatalogLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("FlightTracker", appName)
    }

    @Test
    fun `bundled worldwide airport catalog loads cleanly from assets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = AirportCatalogLoader.loadFromAssets(context)
        assertTrue("Expected >= 1000 airports in catalog, got ${catalog.size}", catalog.size >= 1000)

        val codes = catalog.map { it.code }
        assertEquals("Airport codes must be unique", catalog.size, codes.toSet().size)
        assertTrue(catalog.all { it.code.isNotBlank() && it.name.isNotBlank() })
        assertTrue(catalog.all { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 })

        val hubs = catalog.count { it.airportTier == 1 }
        assertTrue("Expected substantial Tier 1 hub coverage, got $hubs", hubs >= 100)
        assertTrue(catalog.any { it.iata == "LHR" && it.icao == "EGLL" })
        assertTrue(catalog.any { it.iata == "JFK" && it.icao == "KJFK" })
        assertTrue(catalog.any { it.iata == "SYD" && it.icao == "YSSY" })
    }
}
