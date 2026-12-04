package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.model.UserRole
import com.example.ui.admin.AdminDashboard
import com.example.ui.auth.AuthGatewayScreen
import com.example.ui.customer.CustomerDashboard
import com.example.ui.restaurant.RestaurantDashboard
import com.example.ui.rider.RiderDashboard
import com.example.ui.theme.SkarduCrimson
import com.example.ui.theme.SkarduFoodTheme
import com.example.viewmodel.MainViewModel

object AppRoutes {
    const val AUTH = "auth"
    const val CUSTOMER = "customer"
    const val RESTAURANT = "restaurant"
    const val RIDER = "rider"
    const val ADMIN = "admin"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkarduFoodTheme {
                SkarduFoodRootApp()
            }
        }
    }
}

@Composable
fun SkarduFoodRootApp(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val targetRoute = when (state.currentUser?.role) {
        UserRole.CUSTOMER -> AppRoutes.CUSTOMER
        UserRole.RESTAURANT -> AppRoutes.RESTAURANT
        UserRole.RIDER -> AppRoutes.RIDER
        UserRole.ADMIN -> AppRoutes.ADMIN
        null -> AppRoutes.AUTH
    }

    LaunchedEffect(targetRoute, state.isLoading) {
        if (!state.isLoading) {
            val current = navController.currentDestination?.route
            if (current != targetRoute) {
                navController.navigate(targetRoute) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides state.language.layoutDirection) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = SkarduCrimson)
                }
            } else {
                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.AUTH,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(AppRoutes.AUTH) {
                        AuthGatewayScreen(state = state, vm = vm)
                    }
                    composable(AppRoutes.CUSTOMER) {
                        if (state.currentUser?.role == UserRole.CUSTOMER) {
                            CustomerDashboard(state = state, vm = vm)
                        } else {
                            AuthGatewayScreen(state = state, vm = vm)
                        }
                    }
                    composable(AppRoutes.RESTAURANT) {
                        if (state.currentUser?.role == UserRole.RESTAURANT) {
                            RestaurantDashboard(state = state, vm = vm)
                        } else {
                            AuthGatewayScreen(state = state, vm = vm)
                        }
                    }
                    composable(AppRoutes.RIDER) {
                        if (state.currentUser?.role == UserRole.RIDER) {
                            RiderDashboard(state = state, vm = vm)
                        } else {
                            AuthGatewayScreen(state = state, vm = vm)
                        }
                    }
                    composable(AppRoutes.ADMIN) {
                        if (state.currentUser?.role == UserRole.ADMIN) {
                            AdminDashboard(state = state, vm = vm)
                        } else {
                            AuthGatewayScreen(state = state, vm = vm)
                        }
                    }
                }
            }
        }
    }
}
