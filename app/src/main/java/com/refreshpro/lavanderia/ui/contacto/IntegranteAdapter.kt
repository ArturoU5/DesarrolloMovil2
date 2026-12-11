package com.refreshpro.lavanderia.ui.contacto

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.refreshpro.lavanderia.databinding.ItemIntegranteBinding
import com.refreshpro.lavanderia.domain.model.Integrante

/**
 * Adapter del RecyclerView del equipo:
 *  onCreateViewHolder -> crea una fila con item_integrante.xml
 *  onBindViewHolder   -> coloca el nombre y el cargo en la fila
 *  getItemCount       -> lo resuelve ListAdapter con el tamaño de la lista
 */
class IntegranteAdapter : ListAdapter<Integrante, IntegranteAdapter.IntegranteViewHolder>(DiffCallback) {

    class IntegranteViewHolder(val binding: ItemIntegranteBinding) : RecyclerView.ViewHolder(binding.root)

    private object DiffCallback : DiffUtil.ItemCallback<Integrante>() {
        override fun areItemsTheSame(a: Integrante, b: Integrante) = a.nombre == b.nombre
        override fun areContentsTheSame(a: Integrante, b: Integrante) = a == b
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IntegranteViewHolder =
        IntegranteViewHolder(ItemIntegranteBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: IntegranteViewHolder, position: Int) {
        val integrante = getItem(position)
        holder.binding.tvNombreIntegrante.text = integrante.nombre
        holder.binding.tvCargoIntegrante.text = integrante.cargo
    }
}
