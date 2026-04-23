package com.example.weatherapp.data.remote.api

import com.example.weatherapp.data.remote.model.CityResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface CityApi {
    @GET("city")
    suspend fun searchCity(
        @Query("name") query: String,
        @Header("X-Api-Key") apiKey: String = "7Ahj9j7nOtoa1GKjXqFKgHuP13jJHMaokpnKwsUd"
    ): List<CityResponse>
}