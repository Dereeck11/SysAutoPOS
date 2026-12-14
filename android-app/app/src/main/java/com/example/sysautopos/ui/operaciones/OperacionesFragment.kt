package com.example.sysautopos.ui.operaciones

import android.os.Bundle
import android.util.Patterns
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
import com.example.sysautopos.controllers.AuthController
import com.example.sysautopos.controllers.OperacionesController
import com.example.sysautopos.controllers.VehiculoController
import com.example.sysautopos.databinding.DialogRegistrarExpedienteBinding
import com.example.sysautopos.databinding.DialogRegistrarGastoBinding
import com.example.sysautopos.databinding.DialogRegistrarUsuarioBinding
import com.example.sysautopos.databinding.FragmentOperacionesBinding
import com.example.sysautopos.databinding.ItemOperacionBinding
import com.example.sysautopos.models.RegistrarExpedienteRequest
import com.example.sysautopos.models.RegistrarGastoRequest
import com.example.sysautopos.models.RegistrarUsuarioRequest
import com.example.sysautopos.models.Vehiculo
import com.example.sysautopos.utils.FormatUtils
import com.example.sysautopos.utils.SessionManager
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch

class OperacionesFragment : Fragment() {

    private var _binding: FragmentOperacionesBinding? = null
    private val binding get() = _binding!!

    private val authController = AuthController()
    private val vehiculoController = VehiculoController()
    private val operacionesController = OperacionesController()
    private val opAdapter = OperacionAdapter()
    private var currentTab = 0
    private var vehiculos: List<Vehiculo> = emptyList()
    private var selectedVehiculoId: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOperacionesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvOperaciones.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOperaciones.adapter = opAdapter

        binding.swipeOperaciones.setOnRefreshListener { refreshCurrentTab() }

