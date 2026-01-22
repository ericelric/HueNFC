package com.ericmewes.huenfc.data

import android.content.Context
import android.content.SharedPreferences

class PrefsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "HuePrefs"
        private const val KEY_IP = "bridge_ip"
        private const val KEY_API = "api_key"
        private const val KEY_AUTO_CLOSE = "auto_close_enabled"
        private const val MAPPING_PREFIX = "mapping_"
        private const val NAME_PREFIX = "name_"
    }

    fun getBridgeIp(): String = prefs.getString(KEY_IP, "") ?: ""
    fun saveBridgeIp(ip: String) = prefs.edit().putString(KEY_IP, ip).apply()

    fun getApiKey(): String = prefs.getString(KEY_API, "") ?: ""
    fun saveApiKey(key: String) = prefs.edit().putString(KEY_API, key).apply()
    
    fun isAutoCloseEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CLOSE, false)
    fun setAutoCloseEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_CLOSE, enabled).apply()

    fun loadMappings(): List<TagMapping> {
        val allPrefs = prefs.all
        val mappings = mutableListOf<TagMapping>()
        for ((key, value) in allPrefs) {
            if (key.startsWith(MAPPING_PREFIX)) {
                val tagId = key.substring(MAPPING_PREFIX.length)
                val deviceId = value.toString()
                val deviceName = prefs.getString(NAME_PREFIX + tagId, "Unknown Device") ?: "Unknown Device"
                mappings.add(TagMapping(tagId, deviceId, deviceName))
            }
        }
        return mappings
    }

    fun saveMapping(mapping: TagMapping) {
        prefs.edit()
            .putString(MAPPING_PREFIX + mapping.tagId, mapping.deviceId)
            .putString(NAME_PREFIX + mapping.tagId, mapping.deviceName)
            .apply()
    }

    fun deleteMapping(tagId: String) {
        prefs.edit()
            .remove(MAPPING_PREFIX + tagId)
            .remove(NAME_PREFIX + tagId)
            .apply()
    }
}
