package com.example.weatherapp.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.weatherapp.databinding.ItemCityBinding
import com.example.weatherapp.domain.model.City

class CityAdapter(
    private var items: List<City> = emptyList(),
    private val onClick: (City) -> Unit
) : RecyclerView.Adapter<CityAdapter.VH>() {
    class VH(val binding: ItemCityBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemCityBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]

        with(holder.binding) {
            cityName.text = item.name
            cityCountry.text = item.country

            root.setOnClickListener {
                onClick(item)
            }
        }
    }

    override fun getItemCount() = items.size

    fun update(newItems: List<City>) {
        items = newItems
        notifyDataSetChanged()
    }
}