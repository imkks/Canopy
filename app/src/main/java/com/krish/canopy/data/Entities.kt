package com.krish.canopy.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow

/**
 * Room persistence mirroring [AppState] (content pack excluded — it ships in
 * assets). The data set is tiny (one user, local-only), so the repository
 * rewrites all tables in one transaction on every update; see
 * [CanopyRepository].
 *
 * String lists are stored joined with U+001F (unit separator), which cannot
 * appear in typed user text in practice. Empty list <-> empty string.
 */
class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>): String = value.joinToString(SEPARATOR)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split(SEPARATOR)

    companion object {
        const val SEPARATOR: String = "\u001F"
    }
}

/** Single-row table; [id] is always 1. Mind points live here with the profile. */
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val startDateEpochDay: Long,
    val reasons: List<String>,
    val letter: String,
    val quizScore: Int,
    val pattern: String,
    val mindPoints: Int,
)

@Entity(tableName = "check_ins")
data class CheckInEntity(
    @PrimaryKey val dateEpochDay: Long,
    val mood: Int,
    val emotions: List<String>,
    val tempted: Boolean,
    val whenLabel: String,
    val whyLabel: String,
    val note: String,
)

@Entity(tableName = "sos_sessions")
data class SosSessionEntity(
    @PrimaryKey val id: String,
    val timestampMillis: Long,
    val trigger: String,
    val intensityBefore: Int,
    val intensityAfter: Int,
    val outcome: String,
    val durationSec: Int,
)

@Entity(tableName = "journal")
data class JournalEntity(
    @PrimaryKey val id: String,
    val timestampMillis: Long,
    val title: String,
    val body: String,
    val kind: String,
)

/**
 * Generic completion/favourite/download sets, discriminated by [kind]:
 * "exercise" | "lesson" | "session" | "courseDownload" | "favouriteAffirmation".
 */
@Entity(tableName = "completions", primaryKeys = ["kind", "itemId"])
data class CompletionEntity(
    val kind: String,
    val itemId: String,
)

@Entity(tableName = "worksheet_answers")
data class WorksheetAnswerEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "blocker_items")
data class BlockerItemEntity(
    @PrimaryKey val id: String,
    val label: String,
    val kind: String,
    val allowed: Boolean,
    val enabled: Boolean,
    /** Preserves list order across rewrites. */
    val sortOrder: Int,
)

/**
 * Key-value settings: "premiumUnlocked", "pinHash" (absent = no PIN),
 * "onboarded", and reminders ("morningEnabled", "morningHour", ...).
 * Booleans/ints are stored as their string forms.
 */
@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile WHERE id = 1")
    fun observe(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE id = 1")
    suspend fun get(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ProfileEntity)

    @Query("DELETE FROM profile")
    suspend fun deleteAll()
}

@Dao
interface CheckInDao {
    @Query("SELECT * FROM check_ins ORDER BY dateEpochDay ASC")
    fun observeAll(): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins ORDER BY dateEpochDay ASC")
    suspend fun getAll(): List<CheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CheckInEntity>)

    @Query("DELETE FROM check_ins")
    suspend fun deleteAll()
}

@Dao
interface SosSessionDao {
    @Query("SELECT * FROM sos_sessions ORDER BY timestampMillis ASC")
    fun observeAll(): Flow<List<SosSessionEntity>>

    @Query("SELECT * FROM sos_sessions ORDER BY timestampMillis ASC")
    suspend fun getAll(): List<SosSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SosSessionEntity>)

    @Query("DELETE FROM sos_sessions")
    suspend fun deleteAll()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal ORDER BY timestampMillis ASC")
    fun observeAll(): Flow<List<JournalEntity>>

    @Query("SELECT * FROM journal ORDER BY timestampMillis ASC")
    suspend fun getAll(): List<JournalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<JournalEntity>)

    @Query("DELETE FROM journal")
    suspend fun deleteAll()
}

@Dao
interface CompletionDao {
    @Query("SELECT * FROM completions")
    fun observeAll(): Flow<List<CompletionEntity>>

    @Query("SELECT * FROM completions")
    suspend fun getAll(): List<CompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CompletionEntity>)

    @Query("DELETE FROM completions")
    suspend fun deleteAll()
}

@Dao
interface WorksheetAnswerDao {
    @Query("SELECT * FROM worksheet_answers")
    fun observeAll(): Flow<List<WorksheetAnswerEntity>>

    @Query("SELECT * FROM worksheet_answers")
    suspend fun getAll(): List<WorksheetAnswerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<WorksheetAnswerEntity>)

    @Query("DELETE FROM worksheet_answers")
    suspend fun deleteAll()
}

@Dao
interface BlockerItemDao {
    @Query("SELECT * FROM blocker_items ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<BlockerItemEntity>>

    @Query("SELECT * FROM blocker_items ORDER BY sortOrder ASC")
    suspend fun getAll(): List<BlockerItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<BlockerItemEntity>)

    @Query("DELETE FROM blocker_items")
    suspend fun deleteAll()
}

@Dao
interface SettingDao {
    @Query("SELECT * FROM settings")
    fun observeAll(): Flow<List<SettingEntity>>

    @Query("SELECT * FROM settings")
    suspend fun getAll(): List<SettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SettingEntity>)

    @Query("DELETE FROM settings")
    suspend fun deleteAll()
}

@Database(
    entities = [
        ProfileEntity::class,
        CheckInEntity::class,
        SosSessionEntity::class,
        JournalEntity::class,
        CompletionEntity::class,
        WorksheetAnswerEntity::class,
        BlockerItemEntity::class,
        SettingEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class CanopyDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun checkInDao(): CheckInDao
    abstract fun sosSessionDao(): SosSessionDao
    abstract fun journalDao(): JournalDao
    abstract fun completionDao(): CompletionDao
    abstract fun worksheetAnswerDao(): WorksheetAnswerDao
    abstract fun blockerItemDao(): BlockerItemDao
    abstract fun settingDao(): SettingDao
}
