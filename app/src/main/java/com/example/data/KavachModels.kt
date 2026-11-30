package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AlertMode {
    DISCREET,
    LOUD_SIREN;

    companion object {
        fun fromRaw(raw: String?): AlertMode =
            entries.firstOrNull { it.name == raw } ?: DISCREET
    }
}

enum class WalkStatus {
    ACTIVE,
    COMPLETED,
    ESCALATED;

    companion object {
        fun fromRaw(raw: String?): WalkStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class IncidentStatus {
    ACTIVE,
    RESOLVED;

    companion object {
        fun fromRaw(raw: String?): IncidentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

@Entity(tableName = "safety_preferences")
data class SafetyPreferences(
    @PrimaryKey val id: String = "preferences",
    val alertMode: String = AlertMode.DISCREET.name,
    val offlineSmsFallback: Boolean = true,
    val triggerPowerButton3x: Boolean = true,
    val triggerLockScreenSos: Boolean = true,
    val triggerVoiceActivation: Boolean = true,
    val triggerShakeAlert: Boolean = false,
    val safeWalkAutoSos: Boolean = true,
    val fakeCallerName: String = "Mom",
    val fakeCallerPhone: String = "+91 98230 44129",
    val fakeCallScript: String = KavachAssets.DEFAULT_FAKE_CALL_SCRIPT,
    val fakeCallDelaySeconds: Long = 10L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun resolvedAlertMode(): AlertMode = AlertMode.fromRaw(alertMode)

    fun activeTriggerCount(): Int = listOf(
        triggerPowerButton3x,
        triggerLockScreenSos,
        triggerVoiceActivation,
        triggerShakeAlert,
    ).count { it }
}

@Entity(tableName = "trusted_contacts")
data class TrustedContact(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val relation: String = "Family",
    val phone: String = "",
    val channelsLabel: String = "Call & SMS enabled",
    val primaryGuardian: Boolean = false,
    val emergencyRelay: Boolean = false,
    val avatarUrl: String? = null,
    val statusLabel: String = "Connected Live",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun maskedPhone(): String {
        val trimmed = phone.trim()
        if (emergencyRelay) return trimmed
        return if (trimmed.length >= 9) {
            trimmed.take(9) + " •••••"
        } else {
            trimmed
        }
    }

    fun initials(): String {
        val parts = name.trim().split(" ").filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(1).uppercase()
            else -> "?"
        }
    }
}

@Entity(tableName = "safe_walk_sessions")
data class SafeWalkSession(
    @PrimaryKey val id: String = "",
    val destination: String = "Green Park Metro Gate 2",
    val etaMinutes: Long = 15L,
    val autoSosOnMissedCheckIn: Boolean = true,
    val status: String = WalkStatus.ACTIVE.name,
    val safetyScore: Long = 94L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun resolvedStatus(): WalkStatus = WalkStatus.fromRaw(status)
}

@Entity(tableName = "sos_incidents")
data class SosIncident(
    @PrimaryKey val id: String = "",
    val caseCode: String = "#KV-8921",
    val alertMode: String = AlertMode.DISCREET.name,
    val locationLabel: String = "MG Road near Metro Station, Pune",
    val status: String = IncidentStatus.ACTIVE.name,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun resolvedStatus(): IncidentStatus = IncidentStatus.fromRaw(status)
    fun resolvedAlertMode(): AlertMode = AlertMode.fromRaw(alertMode)
}
