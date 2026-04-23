package com.example.weatherapp.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.weatherapp.domain.model.City
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "weather_prefs")

class DataStoreManager(private val context: Context) {
    companion object {
        private val FAVORITE_CITIES_KEY = stringSetPreferencesKey("favorite_cities")
        private val LAST_SEARCH_KEY = stringPreferencesKey("last_search_city")
    }

    private val gson = Gson()

    suspend fun addFavoriteCity(city: City) {
        context.dataStore.edit { prefs ->
            val current = prefs[FAVORITE_CITIES_KEY]?.toMutableSet() ?: mutableSetOf()
            current.add(gson.toJson(city))
            prefs[FAVORITE_CITIES_KEY] = current
        }
    }

    suspend fun removeFavoriteCity(city: City) {
        context.dataStore.edit { prefs ->
            val current = prefs[FAVORITE_CITIES_KEY]?.toMutableSet() ?: mutableSetOf()
            current.remove(gson.toJson(city))
            prefs[FAVORITE_CITIES_KEY] = current
        }
    }

    fun getFavoriteCities(): Flow<List<City>> {
        return context.dataStore.data.map { prefs ->
            val jsonSet = prefs[FAVORITE_CITIES_KEY] ?: emptySet()
            jsonSet.mapNotNull { json ->
                try {
                    gson.fromJson(json, City::class.java)
                } catch (e: Exception) {
                    null
                }
            }
        }
    }

    suspend fun saveLastSearch(cityName: String) {
        context.dataStore.edit { prefs ->
            prefs[LAST_SEARCH_KEY] = cityName
        }
    }

    fun getLastSearch(): Flow<String?> {
        return context.dataStore.data.map { prefs ->
            prefs[LAST_SEARCH_KEY]
        }
    }
}