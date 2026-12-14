package com.example.sysautopos.ui.cotizador

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.sysautopos.controllers.CotizacionController
import com.example.sysautopos.controllers.VehiculoController
import com.example.sysautopos.databinding.FragmentCotizadorBinding
import com.example.sysautopos.models.SolicitarCotizacionRequest
import com.example.sysautopos.models.Vehiculo
import com.example.sysautopos.utils.FormatUtils
import com.example.sysautopos.utils.SessionManager
import kotlinx.coroutines.launch

class CotizadorFragment : Fragment() {

    private var _binding: FragmentCotizadorBinding? = null
    private val binding get() = _binding!!

    private val vehiculoController = VehiculoController()
    private val cotizacionController = CotizacionController()
    private var vehiculos: List<Vehiculo> = emptyList()
    private var selectedVehiculo: Vehiculo? = null
    private var preselectId: String? = null

    private var calcPrima = 0.0
    private var calcPorcentajePrima = 20.0
    private var calcPlazo = 48
    private var calcTasa = 14.5
    private var calcMontoFinanciar = 0.0
    private var calcCuota = 0.0
    private var calcIntereses = 0.0
    private var calcTotalPagar = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preselectId = arguments?.getString(ARG_VEHICULO_ID)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCotizadorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val session = SessionManager(requireContext())
        if (session.isInternal()) {
            binding.btnHistorialCotizaciones.visibility = View.VISIBLE
            binding.btnHistorialCotizaciones.setOnClickListener { loadHistorialCotizaciones() }
        }

        binding.rgTipoCotizacion.setOnCheckedChangeListener { _, checkedId ->
            val isFinanciado = checkedId == binding.rbFinanciado.id
            binding.llCamposFinanciamiento.visibility = if (isFinanciado) View.VISIBLE else View.GONE
            recalculate()
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                recalculate()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        binding.etPorcentajePrima.addTextChangedListener(watcher)
        binding.etPlazoMeses.addTextChangedListener(watcher)
        binding.etTasaAnual.addTextChangedListener(watcher)

        binding.btnEnviarCotizacion.setOnClickListener { submitCotizacion() }

        loadVehiculos()
    }

