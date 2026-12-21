package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "digest_entries")
data class DigestEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val appLabel: String,
    val category: String,
    val snippet: String = "", // Empty in metadata-only mode
    val timestampMillis: Long = System.currentTimeMillis(),
    val dateKey: String
)

@Entity(tableName = "attention_rules")
data class AttentionRuleEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val monitored: Boolean = true,
    val focusOnlyNudge: Boolean = true
)

@Entity(tableName = "nudge_logs")
data class NudgeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val message: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "scheduled_reminders")
data class ScheduledReminderEntity(
    @PrimaryKey val requestCode: Int,
    val itemId: String,
    val title: String,
    val triggerAtMillis: Long,
    val reminderMode: String,
    val isExact: Boolean
)

@Dao
interface DigestDao {
    @Query("SELECT * FROM digest_entries ORDER BY timestampMillis DESC LIMIT 200")
    fun observeEntries(): Flow<List<DigestEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: DigestEntryEntity)

    @Query("DELETE FROM digest_entries")
    suspend fun clearAllEntries()

    @Query("DELETE FROM digest_entries WHERE id = :id")
    suspend fun deleteEntry(id: Long)

    @Query("SELECT * FROM attention_rules ORDER BY appLabel ASC")
    fun observeRules(): Flow<List<AttentionRuleEntity>>

    @Query("SELECT * FROM attention_rules WHERE packageName = :pkg LIMIT 1")
    suspend fun getRule(pkg: String): AttentionRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AttentionRuleEntity)

    @Query("DELETE FROM attention_rules WHERE packageName = :pkg")
    suspend fun deleteRule(pkg: String)

    @Query("SELECT * FROM nudge_logs ORDER BY timestampMillis DESC LIMIT 50")
    fun observeNudges(): Flow<List<NudgeLogEntity>>

    @Query("SELECT MAX(timestampMillis) FROM nudge_logs")
    suspend fun getLastNudgeTimestamp(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNudge(nudge: NudgeLogEntity)

    @Query("DELETE FROM nudge_logs")
    suspend fun clearNudges()

    @Query("SELECT * FROM scheduled_reminders ORDER BY triggerAtMillis ASC")
    fun observeReminders(): Flow<List<ScheduledReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ScheduledReminderEntity)

    @Query("DELETE FROM scheduled_reminders WHERE itemId = :itemId")
    suspend fun deleteRemindersForItem(itemId: String)
}

@Database(
    entities = [
        DigestEntryEntity::class,
        AttentionRuleEntity::class,
        NudgeLogEntity::class,
        ScheduledReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class UnfoldLocalDb : RoomDatabase() {
    abstract fun digestDao(): DigestDao

    companion object {
        @Volatile
        private var INSTANCE: UnfoldLocalDb? = null

        fun getInstance(context: Context): UnfoldLocalDb =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UnfoldLocalDb::class.java,
                    "unfold_device_only.db"
                ).build().also { INSTANCE = it }
            }
    }
}
