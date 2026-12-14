package com.example.sysautopos.ui.comparador

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.sysautopos.controllers.VehiculoController
import com.example.sysautopos.databinding.FragmentComparadorBinding
import com.example.sysautopos.databinding.ItemCompararColumnaBinding
import com.example.sysautopos.models.Vehiculo
import com.example.sysautopos.utils.FormatUtils
import kotlinx.coroutines.launch

class ComparadorFragment : Fragment() {

    private var _binding: FragmentComparadorBinding? = null
    private val binding get() = _binding!!

    private val vehiculoController = VehiculoController()
    private var catalogo: List<Vehiculo> = emptyList()
    private var categorias: List<String> = emptyList()
    private var selectedCategoria: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentComparadorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnCompararCategoria.setOnClickListener {
            val cat = selectedCategoria
            if (cat.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Selecciona una categoría primero", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            fetchComparacion(ids = null, categoria = cat)
        }

        binding.btnSeleccionarUnidades.setOnClickListener {
            showMultiSelectDialog()
        }

        loadCatalogoParaOpciones()
    }

    private fun loadCatalogoParaOpciones() {
        binding.progressComparar.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = vehiculoController.getCatalogo()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    catalogo = res.data
                    categorias = catalogo.mapNotNull { it.categoria }.filter { it.isNotBlank() }.distinct().sorted()
                    val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, categorias)
                    binding.actvCompararCategoria.setAdapter(adapter)
                    binding.actvCompararCategoria.setOnItemClickListener { _, _, pos, _ ->
                        selectedCategoria = categorias[pos]
                    }
                    if (catalogo.size >= 2) {
                        val firstTwoIds = catalogo.take(2).joinToString(",") { it.idVehiculo }
                        fetchComparacion(ids = firstTwoIds, categoria = null)
                    }
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.progressComparar?.visibility = View.GONE
            }
        }
    }

    private fun showMultiSelectDialog() {
        if (catalogo.size < 2) {
            Toast.makeText(requireContext(), "Se necesitan al menos 2 vehículos en catálogo", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = catalogo.map { "${it.tituloCorto()} (${FormatUtils.formatCurrency(it.precio)})" }.toTypedArray()
        val checked = BooleanArray(catalogo.size) { false }

        AlertDialog.Builder(requireContext())
            .setTitle("Selecciona 2 o más vehículos")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton("Comparar") { _, _ ->
                val selectedIds = catalogo.filterIndexed { index, _ -> checked[index] }
                    .map { it.idVehiculo }
                if (selectedIds.size < 2) {
                    Toast.makeText(requireContext(), "Selecciona al menos 2 unidades", Toast.LENGTH_SHORT).show()
                } else {
                    fetchComparacion(ids = selectedIds.joinToString(","), categoria = null)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun fetchComparacion(ids: String?, categoria: String?) {
        binding.progressComparar.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = vehiculoController.comparar(ids = ids, categoria = categoria)
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    renderComparison(res.data)
                } else {
                    Toast.makeText(
                        requireContext(),
                        res.message.ifBlank { "No se encontraron unidades para comparar" },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.progressComparar?.visibility = View.GONE
            }
        }
    }

    private fun renderComparison(list: List<Vehiculo>) {
        binding.llComparacionContainer.removeAllViews()
        binding.tvResumenComparacion.visibility = View.VISIBLE
        binding.tvResumenComparacion.text = "Mostrando ${list.size} unidad(es) lado a lado:"

        for (v in list) {
            val col = ItemCompararColumnaBinding.inflate(layoutInflater, binding.llComparacionContainer, false)
            col.tvColTitulo.text = v.tituloCorto()
            col.tvColPrecio.text = FormatUtils.formatCurrency(v.precio)
            col.tvColDetalles.text = buildString {
                appendLine("Código: ${v.idVehiculo}")
                appendLine("Versión: ${v.version ?: "N/D"}")
                appendLine("Categoría: ${v.categoria ?: "N/D"}")
                appendLine("Color: ${v.color ?: "N/D"}")
                appendLine("Millaje: ${FormatUtils.formatMileage(v.millaje)}")
                appendLine("Transmisión: ${v.transmision ?: "N/D"}")
                appendLine("Combustible: ${v.combustible ?: "N/D"}")
                appendLine("Condición: ${v.condicion ?: "N/D"}")
                appendLine("Mecánica: ${v.condicionMecanica ?: "N/D"}")
                appendLine("Estética: ${v.condicionEstetica ?: "N/D"}")
                append("Estado: ${v.estado}")
            }
            binding.llComparacionContainer.addView(col.root)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
