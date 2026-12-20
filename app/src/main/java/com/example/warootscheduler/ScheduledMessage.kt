package com.example.warootscheduler

import org.json.JSONObject

data class ScheduledMessage(
    val id: Long,
    val isGroup: Boolean,
    val target: String, // Phone number with country code (e.g. 8801XXXXXXXXX) OR exact group name
    val message: String,
    val triggerAtMillis: Long,
    val useRootWake: Boolean,
    val imageUri: String? = null,
    val status: String = "PENDING" // PENDING, RUNNING, SENT, FAILED
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("isGroup", isGroup)
        put("target", target)
        put("message", message)
        put("triggerAtMillis", triggerAtMillis)
        put("useRootWake", useRootWake)
        if (imageUri != null) put("imageUri", imageUri) else put("imageUri", JSONObject.NULL)
        put("status", status)
    }

    companion object {
        fun fromJson(obj: JSONObject): ScheduledMessage = ScheduledMessage(
            id = obj.getLong("id"),
            isGroup = obj.getBoolean("isGroup"),
            target = obj.getString("target"),
            message = obj.getString("message"),
            triggerAtMillis = obj.getLong("triggerAtMillis"),
            useRootWake = obj.optBoolean("useRootWake", true),
            imageUri = if (obj.isNull("imageUri")) null else obj.optString("imageUri").takeIf { it.isNotBlank() },
            status = obj.optString("status", "PENDING")
        )
    }
}
