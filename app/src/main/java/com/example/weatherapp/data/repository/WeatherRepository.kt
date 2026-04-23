package com.example.weatherapp.data.repository

import com.example.weatherapp.data.local.DataStoreManager
import com.example.weatherapp.data.remote.api.CityApi
import com.example.weatherapp.data.remote.api.WeatherApi
import com.example.weatherapp.domain.model.Coordinates
import com.example.weatherapp.domain.model.City
import com.example.weatherapp.domain.model.WeatherDisplay
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow

class WeatherRepository
    (
    private val cityApi: CityApi,
    private val weatherApi: WeatherApi,
    private val dataStore: DataStoreManager
) {
    suspend fun searchCities(query: String): List<City> {
        return try {
            cityApi.searchCity(query).map { response ->
                City(
                    name = response.name,
                    country = response.country,
                    coordinates = Coordinates(response.latitude, response.longitude)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getWeatherForCity(city: City): WeatherDisplay? {
        return try {
            val weather = weatherApi.getWeather(
                lat = city.coordinates.latitude,
                lon = city.coordinates.longitude
            )
            WeatherDisplay(
                cityName = city.name,
                country = city.country,
                temperature = weather.currentWeather.temperature,
                windSpeed = weather.currentWeather.windspeed,
                weatherCode = weather.currentWeather.weathercode,
                date = weather.currentWeather.time
            )
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getWeatherForCities(cities: List<City>): List<WeatherDisplay> = coroutineScope {
        cities.map { city ->
            async {
                getWeatherForCity(city)
            }
        }.awaitAll().filterNotNull()
    }

    fun getFavoriteCities(): Flow<List<City>> = dataStore.getFavoriteCities()

    suspend fun addFavoriteCity(city: City) = dataStore.addFavoriteCity(city)

    suspend fun removeFavoriteCity(city: City) = dataStore.removeFavoriteCity(city)

    suspend fun saveLastSearch(cityName: String) = dataStore.saveLastSearch(cityName)

    fun getLastSearch(): Flow<String?> = dataStore.getLastSearch()
}