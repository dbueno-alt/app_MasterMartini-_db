package com.example.myapplication.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.myapplication.AppContainer
import com.example.myapplication.ui.components.MasterTopBar
import com.example.myapplication.ui.components.appViewModel
import com.example.myapplication.ui.screens.*
import com.example.myapplication.viewmodel.*

private data class NavTab(val route: String, val label: String, val icon: ImageVector)

private val userTabs = listOf(
    NavTab("home", "Inicio", Icons.Default.Home),
    NavTab("catalog", "Catálogo", Icons.Default.ShoppingCart),
    NavTab("profile", "Perfil", Icons.Default.Person),
    NavTab("settings", "Ajustes", Icons.Default.Settings)
)

private val adminTab = NavTab("admin", "Admin", Icons.Default.Build)
private val authRoutes = setOf("login", "register", "verify/{email}")

private fun NavController.goHome() = navigate("home") {
    popUpTo("home") { inclusive = false }
    launchSingleTop = true
}

@Composable
fun AppNav(container: AppContainer) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val user by container.auth.user.collectAsState(initial = null)
    val start = if (container.session.token != null) "home" else "login"
    val tabs = if (user?.isAdmin == true) userTabs + adminTab else userTabs
    val inAuth = route == null || route in authRoutes

    Scaffold(
        topBar = { if (!inAuth) MasterTopBar(onLogoClick = { nav.goHome() }) },
        bottomBar = {
            if (!inAuth) NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        label = { Text(t.label) },
                        icon = { Icon(t.icon, t.label) },
                        onClick = {
                            nav.navigate(t.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = start, modifier = Modifier.padding(padding)) {
            composable("login") {
                val vm = appViewModel<AuthViewModel> { AuthViewModel(it.auth) }
                LoginScreen(
                    vm = vm,
                    onLoggedIn = { nav.navigate("home") { popUpTo(0) } },
                    onNeedsVerification = { nav.navigate("verify/${Uri.encode(it)}") },
                    onRegister = { nav.navigate("register") }
                )
            }
            composable("register") {
                val vm = appViewModel<AuthViewModel> { AuthViewModel(it.auth) }
                RegisterScreen(
                    vm = vm,
                    onNeedsVerification = { nav.navigate("verify/${Uri.encode(it)}") },
                    onBack = { nav.popBackStack() }
                )
            }
            composable("verify/{email}", arguments = listOf(navArgument("email") { type = NavType.StringType })) { entry ->
                val email = entry.arguments?.getString("email").orEmpty()
                val vm = appViewModel<AuthViewModel> { AuthViewModel(it.auth) }
                VerifyScreen(
                    email = email,
                    vm = vm,
                    onVerified = { nav.navigate("home") { popUpTo(0) } },
                    onBack = { nav.popBackStack() }
                )
            }
            composable("home") {
                val vm = appViewModel<HomeViewModel> { HomeViewModel(it.workshops, it.inspiration) }
                HomeScreen(vm) { id -> nav.navigate("workshop/$id") }
            }
            composable("workshop/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val vm = appViewModel<WorkshopDetailViewModel>(key = "workshop-$id") {
                    WorkshopDetailViewModel(id, it.workshops)
                }
                WorkshopDetailScreen(vm)
            }
            composable("catalog") {
                val vm = appViewModel<CatalogViewModel> { CatalogViewModel(it.catalog) }
                CatalogScreen(vm)
            }
            composable("profile") {
                val vm = appViewModel<AccountViewModel> { AccountViewModel(it.auth, it.workshops) }
                ProfileScreen(vm)
            }
            composable("settings") {
                val vm = appViewModel<AccountViewModel> { AccountViewModel(it.auth, it.workshops) }
                SettingsScreen(vm, onLoggedOut = { nav.navigate("login") { popUpTo(0) } })
            }
            composable("admin") {
                if (user?.isAdmin == true) {
                    val vm = appViewModel<AdminViewModel> { AdminViewModel(it.workshops, it.catalog) }
                    AdminScreen(
                        vm = vm,
                        onNewWorkshop = { nav.navigate("admin/workshop/0") },
                        onEditWorkshop = { nav.navigate("admin/workshop/$it") }
                    )
                } else {
                    LaunchedEffect(Unit) { nav.goHome() }
                }
            }
            composable("admin/workshop/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val vm = appViewModel<AdminWorkshopEditViewModel>(key = "edit-$id") {
                    AdminWorkshopEditViewModel(id.takeIf { it != 0L }, it.workshops, it.videoUploader)
                }
                AdminWorkshopEditScreen(vm, onDone = { nav.popBackStack() })
            }
        }
    }
}