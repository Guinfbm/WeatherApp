package com.ifpe.weatherapp.homePage

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.ifpe.weatherapp.LoginActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ifpe.weatherapp.api.WeatherService
import com.ifpe.weatherapp.db.fb.FBDatabase
import com.ifpe.weatherapp.mainViewModel.MainViewModel
import com.ifpe.weatherapp.mainViewModel.MainViewModelFactory
import com.ifpe.weatherapp.ui.CityDialog
import com.ifpe.weatherapp.ui.CityDialogViewModel
import com.ifpe.weatherapp.ui.CityDialogViewModelFactory
import com.ifpe.weatherapp.ui.nav.BottomNavBar
import com.ifpe.weatherapp.ui.nav.BottomNavItem
import com.ifpe.weatherapp.ui.nav.MainNavHost
import com.ifpe.weatherapp.ui.nav.Route
import com.ifpe.weatherapp.ui.theme.WeatherAppTheme

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val navController = rememberNavController()
            val fbDB = remember { FBDatabase() }
            val weatherService = remember { WeatherService(this@MainActivity) }
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModelFactory(fbDB, weatherService)
            )
            val cityDialogViewModel: CityDialogViewModel = viewModel(
                factory = CityDialogViewModelFactory(weatherService)
            )
            var showDialog by remember { mutableStateOf(false) }
            val currentRoute = navController.currentBackStackEntryAsState()
            val showButton = currentRoute.value?.destination?.hasRoute(Route.List::class) == true
            val launcher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = {}
            )

            WeatherAppTheme {
                if (showDialog) {
                    CityDialog(
                        onDismiss = { showDialog = false },
                        onConfirm = { city, location ->
                            if (city.isNotBlank()) viewModel.addCity(city, location)
                            showDialog = false
                        },
                        viewModel = cityDialogViewModel
                    )
                }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                val userName = viewModel.user?.name?.ifBlank { null } ?: Firebase.auth.currentUser?.email?.substringBefore('@')
                                Text(if (!userName.isNullOrBlank()) "Bem-vindo/a $userName!" else "Bem-vindo/a!")
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        Firebase.auth.signOut()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = "Sair"
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        val items = listOf(
                            BottomNavItem.HomeButton,
                            BottomNavItem.ListButton,
                            BottomNavItem.MapButton
                        )
                        BottomNavBar(viewModel, navController, items)
                    },
                    floatingActionButton = {
                        if (showButton) {
                            FloatingActionButton(onClick = {
                                cityDialogViewModel.onQueryChanged("")
                                showDialog = true
                            }) {
                                Icon(Icons.Default.Add, contentDescription = "Adicionar")
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        MainNavHost(
                            navController = navController,
                            modifier = Modifier,
                            mainViewModel = viewModel,
                            mainActivity = this@MainActivity
                        )
                    }
                    LaunchedEffect(viewModel.page) {
                        navController.navigate(viewModel.page) {
                            navController.graph.startDestinationRoute?.let { startDestination ->
                                popUpTo(startDestination) { saveState = true }
                            }
                            restoreState = true
                            launchSingleTop = true
                        }
                    }
                }
            }
        }
    }
}
