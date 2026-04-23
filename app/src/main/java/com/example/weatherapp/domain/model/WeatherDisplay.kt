package com.example.weatherapp.domain.model

data class WeatherDisplay(
    val cityName: String,
    val country: String,
    val temperature: Double,
    val windSpeed: Double,
    val weatherCode: Int,
    val date: String,
    val isFavorite: Boolean = false
)