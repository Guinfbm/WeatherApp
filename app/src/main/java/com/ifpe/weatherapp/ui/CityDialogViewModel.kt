package com.ifpe.weatherapp.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.android.gms.maps.model.LatLng
import com.ifpe.weatherapp.api.WeatherService
import com.ifpe.weatherapp.model.City

class CityDialogViewModel(private val service: WeatherService) : ViewModel() {
    var query by mutableStateOf("")
    var suggestions by mutableStateOf<List<City>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    private var subtitles by mutableStateOf<Map<City, String>>(emptyMap())

    fun getSubtitle(city: City): String? = subtitles[city]

    fun onQueryChanged(value: String) {
        query = value
        if (value.length < 3) {
            isLoading = false
            suggestions = emptyList()
            subtitles = emptyMap()
        } else {
            service.cancelAll()
            isLoading = true
            service.search(query) { res ->
                isLoading = false
                if (res == null) return@search
                val newSubtitles = mutableMapOf<City, String>()
                val cities = res.mapNotNull { loc ->
                    val name = loc.name ?: return@mapNotNull null
                    val lat = loc.lat ?: return@mapNotNull null
                    val lon = loc.lon ?: return@mapNotNull null
                    val city = City(name, location = LatLng(lat, lon))
                    val label = listOfNotNull(
                        loc.region?.takeIf { it.isNotBlank() },
                        loc.country?.takeIf { it.isNotBlank() }
                    ).joinToString(", ")
                    if (label.isNotBlank()) newSubtitles[city] = label
                    city
                }
                subtitles = newSubtitles
                suggestions = cities
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        service.cancelAll()
    }
}

class CityDialogViewModelFactory(
    private val service: WeatherService
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CityDialogViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CityDialogViewModel(service) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
