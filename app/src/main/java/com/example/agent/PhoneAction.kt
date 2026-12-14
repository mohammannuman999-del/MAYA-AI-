package com.example.agent

enum class PhoneActionType(
    val defaultRequiresConfirmation: Boolean,
    val label: String,
) {
    OPEN_APP(true, "Open App"),
    OPEN_URL(true, "Open Website"),
    OPEN_SETTINGS(true, "Open Settings"),
    CHECK_BATTERY(false, "Check Battery"),
    CHECK_DATETIME(false, "Check Date & Time"),
    SET_ALARM(true, "Set Alarm"),
    SET_TIMER(true, "Set Timer"),
    CREATE_REMINDER(true, "Create Reminder"),
    ADJUST_VOLUME(true, "Adjust Volume"),
    ADJUST_BRIGHTNESS(true, "Adjust Brightness"),
    DIAL_PHONE(true, "Open Phone Dialer");

    fun defaultSummary(target: String, value: String?): String {
        return when (this) {
            OPEN_APP -> "Open installed app \"$target\""
            OPEN_URL -> "Open website \"$target\""
            OPEN_SETTINGS -> "Open Android $target settings"
            CHECK_BATTERY -> "Check current battery level and charging status"
            CHECK_DATETIME -> "Check current date and time"
            SET_ALARM -> "Set alarm for ${value ?: target}"
            SET_TIMER -> "Set timer for ${value ?: target}"
            CREATE_REMINDER -> "Create notification reminder: \"$target\""
            ADJUST_VOLUME -> "Adjust media volume (${value ?: target})"
            ADJUST_BRIGHTNESS -> "Adjust screen brightness (${value ?: target})"
            DIAL_PHONE -> "Open dialer with number \"$target\""
        }
    }

    companion object {
        fun fromRaw(raw: String?): PhoneActionType? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.trim().uppercase()
            return entries.firstOrNull { it.name == normalized }
        }
    }
}

data class PhoneActionRequest(
    val type: PhoneActionType,
    val target: String,
    val value: String? = null,
    val requiresConfirmation: Boolean = type.defaultRequiresConfirmation,
    val summary: String = type.defaultSummary(target, value),
)

data class PhoneActionOutcome(
    val success: Boolean,
    val message: String,
    val missingPermission: String? = null,
    val opensWriteSettingsScreen: Boolean = false,
)

data class PermissionStatusSnapshot(
    val audioGranted: Boolean,
    val cameraGranted: Boolean = false,
    val cameraHardwareAvailable: Boolean = true,
    val notificationsGranted: Boolean,
    val writeSettingsGranted: Boolean,
    val speechRecognitionAvailable: Boolean,
)

data class DeviceTelemetrySnapshot(
    val batteryPercent: Int? = null,
    val isCharging: Boolean = false,
    val isOnline: Boolean = true,
    val currentTimeLabel: String = "",
)

