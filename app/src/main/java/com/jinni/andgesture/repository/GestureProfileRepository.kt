package com.jinni.andgesture.repository

import android.content.Context
import android.content.SharedPreferences
import com.jinni.andgesture.model.GestureAction
import com.jinni.andgesture.model.GestureProfile
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists [GestureProfile] list using SharedPreferences (JSON serialization).
 * No external DB dependency — keeps the build lightweight.
 */
class GestureProfileRepository(context: Context) {

    companion object {
        private const val PREFS_NAME = "gesture_profiles"
        private const val KEY_PROFILES = "profiles"
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveProfile(profile: GestureProfile) {
        val profiles = getProfiles().toMutableList()
        val existingIndex = profiles.indexOfFirst { it.id == profile.id }
        if (existingIndex >= 0) {
            profiles[existingIndex] = profile
        } else {
            profiles.add(profile)
        }
        persistAll(profiles)
    }

    fun deleteProfile(id: String) {
        val profiles = getProfiles().filter { it.id != id }
        persistAll(profiles)
    }

    fun getProfiles(): List<GestureProfile> {
        val json = prefs.getString(KEY_PROFILES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { profileFromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getEnabledProfiles(): List<GestureProfile> =
        getProfiles().filter { it.isEnabled }

    private fun persistAll(profiles: List<GestureProfile>) {
        val arr = JSONArray(profiles.map { profileToJson(it) })
        prefs.edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    private fun profileToJson(p: GestureProfile): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("tapIntervals", JSONArray(p.tapIntervals))
        put("action", p.action.name)
        put("tolerancePercent", p.tolerancePercent.toDouble())
        put("isEnabled", p.isEnabled)
    }

    private fun profileFromJson(json: JSONObject): GestureProfile {
        val arr = json.getJSONArray("tapIntervals")
        val intervals = (0 until arr.length()).map { arr.getLong(it) }
        return GestureProfile(
            id = json.getString("id"),
            name = json.getString("name"),
            tapIntervals = intervals,
            action = GestureAction.valueOf(json.getString("action")),
            tolerancePercent = json.optDouble("tolerancePercent", 0.4).toFloat(),
            isEnabled = json.optBoolean("isEnabled", true)
        )
    }
}
