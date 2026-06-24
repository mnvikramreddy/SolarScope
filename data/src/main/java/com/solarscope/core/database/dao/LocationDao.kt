package com.solarscope.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.solarscope.core.database.entity.LocationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {

    // ─── Flows (reactive) ────────────────────────────────────────────────────

    @Query("SELECT * FROM locations ORDER BY name ASC")
    fun observeAll(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE isFavorite = 1 ORDER BY name ASC")
    fun observeFavorites(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE id = :id")
    fun observeById(id: String): Flow<LocationEntity?>

    // ─── One-shot queries ────────────────────────────────────────────────────

    @Query("SELECT * FROM locations WHERE id = :id")
    suspend fun getById(id: String): LocationEntity?

    @Query("SELECT COUNT(*) FROM locations")
    suspend fun countAll(): Int


    @Query("SELECT * FROM locations")
    suspend fun getAll(): List<LocationEntity>

    @Query("DELETE FROM locations WHERE id LIKE '%' || :id || '%'")
    suspend fun deleteById(id: String)

    /** Used by PagingSource for the empty-search (browse all) case. */
    @Query("SELECT * FROM locations ORDER BY name ASC LIMIT :limit OFFSET :offset")
    suspend fun getAllPaged(limit: Int, offset: Int): List<LocationEntity>

    /**
     * Used by PagingSource for offline search fallback.
     * Matches on city name OR country code (case-insensitive via LIKE).
     */
    @Query(
        """
        SELECT * FROM locations
        WHERE name LIKE '%' || :query || '%'
           OR country LIKE '%' || :query || '%'
        ORDER BY name ASC
        LIMIT :limit OFFSET :offset
    """
    )
    suspend fun searchByName(query: String, limit: Int, offset: Int): List<LocationEntity>

    // ─── Writes ───────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(locations: List<LocationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(location: LocationEntity)

    @Query("UPDATE locations SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query(
        """
        UPDATE locations SET
            temperature = :temperature,
            feelsLike = :feelsLike,
            uvIndex = :uvIndex,
            cloudCover = :cloudCover,
            sunshineHours = :sunshineHours,
            weatherDescription = :weatherDescription,
            weatherIcon = :weatherIcon,
            sunriseEpoch = :sunriseEpoch,
            sunsetEpoch = :sunsetEpoch,
            lastUpdated = :lastUpdated
         WHERE id = :id
        """
    )
    suspend fun updateWeatherData(
        id: String,
        temperature: Double,
        feelsLike: Double,
        uvIndex: Double,
        cloudCover: Int,
        sunshineHours: Double,
        weatherDescription: String,
        weatherIcon: String,
        sunriseEpoch: Long,
        sunsetEpoch: Long,
        lastUpdated: Long
    )


    @Query("""
    SELECT * FROM locations
    WHERE (:rating IS NULL 
        OR (:rating = 'LOW'       AND (CAST(uvIndex AS REAL)/11.0*40 + (100-cloudCover)/100.0*35 + CAST(sunshineHours AS REAL)/16.0*25) BETWEEN 0 AND 30)
        OR (:rating = 'MODERATE'  AND (CAST(uvIndex AS REAL)/11.0*40 + (100-cloudCover)/100.0*35 + CAST(sunshineHours AS REAL)/16.0*25) BETWEEN 31 AND 60)
        OR (:rating = 'HIGH'      AND (CAST(uvIndex AS REAL)/11.0*40 + (100-cloudCover)/100.0*35 + CAST(sunshineHours AS REAL)/16.0*25) BETWEEN 61 AND 80)
        OR (:rating = 'EXCELLENT' AND (CAST(uvIndex AS REAL)/11.0*40 + (100-cloudCover)/100.0*35 + CAST(sunshineHours AS REAL)/16.0*25) BETWEEN 81 AND 100))
    ORDER BY
        CASE WHEN :sortOrder = 'SOLAR_SCORE_DESC' THEN
            (CAST(uvIndex AS REAL)/11.0*40 + (100-cloudCover)/100.0*35 + CAST(sunshineHours AS REAL)/16.0*25)
        END DESC,
        CASE WHEN :sortOrder = 'NAME_ASC' THEN name END ASC,
        CASE WHEN :sortOrder = 'TEMPERATURE_DESC' THEN temperature END DESC
""")
    fun pagingSource(sortOrder: String, rating: String?): PagingSource<Int, LocationEntity>
}
