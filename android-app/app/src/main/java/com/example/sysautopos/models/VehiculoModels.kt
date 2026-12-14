package com.example.sysautopos.models

import com.google.gson.annotations.SerializedName

data class Vehiculo(
    @SerializedName("id_vehiculo") val idVehiculo: String = "",
    @SerializedName("vin") val vin: String? = null,
    @SerializedName("placa") val placa: String? = null,
    @SerializedName("marca") val marca: String = "",
    @SerializedName("modelo") val modelo: String = "",
    @SerializedName("anio") val anio: Int = 0,
    @SerializedName("version") val version: String? = null,
    @SerializedName("categoria") val categoria: String? = null,
    @SerializedName("color") val color: String? = null,
    @SerializedName("millaje") val millaje: Int = 0,
    @SerializedName("transmision") val transmision: String? = null,
    @SerializedName("combustible") val combustible: String? = null,
    @SerializedName("condicion") val condicion: String? = null,
    @SerializedName("condicion_mecanica") val condicionMecanica: String? = null,
    @SerializedName("condicion_estetica") val condicionEstetica: String? = null,
    @SerializedName("precio") val precio: Double = 0.0,
    @SerializedName("costo_compra") val costoCompra: Double = 0.0,
    @SerializedName("gastos_reacondicionamiento") val gastosReacondicionamiento: Double = 0.0,
    @SerializedName("estado") val estado: String = "DISPONIBLE",
    @SerializedName("afecta_kardex") val afectaKardex: Int = 1,
    @SerializedName("vencimiento_matricula") val vencimientoMatricula: String? = null,
    @SerializedName("proximo_mantenimiento") val proximoMantenimiento: String? = null
) {
    fun tituloCorto(): String = "$marca $modelo $anio".trim()
}

data class RegistrarVehiculoRequest(
    @SerializedName("id_vehiculo") val idVehiculo: String? = null,
    @SerializedName("vin") val vin: String,
    @SerializedName("placa") val placa: String,
    @SerializedName("marca") val marca: String,
    @SerializedName("modelo") val modelo: String,
    @SerializedName("anio") val anio: Int,
    @SerializedName("version") val version: String,
    @SerializedName("categoria") val categoria: String,
    @SerializedName("color") val color: String,
    @SerializedName("millaje") val millaje: Int,
    @SerializedName("transmision") val transmision: String,
    @SerializedName("combustible") val combustible: String,
    @SerializedName("condicion") val condicion: String,
    @SerializedName("condicion_mecanica") val condicionMecanica: String,
    @SerializedName("condicion_estetica") val condicionEstetica: String,
    @SerializedName("precio") val precio: Double,
    @SerializedName("costo_compra") val costoCompra: Double,
    @SerializedName("estado") val estado: String = "DISPONIBLE",
    @SerializedName("afecta_kardex") val afectaKardex: Int = 1,
    @SerializedName("vencimiento_matricula") val vencimientoMatricula: String? = null,
    @SerializedName("proximo_mantenimiento") val proximoMantenimiento: String? = null
)

data class ActualizarEstadoRequest(
    @SerializedName("id_vehiculo") val idVehiculo: String,
    @SerializedName("estado") val estado: String
)
