package com.example.sysautopos.ui.pos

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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sysautopos.controllers.FacturaController
import com.example.sysautopos.controllers.VehiculoController
import com.example.sysautopos.databinding.FragmentPosBinding
import com.example.sysautopos.databinding.ItemFacturaBinding
import com.example.sysautopos.models.CrearFacturaRequest
import com.example.sysautopos.models.Factura
import com.example.sysautopos.models.Vehiculo
import com.example.sysautopos.utils.FormatUtils
import com.example.sysautopos.utils.SessionManager
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch

class PosFragment : Fragment() {

    private var _binding: FragmentPosBinding? = null
    private val binding get() = _binding!!

    private val vehiculoController = VehiculoController()
    private val facturaController = FacturaController()
    private var vehiculosDisponibles: List<Vehiculo> = emptyList()
    private var selectedVehiculo: Vehiculo? = null
    private val facturaAdapter = FacturaAdapter()

    private var calcIsv = 0.0
    private var calcTotal = 0.0
    private var calcCobradoHoy = 0.0
    private var calcSaldoFinanciado = 0.0
    private var calcCuotaMensual = 0.0
    private var calcPrimaPct = 100.0
    private var calcPlazo = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvFacturas.layoutManager = LinearLayoutManager(requireContext())
        binding.rvFacturas.adapter = facturaAdapter
        binding.swipeFacturas.setOnRefreshListener { loadFacturas() }

