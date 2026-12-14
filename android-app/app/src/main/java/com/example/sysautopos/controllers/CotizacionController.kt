package com.example.sysautopos.controllers

import com.example.sysautopos.models.ApiResponse
import com.example.sysautopos.models.Cotizacion
import com.example.sysautopos.models.SolicitarCotizacionRequest
import com.example.sysautopos.server.ApiOkhttp
import com.google.gson.reflect.TypeToken

class CotizacionController(
    private val api: ApiOkhttp = ApiOkhttp.getInstance()
) {
    private val listType = object : TypeToken<List<Cotizacion>>() {}.type

    suspend fun solicitar(request: SolicitarCotizacionRequest): ApiResponse<Any> {
        return api.postTyped("cotizaciones/solicitar.php", request, Any::class.java)
    }

    suspend fun listar(): ApiResponse<List<Cotizacion>> {
        return api.getTyped("cotizaciones/listar.php", listType)
    }
}
