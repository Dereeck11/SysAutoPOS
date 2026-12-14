package com.example.sysautopos.controllers

import android.net.Uri
import com.example.sysautopos.models.AjusteKardexRequest
import com.example.sysautopos.models.AlertaItem
import com.example.sysautopos.models.ApiResponse
import com.example.sysautopos.models.DashboardResumen
import com.example.sysautopos.models.ExpedienteDocumento
import com.example.sysautopos.models.Gasto
import com.example.sysautopos.models.KardexMovimiento
import com.example.sysautopos.models.RegistrarExpedienteRequest
import com.example.sysautopos.models.RegistrarGastoRequest
import com.example.sysautopos.models.ReportesResumen
import com.example.sysautopos.server.ApiOkhttp
import com.google.gson.reflect.TypeToken

class OperacionesController(
    private val api: ApiOkhttp = ApiOkhttp.getInstance()
) {
    private val gastosListType = object : TypeToken<List<Gasto>>() {}.type
    private val alertasListType = object : TypeToken<List<AlertaItem>>() {}.type
    private val kardexListType = object : TypeToken<List<KardexMovimiento>>() {}.type
    private val expedienteListType = object : TypeToken<List<ExpedienteDocumento>>() {}.type

    suspend fun getDashboardResumen(): ApiResponse<DashboardResumen> {
        return api.getTyped("dashboard/resumen.php", DashboardResumen::class.java)
    }

    suspend fun listarGastos(idVehiculo: String? = null): ApiResponse<List<Gasto>> {
        val q = if (!idVehiculo.isNullOrBlank()) "?id_vehiculo=${Uri.encode(idVehiculo)}" else ""
        return api.getTyped("gastos/listar.php$q", gastosListType)
    }

    suspend fun registrarGasto(request: RegistrarGastoRequest): ApiResponse<Any> {
        return api.postTyped("gastos/registrar.php", request, Any::class.java)
    }

    suspend fun listarAlertas(): ApiResponse<List<AlertaItem>> {
        return api.getTyped("alertas/listar.php", alertasListType)
    }

    suspend fun listarKardex(idVehiculo: String? = null): ApiResponse<List<KardexMovimiento>> {
        val q = if (!idVehiculo.isNullOrBlank()) "?id_vehiculo=${Uri.encode(idVehiculo)}" else ""
        return api.getTyped("kardex/listar.php$q", kardexListType)
    }

    suspend fun ajustarKardex(request: AjusteKardexRequest): ApiResponse<Any> {
        return api.postTyped("kardex/ajustar.php", request, Any::class.java)
    }

    suspend fun listarExpediente(idVehiculo: String): ApiResponse<List<ExpedienteDocumento>> {
        return api.getTyped("expediente/listar.php?id_vehiculo=${Uri.encode(idVehiculo)}", expedienteListType)
    }

    suspend fun registrarExpediente(request: RegistrarExpedienteRequest): ApiResponse<Any> {
        return api.postTyped("expediente/registrar.php", request, Any::class.java)
    }

    suspend fun getReportesResumen(): ApiResponse<ReportesResumen> {
        return api.getTyped("reportes/resumen.php", ReportesResumen::class.java)
    }
}
