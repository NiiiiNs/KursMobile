package com.example.weatherapp.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.weatherapp.R
import com.example.weatherapp.databinding.ItemWeatherBinding
import com.example.weatherapp.domain.model.WeatherDisplay

class WeatherAdapter(
    private var items: List<WeatherDisplay> = emptyList(),
    private val onFavClick: (WeatherDisplay) -> Unit
) : RecyclerView.Adapter<WeatherAdapter.VH>() {

    class VH(val binding: ItemWeatherBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemWeatherBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        with(holder.binding) {
            cityName.text = item.cityName
            cityCountry.text = item.country
            temperature.text = context.getString(R.string.temperature_unit, item.temperature)
            dateTime.text = item.date
            windSpeed.text = context.getString(R.string.wind_speed_unit, item.windSpeed)

            temperature.setTextColor(
                ContextCompat.getColor(
                    context,
                    when {
                        item.temperature < 0 -> R.color.cold_temp
                        item.temperature < 20 -> R.color.primary
                        item.temperature < 30 -> R.color.warm_temp
                        else -> R.color.hot_temp
                    }
                )
            )

            favButton.setImageResource(
                if (item.isFavorite) R.drawable.ic_favorite_filled
                else R.drawable.ic_favorite_border
            )

            favButton.contentDescription = context.getString(
                if (item.isFavorite) R.string.remove_favorite
                else R.string.favorite_button
            )

            favButton.setOnClickListener { onFavClick(item) }
        }
    }

    override fun getItemCount() = items.size

    fun update(newItems: List<WeatherDisplay>) {
        items = newItems
        notifyDataSetChanged()
    }
}