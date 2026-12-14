package com.example.sysautopos.controllers

import android.net.Uri
import com.example.sysautopos.models.ActualizarEstadoRequest
import com.example.sysautopos.models.ApiResponse
import com.example.sysautopos.models.RegistrarVehiculoRequest
import com.example.sysautopos.models.Vehiculo
import com.example.sysautopos.server.ApiOkhttp
import com.google.gson.reflect.TypeToken

class VehiculoController(
    private val api: ApiOkhttp = ApiOkhttp.getInstance()
) {
    private val listType = object : TypeToken<List<Vehiculo>>() {}.type

    suspend fun getCatalogo(): ApiResponse<List<Vehiculo>> {
        return api.getTyped("vehiculos/catalogo.php", listType)
    }

    suspend fun listar(): ApiResponse<List<Vehiculo>> {
        return api.getTyped("vehiculos/listar.php", listType)
    }

    suspend fun registrar(request: RegistrarVehiculoRequest): ApiResponse<Any> {
        return api.postTyped("vehiculos/registrar.php", request, Any::class.java)
    }

    suspend fun actualizarEstado(idVehiculo: String, estado: String): ApiResponse<Any> {
        return api.postTyped(
            "vehiculos/actualizar_estado.php",
            ActualizarEstadoRequest(idVehiculo, estado),
            Any::class.java
        )
    }

    suspend fun comparar(ids: String? = null, categoria: String? = null): ApiResponse<List<Vehiculo>> {
        val params = mutableListOf<String>()
        if (!ids.isNullOrBlank()) params.add("ids=${Uri.encode(ids)}")
        if (!categoria.isNullOrBlank()) params.add("categoria=${Uri.encode(categoria)}")
        val query = if (params.isNotEmpty()) "?${params.joinToString("&")}" else ""
        return api.getTyped("vehiculos/comparar.php$query", listType)
    }
}
