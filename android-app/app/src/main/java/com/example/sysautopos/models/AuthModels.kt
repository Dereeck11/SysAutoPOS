package com.example.sysautopos.models

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: T? = null
)

data class LoginRequest(
    @SerializedName("correo") val correo: String,
    @SerializedName("password") val password: String
)

data class UsuarioSession(
    @SerializedName("id_usuario") val idUsuario: Int = 0,
    @SerializedName("nombre") val nombre: String = "",
    @SerializedName("correo") val correo: String = "",
    @SerializedName("rol") val rol: String = "",
    @SerializedName("token") val token: String = ""
)

data class UsuarioItem(
    @SerializedName("id_usuario") val idUsuario: Int = 0,
    @SerializedName("nombre") val nombre: String = "",
    @SerializedName("correo") val correo: String = "",
    @SerializedName("rol") val rol: String = "CAJERO",
    @SerializedName("activo") val activo: Int = 1,
    @SerializedName("creado_en") val creadoEn: String? = null
)

data class RegistrarUsuarioRequest(
    @SerializedName("nombre") val nombre: String,
    @SerializedName("correo") val correo: String,
    @SerializedName("password") val password: String,
    @SerializedName("rol") val rol: String,
    @SerializedName("activo") val activo: Int = 1
)

data class EliminarUsuarioRequest(
    @SerializedName("id_usuario") val idUsuario: Int
)
