package com.example.sysautopos.ui.catalogo

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.sysautopos.R
import com.example.sysautopos.databinding.ItemVehiculoBinding
import com.example.sysautopos.models.Vehiculo
import com.example.sysautopos.utils.FormatUtils

class VehiculoAdapter(
    private val onItemClick: (Vehiculo) -> Unit
) : RecyclerView.Adapter<VehiculoAdapter.VehiculoVH>() {

    private val items = mutableListOf<Vehiculo>()

    fun submitList(newList: List<Vehiculo>) {
        items.clear()
        items.addAll(newList)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VehiculoVH {
        val binding = ItemVehiculoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VehiculoVH(binding)
    }

    override fun onBindViewHolder(holder: VehiculoVH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class VehiculoVH(private val binding: ItemVehiculoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(v: Vehiculo) {
            val ctx = binding.root.context
            binding.tvTituloVehiculo.text = v.tituloCorto()
            val sub = listOfNotNull(
                v.version?.takeIf { it.isNotBlank() },
                v.categoria?.takeIf { it.isNotBlank() },
                v.condicion?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            binding.tvSubtituloVehiculo.text = sub.ifBlank { v.idVehiculo }

            binding.tvSpecsVehiculo.text =
                "${FormatUtils.formatMileage(v.millaje)} · ${v.transmision ?: "N/D"} · ${v.combustible ?: "N/D"} · Color: ${v.color ?: "N/D"}"
            binding.tvPrecioVehiculo.text = FormatUtils.formatCurrency(v.precio)

            val estado = v.estado.uppercase()
            binding.tvEstadoBadge.text = estado
            val (textColorRes, bgColorRes) = when (estado) {
                "DISPONIBLE" -> R.color.status_disponible to R.color.status_disponible_bg
                "RESERVADO" -> R.color.status_reservado to R.color.status_reservado_bg
                "TALLER" -> R.color.status_taller to R.color.status_taller_bg
                else -> R.color.status_vendido to R.color.status_vendido_bg
            }
            binding.tvEstadoBadge.setTextColor(ContextCompat.getColor(ctx, textColorRes))
            binding.tvEstadoBadge.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(ctx, bgColorRes))

            binding.root.setOnClickListener { onItemClick(v) }
            binding.btnVerDetalle.setOnClickListener { onItemClick(v) }
        }
    }
}
