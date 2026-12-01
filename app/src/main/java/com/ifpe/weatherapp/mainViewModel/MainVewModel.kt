package com.ifpe.weatherapp.mainViewModel

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.android.gms.maps.model.LatLng
import com.ifpe.weatherapp.api.WeatherService
import com.ifpe.weatherapp.api.toForecast
import com.ifpe.weatherapp.api.toWeather
import com.ifpe.weatherapp.db.fb.FBCity
import com.ifpe.weatherapp.db.fb.FBDatabase
import com.ifpe.weatherapp.db.fb.FBUser
import com.ifpe.weatherapp.db.fb.toFBCity
import com.ifpe.weatherapp.model.City
import com.ifpe.weatherapp.model.Forecast
import com.ifpe.weatherapp.model.User
import com.ifpe.weatherapp.model.Weather
import com.ifpe.weatherapp.ui.nav.Route

class MainViewModel(
    private val db: FBDatabase,
    private val service: WeatherService
) : ViewModel(), FBDatabase.Listener {

    private val _user = mutableStateOf<User?>(null)
    val user: User?
        get() = _user.value

    private val _cities = mutableStateMapOf<String, City>()
    val cities: List<City> by derivedStateOf {
        _cities.values.toList().sortedBy { it.name }
    }
    private val _weather = mutableStateMapOf<String, Weather>()
    private val _forecast = mutableStateMapOf<String, List<Forecast>?>()

    private var _city = mutableStateOf<String?>(null)
    var city: String?
        get() = _city.value
        set(tmp) { _city.value = tmp }

    private var _page = mutableStateOf<Route>(Route.Home)
    var page: Route
        get() = _page.value
        set(tmp) { _page.value = tmp }

    init {
        db.setListener(this)
    }

    fun remove(city: City) {
        db.remove(city.toFBCity())
    }

    fun addCity(name: String, location: LatLng? = null) {
        if (location != null) {
            db.add(City(name = name, location = location).toFBCity())
        } else {
            service.getLocation(name) { lat, lng ->
                if (lat != null && lng != null) {
                    db.add(City(name = name, location = LatLng(lat, lng)).toFBCity())
                }
            }
        }
    }

    fun addCity(location: LatLng) {
        service.getName(location.latitude, location.longitude) { name ->
            if (name != null) {
                db.add(City(name = name, location = location).toFBCity())
            }
        }
    }

    override fun onUserLoaded(user: FBUser) {
        _user.value = user.toUser()
    }

    override fun onUserSignOut() {
        _user.value = null
        _cities.clear()
        _weather.clear()
        _forecast.clear()
        _city.value = null
    }

    override fun onCityAdded(city: FBCity) {
        city.name?.let { name ->
            _cities[name] = city.toCity()
        }
    }

    override fun onCityUpdated(city: FBCity) {
        city.name?.let { name ->
            _cities.remove(name)
            _cities[name] = city.toCity()
        }
    }

    override fun onCityRemoved(city: FBCity) {
        city.name?.let { name ->
            _cities.remove(name)
            _weather.remove(name)
            _forecast.remove(name)
            if (_city.value == name) _city.value = null
        }
    }

    fun weather(name: String) = _weather.getOrPut(name) {
        loadWeather(name)
        Weather.LOADING
    }

    private fun loadWeather(name: String) {
        service.getWeather(name) { apiWeather ->
            apiWeather?.let {
                _weather[name] = apiWeather.toWeather()
                loadBitmap(name)
            }
        }
    }

    private fun loadBitmap(name: String) {
        _weather[name]?.let { weather ->
            service.getBitmap(weather.imgUrl) { bitmap ->
                _weather[name] = weather.copy(bitmap = bitmap)
            }
        }
    }

    fun forecast(name: String): List<Forecast>? {
        if (!_forecast.containsKey(name)) {
            _forecast[name] = null
            loadForecast(name)
        }
        return _forecast[name]
    }

    private fun loadForecast(name: String) {
        service.getForecast(name) { apiForecast ->
            _forecast[name] = apiForecast?.toForecast() ?: emptyList()
        }
    }

    override fun onCleared() {
        super.onCleared()
        db.setListener(null)
        service.cancelAll()
    }
}

class MainViewModelFactory(
    private val db: FBDatabase,
    private val service: WeatherService
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(db, service) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
