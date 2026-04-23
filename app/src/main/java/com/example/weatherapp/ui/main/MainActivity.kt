package com.example.weatherapp.ui.main

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.weatherapp.R
import com.example.weatherapp.data.local.DataStoreManager
import com.example.weatherapp.data.remote.api.CityApi
import com.example.weatherapp.data.remote.api.WeatherApi
import com.example.weatherapp.data.repository.WeatherRepository
import com.example.weatherapp.domain.model.City
import com.example.weatherapp.domain.model.Coordinates
import com.example.weatherapp.domain.model.WeatherDisplay
import com.example.weatherapp.ui.adapter.CityAdapter
import com.example.weatherapp.ui.adapter.WeatherAdapter
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: MainViewModel
    private lateinit var searchInput: EditText
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyView: View
    private lateinit var emptyText: TextView

    private lateinit var cityAdapter: CityAdapter
    private lateinit var weatherAdapter: WeatherAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        initViews()
        initViewModel()
        initAdapters()
        setupSearchWatcher()
        observeViewModel()
    }

    private fun initViews() {
        searchInput = findViewById(R.id.searchInput)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyView = findViewById(R.id.emptyView)
        emptyText = findViewById(R.id.emptyText)

        recyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun initViewModel() {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val weatherClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .build()

        val weatherRetrofit = Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/v1/")
            .client(weatherClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val weatherApi = weatherRetrofit.create(WeatherApi::class.java)

        val cityClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .build()

        val cityRetrofit = Retrofit.Builder()
            .baseUrl("https://api.api-ninjas.com/v1/")
            .client(cityClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val cityApi = cityRetrofit.create(CityApi::class.java)

        val dataStore = DataStoreManager(this)
        val repository = WeatherRepository(cityApi, weatherApi, dataStore)
        viewModel = MainViewModel(repository)
    }

    private fun initAdapters() {
        cityAdapter = CityAdapter { city ->
            viewModel.onCitySelected(city)
        }

        weatherAdapter = WeatherAdapter { weather ->
            val favorites = viewModel.favoriteCities.value
            val existingCity = favorites.find {
                it.name == weather.cityName && it.country == weather.country
            }

            val city = existingCity ?: City(
                name = weather.cityName,
                country = weather.country,
                coordinates = Coordinates(0.0, 0.0)
            )

            viewModel.toggleFavorite(city)
        }
    }

    private fun setupSearchWatcher() {
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.onSearchQueryChanged(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.isLoading.collect { isLoading ->
                progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            }
        }

        lifecycleScope.launch {
            viewModel.isSearching.collect { isSearching ->
                recyclerView.adapter = if (isSearching) cityAdapter else weatherAdapter
            }
        }

        lifecycleScope.launch {
            viewModel.citySuggestions.collect { cities ->
                if (viewModel.isSearching.value) {
                    if (cities.isEmpty()) {
                        showEmpty(R.string.no_cities_found)
                    } else {
                        showContent()
                        cityAdapter.update(cities)
                    }
                }
            }
        }

        lifecycleScope.launch {
            viewModel.weatherList.collect { weatherList ->
                if (!viewModel.isSearching.value) {
                    if (weatherList.isEmpty()) {
                        showEmpty(
                            if (searchInput.text.isBlank()) R.string.no_favorites_yet
                            else R.string.no_weather_found
                        )
                    } else {
                        showContent()
                        weatherAdapter.update(withFavoriteStatus(weatherList))
                    }
                }
            }
        }

        lifecycleScope.launch {
            viewModel.favoriteCities.collect {
                if (!viewModel.isSearching.value && recyclerView.adapter == weatherAdapter) {
                    val currentList = viewModel.weatherList.value
                    if (currentList.isNotEmpty()) {
                        weatherAdapter.update(withFavoriteStatus(currentList))
                    }
                }
            }
        }

        lifecycleScope.launch {
            viewModel.searchQuery.collect { query ->
                if (searchInput.text.toString() != query) {
                    searchInput.setText(query)
                    searchInput.setSelection(query.length)
                }
            }
        }
    }

    private fun withFavoriteStatus(list: List<WeatherDisplay>): List<WeatherDisplay> {
        return list.map { weather ->
            weather.copy(
                isFavorite = viewModel.isCityFavorite(
                    City(weather.cityName, weather.country, Coordinates(0.0, 0.0))
                )
            )
        }
    }

    private fun showEmpty(textRes: Int) {
        emptyView.visibility = View.VISIBLE
        emptyText.text = getString(textRes)
        recyclerView.visibility = View.GONE
    }

    private fun showContent() {
        emptyView.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
    }
}