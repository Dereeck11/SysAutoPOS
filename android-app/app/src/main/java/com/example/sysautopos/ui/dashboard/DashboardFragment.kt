package com.example.sysautopos.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.sysautopos.controllers.OperacionesController
import com.example.sysautopos.databinding.FragmentDashboardBinding
import com.example.sysautopos.utils.FormatUtils
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val operacionesController = OperacionesController()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.swipeDashboard.setOnRefreshListener { loadDashboard() }
        loadDashboard()
    }

    private fun loadDashboard() {
        binding.swipeDashboard.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = operacionesController.getDashboardResumen()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    val d = res.data
                    binding.tvVentasDia.text = FormatUtils.formatCurrency(d.ventasDia)
                    binding.tvIngresosCaja.text = FormatUtils.formatCurrency(d.ingresosCaja)
                    binding.tvGastosTaller.text = FormatUtils.formatCurrency(d.gastosTaller)
                    binding.tvFlujoNeto.text = FormatUtils.formatCurrency(d.flujoNeto)
                    binding.tvFacturasEmitidas.text = "• Facturas emitidas hoy: ${d.facturasEmitidas}"
                    binding.tvUnidadesStock.text = "• Unidades disponibles en stock: ${d.unidadesStock}"
                    binding.tvUnidadesTaller.text = "• Unidades en taller: ${d.unidadesTaller}"
                    binding.tvValorInventario.text = FormatUtils.formatCurrency(d.valorInventario)
                } else {
                    Toast.makeText(
                        requireContext(),
                        res.message.ifBlank { "Error al cargar resumen" },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeDashboard?.isRefreshing = false
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
