package com.example.sysautopos.models

import com.google.gson.annotations.SerializedName

data class SolicitarCotizacionRequest(
    @SerializedName("id_vehiculo") val idVehiculo: String,
    @SerializedName("precio") val precio: Double,
    @SerializedName("prima") val prima: Double,
    @SerializedName("porcentaje_prima") val porcentajePrima: Double,
    @SerializedName("plazo_meses") val plazoMeses: Int,
    @SerializedName("tasa_anual") val tasaAnual: Double,
    @SerializedName("monto_financiar") val montoFinanciar: Double,
    @SerializedName("cuota_mensual") val cuotaMensual: Double,
    @SerializedName("total_intereses") val totalIntereses: Double,
    @SerializedName("total_pagar") val totalPagar: Double,
    @SerializedName("cliente_nombre") val clienteNombre: String,
    @SerializedName("cliente_telefono") val clienteTelefono: String
)

data class Cotizacion(
    @SerializedName("id_cotizacion") val idCotizacion: Int = 0,
    @SerializedName("id_vehiculo") val idVehiculo: String = "",
    @SerializedName("marca") val marca: String? = null,
    @SerializedName("modelo") val modelo: String? = null,
    @SerializedName("anio") val anio: Int? = null,
    @SerializedName("precio") val precio: Double = 0.0,
    @SerializedName("prima") val prima: Double = 0.0,
    @SerializedName("porcentaje_prima") val porcentajePrima: Double = 0.0,
    @SerializedName("plazo_meses") val plazoMeses: Int = 0,
    @SerializedName("tasa_anual") val tasaAnual: Double = 0.0,
    @SerializedName("monto_financiar") val montoFinanciar: Double = 0.0,
    @SerializedName("cuota_mensual") val cuotaMensual: Double = 0.0,
    @SerializedName("total_intereses") val totalIntereses: Double = 0.0,
    @SerializedName("total_pagar") val totalPagar: Double = 0.0,
    @SerializedName("cliente_nombre") val clienteNombre: String = "",
    @SerializedName("cliente_telefono") val clienteTelefono: String = "",
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CrearFacturaRequest(
    @SerializedName("cliente") val cliente: String,
    @SerializedName("rtn") val rtn: String,
    @SerializedName("telefono") val telefono: String,
    @SerializedName("tipo_venta") val tipoVenta: String,
    @SerializedName("metodo_pago") val metodoPago: String,
    @SerializedName("id_vehiculo") val idVehiculo: String,
    @SerializedName("precio_vehiculo") val precioVehiculo: Double,
    @SerializedName("servicios_detalle") val serviciosDetalle: String,
    @SerializedName("servicios_monto") val serviciosMonto: Double,
    @SerializedName("isv") val isv: Double,
    @SerializedName("total") val total: Double,
    @SerializedName("porcentaje_prima") val porcentajePrima: Double,
    @SerializedName("cobrado_hoy") val cobradoHoy: Double,
    @SerializedName("saldo_financiado") val saldoFinanciado: Double,
    @SerializedName("plazo_meses") val plazoMeses: Int,
    @SerializedName("cuota_mensual") val cuotaMensual: Double,
    @SerializedName("cajero") val cajero: String
)

data class Factura(
    @SerializedName("id_factura") val idFactura: Int = 0,
    @SerializedName("numero_factura") val numeroFactura: String = "",
    @SerializedName("cai_sar") val caiSar: String? = null,
    @SerializedName("cliente") val cliente: String = "",
    @SerializedName("rtn") val rtn: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("tipo_venta") val tipoVenta: String = "",
    @SerializedName("metodo_pago") val metodoPago: String = "",
    @SerializedName("id_vehiculo") val idVehiculo: String = "",
    @SerializedName("precio_vehiculo") val precioVehiculo: Double = 0.0,
    @SerializedName("servicios_detalle") val serviciosDetalle: String? = null,
    @SerializedName("servicios_monto") val serviciosMonto: Double = 0.0,
    @SerializedName("isv") val isv: Double = 0.0,
    @SerializedName("total") val total: Double = 0.0,
    @SerializedName("cobrado_hoy") val cobradoHoy: Double = 0.0,
    @SerializedName("saldo_financiado") val saldoFinanciado: Double = 0.0,
    @SerializedName("plazo_meses") val plazoMeses: Int = 0,
    @SerializedName("cuota_mensual") val cuotaMensual: Double = 0.0,
    @SerializedName("cajero") val cajero: String? = null,
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
