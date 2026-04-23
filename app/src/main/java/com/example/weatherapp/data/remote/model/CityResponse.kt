package com.example.weatherapp.data.remote.model

data class CityResponse(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)