        binding.tabLayoutPos.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val isNueva = tab.position == 0
                binding.svNuevaFactura.visibility = if (isNueva) View.VISIBLE else View.GONE
                binding.swipeFacturas.visibility = if (isNueva) View.GONE else View.VISIBLE
                if (!isNueva) loadFacturas()
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })

        val tipos = listOf("CONTADO", "FINANCIADO")
        binding.actvPosTipoVenta.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, tipos))
        binding.actvPosTipoVenta.setOnItemClickListener { _, _, pos, _ ->
            binding.llPosFinanciamiento.visibility = if (tipos[pos] == "FINANCIADO") View.VISIBLE else View.GONE
            recalculate()
        }

        val metodos = listOf("TRANSFERENCIA", "EFECTIVO", "TARJETA", "CHEQUE")
        binding.actvPosMetodoPago.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, metodos))

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { recalculate() }
            override fun afterTextChanged(s: Editable?) {}
        }
        binding.etPosServiciosMonto.addTextChangedListener(watcher)
        binding.etPosPrimaPct.addTextChangedListener(watcher)
        binding.etPosPlazo.addTextChangedListener(watcher)

        binding.btnEmitirFactura.setOnClickListener { emitirFactura() }

        loadVehiculosDisponibles()
    }

    private fun loadVehiculosDisponibles() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = vehiculoController.getCatalogo()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    vehiculosDisponibles = res.data
                    val labels = vehiculosDisponibles.map {
                        "${it.idVehiculo} - ${it.tituloCorto()} (${FormatUtils.formatCurrency(it.precio)})"
                    }
                    binding.actvPosVehiculo.setAdapter(
                        ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, labels)
                    )
                    binding.actvPosVehiculo.setOnItemClickListener { _, _, pos, _ ->
                        selectedVehiculo = vehiculosDisponibles[pos]
                        recalculate()
                    }
                    if (vehiculosDisponibles.isNotEmpty()) {
                        selectedVehiculo = vehiculosDisponibles[0]
                        binding.actvPosVehiculo.setText(labels[0], false)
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
        val servicios = binding.etPosServiciosMonto.text?.toString()?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val base = v.precio + servicios
        calcIsv = base * 0.15
        calcTotal = base + calcIsv

        val tipo = binding.actvPosTipoVenta.text?.toString() ?: "CONTADO"
        if (tipo == "FINANCIADO") {
            calcPrimaPct = binding.etPosPrimaPct.text?.toString()?.toDoubleOrNull()?.coerceIn(1.0, 99.0) ?: 20.0
            calcPlazo = binding.etPosPlazo.text?.toString()?.toIntOrNull()?.coerceAtLeast(1) ?: 48
            calcCobradoHoy = calcTotal * (calcPrimaPct / 100.0)
            calcSaldoFinanciado = (calcTotal - calcCobradoHoy).coerceAtLeast(0.0)
            calcCuotaMensual = FormatUtils.calcularCuotaMensual(calcSaldoFinanciado, 14.5, calcPlazo)
        } else {
            calcPrimaPct = 100.0
            calcPlazo = 0
            calcCobradoHoy = calcTotal
            calcSaldoFinanciado = 0.0
            calcCuotaMensual = 0.0
        }

        binding.tvPosResumenCalculo.text = buildString {
            appendLine("Precio vehículo: ${FormatUtils.formatCurrency(v.precio)}")
            appendLine("Servicios: ${FormatUtils.formatCurrency(servicios)}")
            appendLine("ISV (15%): ${FormatUtils.formatCurrency(calcIsv)}")
            appendLine("TOTAL FACTURA: ${FormatUtils.formatCurrency(calcTotal)}")
            if (tipo == "FINANCIADO") {
                appendLine("Cobrado hoy (Prima ${String.format("%.0f", calcPrimaPct)}%): ${FormatUtils.formatCurrency(calcCobradoHoy)}")
                appendLine("Saldo financiado: ${FormatUtils.formatCurrency(calcSaldoFinanciado)}")
                append("Cuota ($calcPlazo meses): ${FormatUtils.formatCurrency(calcCuotaMensual)}")
            } else {
                append("Cobro total hoy: ${FormatUtils.formatCurrency(calcCobradoHoy)}")
            }
        }
    }

    private fun emitirFactura() {
        val v = selectedVehiculo
        if (v == null) {
            Toast.makeText(requireContext(), "Selecciona un vehículo", Toast.LENGTH_SHORT).show()
            return
        }
        val cliente = binding.etPosCliente.text?.toString()?.trim().orEmpty()
        val rtnRaw = binding.etPosRtn.text?.toString()?.trim().orEmpty()
        val rtnDigitos = rtnRaw.filter { it.isDigit() }
        val telefono = binding.etPosTelefono.text?.toString()?.trim().orEmpty()
        val telDigitos = telefono.filter { it.isDigit() }
        val serviciosMonto = binding.etPosServiciosMonto.text?.toString()?.toDoubleOrNull() ?: 0.0

        binding.tilPosCliente.error = null
        if (cliente.length < 3) {
            binding.tilPosCliente.error = "Ingresa el nombre completo del cliente (mín. 3 letras)"
            Toast.makeText(requireContext(), "Ingresa un nombre de cliente válido", Toast.LENGTH_SHORT).show()
            return
        }
        if (rtnRaw.isNotEmpty() && (rtnDigitos.length < 13 || rtnDigitos.length > 14)) {
            Toast.makeText(requireContext(), "El RTN debe tener 13 o 14 dígitos (o déjalo vacío para Consumidor Final)", Toast.LENGTH_LONG).show()
            return
        }
        if (telefono.isNotEmpty() && telDigitos.length < 8) {
            Toast.makeText(requireContext(), "El teléfono debe tener al menos 8 dígitos", Toast.LENGTH_SHORT).show()
            return
        }
        if (serviciosMonto < 0.0) {
            Toast.makeText(requireContext(), "El monto de servicios no puede ser negativo", Toast.LENGTH_SHORT).show()
            return
        }

        val session = SessionManager(requireContext())
        val req = CrearFacturaRequest(
            cliente = cliente,
            rtn = rtnDigitos.ifBlank { "99999999999999" },
            telefono = telefono,
            tipoVenta = binding.actvPosTipoVenta.text?.toString() ?: "CONTADO",
            metodoPago = binding.actvPosMetodoPago.text?.toString() ?: "TRANSFERENCIA",
            idVehiculo = v.idVehiculo,
            precioVehiculo = v.precio,
            serviciosDetalle = binding.etPosServiciosDetalle.text?.toString()?.trim().orEmpty(),
            serviciosMonto = serviciosMonto,
            isv = calcIsv,
            total = calcTotal,
            porcentajePrima = calcPrimaPct,
            cobradoHoy = calcCobradoHoy,
            saldoFinanciado = calcSaldoFinanciado,
            plazoMeses = calcPlazo,
            cuotaMensual = calcCuotaMensual,
            cajero = session.getNombre()
        )

        binding.progressPos.visibility = View.VISIBLE
        binding.btnEmitirFactura.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = facturaController.crear(req)
                if (!isAdded || _binding == null) return@launch
                if (res.success) {
                    val f = res.data
                    val detalle = if (f != null) {
                        "Factura: ${f.numeroFactura}\nCAI SAR: ${f.caiSar ?: "Asignado"}\nTotal: ${FormatUtils.formatCurrency(f.total)}"
                    } else {
                        res.message.ifBlank { "Factura emitida correctamente" }
                    }
                    AlertDialog.Builder(requireContext())
                        .setTitle("Factura Emitida (SAR)")
                        .setMessage(detalle)
                        .setPositiveButton("Aceptar", null)
                        .show()
                    binding.etPosCliente.text?.clear()
                    binding.etPosRtn.text?.clear()
                    binding.etPosTelefono.text?.clear()
                    loadVehiculosDisponibles()
                } else {
                    Toast.makeText(
                        requireContext(),
                        res.message.ifBlank { "No se pudo emitir la factura" },
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.progressPos?.visibility = View.GONE
                _binding?.btnEmitirFactura?.isEnabled = true
            }
        }
    }

    private fun loadFacturas() {
        binding.swipeFacturas.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = facturaController.listar()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    facturaAdapter.submitList(res.data)
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeFacturas?.isRefreshing = false
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class FacturaAdapter : RecyclerView.Adapter<FacturaAdapter.VH>() {
        private val items = mutableListOf<Factura>()

        fun submitList(list: List<Factura>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemFacturaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
        override fun getItemCount(): Int = items.size

        class VH(private val b: ItemFacturaBinding) : RecyclerView.ViewHolder(b.root) {
            fun bind(f: Factura) {
                b.tvFacturaNum.text = f.numeroFactura.ifBlank { "FAC-${f.idFactura}" }
                b.tvFacturaTotal.text = FormatUtils.formatCurrency(f.total)
                b.tvFacturaCliente.text = "${f.cliente} · RTN: ${f.rtn ?: "N/D"}"
                b.tvFacturaMeta.text = "CAI: ${f.caiSar ?: "N/D"} · ${f.tipoVenta} (${f.metodoPago}) · Vehículo: ${f.idVehiculo}"
            }
        }
    }
}
