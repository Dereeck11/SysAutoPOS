package com.example.sysautopos.controllers

import com.example.sysautopos.models.ApiResponse
import com.example.sysautopos.models.CrearFacturaRequest
import com.example.sysautopos.models.Factura
import com.example.sysautopos.server.ApiOkhttp
import com.google.gson.reflect.TypeToken

class FacturaController(
    private val api: ApiOkhttp = ApiOkhttp.getInstance()
) {
    private val listType = object : TypeToken<List<Factura>>() {}.type

    suspend fun crear(request: CrearFacturaRequest): ApiResponse<Factura> {
        return api.postTyped("facturas/crear.php", request, Factura::class.java)
    }

    suspend fun listar(): ApiResponse<List<Factura>> {
        return api.getTyped("facturas/listar.php", listType)
    }
}
