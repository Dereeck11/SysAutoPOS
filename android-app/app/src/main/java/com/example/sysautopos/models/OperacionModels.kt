package com.example.sysautopos.models

import com.google.gson.annotations.SerializedName

data class RegistrarGastoRequest(
    @SerializedName("id_vehiculo") val idVehiculo: String,
    @SerializedName("categoria") val categoria: String,
    @SerializedName("descripcion") val descripcion: String,
    @SerializedName("proveedor") val proveedor: String,
    @SerializedName("monto") val monto: Double
)

data class Gasto(
    @SerializedName("id_gasto") val idGasto: Int = 0,
    @SerializedName("id_vehiculo") val idVehiculo: String = "",
    @SerializedName("marca") val marca: String? = null,
    @SerializedName("modelo") val modelo: String? = null,
    @SerializedName("categoria") val categoria: String = "",
    @SerializedName("descripcion") val descripcion: String = "",
    @SerializedName("proveedor") val proveedor: String? = null,
    @SerializedName("monto") val monto: Double = 0.0,
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class DashboardResumen(
    @SerializedName("ventas_dia") val ventasDia: Double = 0.0,
    @SerializedName("ingresos_caja") val ingresosCaja: Double = 0.0,
    @SerializedName("gastos_taller") val gastosTaller: Double = 0.0,
    @SerializedName("flujo_neto") val flujoNeto: Double = 0.0,
    @SerializedName("facturas_emitidas") val facturasEmitidas: Int = 0,
    @SerializedName("unidades_stock") val unidadesStock: Int = 0,
    @SerializedName("unidades_taller") val unidadesTaller: Int = 0,
    @SerializedName("valor_inventario") val valorInventario: Double = 0.0
)

data class AlertaItem(
    @SerializedName("tipo") val tipo: String = "",
    @SerializedName("severidad") val severidad: String? = null,
    @SerializedName("prioridad") val prioridad: String? = null,
    @SerializedName("titulo") val titulo: String? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("id_vehiculo") val idVehiculo: String? = null,
    @SerializedName("marca") val marca: String? = null,
    @SerializedName("modelo") val modelo: String? = null,
    @SerializedName("placa") val placa: String? = null,
    @SerializedName("fecha_limite") val fechaLimite: String? = null,
    @SerializedName("dias_restantes") val diasRestantes: Int? = null
)

data class KardexMovimiento(
    @SerializedName("id_kardex") val idKardex: Int = 0,
    @SerializedName("id_vehiculo") val idVehiculo: String = "",
    @SerializedName("tipo_movimiento") val tipoMovimiento: String = "",
    @SerializedName("cantidad") val cantidad: Int = 0,
    @SerializedName("afecta_kardex") val afectaKardex: Int = 1,
    @SerializedName("motivo") val motivo: String? = null,
    @SerializedName("usuario") val usuario: String? = null,
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class AjusteKardexRequest(
    @SerializedName("id_vehiculo") val idVehiculo: String,
    @SerializedName("tipo_movimiento") val tipoMovimiento: String,
    @SerializedName("cantidad") val cantidad: Int,
    @SerializedName("afecta_kardex") val afectaKardex: Int,
    @SerializedName("motivo") val motivo: String,
    @SerializedName("usuario") val usuario: String
)

data class ExpedienteDocumento(
    @SerializedName("id_expediente") val idExpediente: Int = 0,
    @SerializedName("id_vehiculo") val idVehiculo: String = "",
    @SerializedName("numero_factura") val numeroFactura: String? = null,
    @SerializedName("tipo_documento") val tipoDocumento: String = "",
    @SerializedName("nombre_archivo") val nombreArchivo: String = "",
    @SerializedName("ruta_archivo") val rutaArchivo: String? = null,
    @SerializedName("observaciones") val observaciones: String? = null,
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class RegistrarExpedienteRequest(
    @SerializedName("id_vehiculo") val idVehiculo: String,
    @SerializedName("numero_factura") val numeroFactura: String,
    @SerializedName("tipo_documento") val tipoDocumento: String,
    @SerializedName("nombre_archivo") val nombreArchivo: String,
    @SerializedName("ruta_archivo") val rutaArchivo: String,
    @SerializedName("observaciones") val observaciones: String
)

data class ReportesResumen(
    @SerializedName("ventas_por_marca") val ventasPorMarca: List<VentaMarcaItem>? = null,
    @SerializedName("facturas_por_termino") val facturasPorTermino: List<FacturaTerminoItem>? = null,
    @SerializedName("clientes_frecuentes") val clientesFrecuentes: List<ClienteFrecuenteItem>? = null,
    @SerializedName("margen_vehiculos") val margenVehiculos: List<MargenVehiculoItem>? = null
)

data class VentaMarcaItem(
    @SerializedName("marca") val marca: String = "",
    @SerializedName("unidades") val unidades: Int = 0,
    @SerializedName("cantidad") val cantidad: Int? = null,
    @SerializedName("total_ventas") val totalVentas: Double? = null,
    @SerializedName("monto") val monto: Double? = null
)

data class FacturaTerminoItem(
    @SerializedName("tipo_venta") val tipoVenta: String? = null,
    @SerializedName("termino") val termino: String? = null,
    @SerializedName("cantidad") val cantidad: Int = 0,
    @SerializedName("total") val total: Double = 0.0
)

data class ClienteFrecuenteItem(
    @SerializedName("cliente") val cliente: String = "",
    @SerializedName("rtn") val rtn: String? = null,
    @SerializedName("compras") val compras: Int? = null,
    @SerializedName("facturas") val facturas: Int? = null,
    @SerializedName("total_comprado") val totalComprado: Double? = null,
    @SerializedName("total") val total: Double? = null
)

data class MargenVehiculoItem(
    @SerializedName("id_vehiculo") val idVehiculo: String = "",
    @SerializedName("marca") val marca: String = "",
    @SerializedName("modelo") val modelo: String = "",
    @SerializedName("anio") val anio: Int? = null,
    @SerializedName("precio") val precio: Double = 0.0,
    @SerializedName("costo_compra") val costoCompra: Double = 0.0,
    @SerializedName("gastos_reacondicionamiento") val gastosReacondicionamiento: Double = 0.0,
    @SerializedName("margen_neto") val margenNeto: Double? = null,
    @SerializedName("margen") val margen: Double? = null
)
