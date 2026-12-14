package com.example.sysautopos.utils

import android.content.Context
import com.example.sysautopos.models.UsuarioSession

class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveInternalSession(session: UsuarioSession) {
        prefs.edit()
            .putBoolean(KEY_IS_PUBLIC, false)
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putInt(KEY_USER_ID, session.idUsuario)
            .putString(KEY_NOMBRE, session.nombre)
            .putString(KEY_CORREO, session.correo)
            .putString(KEY_ROL, session.rol.uppercase())
            .putString(KEY_TOKEN, session.token)
            .apply()
    }

    fun startPublicSession() {
        prefs.edit()
            .putBoolean(KEY_IS_PUBLIC, true)
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putInt(KEY_USER_ID, 0)
            .putString(KEY_NOMBRE, "Cliente / Público")
            .putString(KEY_CORREO, "")
            .putString(KEY_ROL, ROLE_PUBLICO)
            .putString(KEY_TOKEN, "")
            .apply()
    }

    fun logout() {
        prefs.edit().clear().apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun isPublicMode(): Boolean = prefs.getBoolean(KEY_IS_PUBLIC, false)

    fun getNombre(): String = prefs.getString(KEY_NOMBRE, "Usuario") ?: "Usuario"

    fun getCorreo(): String = prefs.getString(KEY_CORREO, "") ?: ""

    fun getRol(): String = prefs.getString(KEY_ROL, ROLE_PUBLICO) ?: ROLE_PUBLICO

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun isAdmin(): Boolean = getRol() == ROLE_ADMIN

    fun isInternal(): Boolean = !isPublicMode() && getRol() in listOf(ROLE_ADMIN, ROLE_CAJERO, ROLE_VENDEDOR)

    companion object {
        private const val PREFS_NAME = "sysautopos_session"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_IS_PUBLIC = "is_public"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_NOMBRE = "nombre"
        private const val KEY_CORREO = "correo"
        private const val KEY_ROL = "rol"
        private const val KEY_TOKEN = "token"

        const val ROLE_ADMIN = "ADMIN"
        const val ROLE_CAJERO = "CAJERO"
        const val ROLE_VENDEDOR = "VENDEDOR"
        const val ROLE_PUBLICO = "PUBLICO"
    }
}
