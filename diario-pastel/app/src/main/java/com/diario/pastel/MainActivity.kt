package com.diario.pastel

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.diario.pastel.ui.CalendarScreen
import com.diario.pastel.ui.DiarioTheme
import com.diario.pastel.ui.EditorScreen
import com.diario.pastel.ui.GalleryScreen
import com.diario.pastel.ui.HomeScreen
import com.diario.pastel.ui.LockScreen
import com.diario.pastel.ui.MoreScreen
import com.diario.pastel.ui.PastelBackground
import com.diario.pastel.ui.SearchScreen
import com.diario.pastel.ui.StatsScreen

class MainActivity : FragmentActivity() {
    private var locked by mutableStateOf(false)
    private var lastStop = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val light = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = light, navigationBarStyle = light)
        locked = shouldLock(this)
        setContent {
            DiarioTheme {
                Box(Modifier.fillMaxSize()) {
                    DiaryApp()
                    if (locked) LockScreen(onUnlock = ::tryUnlock)
                }
            }
        }
        if (locked) window.decorView.post { tryUnlock() }
    }

    private fun tryUnlock() = promptUnlock { locked = false }

    override fun onStop() {
        super.onStop()
        lastStop = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // voltou depois de mais de 30 s fora: pede a digital de novo
        if (lastStop >= 0 && !locked && SystemClock.elapsedRealtime() - lastStop > 30_000 && shouldLock(this)) {
            locked = true
            window.decorView.post { tryUnlock() }
        }
    }
}

@Composable
fun DiaryApp() {
    val nav = rememberNavController()
    val vm: DiaryViewModel = viewModel()

    PastelBackground {
        NavHost(
            nav, startDestination = "home", modifier = Modifier.fillMaxSize(),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            composable("home") {
                HomeScreen(
                    vm = vm,
                    onNew = { nav.navigate("editor/-1") },
                    onOpen = { nav.navigate("editor/$it") },
                    onSearch = { nav.navigate("search") },
                    onCalendar = { nav.navigate("calendar") },
                    onMore = { nav.navigate("more") },
                )
            }
            composable(
                "editor/{id}?day={day}",
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("day") { type = NavType.LongType; defaultValue = -1L },
                ),
            ) { backStack ->
                EditorScreen(
                    entryId = backStack.arguments?.getLong("id") ?: -1L,
                    startDay = backStack.arguments?.getLong("day") ?: -1L,
                    vm = vm,
                    onClose = { nav.popBackStack() },
                )
            }
            composable("search") {
                SearchScreen(vm, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("editor/$it") })
            }
            composable("stats") { StatsScreen(vm, onBack = { nav.popBackStack() }) }
            composable("calendar") {
                CalendarScreen(
                    vm, onBack = { nav.popBackStack() },
                    onNew = { day -> nav.navigate("editor/-1?day=$day") },
                    onOpen = { nav.navigate("editor/$it") },
                )
            }
            composable("more") {
                MoreScreen(vm, onBack = { nav.popBackStack() }, onGallery = { nav.navigate("gallery") }, onStats = { nav.navigate("stats") })
            }
            composable("gallery") {
                GalleryScreen(vm, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("editor/$it") })
            }
        }
    }
}