        binding.tabLayoutOperaciones.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                currentTab = tab.position
                configureTabHeader()
                refreshCurrentTab()
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })

        binding.btnOperacionAccion.setOnClickListener {
            when (currentTab) {
                0 -> showRegistrarGastoDialog()
                2 -> showRegistrarExpedienteDialog()
                4 -> showRegistrarUsuarioDialog()
            }
        }

        loadVehiculosList()
        configureTabHeader()
        refreshCurrentTab()
    }

    private fun configureTabHeader() {
        binding.svReportes.visibility = if (currentTab == 3) View.VISIBLE else View.GONE
        binding.rvOperaciones.visibility = if (currentTab == 3) View.GONE else View.VISIBLE
        binding.tvEmptyOperaciones.visibility = View.GONE

        when (currentTab) {
            0 -> {
                binding.llOperacionHeader.visibility = View.VISIBLE
                binding.tilOperacionVehiculo.visibility = View.GONE
                binding.btnOperacionAccion.visibility = View.VISIBLE
                binding.btnOperacionAccion.text = "+ Registrar Gasto de Reacondicionamiento"
            }
            1 -> {
                binding.llOperacionHeader.visibility = View.GONE
            }
            2 -> {
                binding.llOperacionHeader.visibility = View.VISIBLE
                binding.tilOperacionVehiculo.visibility = View.VISIBLE
                binding.btnOperacionAccion.visibility = View.VISIBLE
                binding.btnOperacionAccion.text = "+ Agregar Documento al Expediente"
            }
            3 -> {
                binding.llOperacionHeader.visibility = View.GONE
            }
            4 -> {
                binding.llOperacionHeader.visibility = View.VISIBLE
                binding.tilOperacionVehiculo.visibility = View.GONE
                binding.btnOperacionAccion.visibility = View.VISIBLE
                binding.btnOperacionAccion.text = "+ Registrar Nuevo Usuario"
            }
        }
    }

    private fun refreshCurrentTab() {
        when (currentTab) {
            0 -> loadGastos()
            1 -> loadAlertas()
            2 -> loadExpediente()
            3 -> loadReportes()
            4 -> loadUsuarios()
        }
    }

    private fun loadVehiculosList() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = vehiculoController.listar()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    vehiculos = res.data
                    val labels = vehiculos.map { "${it.idVehiculo} - ${it.tituloCorto()}" }
                    binding.actvOperacionVehiculo.setAdapter(
                        ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, labels)
                    )
                    binding.actvOperacionVehiculo.setOnItemClickListener { _, _, pos, _ ->
                        selectedVehiculoId = vehiculos[pos].idVehiculo
                        if (currentTab == 2) loadExpediente()
                    }
                    if (vehiculos.isNotEmpty()) {
                        selectedVehiculoId = vehiculos[0].idVehiculo
                        binding.actvOperacionVehiculo.setText(labels[0], false)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun loadGastos() {
        binding.swipeOperaciones.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = operacionesController.listarGastos()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    val rows = res.data.map { g ->
                        OpRow(
                            titulo = "${g.idVehiculo} · ${g.categoria}",
                            monto = FormatUtils.formatCurrency(g.monto),
                            subtitulo = g.descripcion,
                            meta = "Proveedor: ${g.proveedor ?: "N/D"} · ${g.fecha ?: g.createdAt ?: ""}"
                        )
                    }
                    opAdapter.submitList(rows)
                    binding.tvEmptyOperaciones.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeOperaciones?.isRefreshing = false
            }
        }
    }

    private fun loadAlertas() {
        binding.swipeOperaciones.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = operacionesController.listarAlertas()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    val rows = res.data.map { a ->
                        val veh = listOfNotNull(a.idVehiculo, a.marca, a.modelo, a.placa).joinToString(" · ")
                        OpRow(
                            titulo = a.titulo ?: a.tipo.ifBlank { "Alerta" },
                            monto = a.severidad ?: a.prioridad ?: "",
                            subtitulo = a.mensaje ?: a.descripcion ?: veh,
                            meta = listOfNotNull(
                                veh.takeIf { it.isNotBlank() },
                                a.fechaLimite?.let { "Fecha límite: $it" },
                                a.diasRestantes?.let { "Días: $it" }
                            ).joinToString(" | ")
                        )
                    }
                    opAdapter.submitList(rows)
                    binding.tvEmptyOperaciones.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeOperaciones?.isRefreshing = false
            }
        }
    }

    private fun loadExpediente() {
        val vehId = selectedVehiculoId
        if (vehId.isNullOrBlank()) {
            binding.swipeOperaciones.isRefreshing = false
            opAdapter.submitList(emptyList())
            binding.tvEmptyOperaciones.visibility = View.VISIBLE
            return
        }
        binding.swipeOperaciones.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = operacionesController.listarExpediente(vehId)
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    val rows = res.data.map { d ->
                        OpRow(
                            titulo = d.tipoDocumento,
                            monto = d.numeroFactura ?: "",
                            subtitulo = d.nombreArchivo,
                            meta = "${d.observaciones ?: "Sin observaciones"} · ${d.fecha ?: d.createdAt ?: ""}"
                        )
                    }
                    opAdapter.submitList(rows)
                    binding.tvEmptyOperaciones.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeOperaciones?.isRefreshing = false
            }
        }
    }

    private fun loadReportes() {
        binding.swipeOperaciones.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = operacionesController.getReportesResumen()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    val r = res.data
                    binding.tvReportesContenido.text = buildString {
                        appendLine("VENTAS POR MARCA")
                        appendLine("----------------------------------------")
                        val marcas = r.ventasPorMarca.orEmpty()
                        if (marcas.isEmpty()) appendLine("Sin datos")
                        marcas.forEach {
                            val qty = it.cantidad ?: it.unidades
                            val total = it.totalVentas ?: it.monto ?: 0.0
                            appendLine("• ${it.marca}: $qty und. — ${FormatUtils.formatCurrency(total)}")
                        }
                        appendLine()
                        appendLine("FACTURAS POR TÉRMINO DE PAGO")
                        appendLine("----------------------------------------")
                        val terminos = r.facturasPorTermino.orEmpty()
                        if (terminos.isEmpty()) appendLine("Sin datos")
                        terminos.forEach {
                            val label = it.tipoVenta ?: it.termino ?: "N/D"
                            appendLine("• $label: ${it.cantidad} fact. — ${FormatUtils.formatCurrency(it.total)}")
                        }
                        appendLine()
                        appendLine("CLIENTES FRECUENTES")
                        appendLine("----------------------------------------")
                        val clientes = r.clientesFrecuentes.orEmpty()
                        if (clientes.isEmpty()) appendLine("Sin datos")
                        clientes.forEach {
                            val compras = it.compras ?: it.facturas ?: 0
                            val total = it.totalComprado ?: it.total ?: 0.0
                            appendLine("• ${it.cliente} ($compras compras): ${FormatUtils.formatCurrency(total)}")
                        }
                        appendLine()
                        appendLine("MARGEN NETO REAL POR VEHÍCULO")
                        appendLine("----------------------------------------")
                        val margenes = r.margenVehiculos.orEmpty()
                        if (margenes.isEmpty()) appendLine("Sin datos")
                        margenes.forEach {
                            val neto = it.margenNeto ?: it.margen ?: (it.precio - it.costoCompra - it.gastosReacondicionamiento)
                            appendLine("• ${it.idVehiculo} ${it.marca} ${it.modelo}: ${FormatUtils.formatCurrency(neto)}")
                        }
                    }
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeOperaciones?.isRefreshing = false
            }
        }
    }

    private fun showRegistrarGastoDialog() {
        if (vehiculos.isEmpty()) {
            Toast.makeText(requireContext(), "No hay vehículos cargados", Toast.LENGTH_SHORT).show()
            return
        }
        val dBinding = DialogRegistrarGastoBinding.inflate(layoutInflater)
        val labels = vehiculos.map { "${it.idVehiculo} - ${it.tituloCorto()}" }
        var vehId = vehiculos[0].idVehiculo
        dBinding.actvGastoVehiculo.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, labels))
        dBinding.actvGastoVehiculo.setText(labels[0], false)
        dBinding.actvGastoVehiculo.setOnItemClickListener { _, _, pos, _ -> vehId = vehiculos[pos].idVehiculo }

        val categorias = listOf("Mecánica", "Pintura", "Llantas", "Estética", "Eléctrico", "Trámites", "Importación", "General")
        dBinding.actvGastoCategoria.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, categorias))
        dBinding.actvGastoCategoria.setText(categorias[0], false)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Registrar Gasto de Reacondicionamiento")
            .setView(dBinding.root)
            .setPositiveButton("Guardar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val desc = dBinding.etGastoDescripcion.text?.toString()?.trim().orEmpty()
                val proveedor = dBinding.etGastoProveedor.text?.toString()?.trim().orEmpty()
                val monto = dBinding.etGastoMonto.text?.toString()?.toDoubleOrNull() ?: 0.0
                if (desc.length < 3 || proveedor.length < 2 || monto <= 0.0) {
                    Toast.makeText(requireContext(), "Completa descripción, proveedor y monto mayor a 0", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val req = RegistrarGastoRequest(
                    idVehiculo = vehId,
                    categoria = dBinding.actvGastoCategoria.text?.toString()?.trim().orEmpty().ifBlank { "Mecánica" },
                    descripcion = desc,
                    proveedor = proveedor,
                    monto = monto
                )
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = operacionesController.registrarGasto(req)
                        if (!isAdded || _binding == null) return@launch
                        Toast.makeText(requireContext(), res.message.ifBlank { "Gasto registrado" }, Toast.LENGTH_SHORT).show()
                        if (res.success) loadGastos()
                    } catch (e: Exception) {
                        if (!isAdded) return@launch
                        Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showRegistrarExpedienteDialog() {
        val vehId = selectedVehiculoId
        if (vehId.isNullOrBlank()) {
            Toast.makeText(requireContext(), "Selecciona un vehículo primero", Toast.LENGTH_SHORT).show()
            return
        }
        val dBinding = DialogRegistrarExpedienteBinding.inflate(layoutInflater)
        val tipos = listOf("BOLETA_REVISION", "RTN", "IDENTIDAD", "CONTRATO_COMPRAVENTA", "TRASPASO", "OTRO")
        dBinding.actvExpTipo.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, tipos))
        dBinding.actvExpTipo.setText(tipos[4], false)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Registrar Documento ($vehId)")
            .setView(dBinding.root)
            .setPositiveButton("Guardar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val archivo = dBinding.etExpNombreArchivo.text?.toString()?.trim().orEmpty()
                if (archivo.isEmpty() || archivo.contains("..") || archivo.contains("/") || archivo.contains("\\")) {
                    Toast.makeText(requireContext(), "Ingresa un nombre de archivo válido (sin rutas ni '..')", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val req = RegistrarExpedienteRequest(
                    idVehiculo = vehId,
                    numeroFactura = dBinding.etExpFactura.text?.toString()?.trim().orEmpty(),
                    tipoDocumento = dBinding.actvExpTipo.text?.toString() ?: "TRASPASO",
                    nombreArchivo = archivo,
                    rutaArchivo = "/expedientes/$vehId/$archivo",
                    observaciones = dBinding.etExpObservaciones.text?.toString()?.trim().orEmpty()
                )
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = operacionesController.registrarExpediente(req)
                        if (!isAdded || _binding == null) return@launch
                        Toast.makeText(requireContext(), res.message.ifBlank { "Documento agregado" }, Toast.LENGTH_SHORT).show()
                        if (res.success) loadExpediente()
                    } catch (e: Exception) {
                        if (!isAdded) return@launch
                        Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun loadUsuarios() {
        val session = SessionManager(requireContext())
        if (!session.isAdmin()) {
            opAdapter.submitList(emptyList())
            binding.tvEmptyOperaciones.visibility = View.VISIBLE
            binding.swipeOperaciones.isRefreshing = false
            return
        }
        val currentEmail = session.getCorreo()
        binding.swipeOperaciones.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = authController.listarUsuarios()
                if (!isAdded || _binding == null) return@launch
                if (res.success && res.data != null) {
                    val rows = res.data.map { u ->
                        val estado = if (u.activo == 1) "Activo" else "Inactivo"
                        val isSelf = u.correo.equals(currentEmail, ignoreCase = true)
                        OpRow(
                            titulo = u.nombre,
                            monto = u.rol,
                            subtitulo = u.correo,
                            meta = "Estado: $estado · Registrado: ${u.creadoEn ?: "N/D"}",
                            onDeleteClick = if (!isSelf) {
                                { confirmEliminarUsuario(u.idUsuario, u.nombre, u.correo) }
                            } else {
                                null
                            }
                        )
                    }
                    opAdapter.submitList(rows)
                    binding.tvEmptyOperaciones.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
                } else {
                    Toast.makeText(
                        requireContext(),
                        res.message.ifBlank { "No se pudieron cargar los usuarios" },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                if (!isAdded) return@launch
                Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
            } finally {
                _binding?.swipeOperaciones?.isRefreshing = false
            }
        }
    }

    private fun confirmEliminarUsuario(idUsuario: Int, nombre: String, correo: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar Usuario")
            .setMessage("¿Seguro que deseas eliminar a $nombre ($correo)? Esta acción no se puede deshacer.")
            .setPositiveButton("Eliminar") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = authController.eliminarUsuario(idUsuario)
                        if (!isAdded || _binding == null) return@launch
                        Toast.makeText(
                            requireContext(),
                            res.message.ifBlank { "Usuario eliminado" },
                            Toast.LENGTH_LONG
                        ).show()
                        if (res.success) loadUsuarios()
                    } catch (e: Exception) {
                        if (!isAdded) return@launch
                        Toast.makeText(requireContext(), FormatUtils.readableError(e), Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showRegistrarUsuarioDialog() {
        val dBinding = DialogRegistrarUsuarioBinding.inflate(layoutInflater)
        val rolesOperativos = listOf("CAJERO", "VENDEDOR")
        dBinding.actvUserRolOperativo.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, rolesOperativos)
        )

        dBinding.swUserEsAdmin.setOnCheckedChangeListener { _, isChecked ->
            dBinding.tilUserRolOperativo.visibility = if (isChecked) View.GONE else View.VISIBLE
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Registrar Nuevo Usuario")
            .setView(dBinding.root)
            .setPositiveButton("Registrar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nombre = dBinding.etUserNombre.text?.toString()?.trim().orEmpty()
                val correo = dBinding.etUserCorreo.text?.toString()?.trim().orEmpty()
                val password = dBinding.etUserPassword.text?.toString().orEmpty()
                val rol = if (dBinding.swUserEsAdmin.isChecked) {
                    "ADMIN"
                } else {
                    dBinding.actvUserRolOperativo.text?.toString()?.trim().orEmpty().ifBlank { "CAJERO" }
                }
                val activo = if (dBinding.swUserActivo.isChecked) 1 else 0

                if (nombre.length < 3 || !Patterns.EMAIL_ADDRESS.matcher(correo).matches() || password.length < 4) {
                    Toast.makeText(
                        requireContext(),
                        "Completa nombre (mín. 3 letras), correo válido y contraseña (mín. 4 caracteres)",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }

                val req = RegistrarUsuarioRequest(
                    nombre = nombre,
                    correo = correo,
                    password = password,
                    rol = rol,
                    activo = activo
                )

                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = authController.registrarUsuario(req)
                        if (!isAdded || _binding == null) return@launch
                        Toast.makeText(
                            requireContext(),
                            res.message.ifBlank { "Usuario registrado correctamente" },
                            Toast.LENGTH_LONG
                        ).show()
                        if (res.success) loadUsuarios()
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

    data class OpRow(
        val titulo: String,
        val monto: String,
        val subtitulo: String,
        val meta: String,
        val onDeleteClick: (() -> Unit)? = null
    )

    class OperacionAdapter : RecyclerView.Adapter<OperacionAdapter.VH>() {
        private val items = mutableListOf<OpRow>()

        fun submitList(list: List<OpRow>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemOperacionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
        override fun getItemCount(): Int = items.size

        class VH(private val b: ItemOperacionBinding) : RecyclerView.ViewHolder(b.root) {
            fun bind(item: OpRow) {
                b.tvOpTitulo.text = item.titulo
                b.tvOpMonto.text = item.monto
                b.tvOpSubtitulo.text = item.subtitulo
                b.tvOpMeta.text = item.meta
                if (item.onDeleteClick != null) {
                    b.btnOpEliminar.visibility = View.VISIBLE
                    b.btnOpEliminar.setOnClickListener { item.onDeleteClick.invoke() }
                } else {
                    b.btnOpEliminar.visibility = View.GONE
                    b.btnOpEliminar.setOnClickListener(null)
                }
            }
        }
    }
}
