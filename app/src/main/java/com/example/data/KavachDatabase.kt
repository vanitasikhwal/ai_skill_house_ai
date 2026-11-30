package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface KavachDao {

    @Query("SELECT * FROM safety_preferences WHERE id = 'preferences' LIMIT 1")
    fun observePreferences(): Flow<SafetyPreferences?>

    @Query("SELECT * FROM safety_preferences WHERE id = 'preferences' LIMIT 1")
    suspend fun getPreferencesOnce(): SafetyPreferences?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(preferences: SafetyPreferences)

    @Query("SELECT * FROM trusted_contacts ORDER BY emergencyRelay ASC, primaryGuardian DESC, createdAtMillis ASC")
    fun observeContacts(): Flow<List<TrustedContact>>

    @Query("SELECT COUNT(*) FROM trusted_contacts")
    suspend fun getContactCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: TrustedContact)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertContactsIgnore(contacts: List<TrustedContact>)

    @Query("UPDATE trusted_contacts SET statusLabel = :statusLabel, updatedAtMillis = :updatedAtMillis WHERE id = :contactId")
    suspend fun updateContactStatus(contactId: String, statusLabel: String, updatedAtMillis: Long)

    @Query("DELETE FROM trusted_contacts WHERE id = :contactId")
    suspend fun deleteContactById(contactId: String)

    @Query("SELECT * FROM safe_walk_sessions WHERE status = 'ACTIVE' ORDER BY createdAtMillis DESC LIMIT 1")
    fun observeActiveSafeWalk(): Flow<SafeWalkSession?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSafeWalk(session: SafeWalkSession)

    @Query("UPDATE safe_walk_sessions SET status = :status, updatedAtMillis = :updatedAtMillis WHERE id = :walkId")
    suspend fun updateSafeWalkStatus(walkId: String, status: String, updatedAtMillis: Long)

    @Query("SELECT * FROM sos_incidents WHERE status = 'ACTIVE' ORDER BY createdAtMillis DESC LIMIT 1")
    fun observeActiveSosIncident(): Flow<SosIncident?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSosIncident(incident: SosIncident)

    @Query("UPDATE sos_incidents SET status = :status, updatedAtMillis = :updatedAtMillis WHERE id = :incidentId")
    suspend fun updateSosIncidentStatus(incidentId: String, status: String, updatedAtMillis: Long)
}

@Database(
    entities = [
        SafetyPreferences::class,
        TrustedContact::class,
        SafeWalkSession::class,
        SosIncident::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KavachDatabase : RoomDatabase() {
    abstract fun kavachDao(): KavachDao

    companion object {
        @Volatile
        private var INSTANCE: KavachDatabase? = null

        fun getInstance(context: Context): KavachDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KavachDatabase::class.java,
                    "kavach_safety.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
