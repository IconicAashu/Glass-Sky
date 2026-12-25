package com.glasssky.weather.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glasssky.weather.data.location.LocationTracker
import com.glasssky.weather.data.model.WeatherLocation
import com.glasssky.weather.data.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: WeatherRepository,
    private val locationTracker: LocationTracker
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var currentLocation: WeatherLocation? = repository.getLastSelectedCityOrNull()

    init {
        viewModelScope.launch {
            repository.isCelsius.collect { isCelsius ->
                val state = _uiState.value
                if (state is HomeUiState.Success) {
                    _uiState.update {
                        (it as HomeUiState.Success).copy(
                            isCelsius = isCelsius,
                            isMetric = isCelsius
                        )
                    }
                }
            }
        }
        initializeWeather()
    }

    fun initializeWeather(permissionDenied: Boolean = false) {
        viewModelScope.launch {
            // 1. If device has location permission, acquire real-time GPS + reverse-geocode city name
            if (locationTracker.hasLocationPermission()) {
                _uiState.value = HomeUiState.Loading
                val gpsLocation = locationTracker.getCurrentLocation()
                if (gpsLocation != null) {
                    val resolved = locationTracker.reverseGeocode(
                        gpsLocation.latitude,
                        gpsLocation.longitude
                    )
                    val realLoc = WeatherLocation(
                        id = "current_gps",
                        name = resolved.city,
                        country = resolved.country,
                        latitude = gpsLocation.latitude,
                        longitude = gpsLocation.longitude
                    )
                    currentLocation = realLoc
                    repository.saveLastSelectedCity(realLoc)
                    fetchWeather(realLoc, forceRefresh = false)
                    return@launch
                }
            }

            // 2. Otherwise check if the user previously picked/saved a location (NO hardcoded city!)
            val saved = repository.getLastSelectedCityOrNull()
            if (saved != null) {
                currentLocation = saved
                _uiState.value = HomeUiState.Loading
                fetchWeather(saved, forceRefresh = false)
            } else {
                // 3. Brand-new user with no saved location and no GPS yet -> clean frosted prompt
                _uiState.value = HomeUiState.NeedsLocation(permissionDenied = permissionDenied)
            }
        }
    }

    fun refresh() {
        val loc = currentLocation
        if (loc == null) {
            initializeWeather()
            return
        }
        val currentState = _uiState.value
        if (currentState is HomeUiState.Success) {
            _uiState.update { (it as HomeUiState.Success).copy(isRefreshing = true) }
        }
        fetchWeather(loc, forceRefresh = true)
    }

    fun selectLocation(location: WeatherLocation) {
        currentLocation = location
        repository.saveLastSelectedCity(location)
        _uiState.value = HomeUiState.Loading
        fetchWeather(location, forceRefresh = false)
    }

    fun toggleUnits() {
        repository.toggleCelsius()
    }

    private fun fetchWeather(location: WeatherLocation, forceRefresh: Boolean) {
        viewModelScope.launch {
            val result = repository.getWeatherData(location, forceRefresh)
            val isCelsius = repository.isCelsius.value
            result.fold(
                onSuccess = { data ->
                    _uiState.value = HomeUiState.Success(
                        data = data,
                        isRefreshing = false,
                        isCelsius = isCelsius,
                        isMetric = isCelsius
                    )
                },
                onFailure = { error ->
                    _uiState.value = HomeUiState.Error(
                        message = error.localizedMessage ?: "Unable to retrieve weather telemetry"
                    )
                }
            )
        }
    }
}
