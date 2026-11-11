package com.example.asm_dong.data.remote

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "asm_session")

/**
 * Persists the JWT and the cached identity of the signed-in student.
 * The token is also kept in memory so the OkHttp interceptor can read it
 * synchronously on every request.
 */
object TokenStore {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val KEY_TOKEN = stringPreferencesKey("auth_token")
    private val KEY_USER_ID = stringPreferencesKey("user_id")
    private val KEY_NAME = stringPreferencesKey("user_name")
    private val KEY_EMAIL = stringPreferencesKey("user_email")

    private lateinit var dataStore: DataStore<Preferences>

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedUserId: String? = null

    fun init(context: Context) {
        if (::dataStore.isInitialized) return
        dataStore = context.applicationContext.sessionDataStore
        scope.launch {
            runCatching {
                val prefs = dataStore.data.first()
                cachedToken = prefs[KEY_TOKEN]
                cachedUserId = prefs[KEY_USER_ID]
            }
        }
    }

    /** Token for the auth interceptor (null while the session is not loaded). */
    fun currentToken(): String? = cachedToken

    /** Currently signed-in user id, when known. */
    fun currentUserId(): String? = cachedUserId

    suspend fun token(): String? = dataStore.data.first()[KEY_TOKEN]

    suspend fun userId(): String? = dataStore.data.first()[KEY_USER_ID]

    suspend fun userName(): String? = dataStore.data.first()[KEY_NAME]

    suspend fun userEmail(): String? = dataStore.data.first()[KEY_EMAIL]

    suspend fun isLoggedIn(): Boolean = !token().isNullOrBlank()

    /**
     * Stores the JWT and the identity returned by `/auth/login` or
     * `/auth/register` (must be called right after a successful login).
     */
    suspend fun saveSession(token: String, userId: String, name: String, email: String) {
        cachedToken = token
        cachedUserId = userId
        dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_USER_ID] = userId
            prefs[KEY_NAME] = name
            prefs[KEY_EMAIL] = email
        }
    }

    suspend fun updateIdentity(name: String, email: String) {
        dataStore.edit { prefs ->
            prefs[KEY_NAME] = name
            prefs[KEY_EMAIL] = email
        }
    }

    suspend fun clear() {
        cachedToken = null
        cachedUserId = null
        dataStore.edit { it.clear() }
    }
}
