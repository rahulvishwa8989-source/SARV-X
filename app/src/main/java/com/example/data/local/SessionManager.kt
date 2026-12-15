package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sarv_x_session")

class SessionManager(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("auth_token")
        val USER_ID = stringPreferencesKey("user_id")
        val LOGIN_ID = stringPreferencesKey("login_id")
        val NAME = stringPreferencesKey("user_name")
        val ROLE = stringPreferencesKey("user_role")
        val DESIGNATION = stringPreferencesKey("user_designation")
        val PHONE = stringPreferencesKey("user_phone")
        val PHOTO_URL = stringPreferencesKey("user_photo_url")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val SAVED_LOGIN_ID = stringPreferencesKey("saved_login_id")
        val BACKEND_URL = stringPreferencesKey("sarvsetu_backend_url")
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val TRACKING_CONSENT = booleanPreferencesKey("live_tracking_consent")
    }

    val sessionFlow: Flow<UserSession> = context.dataStore.data.map { prefs ->
        UserSession(
            token = prefs[Keys.TOKEN].orEmpty(),
            userId = prefs[Keys.USER_ID].orEmpty(),
            loginId = prefs[Keys.LOGIN_ID].orEmpty(),
            name = prefs[Keys.NAME].orEmpty(),
            role = UserRole.fromString(prefs[Keys.ROLE]),
            designation = prefs[Keys.DESIGNATION].orEmpty(),
            phone = prefs[Keys.PHONE].orEmpty(),
            photoUrl = prefs[Keys.PHOTO_URL].orEmpty()
        )
    }

    val backendUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.BACKEND_URL].orEmpty()
    }

    val rememberMeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.REMEMBER_ME] ?: true
    }

    val savedLoginIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.SAVED_LOGIN_ID].orEmpty()
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: false
    }

    val trackingConsentFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.TRACKING_CONSENT] ?: false
    }

    suspend fun getSession(): UserSession = sessionFlow.first()

    suspend fun getBackendUrl(): String = backendUrlFlow.first()

    suspend fun saveBackendUrl(url: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BACKEND_URL] = url.trim()
        }
    }

    suspend fun saveSession(session: UserSession, rememberMe: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TOKEN] = session.token
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.LOGIN_ID] = session.loginId
            prefs[Keys.NAME] = session.name
            prefs[Keys.ROLE] = session.role.name
            prefs[Keys.DESIGNATION] = session.designation
            prefs[Keys.PHONE] = session.phone
            prefs[Keys.PHOTO_URL] = session.photoUrl
            prefs[Keys.REMEMBER_ME] = rememberMe
            if (rememberMe) {
                prefs[Keys.SAVED_LOGIN_ID] = session.loginId
            } else {
                prefs.remove(Keys.SAVED_LOGIN_ID)
            }
        }
    }

    suspend fun updateProfileFields(name: String, phone: String, designation: String, photoUrl: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NAME] = name
            prefs[Keys.PHONE] = phone
            prefs[Keys.DESIGNATION] = designation
            if (photoUrl.isNotBlank()) {
                prefs[Keys.PHOTO_URL] = photoUrl
            }
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setTrackingConsent(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TRACKING_CONSENT] = enabled
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            val savedId = if (prefs[Keys.REMEMBER_ME] == true) prefs[Keys.SAVED_LOGIN_ID] else null
            val backendUrl = prefs[Keys.BACKEND_URL]
            val darkMode = prefs[Keys.DARK_MODE]
            val remember = prefs[Keys.REMEMBER_ME]
            prefs.clear()
            if (!backendUrl.isNullOrBlank()) prefs[Keys.BACKEND_URL] = backendUrl
            if (darkMode != null) prefs[Keys.DARK_MODE] = darkMode
            if (remember != null) prefs[Keys.REMEMBER_ME] = remember
            if (!savedId.isNullOrBlank()) prefs[Keys.SAVED_LOGIN_ID] = savedId
        }
    }
}
