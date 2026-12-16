package com.example.gestion_automotriz.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.launch

@Composable
fun DrawerMenu(
    user: String,
    navController: NavController,
    content: @Composable (openDrawer: () -> Unit) -> Unit,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    fun navigateTo(route: String) {
        scope.launch { drawerState.close() }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Usuario: $user",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleMedium
                )
                HorizontalDivider()

                NavigationDrawerItem(
                    label = { Text("Consulta de Inventario") },
                    selected = currentRoute?.startsWith("muestraDatos") == true,
                    onClick = { navigateTo("muestraDatos/$user") }
                )
                NavigationDrawerItem(
                    label = { Text("Registrar Producto") },
                    selected = currentRoute?.startsWith("productoForm") == true,
                    onClick = { navigateTo("productoForm/$user") }
                )
                NavigationDrawerItem(
                    label = { Text("Registrar Movimiento") },
                    selected = currentRoute?.startsWith("movimientoForm") == true,
                    onClick = { navigateTo("movimientoForm/$user") }
                )
                NavigationDrawerItem(
                    label = { Text("Historial de Movimientos") },
                    selected = currentRoute?.startsWith("historial") == true,
                    onClick = { navigateTo("historial/$user") }
                )
                NavigationDrawerItem(
                    label = { Text("Módulo de Reposición") },
                    selected = currentRoute?.startsWith("reposicion") == true,
                    onClick = { navigateTo("reposicion/$user") }
                )
                NavigationDrawerItem(
                    label = { Text("Gestión de Proveedores") },
                    selected = currentRoute?.startsWith("proveedores") == true,
                    onClick = { navigateTo("proveedores/$user") }
                )
                NavigationDrawerItem(
                    label = { Text("Publicaciones API REST") },
                    selected = currentRoute?.startsWith("publicaciones") == true,
                    onClick = { navigateTo("publicaciones/$user") }
                )

                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                    },
                    modifier = Modifier.padding(16.dp).fillMaxWidth()
                ) {
                    Text("Cerrar Sesión")
                }
            }
        }
    ) {
        content { scope.launch { drawerState.open() } }
    }
}