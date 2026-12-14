package com.example.sysautopos.ui.inventario

import android.os.Bundle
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
import com.example.sysautopos.controllers.OperacionesController
import com.example.sysautopos.controllers.VehiculoController
import com.example.sysautopos.databinding.DialogAjusteKardexBinding
import com.example.sysautopos.databinding.DialogRegistrarVehiculoBinding
import com.example.sysautopos.databinding.FragmentInventarioBinding
import com.example.sysautopos.databinding.ItemKardexBinding
import com.example.sysautopos.models.AjusteKardexRequest
import com.example.sysautopos.models.KardexMovimiento
import com.example.sysautopos.models.RegistrarVehiculoRequest
import com.example.sysautopos.models.Vehiculo
import com.example.sysautopos.ui.catalogo.VehiculoAdapter
import com.example.sysautopos.utils.FormatUtils
import com.example.sysautopos.utils.SessionManager
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch

class InventarioFragment : Fragment() {

    private var _binding: FragmentInventarioBinding? = null
    private val binding get() = _binding!!

    private val vehiculoController = VehiculoController()
    private val operacionesController = OperacionesController()
    private lateinit var vehiculoAdapter: VehiculoAdapter
    private val kardexAdapter = KardexAdapter()
    private var vehiculosList: List<Vehiculo> = emptyList()
    private var isKardexTab = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentInventarioBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        vehiculoAdapter = VehiculoAdapter { showEstadoDialog(it) }
        binding.rvInventario.layoutManager = LinearLayoutManager(requireContext())
        binding.rvInventario.adapter = vehiculoAdapter

        binding.swipeInventario.setOnRefreshListener {
            if (isKardexTab) loadKardex() else loadInventario()
        }

