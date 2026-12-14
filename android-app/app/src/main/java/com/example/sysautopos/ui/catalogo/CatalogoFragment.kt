package com.example.sysautopos.ui.catalogo

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sysautopos.MainActivity
import com.example.sysautopos.controllers.VehiculoController
import com.example.sysautopos.databinding.DialogVehiculoDetalleBinding
import com.example.sysautopos.databinding.FragmentCatalogoBinding
import com.example.sysautopos.models.Vehiculo
import com.example.sysautopos.utils.FormatUtils
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch

class CatalogoFragment : Fragment() {

    private var _binding: FragmentCatalogoBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: VehiculoAdapter
    private val vehiculoController = VehiculoController()
    private var allVehiculos: List<Vehiculo> = emptyList()

    private var selectedMarca = "Todas"
    private var selectedCategoria = "Todas"
    private var selectedCondicion = "Todas"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCatalogoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = VehiculoAdapter { showVehicleDetail(it) }
        binding.rvCatalogo.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCatalogo.adapter = adapter

        binding.swipeCatalogo.setOnRefreshListener { loadCatalogo() }
        binding.btnIrComparar.setOnClickListener {
            (activity as? MainActivity)?.navigateToComparador()
        }

        binding.etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadCatalogo()
    }

    private fun loadCatalogo() {
        binding.swipeCatalogo.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = vehiculoController.getCatalogo()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    allVehiculos = res.data
                    setupFilterDropdowns()
                    applyFilters()
                } else {
                    Toast.makeText(
                        requireContext(),
                        res.message.ifBlank { "No se pudo cargar el catálogo" },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeCatalogo?.isRefreshing = false
            }
        }
    }

    private fun setupFilterDropdowns() {
        val marcas = listOf("Todas") + allVehiculos.map { it.marca }.filter { it.isNotBlank() }.distinct().sorted()
        val categorias = listOf("Todas") + allVehiculos.mapNotNull { it.categoria }.filter { it.isNotBlank() }.distinct().sorted()
        val condiciones = listOf("Todas") + allVehiculos.mapNotNull { it.condicion }.filter { it.isNotBlank() }.distinct().sorted()

        binding.actvMarca.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, marcas))
        binding.actvCategoria.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, categorias))
        binding.actvCondicion.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, condiciones))

        binding.actvMarca.setOnItemClickListener { _, _, pos, _ ->
            selectedMarca = marcas[pos]
            applyFilters()
        }
        binding.actvCategoria.setOnItemClickListener { _, _, pos, _ ->
            selectedCategoria = categorias[pos]
            applyFilters()
        }
        binding.actvCondicion.setOnItemClickListener { _, _, pos, _ ->
            selectedCondicion = condiciones[pos]
            applyFilters()
        }
    }

    private fun applyFilters() {
        val query = binding.etBuscar.text?.toString()?.trim().orEmpty().lowercase()
        val filtered = allVehiculos.filter { v ->
            val matchQuery = query.isEmpty() ||
                v.marca.lowercase().contains(query) ||
                v.modelo.lowercase().contains(query) ||
                v.anio.toString().contains(query) ||
                (v.version?.lowercase()?.contains(query) == true) ||
                v.idVehiculo.lowercase().contains(query)

            val matchMarca = selectedMarca == "Todas" || v.marca.equals(selectedMarca, ignoreCase = true)
            val matchCat = selectedCategoria == "Todas" || (v.categoria?.equals(selectedCategoria, ignoreCase = true) == true)
            val matchCond = selectedCondicion == "Todas" || (v.condicion?.equals(selectedCondicion, ignoreCase = true) == true)

            matchQuery && matchMarca && matchCat && matchCond
        }

        adapter.submitList(filtered)
        binding.tvEmptyCatalogo.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showVehicleDetail(v: Vehiculo) {
        val dialog = BottomSheetDialog(requireContext())
        val dBinding = DialogVehiculoDetalleBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)

        dBinding.tvDetalleTitulo.text = "${v.tituloCorto()} ${v.version.orEmpty()}".trim()
        dBinding.tvDetallePrecio.text = FormatUtils.formatCurrency(v.precio)

        dBinding.tvDetalleSpecs.text = buildString {
            appendLine("• Código: ${v.idVehiculo}")
            appendLine("• Estado: ${v.estado}")
            appendLine("• Categoría: ${v.categoria ?: "N/D"}")
            appendLine("• Color: ${v.color ?: "N/D"}")
            appendLine("• Millaje: ${FormatUtils.formatMileage(v.millaje)}")
            appendLine("• Transmisión: ${v.transmision ?: "N/D"}")
            appendLine("• Combustible: ${v.combustible ?: "N/D"}")
            appendLine("• Placa: ${v.placa ?: "En trámite"}   |   VIN: ${v.vin ?: "N/D"}")
        }.trim()

        dBinding.tvDetalleCondicion.text = buildString {
            appendLine("Condición general: ${v.condicion ?: "N/D"}")
            appendLine("Estado mecánico: ${v.condicionMecanica ?: "Verificado en taller"}")
            append("Estado estético: ${v.condicionEstetica ?: "Óptimo"}")
        }

        dBinding.btnCotizarDesdeDetalle.setOnClickListener {
            dialog.dismiss()
            (activity as? MainActivity)?.navigateToCotizador(v.idVehiculo)
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
