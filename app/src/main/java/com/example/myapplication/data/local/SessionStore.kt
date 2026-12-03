package com.example.myapplication.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.myapplication.data.model.AuthResponse
import com.example.myapplication.data.model.UserDto
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

private val Context.sessionDs by preferencesDataStore("session")

/** Guarda token JWT, usuario y preferencia de tema. */
class SessionStore(private val context: Context) {
    private val gson = Gson()
    private val tokenKey = stringPreferencesKey("token")
    private val userKey = stringPreferencesKey("user")
    private val themeKey = stringPreferencesKey("theme") // "dark" | "light" | ausente = sistema

    /** Copia en memoria para el interceptor de red (se carga una vez al iniciar la app). */
    @Volatile var token: String? = runBlocking { context.sessionDs.data.first()[tokenKey] }
        private set

    val tokenFlow: Flow<String?> = context.sessionDs.data.map { it[tokenKey] }
    val userFlow: Flow<UserDto?> = context.sessionDs.data.map { p -> p[userKey]?.let { gson.fromJson(it, UserDto::class.java) } }
    val darkMode: Flow<Boolean?> = context.sessionDs.data.map { p -> p[themeKey]?.let { it == "dark" } }

    suspend fun save(auth: AuthResponse) {
        token = auth.token
        context.sessionDs.edit { it[tokenKey] = auth.token; it[userKey] = gson.toJson(auth.user) }
    }

    suspend fun clear() {
        token = null
        context.sessionDs.edit { it.remove(tokenKey); it.remove(userKey) }
    }

    suspend fun setDarkMode(dark: Boolean?) {
        context.sessionDs.edit { if (dark == null) it.remove(themeKey) else it[themeKey] = if (dark) "dark" else "light" }
    }
}