        binding.tabLayoutInventario.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                isKardexTab = tab.position == 1
                binding.rvInventario.adapter = if (isKardexTab) kardexAdapter else vehiculoAdapter
                if (isKardexTab) loadKardex() else loadInventario()
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })

        binding.btnRegistrarVehiculo.setOnClickListener { showRegistrarVehiculoDialog() }
        binding.btnAjusteKardex.setOnClickListener { showAjusteKardexDialog() }

        loadInventario()
    }

    private fun loadInventario() {
        binding.swipeInventario.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = vehiculoController.listar()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    vehiculosList = res.data
                    vehiculoAdapter.submitList(vehiculosList)
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeInventario?.isRefreshing = false
            }
        }
    }

    private fun loadKardex() {
        binding.swipeInventario.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = operacionesController.listarKardex()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    kardexAdapter.submitList(res.data)
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeInventario?.isRefreshing = false
            }
        }
    }

    private fun showEstadoDialog(v: Vehiculo) {
        val estados = arrayOf("DISPONIBLE", "TALLER", "RESERVADO", "VENDIDO")
        AlertDialog.Builder(requireContext())
            .setTitle("${v.tituloCorto()} (${v.idVehiculo})")
            .setItems(estados) { _, which ->
                val nuevoEstado = estados[which]
                actualizarEstado(v.idVehiculo, nuevoEstado)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun actualizarEstado(idVehiculo: String, estado: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = vehiculoController.actualizarEstado(idVehiculo, estado)
                if (!isAdded || _binding == null) return@launch
                Toast.makeText(
                    requireContext(),
                    res.message.ifBlank { "Estado actualizado a $estado" },
                    Toast.LENGTH_SHORT
                ).show()
                if (res.success) loadInventario()
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showRegistrarVehiculoDialog() {
        val dBinding = DialogRegistrarVehiculoBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Registrar Nuevo Vehículo")
            .setView(dBinding.root)
            .setPositiveButton("Registrar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val vin = dBinding.etRegVin.text?.toString()?.trim().orEmpty().uppercase()
                val marca = dBinding.etRegMarca.text?.toString()?.trim().orEmpty()
                val modelo = dBinding.etRegModelo.text?.toString()?.trim().orEmpty()
                val anio = dBinding.etRegAnio.text?.toString()?.toIntOrNull() ?: 0
                val precio = dBinding.etRegPrecio.text?.toString()?.toDoubleOrNull() ?: 0.0
                val costo = dBinding.etRegCosto.text?.toString()?.toDoubleOrNull() ?: 0.0
                val millaje = dBinding.etRegMillaje.text?.toString()?.toIntOrNull() ?: 0

                if (vin.length < 5 || vin.length > 30) {
                    Toast.makeText(requireContext(), "Ingresa un VIN válido (5 a 30 caracteres)", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (marca.isEmpty() || modelo.isEmpty()) {
                    Toast.makeText(requireContext(), "Completa marca y modelo obligatorios (*)", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (anio !in 1980..2027) {
                    Toast.makeText(requireContext(), "Ingresa un año válido (1980 a 2027)", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (precio <= 0.0 || costo < 0.0 || millaje < 0) {
                    Toast.makeText(requireContext(), "Precio debe ser > 0; costo y millaje no pueden ser negativos", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val req = RegistrarVehiculoRequest(
                    vin = vin,
                    placa = dBinding.etRegPlaca.text?.toString()?.trim().orEmpty().uppercase(),
                    marca = marca,
                    modelo = modelo,
                    anio = anio,
                    version = "Estándar",
                    categoria = dBinding.etRegCategoria.text?.toString()?.trim().orEmpty().ifBlank { "SUV" },
                    color = dBinding.etRegColor.text?.toString()?.trim().orEmpty().ifBlank { "Blanco" },
                    millaje = millaje,
                    transmision = dBinding.etRegTransmision.text?.toString()?.trim().orEmpty().ifBlank { "Automática" },
                    combustible = dBinding.etRegCombustible.text?.toString()?.trim().orEmpty().ifBlank { "Gasolina" },
                    condicion = "Seminuevo",
                    condicionMecanica = "Excelente",
                    condicionEstetica = "Excelente",
                    precio = precio,
                    costoCompra = costo
                )

                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = vehiculoController.registrar(req)
                        if (!isAdded || _binding == null) return@launch
                        Toast.makeText(
                            requireContext(),
                            res.message.ifBlank { "Vehículo registrado" },
                            Toast.LENGTH_LONG
                        ).show()
                        if (res.success) loadInventario()
                    } catch (e: Exception) {
                        if (!isAdded) return@launch
                        Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showAjusteKardexDialog() {
        if (vehiculosList.isEmpty()) {
            Toast.makeText(requireContext(), "Carga primero el inventario de vehículos", Toast.LENGTH_SHORT).show()
            return
        }
        val dBinding = DialogAjusteKardexBinding.inflate(layoutInflater)
        val labels = vehiculosList.map { "${it.idVehiculo} - ${it.tituloCorto()}" }
        var selectedId = vehiculosList[0].idVehiculo
        dBinding.actvKardexVehiculo.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, labels))
        dBinding.actvKardexVehiculo.setText(labels[0], false)
        dBinding.actvKardexVehiculo.setOnItemClickListener { _, _, pos, _ ->
            selectedId = vehiculosList[pos].idVehiculo
        }

        val tipos = listOf("ENTRADA", "SALIDA", "AJUSTE_POS", "AJUSTE_NEG")
        dBinding.actvKardexTipo.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, tipos))

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Ajuste de Kardex")
            .setView(dBinding.root)
            .setPositiveButton("Guardar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val motivo = dBinding.etKardexMotivo.text?.toString()?.trim().orEmpty()
                val cantidad = dBinding.etKardexCantidad.text?.toString()?.toIntOrNull() ?: 0
                if (motivo.length < 3) {
                    Toast.makeText(requireContext(), "Ingresa el motivo del movimiento (mín. 3 letras)", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (cantidad !in 1..100) {
                    Toast.makeText(requireContext(), "La cantidad debe estar entre 1 y 100", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val session = SessionManager(requireContext())
                val req = AjusteKardexRequest(
                    idVehiculo = selectedId,
                    tipoMovimiento = dBinding.actvKardexTipo.text?.toString() ?: "AJUSTE_POS",
                    cantidad = cantidad,
                    afectaKardex = 1,
                    motivo = motivo,
                    usuario = session.getNombre()
                )
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = operacionesController.ajustarKardex(req)
                        if (!isAdded || _binding == null) return@launch
                        Toast.makeText(requireContext(), res.message.ifBlank { "Kardex actualizado" }, Toast.LENGTH_SHORT).show()
                        if (res.success && isKardexTab) loadKardex()
                    } catch (e: Exception) {
                        if (!isAdded) return@launch
                        Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class KardexAdapter : RecyclerView.Adapter<KardexAdapter.VH>() {
        private val items = mutableListOf<KardexMovimiento>()

        fun submitList(list: List<KardexMovimiento>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemKardexBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
        override fun getItemCount(): Int = items.size

        class VH(private val b: ItemKardexBinding) : RecyclerView.ViewHolder(b.root) {
            fun bind(k: KardexMovimiento) {
                b.tvKardexVehiculo.text = "Vehículo: ${k.idVehiculo}"
                b.tvKardexTipo.text = "${k.tipoMovimiento} (${k.cantidad})"
                b.tvKardexMotivo.text = k.motivo ?: "Sin motivo"
                val fecha = k.fecha ?: k.createdAt ?: ""
                b.tvKardexMeta.text = "Usuario: ${k.usuario ?: "Sistema"} · $fecha"
            }
        }
    }
}
