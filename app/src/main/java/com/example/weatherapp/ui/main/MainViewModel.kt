package com.example.weatherapp.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherapp.data.repository.WeatherRepository
import com.example.weatherapp.domain.model.City
import com.example.weatherapp.domain.model.WeatherDisplay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: WeatherRepository
) : ViewModel() {

    private val _favoriteUpdateTrigger = MutableStateFlow(1)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCities = MutableStateFlow<List<City>>(emptyList())

    private val _isSearching = MutableStateFlow(false)
    val isSearching = _isSearching.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _shouldSearchCities = MutableStateFlow(true)

    val citySuggestions: StateFlow<List<City>> = _searchQuery
        .debounce(300)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query.isNotBlank() && _shouldSearchCities.value) {
                _isLoading.value = true
                _isSearching.value = true
                flowOf(repository.searchCities(query))
                    .onEach { _isLoading.value = false }
                    .catch { _isLoading.value = false; emit(emptyList()) }
            } else {
                _isLoading.value = false
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weatherList: StateFlow<List<WeatherDisplay>> = _selectedCities
        .flatMapLatest { cities ->
            if (cities.isNotEmpty()) {
                _isLoading.value = true
                flowOf(repository.getWeatherForCities(cities))
                    .onEach { _isLoading.value = false }
                    .catch { _isLoading.value = false; emit(emptyList()) }
            } else {
                _isLoading.value = true
                _favoriteUpdateTrigger.flatMapLatest {
                    repository.getFavoriteCities()
                }.flatMapLatest { favorites ->
                    if (favorites.isNotEmpty()) {
                        flowOf(repository.getWeatherForCities(favorites))
                    } else {
                        flowOf(emptyList())
                    }
                }.onEach { _isLoading.value = false }
                    .catch { _isLoading.value = false; emit(emptyList()) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteCities: StateFlow<List<City>> = repository.getFavoriteCities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val savedCity = repository.getLastSearch().let { flow ->
                var result: String? = null
                flow.collect { result = it }
                result
            }
            if (!savedCity.isNullOrBlank()) {
                val cities = repository.searchCities(savedCity)
                if (cities.isNotEmpty()) {
                    val city = cities.first()
                    _searchQuery.value = city.name
                    _selectedCities.value = listOf(city)
                    _shouldSearchCities.value = false
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query

        if (query.isBlank()) {
            _selectedCities.value = emptyList()
            _shouldSearchCities.value = true
            _isSearching.value = false
        } else {
            _shouldSearchCities.value = true
            _isSearching.value = true
        }
    }

    fun onCitySelected(city: City) {
        _searchQuery.value = city.name
        _selectedCities.value = listOf(city)
        _shouldSearchCities.value = false
        _isSearching.value = false
        _isLoading.value = false

        viewModelScope.launch {
            repository.saveLastSearch(city.name)
        }
    }

    fun toggleFavorite(city: City) {
        viewModelScope.launch {
            val favorites = favoriteCities.value
            val existing = favorites.find {
                it.name == city.name && it.country == city.country
            }

            if (existing != null) {
                repository.removeFavoriteCity(existing)
            } else {
                val cityToSave = if ((city.coordinates.latitude == 0.0 && city.coordinates.longitude == 0.0)
                    && _selectedCities.value.isNotEmpty()
                    && _selectedCities.value.first().name == city.name) {
                    _selectedCities.value.first()
                } else {
                    city
                }
                repository.addFavoriteCity(cityToSave)
            }

            _favoriteUpdateTrigger.value++
        }
    }

    fun isCityFavorite(city: City): Boolean {
        return favoriteCities.value.any { it.name == city.name && it.country == city.country }
    }
}