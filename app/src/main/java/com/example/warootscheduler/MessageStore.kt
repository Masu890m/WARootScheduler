package com.example.warootscheduler

import android.content.Context
import org.json.JSONArray

object MessageStore {
    private const val PREF_NAME = "wa_root_scheduler_prefs"
    private const val KEY_MESSAGES = "scheduled_messages"
    private const val KEY_ACTIVE_ID = "active_job_id"
    private const val KEY_UNLOCK_PIN = "unlock_pin"
    private const val KEY_PIN_ENABLED = "pin_unlock_enabled"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun getAll(context: Context): MutableList<ScheduledMessage> {
        val raw = prefs(context).getString(KEY_MESSAGES, "[]") ?: "[]"
        val array = JSONArray(raw)
        val list = mutableListOf<ScheduledMessage>()
        for (i in 0 until array.length()) {
            list.add(ScheduledMessage.fromJson(array.getJSONObject(i)))
        }
        return list.sortedBy { it.triggerAtMillis }.toMutableList()
    }

    @Synchronized
    fun saveAll(context: Context, list: List<ScheduledMessage>) {
        val array = JSONArray()
        list.forEach { array.put(it.toJson()) }
        prefs(context).edit().putString(KEY_MESSAGES, array.toString()).apply()
    }

    @Synchronized
    fun add(context: Context, msg: ScheduledMessage) {
        val list = getAll(context)
        list.removeAll { it.id == msg.id }
        list.add(msg)
        saveAll(context, list)
    }

    @Synchronized
    fun remove(context: Context, id: Long) {
        val list = getAll(context)
        list.removeAll { it.id == id }
        saveAll(context, list)
    }

    @Synchronized
    fun getById(context: Context, id: Long): ScheduledMessage? {
        return getAll(context).firstOrNull { it.id == id }
    }

    @Synchronized
    fun updateStatus(context: Context, id: Long, status: String) {
        val list = getAll(context)
        val index = list.indexOfFirst { it.id == id }
        if (index != -1) {
            list[index] = list[index].copy(status = status)
            saveAll(context, list)
        }
    }

    fun setActiveJobId(context: Context, id: Long?) {
        val editor = prefs(context).edit()
        if (id == null) {
            editor.remove(KEY_ACTIVE_ID)
        } else {
            editor.putLong(KEY_ACTIVE_ID, id)
        }
        editor.apply()
    }

    fun getActiveJobId(context: Context): Long? {
        val p = prefs(context)
        return if (p.contains(KEY_ACTIVE_ID)) p.getLong(KEY_ACTIVE_ID, -1L).takeIf { it > 0 } else null
    }

    fun savePinSettings(context: Context, enabled: Boolean, pin: String) {
        prefs(context).edit()
            .putBoolean(KEY_PIN_ENABLED, enabled)
            .putString(KEY_UNLOCK_PIN, pin.filter { it.isDigit() })
            .apply()
    }

    fun isPinUnlockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PIN_ENABLED, false)

    fun getUnlockPin(context: Context): String =
        prefs(context).getString(KEY_UNLOCK_PIN, "") ?: ""
}
