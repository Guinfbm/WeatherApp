package com.ifpe.weatherapp.mainViewModel

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.toMutableStateList
import androidx.lifecycle.ViewModel
import com.google.android.gms.maps.model.LatLng
import com.ifpe.weatherapp.model.City
import com.ifpe.weatherapp.model.User
import com.ifpe.weatherapp.ui.getCities

class MainViewModel : ViewModel() {

    private val _user = mutableStateOf<User?>(null)
    val user: User?
        get() = _user.value

    private val _cities = getCities().toMutableStateList()
    val cities get() = _cities

    fun remove(city: City) {
        _cities.remove(city)
    }
    fun add(name: String) {
        _cities.add(City(name = name))
    }

    fun add(name: String, location: LatLng? = null) {
        _cities.add(City(name = name, location = location))
    }

}
