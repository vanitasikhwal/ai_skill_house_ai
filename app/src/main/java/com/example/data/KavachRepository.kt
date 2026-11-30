package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class KavachRepository(private val dao: KavachDao) {

    fun observePreferences(): Flow<SafetyPreferences> =
        dao.observePreferences().map { it ?: SafetyPreferences() }

    fun observeContacts(): Flow<List<TrustedContact>> = dao.observeContacts()

    fun observeActiveSafeWalk(): Flow<SafeWalkSession?> = dao.observeActiveSafeWalk()

    fun observeActiveSosIncident(): Flow<SosIncident?> = dao.observeActiveSosIncident()

    suspend fun ensureSeeded(): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        if (dao.getPreferencesOnce() == null) {
            dao.upsertPreferences(SafetyPreferences(createdAtMillis = now, updatedAtMillis = now))
        }
        if (dao.getContactCount() == 0) {
            val defaults = listOf(
                TrustedContact(
                    id = "guardian_mom",
                    name = "Mom",
                    relation = "Primary • Mother",
                    phone = "+91 98230 44129",
                    channelsLabel = "Call & SMS enabled",
                    primaryGuardian = true,
                    emergencyRelay = false,
                    avatarUrl = KavachAssets.MOM_CIRCLE_AVATAR_URL,
                    statusLabel = "Connected Live",
                    createdAtMillis = now + 1,
                    updatedAtMillis = now + 1,
                ),
                TrustedContact(
                    id = "guardian_priya",
                    name = "Priya Sharma",
                    relation = "Sister",
                    phone = "+91 98114 77210",
                    channelsLabel = "Call, SMS & Live GPS",
                    primaryGuardian = false,
                    emergencyRelay = false,
                    avatarUrl = KavachAssets.PRIYA_CIRCLE_AVATAR_URL,
                    statusLabel = "Connected Live",
                    createdAtMillis = now + 2,
                    updatedAtMillis = now + 2,
                ),
                TrustedContact(
                    id = "guardian_ananya",
                    name = "Ananya Verma",
                    relation = "Best Friend",
                    phone = "+91 97654 22890",
                    channelsLabel = "WhatsApp & Push enabled",
                    primaryGuardian = false,
                    emergencyRelay = false,
                    avatarUrl = KavachAssets.ANANYA_CIRCLE_AVATAR_URL,
                    statusLabel = "Standby Ready",
                    createdAtMillis = now + 3,
                    updatedAtMillis = now + 3,
                ),
                TrustedContact(
                    id = "guardian_112",
                    name = "Local Emergency (112)",
                    relation = "Direct Dispatch",
                    phone = "112",
                    channelsLabel = "Automated location relay",
                    primaryGuardian = false,
                    emergencyRelay = true,
                    avatarUrl = null,
                    statusLabel = "Always Active",
                    createdAtMillis = now + 4,
                    updatedAtMillis = now + 4,
                ),
            )
            dao.insertContactsIgnore(defaults)
        }
    }

    suspend fun updatePreferences(transform: (SafetyPreferences) -> SafetyPreferences): Result<Unit> =
        runCatching {
            val current = dao.getPreferencesOnce() ?: SafetyPreferences()
            val updated = transform(current).copy(
                id = "preferences",
                updatedAtMillis = System.currentTimeMillis(),
            )
            dao.upsertPreferences(updated)
        }

    suspend fun addContact(
        name: String,
        phone: String,
        relation: String,
    ): Result<TrustedContact> = runCatching {
        val cleanName = name.trim().take(80)
        val cleanPhone = phone.trim().take(30)
        val cleanRelation = relation.trim().take(40).ifEmpty { "Family" }
        require(cleanName.isNotEmpty()) { "Guardian name is required" }
        require(cleanPhone.length >= 3) { "Valid phone number is required" }

        val now = System.currentTimeMillis()
        val contact = TrustedContact(
            id = "guardian_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            relation = cleanRelation,
            phone = cleanPhone,
            channelsLabel = "Call, SMS & Live GPS",
            primaryGuardian = false,
            emergencyRelay = false,
            avatarUrl = null,
            statusLabel = "Ping Verified",
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        dao.insertContact(contact)
        contact
    }

    suspend fun pingContact(contactId: String): Result<Unit> = runCatching {
        dao.updateContactStatus(
            contactId = contactId,
            statusLabel = "Pinged just now",
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    suspend fun deleteContact(contactId: String): Result<Unit> = runCatching {
        dao.deleteContactById(contactId)
    }

    suspend fun startSafeWalk(
        destination: String,
        etaMinutes: Int,
        autoSosOnMissedCheckIn: Boolean,
    ): Result<SafeWalkSession> = runCatching {
        val now = System.currentTimeMillis()
        val session = SafeWalkSession(
            id = "walk_${UUID.randomUUID().toString().take(8)}",
            destination = destination.trim().take(120).ifEmpty { "Green Park Metro Gate 2" },
            etaMinutes = etaMinutes.coerceIn(5, 240).toLong(),
            autoSosOnMissedCheckIn = autoSosOnMissedCheckIn,
            status = WalkStatus.ACTIVE.name,
            safetyScore = 94L,
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        dao.insertSafeWalk(session)
        session
    }

    suspend fun finishSafeWalk(walkId: String, newStatus: WalkStatus): Result<Unit> = runCatching {
        dao.updateSafeWalkStatus(
            walkId = walkId,
            status = newStatus.name,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    suspend fun triggerSosIncident(
        alertMode: AlertMode,
        locationLabel: String,
    ): Result<SosIncident> = runCatching {
        val now = System.currentTimeMillis()
        val caseNum = (1000..9999).random()
        val incident = SosIncident(
            id = "sos_${UUID.randomUUID().toString().take(8)}",
            caseCode = "#KV-$caseNum",
            alertMode = alertMode.name,
            locationLabel = locationLabel.trim().take(160).ifEmpty { "MG Road near Metro Station, Pune" },
            status = IncidentStatus.ACTIVE.name,
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        dao.insertSosIncident(incident)
        incident
    }

    suspend fun resolveSosIncident(incidentId: String): Result<Unit> = runCatching {
        dao.updateSosIncidentStatus(
            incidentId = incidentId,
            status = IncidentStatus.RESOLVED.name,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }
}
