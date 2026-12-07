package fr.tirarc.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

object Routes {
    const val SEANCES = "seances"
    const val SEANCE = "seance/{id}"
    const val REGLAGES = "reglages"
    const val STATS = "stats"
    const val AMIS = "amis"
    const val TROPHEES = "trophees"
    const val REGLAGE = "reglage/{distance}"
    fun seance(id: Long) = "seance/$id"
    fun reglage(distance: Int) = "reglage/$distance"
}

@Composable
fun TirArcTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> darkColorScheme(primary = Color(0xFFFFB4A9))
        else -> lightColorScheme(primary = Color(0xFFC62828))
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun TirArcApp() {
    TirArcTheme {
        val nav = rememberNavController()
        val vm: AppViewModel = viewModel()
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route

        Scaffold(
            bottomBar = {
                if (route in listOf(Routes.SEANCES, Routes.STATS, Routes.AMIS, Routes.REGLAGES)) {
                    NavigationBar {
                        listOf(
                            Triple(Routes.SEANCES, "Séances", Icons.AutoMirrored.Filled.List),
                            Triple(Routes.STATS, "Statistiques", Icons.Filled.Star),
                            Triple(Routes.AMIS, "Amis", Icons.Filled.Person),
                            Triple(Routes.REGLAGES, "Réglages", Icons.Filled.Settings),
                        ).forEach { (r, label, icon) ->
                            NavigationBarItem(
                                selected = route == r,
                                onClick = {
                                    nav.navigate(r) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(icon, contentDescription = null) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(nav, startDestination = Routes.SEANCES, modifier = Modifier.padding(padding)) {
                composable(Routes.SEANCES) {
                    SeancesScreen(vm, onOuvrir = { nav.navigate(Routes.seance(it)) })
                }
                composable(
                    Routes.SEANCE,
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) {
                    SeanceEditScreen(
                        vm,
                        id = it.arguments?.getLong("id") ?: 0L,
                        onFini = { nav.popBackStack() },
                    )
                }
                composable(Routes.STATS) {
                    StatsScreen(
                        vm,
                        onOuvrir = { nav.navigate(Routes.seance(it)) },
                        onTrophees = { nav.navigate(Routes.TROPHEES) },
                    )
                }
                composable(Routes.TROPHEES) {
                    TropheesScreen(vm, onRetour = { nav.popBackStack() })
                }
                composable(Routes.AMIS) { AmisScreen(vm) }
                composable(Routes.REGLAGES) {
                    ReglagesScreen(vm, onOuvrir = { nav.navigate(Routes.reglage(it)) })
                }
                composable(
                    Routes.REGLAGE,
                    arguments = listOf(navArgument("distance") { type = NavType.IntType }),
                ) {
                    ReglageEditScreen(
                        vm,
                        distance = it.arguments?.getInt("distance") ?: -1,
                        onFini = { nav.popBackStack() },
                    )
                }
            }
        }
    }
}
