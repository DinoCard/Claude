package com.diario.pastel

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.diario.pastel.ui.AnimatedPastelBackground
import com.diario.pastel.ui.DiarioTheme
import com.diario.pastel.ui.EditorScreen
import com.diario.pastel.ui.HomeScreen
import com.diario.pastel.ui.SearchScreen
import com.diario.pastel.ui.StatsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val light = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = light, navigationBarStyle = light)
        setContent { DiarioTheme { DiaryApp() } }
    }
}

@Composable
fun DiaryApp() {
    val nav = rememberNavController()
    val vm: DiaryViewModel = viewModel()

    AnimatedPastelBackground {
        NavHost(nav, startDestination = "home", modifier = Modifier.fillMaxSize()) {
            composable("home") {
                HomeScreen(
                    vm = vm,
                    onNew = { nav.navigate("editor/-1") },
                    onOpen = { nav.navigate("editor/$it") },
                    onSearch = { nav.navigate("search") },
                    onStats = { nav.navigate("stats") },
                )
            }
            composable(
                "editor/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { backStack ->
                EditorScreen(
                    entryId = backStack.arguments?.getLong("id") ?: -1L,
                    vm = vm,
                    onClose = { nav.popBackStack() },
                )
            }
            composable("search") {
                SearchScreen(vm, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("editor/$it") })
            }
            composable("stats") {
                StatsScreen(vm, onBack = { nav.popBackStack() })
            }
        }
    }
}
