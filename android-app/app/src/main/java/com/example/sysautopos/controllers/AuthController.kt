package com.example.sysautopos.controllers

import com.example.sysautopos.models.ApiResponse
import com.example.sysautopos.models.EliminarUsuarioRequest
import com.example.sysautopos.models.LoginRequest
import com.example.sysautopos.models.RegistrarUsuarioRequest
import com.example.sysautopos.models.UsuarioItem
import com.example.sysautopos.models.UsuarioSession
import com.example.sysautopos.server.ApiOkhttp
import com.google.gson.reflect.TypeToken

class AuthController(
    private val api: ApiOkhttp = ApiOkhttp.getInstance()
) {
    private val usuariosListType = object : TypeToken<List<UsuarioItem>>() {}.type

    suspend fun login(correo: String, password: String): ApiResponse<UsuarioSession> {
        val res = api.postTyped<UsuarioSession>(
            endpointOrFullUrl = "auth/login.php",
            bodyObject = LoginRequest(correo, password),
            dataType = UsuarioSession::class.java
        )
        if (res.success && res.data != null && res.data.token.isNotBlank()) {
            api.setDefaultHeader("Authorization", "Bearer ${res.data.token}")
        }
        return res
    }

    suspend fun listarUsuarios(): ApiResponse<List<UsuarioItem>> {
        return api.getTyped("auth/listar_usuarios.php", usuariosListType)
    }

    suspend fun registrarUsuario(request: RegistrarUsuarioRequest): ApiResponse<UsuarioItem> {
        return api.postTyped("auth/registrar_usuario.php", request, UsuarioItem::class.java)
    }

    suspend fun eliminarUsuario(idUsuario: Int): ApiResponse<Any> {
        return api.postTyped(
            "auth/eliminar_usuario.php",
            EliminarUsuarioRequest(idUsuario),
            Any::class.java
        )
    }

    fun setAuthToken(token: String?) {
        if (!token.isNullOrBlank()) {
            api.setDefaultHeader("Authorization", "Bearer $token")
        } else {
            api.removeDefaultHeader("Authorization")
        }
    }

    suspend fun logoutRemote() {
        try {
            api.postTyped<Any>("auth/logout.php", emptyMap<String, Any>(), Any::class.java)
        } catch (_: Exception) {
            // Ignora error de red al cerrar sesión
        } finally {
            api.removeDefaultHeader("Authorization")
        }
    }

    fun logout() {
        api.removeDefaultHeader("Authorization")
    }
}
