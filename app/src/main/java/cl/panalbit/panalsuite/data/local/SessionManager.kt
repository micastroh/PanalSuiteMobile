package cl.panalbit.panalsuite.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.panalbit.panalsuite.domain.Role
import cl.panalbit.panalsuite.domain.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "session")

data class Session(val token: String, val user: User)

class SessionManager(context: Context) {

    private val dataStore = context.applicationContext.dataStore

    private object Keys {
        val TOKEN = stringPreferencesKey("token")
        val USER_ID = stringPreferencesKey("user_id")
        val NAME = stringPreferencesKey("name")
        val ROLE = stringPreferencesKey("role")
        val TEAM = stringPreferencesKey("team")
    }

    val session: Flow<Session?> = dataStore.data.map { prefs ->
        val token = prefs[Keys.TOKEN]
        val id = prefs[Keys.USER_ID]
        val role = prefs[Keys.ROLE]
        if (token == null || id == null || role == null) {
            null
        } else {
            Session(
                token,
                User(id, prefs[Keys.NAME].orEmpty(), Role.valueOf(role), prefs[Keys.TEAM].orEmpty())
            )
        }
    }

    suspend fun save(token: String, user: User) {
        dataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            prefs[Keys.USER_ID] = user.id
            prefs[Keys.NAME] = user.name
            prefs[Keys.ROLE] = user.role.name
            prefs[Keys.TEAM] = user.team
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }
}