    private fun loadVehiculos() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = vehiculoController.getCatalogo()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    vehiculos = res.data
                    val labels = vehiculos.map { "${it.idVehiculo} - ${it.tituloCorto()} (${FormatUtils.formatCurrency(it.precio)})" }
                    binding.actvVehiculoCotizar.setAdapter(
                        ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, labels)
                    )
                    binding.actvVehiculoCotizar.setOnItemClickListener { _, _, pos, _ ->
                        selectedVehiculo = vehiculos[pos]
                        recalculate()
                    }

                    val preIdx = preselectId?.let { id -> vehiculos.indexOfFirst { it.idVehiculo == id } } ?: -1
                    val targetIdx = if (preIdx >= 0) preIdx else if (vehiculos.isNotEmpty()) 0 else -1
                    if (targetIdx >= 0) {
                        selectedVehiculo = vehiculos[targetIdx]
                        binding.actvVehiculoCotizar.setText(labels[targetIdx], false)
                        recalculate()
                    }
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun recalculate() {
        val v = selectedVehiculo ?: return
        val precio = v.precio
        binding.tvPrecioVehiculoCotizar.text = "Precio de lista: ${FormatUtils.formatCurrency(precio)}"

        val isFinanciado = binding.rbFinanciado.isChecked
        if (!isFinanciado) {
            calcPorcentajePrima = 100.0
            calcPrima = precio
            calcPlazo = 0
            calcTasa = 0.0
            calcMontoFinanciar = 0.0
            calcCuota = 0.0
            calcIntereses = 0.0
            calcTotalPagar = precio
            binding.tvResultadoSimulacion.text = buildString {
                appendLine("Modalidad: CONTADO")
                appendLine("Vehículo: ${v.tituloCorto()}")
                append("Total a pagar: ${FormatUtils.formatCurrency(precio)}")
            }
            return
        }

        calcPorcentajePrima = binding.etPorcentajePrima.text?.toString()?.toDoubleOrNull()?.coerceIn(0.0, 99.0) ?: 20.0
        calcPlazo = binding.etPlazoMeses.text?.toString()?.toIntOrNull()?.coerceAtLeast(1) ?: 48
        calcTasa = binding.etTasaAnual.text?.toString()?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 14.5

        calcPrima = precio * (calcPorcentajePrima / 100.0)
        calcMontoFinanciar = (precio - calcPrima).coerceAtLeast(0.0)
        calcCuota = FormatUtils.calcularCuotaMensual(calcMontoFinanciar, calcTasa, calcPlazo)
        val totalCuotas = calcCuota * calcPlazo
        calcIntereses = (totalCuotas - calcMontoFinanciar).coerceAtLeast(0.0)
        calcTotalPagar = calcPrima + totalCuotas

        binding.tvResultadoSimulacion.text = buildString {
            appendLine("Prima / Enganche (${String.format("%.1f", calcPorcentajePrima)}%): ${FormatUtils.formatCurrency(calcPrima)}")
            appendLine("Monto a financiar: ${FormatUtils.formatCurrency(calcMontoFinanciar)}")
            appendLine("Cuota mensual ($calcPlazo meses): ${FormatUtils.formatCurrency(calcCuota)}")
            appendLine("Total intereses: ${FormatUtils.formatCurrency(calcIntereses)}")
            append("Total a pagar: ${FormatUtils.formatCurrency(calcTotalPagar)}")
        }
    }

    private fun submitCotizacion() {
        val v = selectedVehiculo
        if (v == null) {
            Toast.makeText(requireContext(), "Selecciona un vehículo", Toast.LENGTH_SHORT).show()
            return
        }
        val nombre = binding.etClienteNombre.text?.toString()?.trim().orEmpty()
        val telefono = binding.etClienteTelefono.text?.toString()?.trim().orEmpty()

        binding.tilClienteNombre.error = null
        binding.tilClienteTelefono.error = null
        if (nombre.length < 3) {
            binding.tilClienteNombre.error = "Ingresa tu nombre completo (mín. 3 letras)"
            Toast.makeText(requireContext(), "Ingresa tu nombre completo", Toast.LENGTH_SHORT).show()
            return
        }
        if (telefono.filter { it.isDigit() }.length < 8) {
            binding.tilClienteTelefono.error = "Ingresa un teléfono válido (mín. 8 dígitos)"
            Toast.makeText(requireContext(), "Ingresa un teléfono válido", Toast.LENGTH_SHORT).show()
            return
        }

        val req = SolicitarCotizacionRequest(
            idVehiculo = v.idVehiculo,
            precio = v.precio,
            prima = calcPrima,
            porcentajePrima = calcPorcentajePrima,
            plazoMeses = calcPlazo,
            tasaAnual = calcTasa,
            montoFinanciar = calcMontoFinanciar,
            cuotaMensual = calcCuota,
            totalIntereses = calcIntereses,
            totalPagar = calcTotalPagar,
            clienteNombre = nombre,
            clienteTelefono = telefono
        )

        binding.progressCotizar.visibility = View.VISIBLE
        binding.btnEnviarCotizacion.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = cotizacionController.solicitar(req)
                if (!isAdded || _binding == null) return@launch
                if (res.success) {
                    Toast.makeText(
                        requireContext(),
                        res.message.ifBlank { "Cotización registrada con éxito" },
                        Toast.LENGTH_LONG
                    ).show()
                    binding.etClienteNombre.text?.clear()
                    binding.etClienteTelefono.text?.clear()
                } else {
                    Toast.makeText(
                        requireContext(),
                        res.message.ifBlank { "No se pudo registrar la cotización" },
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.progressCotizar?.visibility = View.GONE
                _binding?.btnEnviarCotizacion?.isEnabled = true
            }
        }
    }

    private fun loadHistorialCotizaciones() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = cotizacionController.listar()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    val items = res.data.map { c ->
                        val veh = listOfNotNull(c.marca, c.modelo, c.anio?.toString()).joinToString(" ").ifBlank { c.idVehiculo }
                        "${c.clienteNombre} (${c.clienteTelefono})\n$veh · Cuota: ${FormatUtils.formatCurrency(c.cuotaMensual)} (${c.plazoMeses}m)"
                    }.toTypedArray()

                    AlertDialog.Builder(requireContext())
                        .setTitle("Cotizaciones Registradas (${items.size})")
                        .setItems(if (items.isEmpty()) arrayOf("Sin cotizaciones registradas") else items, null)
                        .setPositiveButton("Cerrar", null)
                        .show()
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_VEHICULO_ID = "arg_vehiculo_id"

        fun newInstance(vehiculoId: String): CotizadorFragment {
            return CotizadorFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_VEHICULO_ID, vehiculoId)
                }
            }
        }
    }
}
