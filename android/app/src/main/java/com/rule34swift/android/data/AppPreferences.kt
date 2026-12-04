package com.rule34swift.android.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("app_preferences")

class AppPreferences(private val context: Context) {
    private val secureCredentials by lazy {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            CREDENTIALS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    val settings = context.dataStore.data.map { prefs ->
        val userId = secureCredentials.getString(SECURE_USER_ID, null)
            ?: prefs[USER_ID].orEmpty()
        val apiKey = secureCredentials.getString(SECURE_API_KEY, null)
            ?: prefs[API_KEY].orEmpty()
        Settings(
            prefs[THEME] ?: "dark",
            prefs[BLACKLIST] ?: "",
            prefs[HIDE_AI] ?: true,
            userId,
            apiKey,
            prefs[GALLERY_QUALITY] ?: "medium",
            prefs[FULL_VIEW_QUALITY] ?: "high",
            prefs[SEARCH_MODE] ?: "booru",
            prefs[LANGUAGE] ?: "system"
        )
    }
    val favorites = context.dataStore.data.map { it[FAVORITES].orEmpty() }

    suspend fun saveTheme(value: String) { context.dataStore.edit { it[THEME] = value } }
    suspend fun saveBlacklist(value: String) { context.dataStore.edit { it[BLACKLIST] = value } }
    suspend fun saveHideAi(value: Boolean) { context.dataStore.edit { it[HIDE_AI] = value } }
    suspend fun saveCredentials(userId: String, apiKey: String) {
        secureCredentials.edit()
            .putString(SECURE_USER_ID, userId)
            .putString(SECURE_API_KEY, apiKey)
            .apply()
        context.dataStore.edit { it.remove(USER_ID); it.remove(API_KEY) }
    }

    /** Move credentials saved by older versions from DataStore into encrypted storage. */
    suspend fun migrateCredentials() {
        val prefs = context.dataStore.data.first()
        val legacyUserId = prefs[USER_ID]
        val legacyApiKey = prefs[API_KEY]
        if (legacyUserId != null || legacyApiKey != null) {
            val editor = secureCredentials.edit()
            if (secureCredentials.getString(SECURE_USER_ID, null) == null && legacyUserId != null) {
                editor.putString(SECURE_USER_ID, legacyUserId)
            }
            if (secureCredentials.getString(SECURE_API_KEY, null) == null && legacyApiKey != null) {
                editor.putString(SECURE_API_KEY, legacyApiKey)
            }
            check(editor.commit()) { "Could not securely migrate API credentials" }
            context.dataStore.edit { it.remove(USER_ID); it.remove(API_KEY) }
        }
    }
    suspend fun saveFavorites(value: String) { context.dataStore.edit { it[FAVORITES] = value } }
    suspend fun saveGalleryQuality(value: String) { context.dataStore.edit { it[GALLERY_QUALITY] = value } }
    suspend fun saveFullViewQuality(value: String) { context.dataStore.edit { it[FULL_VIEW_QUALITY] = value } }
    suspend fun saveSearchMode(value: String) { context.dataStore.edit { it[SEARCH_MODE] = value } }
    suspend fun saveLanguage(value: String) { context.dataStore.edit { it[LANGUAGE] = value } }

    data class Settings(
        val theme: String, val blacklist: String, val hideAi: Boolean,
        val userId: String, val apiKey: String,
        val galleryQuality: String, val fullViewQuality: String, val searchMode: String,
        val language: String = "system"
    )

    private companion object {
        const val CREDENTIALS_FILE = "dapi_credentials"
        const val SECURE_USER_ID = "user_id"
        const val SECURE_API_KEY = "api_key"
        val THEME = stringPreferencesKey("theme")
        val BLACKLIST = stringPreferencesKey("blacklist")
        val HIDE_AI = booleanPreferencesKey("hide_ai")
        val FAVORITES = stringPreferencesKey("favorites_json")
        val USER_ID = stringPreferencesKey("dapi_user_id")
        val API_KEY = stringPreferencesKey("dapi_api_key")
        val GALLERY_QUALITY = stringPreferencesKey("gallery_quality")
        val FULL_VIEW_QUALITY = stringPreferencesKey("full_view_quality")
        val SEARCH_MODE = stringPreferencesKey("search_mode")
        val LANGUAGE = stringPreferencesKey("language")
    }
}
