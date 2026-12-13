package com.zabletmist.gestortiempo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal(vm: MainViewModel) {
    val snack = remember { SnackbarHostState() }
    var pestana by remember { mutableIntStateOf(0) }
    val pedirTerminar by vm.pedirTerminar.collectAsStateWithLifecycle()
    // Solo el número (calculado en SQL): la lista completa de revisitas la observa su propia pestaña.
    val pendientes = vm.pendientes.collectAsStateWithLifecycle()

    // Si el widget pide terminar la salida, se vuelve a Inicio.
    LaunchedEffect(pedirTerminar) { if (pedirTerminar) pestana = 0 }

    Scaffold(
        containerColor = P.fondo,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            NavigationBar(containerColor = P.superficie) {
                val colores = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = P.acento,
                    indicatorColor = P.morado,
                    unselectedIconColor = P.tenue,
                    unselectedTextColor = P.tenue,
                )
                NavigationBarItem(
                    selected = pestana == 0,
                    onClick = { pestana = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("Inicio", fontSize = 16.sp) },
                    colors = colores,
                )
                NavigationBarItem(
                    selected = pestana == 1,
                    onClick = { pestana = 1 },
                    icon = {
                        BadgedBox(
                            badge = {
                                val n = pendientes.value
                                if (n > 0) Badge { Text("$n") }
                            },
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null)
                        }
                    },
                    label = { Text("Revisitas", fontSize = 16.sp) },
                    colors = colores,
                )
                NavigationBarItem(
                    selected = pestana == 2,
                    onClick = { pestana = 2 },
                    icon = { Icon(Icons.Default.Star, contentDescription = null) },
                    label = { Text("Progreso", fontSize = 16.sp) },
                    colors = colores,
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (pestana) {
                0 -> PestanaInicio(vm, snack)
                1 -> PestanaRevisitas(vm, snack)
                else -> PestanaProgreso(vm)
            }
        }
    }
}
