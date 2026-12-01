package com.ifpe.weatherapp.mainViewModel

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.android.gms.maps.model.LatLng
import com.ifpe.weatherapp.db.fb.FBCity
import com.ifpe.weatherapp.db.fb.FBDatabase
import com.ifpe.weatherapp.db.fb.FBUser
import com.ifpe.weatherapp.db.fb.toFBCity
import com.ifpe.weatherapp.model.City
import com.ifpe.weatherapp.model.User

class MainViewModel(private val db: FBDatabase) : ViewModel(), FBDatabase.Listener {

    private val _user = mutableStateOf<User?>(null)
    val user: User?
        get() = _user.value

    private val _cities = mutableStateListOf<City>()
    val cities: List<City> get() = _cities

    init {
        db.setListener(this)
    }

    fun remove(city: City) {
        db.remove(city.toFBCity())
    }

    fun add(name: String, location: LatLng? = null) {
        db.add(City(name = name, location = location).toFBCity())
    }

    override fun onUserLoaded(user: FBUser) {
        _user.value = user.toUser()
    }

    override fun onUserSignOut() {
        _user.value = null
        _cities.clear()
    }

    override fun onCityAdded(city: FBCity) {
        val newCity = city.toCity()
        if (_cities.none { it.name == newCity.name }) {
            _cities.add(newCity)
        }
    }

    override fun onCityUpdated(city: FBCity) {
        val updated = city.toCity()
        val index = _cities.indexOfFirst { it.name == updated.name }
        if (index >= 0) {
            _cities[index] = updated
        }
    }

    override fun onCityRemoved(city: FBCity) {
        _cities.removeAll { it.name == city.name }
    }

    override fun onCleared() {
        super.onCleared()
        db.setListener(null)
    }
}

class MainViewModelFactory(private val db: FBDatabase) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(db) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
