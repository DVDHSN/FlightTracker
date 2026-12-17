package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AirportDao {
    @Query("SELECT * FROM airports")
    fun getAllAirports(): Flow<List<AirportEntity>>

    @Query("SELECT COUNT(*) FROM airports")
    suspend fun countAirports(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(airports: List<AirportEntity>)

    @Query("DELETE FROM airports")
    suspend fun deleteAllAirports()

    @Transaction
    suspend fun replaceAll(airports: List<AirportEntity>) {
        deleteAllAirports()
        insertAll(airports)
    }
}

@Dao
interface SavedDao {
    @Query("SELECT * FROM saved_aircraft ORDER BY savedAtMillis DESC")
    fun getSavedAircraft(): Flow<List<SavedAircraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedAircraft(item: SavedAircraftEntity)

    @Query("DELETE FROM saved_aircraft WHERE icao24 = :icao24")
    suspend fun deleteSavedAircraft(icao24: String)

    @Query("SELECT * FROM saved_airports ORDER BY savedAtMillis DESC")
    fun getSavedAirports(): Flow<List<SavedAirportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedAirport(item: SavedAirportEntity)

    @Query("DELETE FROM saved_airports WHERE iata = :iata")
    suspend fun deleteSavedAirport(iata: String)

    @Query("SELECT * FROM saved_regions ORDER BY savedAtMillis DESC")
    fun getSavedRegions(): Flow<List<SavedRegionEntity>>

    @Query("SELECT COUNT(*) FROM saved_regions")
    suspend fun countSavedRegions(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedRegion(region: SavedRegionEntity)

    @Query("DELETE FROM saved_regions WHERE id = :id")
    suspend fun deleteSavedRegion(id: String)

    @Query("SELECT * FROM recent_searches ORDER BY timestampMillis DESC LIMIT 10")
    fun getRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentSearch(search: RecentSearchEntity)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()

    @Query("SELECT * FROM recently_viewed ORDER BY viewedAtMillis DESC LIMIT 10")
    fun getRecentlyViewed(): Flow<List<RecentlyViewedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentlyViewed(item: RecentlyViewedEntity)
}

@Dao
interface CachedAircraftDao {
    @Query("SELECT * FROM cached_aircraft")
    fun getCachedAircraft(): Flow<List<CachedAircraftEntity>>

    @Query("SELECT * FROM cached_aircraft")
    suspend fun getCachedAircraftOnce(): List<CachedAircraftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedAircraftEntity>)

    @Query("DELETE FROM cached_aircraft WHERE cachedAtMillis < :olderThanMillis")
    suspend fun pruneOlderThan(olderThanMillis: Long)
}

@Dao
interface AircraftMetadataDao {
    @Query("SELECT * FROM aircraft_metadata WHERE icao24 = :icao24 LIMIT 1")
    suspend fun getByIcao(icao24: String): AircraftMetadataEntity?

    @Query("SELECT * FROM aircraft_metadata")
    fun observeAll(): Flow<List<AircraftMetadataEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AircraftMetadataEntity)
}

@Dao
interface MetarDao {
    @Query("SELECT * FROM metar_cache WHERE icaoId = :icaoId LIMIT 1")
    suspend fun getByIcao(icaoId: String): MetarCacheEntity?

    @Query("SELECT * FROM metar_cache")
    fun observeAll(): Flow<List<MetarCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MetarCacheEntity)
}

@Dao
interface SpottedLogDao {
    @Query("SELECT * FROM spotted_logs ORDER BY spottedAtMillis DESC")
    fun observeAll(): Flow<List<SpottedLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SpottedLogEntity)

    @Query("DELETE FROM spotted_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}
