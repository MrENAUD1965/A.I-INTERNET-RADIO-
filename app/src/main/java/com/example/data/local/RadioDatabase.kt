package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.RadioStation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "favorite_stations")
data class FavoriteStationEntity(
    @PrimaryKey val stationUuid: String,
    val name: String,
    val streamUrl: String,
    val homepage: String,
    val favicon: String,
    val country: String,
    val countryCode: String,
    val state: String,
    val language: String,
    val tagsCsv: String,
    val codec: String,
    val bitrate: Int,
    val votes: Int,
    val clickCount: Int,
    val isHls: Boolean,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_stations")
data class RecentStationEntity(
    @PrimaryKey val stationUuid: String,
    val name: String,
    val streamUrl: String,
    val homepage: String,
    val favicon: String,
    val country: String,
    val countryCode: String,
    val state: String,
    val language: String,
    val tagsCsv: String,
    val codec: String,
    val bitrate: Int,
    val votes: Int,
    val clickCount: Int,
    val isHls: Boolean,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey val queryText: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface RadioDao {
    @Query("SELECT * FROM favorite_stations ORDER BY savedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteStationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(station: FavoriteStationEntity)

    @Query("DELETE FROM favorite_stations WHERE stationUuid = :uuid")
    suspend fun deleteFavorite(uuid: String)

    @Query("SELECT * FROM recent_stations ORDER BY playedAt DESC LIMIT 25")
    fun observeRecents(): Flow<List<RecentStationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecent(station: RecentStationEntity)

    @Query("DELETE FROM recent_stations")
    suspend fun clearRecents()

    @Query("SELECT * FROM scan_history ORDER BY createdAt DESC LIMIT 10")
    fun observeScanHistory(): Flow<List<ScanHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScanQuery(entry: ScanHistoryEntity)
}

@Database(
    entities = [
        FavoriteStationEntity::class,
        RecentStationEntity::class,
        ScanHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RadioDatabase : RoomDatabase() {
    abstract fun radioDao(): RadioDao

    companion object {
        @Volatile
        private var INSTANCE: RadioDatabase? = null

        fun getInstance(context: Context): RadioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RadioDatabase::class.java,
                    "wavescan_radio.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class RadioLocalRepository(private val dao: RadioDao) {
    val favorites: Flow<List<RadioStation>> = dao.observeFavorites().map { list ->
        list.map { it.toDomain() }
    }

    val favoriteIds: Flow<Set<String>> = dao.observeFavorites().map { list ->
        list.map { it.stationUuid }.toSet()
    }

    val recents: Flow<List<RadioStation>> = dao.observeRecents().map { list ->
        list.map { it.toDomain() }
    }

    val scanHistory: Flow<List<String>> = dao.observeScanHistory().map { list ->
        list.map { it.queryText }
    }

    suspend fun toggleFavorite(station: RadioStation, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.deleteFavorite(station.stationUuid)
        } else {
            dao.upsertFavorite(station.toFavoriteEntity())
        }
    }

    suspend fun recordRecent(station: RadioStation) {
        dao.upsertRecent(station.toRecentEntity())
    }

    suspend fun clearRecents() {
        dao.clearRecents()
    }

    suspend fun recordScanQuery(query: String) {
        val clean = query.trim()
        if (clean.isNotEmpty()) {
            dao.upsertScanQuery(ScanHistoryEntity(queryText = clean))
        }
    }
}

private fun FavoriteStationEntity.toDomain() = RadioStation(
    stationUuid = stationUuid,
    name = name,
    streamUrl = streamUrl,
    homepage = homepage,
    favicon = favicon,
    country = country,
    countryCode = countryCode,
    state = state,
    language = language,
    tags = tagsCsv.split(",").filter { it.isNotBlank() },
    codec = codec,
    bitrate = bitrate,
    votes = votes,
    clickCount = clickCount,
    isHls = isHls
)

private fun RecentStationEntity.toDomain() = RadioStation(
    stationUuid = stationUuid,
    name = name,
    streamUrl = streamUrl,
    homepage = homepage,
    favicon = favicon,
    country = country,
    countryCode = countryCode,
    state = state,
    language = language,
    tags = tagsCsv.split(",").filter { it.isNotBlank() },
    codec = codec,
    bitrate = bitrate,
    votes = votes,
    clickCount = clickCount,
    isHls = isHls
)

private fun RadioStation.toFavoriteEntity() = FavoriteStationEntity(
    stationUuid = stationUuid,
    name = name,
    streamUrl = streamUrl,
    homepage = homepage,
    favicon = favicon,
    country = country,
    countryCode = countryCode,
    state = state,
    language = language,
    tagsCsv = tags.joinToString(","),
    codec = codec,
    bitrate = bitrate,
    votes = votes,
    clickCount = clickCount,
    isHls = isHls
)

private fun RadioStation.toRecentEntity() = RecentStationEntity(
    stationUuid = stationUuid,
    name = name,
    streamUrl = streamUrl,
    homepage = homepage,
    favicon = favicon,
    country = country,
    countryCode = countryCode,
    state = state,
    language = language,
    tagsCsv = tags.joinToString(","),
    codec = codec,
    bitrate = bitrate,
    votes = votes,
    clickCount = clickCount,
    isHls = isHls
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wavescan_prefs")

data class StoredPrefs(
    val localCountryCode: String = "",
    val localCountryName: String = "",
    val scanDwellSeconds: Int = 8
)

class UserPreferencesRepository(private val context: Context) {
    private val keyCountryCode = stringPreferencesKey("local_country_code")
    private val keyCountryName = stringPreferencesKey("local_country_name")
    private val keyDwellSeconds = intPreferencesKey("scan_dwell_seconds")

    val prefs: Flow<StoredPrefs> = context.dataStore.data.map { p ->
        StoredPrefs(
            localCountryCode = p[keyCountryCode].orEmpty(),
            localCountryName = p[keyCountryName].orEmpty(),
            scanDwellSeconds = p[keyDwellSeconds] ?: 8
        )
    }

    suspend fun setLocalRegion(code: String, name: String) {
        context.dataStore.edit { p ->
            p[keyCountryCode] = code.uppercase()
            p[keyCountryName] = name
        }
    }

    suspend fun setScanDwellSeconds(seconds: Int) {
        context.dataStore.edit { p ->
            p[keyDwellSeconds] = seconds.coerceIn(5, 20)
        }
    }
}
