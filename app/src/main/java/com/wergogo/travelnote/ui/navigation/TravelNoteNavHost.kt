package com.wergogo.travelnote.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.AppContainer
import androidx.compose.ui.platform.LocalContext
import com.wergogo.travelnote.ui.login.LoginScreen
import com.wergogo.travelnote.ui.register.RegisterScreen
import com.wergogo.travelnote.ui.profile.ProfileScreen
import com.wergogo.travelnote.ui.splash.SplashScreen
import com.wergogo.travelnote.ui.home.HomeScreen
import com.wergogo.travelnote.ui.createtrip.CreateTripScreen
import com.wergogo.travelnote.ui.jointrip.JoinTripScreen
import com.wergogo.travelnote.ui.tripoverview.TripOverviewScreen
import com.wergogo.travelnote.ui.edittrip.EditTripScreen
import com.wergogo.travelnote.ui.members.MembersScreen
import com.wergogo.travelnote.ui.daydetail.DayDetailScreen
import com.wergogo.travelnote.ui.addevent.AddEventScreen
import com.wergogo.travelnote.ui.addexpense.AddExpenseSheet
import com.wergogo.travelnote.ui.addnote.AddNoteSheet
import com.wergogo.travelnote.ui.changepassword.ChangePasswordScreen
import com.wergogo.travelnote.ui.tripmap.TripMapScreen

@Composable
fun TravelNoteNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val container: AppContainer = app.container

    // After a trip is deleted, left, or found gone: back to the trip list, dropping its screens.
    val backToTrips: () -> Unit = {
        navController.navigate(Screen.Home.route) {
            popUpTo(Screen.Home.route) { inclusive = true }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            SplashScreen { dest ->
                navController.navigate(dest.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            }
        }
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }
        composable(Screen.Home.route) {
            HomeScreen(
                onTripClick = { tripId ->
                    navController.navigate(Screen.TripOverview.route(tripId))
                },
                onCreateTrip = { navController.navigate(Screen.CreateTrip.route) },
                onJoinTrip = { navController.navigate(Screen.JoinTrip.route) },
                onProfileClick = { navController.navigate(Screen.Profile.route) }
            )
        }
        composable(Screen.Profile.route) {
            ProfileScreen(
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onChangePassword = {
                    navController.navigate(Screen.ChangePassword.route)
                },
                onTripsClick = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
            )
        }
        composable(Screen.ChangePassword.route) {
            ChangePasswordScreen(
                onPasswordChanged = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.CreateTrip.route) {
            CreateTripScreen(
                onTripCreated = { tripId ->
                    navController.navigate(Screen.TripOverview.route(tripId)) {
                        popUpTo(Screen.CreateTrip.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.JoinTrip.route) {
            JoinTripScreen(
                onJoinSuccess = { tripId ->
                    navController.navigate(Screen.TripOverview.route(tripId)) {
                        popUpTo(Screen.JoinTrip.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.TripOverview.route,
            arguments = listOf(navArgument("tripId") { type = NavType.StringType })
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
            TripOverviewScreen(
                tripId = tripId,
                onDayClick = { dateKey ->
                    navController.navigate(Screen.DayDetail.route(tripId, dateKey))
                },
                onEditTrip = { navController.navigate(Screen.EditTrip.route(tripId)) },
                onMembersClick = { navController.navigate(Screen.Members.route(tripId)) },
                onMapClick = { navController.navigate(Screen.TripMap.route(tripId)) },
                onTripGone = backToTrips,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.TripMap.route,
            arguments = listOf(navArgument("tripId") { type = NavType.StringType })
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
            TripMapScreen(
                tripId = tripId,
                onOpenDay = { dateKey -> navController.navigate(Screen.DayDetail.route(tripId, dateKey)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.EditTrip.route,
            arguments = listOf(navArgument("tripId") { type = NavType.StringType })
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
            EditTripScreen(
                tripId = tripId,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.DayDetail.route,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
                navArgument("dateKey") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
            val dateKey = backStackEntry.arguments?.getString("dateKey") ?: return@composable
            DayDetailScreen(
                tripId = tripId,
                dateKey = dateKey,
                onAddEvent = { navController.navigate(Screen.AddEvent.route(tripId, dateKey)) },
                onEditEvent = { eventId -> navController.navigate(Screen.AddEvent.route(tripId, dateKey, eventId)) },
                onAddExpense = { navController.navigate("expense/$tripId/$dateKey") },
                onEditExpense = { expenseId -> navController.navigate("expense/$tripId/$dateKey?expenseId=$expenseId") },
                onAddNote = { navController.navigate("note/$tripId/$dateKey") },
                onEditNote = { noteId -> navController.navigate("note/$tripId/$dateKey?noteId=$noteId") },
                onOpenDay = { otherDay ->
                    // Hop to another day in place, so Back still returns to the trip page.
                    navController.navigate(Screen.DayDetail.route(tripId, otherDay)) {
                        popUpTo(Screen.DayDetail.route) { inclusive = true }
                    }
                },
                onTripGone = backToTrips,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.AddEvent.route,
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
                navArgument("dateKey") { type = NavType.StringType },
                navArgument("eventId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
            val dateKey = backStackEntry.arguments?.getString("dateKey") ?: return@composable
            val eventId = backStackEntry.arguments?.getString("eventId")
            AddEventScreen(
                tripId = tripId,
                dateKey = dateKey,
                eventId = eventId,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.Members.route,
            arguments = listOf(navArgument("tripId") { type = NavType.StringType })
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
            MembersScreen(
                tripId = tripId,
                onBack = { navController.popBackStack() },
                onTripLeft = backToTrips
            )
        }
        composable(
            route = "expense/{tripId}/{dateKey}?expenseId={expenseId}",
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
                navArgument("dateKey") { type = NavType.StringType },
                navArgument("expenseId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
            val dateKey = backStackEntry.arguments?.getString("dateKey") ?: return@composable
            val expenseId = backStackEntry.arguments?.getString("expenseId")
            AddExpenseSheet(
                tripId = tripId,
                dateKey = dateKey,
                expenseId = expenseId,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "note/{tripId}/{dateKey}?noteId={noteId}",
            arguments = listOf(
                navArgument("tripId") { type = NavType.StringType },
                navArgument("dateKey") { type = NavType.StringType },
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getString("tripId") ?: return@composable
            val dateKey = backStackEntry.arguments?.getString("dateKey") ?: return@composable
            val noteId = backStackEntry.arguments?.getString("noteId")
            AddNoteSheet(
                tripId = tripId,
                dateKey = dateKey,
                noteId = noteId,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
