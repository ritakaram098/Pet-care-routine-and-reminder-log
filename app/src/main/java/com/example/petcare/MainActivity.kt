package com.example.petcare

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.petcare.ui.AddCareTaskScreen
import com.example.petcare.ui.AddPetScreen
import com.example.petcare.ui.CareTaskScreen
import com.example.petcare.ui.CareTaskViewModel
import com.example.petcare.ui.CareTaskViewModelFactory
import com.example.petcare.ui.PetDetailsScreen
import com.example.petcare.ui.PetHealthScreen
import com.example.petcare.ui.PetListScreen
import com.example.petcare.ui.PetViewModel
import com.example.petcare.ui.WeightTrackerScreen
import com.example.petcare.ui.theme.PetCareTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PetCareTheme {
                PetCareApp()
            }
        }
    }
}

@Composable
fun PetCareApp() {
    val navController = rememberNavController()
    val petViewModel: PetViewModel = viewModel()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        NavHost(
            navController = navController,
            startDestination = "dashboard"
        ) {
            composable("dashboard") {
                com.example.petcare.ui.HomeDashboard(petViewModel, { navController.navigate(it) })
            }
            composable("family") {
                com.example.petcare.ui.FamilyCareScreen { navController.popBackStack() }
            }
            composable("care_statistics") {
                com.example.petcare.ui.CareStatisticsScreen(petViewModel) { navController.popBackStack() }
            }
            composable("care_calendar") {
                com.example.petcare.ui.CareCalendarScreen(petViewModel) { navController.popBackStack() }
            }
            composable("care_history") {
                com.example.petcare.ui.CareHistoryScreen(petViewModel) { navController.popBackStack() }
            }
            composable("pet_list") {
                PetListScreen(
                    viewModel = petViewModel,
                    onStatisticsClick = { navController.navigate("care_statistics") },
                    onCalendarClick = { navController.navigate("care_calendar") },
                    onHistoryClick = { navController.navigate("care_history") },
                    onAddPetClick = { navController.navigate("add_pet") },
                    onPetClick = { petId ->
                        navController.navigate("pet_details/$petId")
                    }
                )
            }
            composable(
                route = "add_pet?petId={petId}",
                arguments = listOf(navArgument("petId") {
                    type = NavType.LongType
                    defaultValue = 0L
                })
            ) { backStackEntry ->
                val petId = backStackEntry.arguments?.getLong("petId") ?: 0L
                AddPetScreen(
                    viewModel = petViewModel,
                    petId = petId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "pet_details/{petId}",
                arguments = listOf(navArgument("petId") { type = NavType.LongType })
            ) { backStackEntry ->
                val petId = backStackEntry.arguments?.getLong("petId") ?: 0L
                PetDetailsScreen(
                    viewModel = petViewModel,
                    petId = petId,
                    onNavigateToCareTasks = { id -> navController.navigate("care_tasks/$id") },
                    onNavigateToEditPet = { id -> navController.navigate("add_pet?petId=$id") },
                    onNavigateToWeightTracker = { id -> navController.navigate("pet_weight/$id") },
                    onNavigateToHealth = { id -> navController.navigate("pet_health/$id") },
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "pet_weight/{petId}",
                arguments = listOf(navArgument("petId") { type = NavType.LongType })
            ) { backStackEntry ->
                val petId = backStackEntry.arguments?.getLong("petId") ?: 0L
                WeightTrackerScreen(
                    viewModel = petViewModel,
                    petId = petId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "pet_health/{petId}",
                arguments = listOf(navArgument("petId") { type = NavType.LongType })
            ) { backStackEntry ->
                val petId = backStackEntry.arguments?.getLong("petId") ?: 0L
                PetHealthScreen(
                    viewModel = petViewModel,
                    petId = petId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "care_tasks/{petId}",
                arguments = listOf(navArgument("petId") { type = NavType.LongType })
            ) { backStackEntry ->
                val petId = backStackEntry.arguments?.getLong("petId") ?: 0L
                val context = LocalContext.current
                val careTaskViewModel: CareTaskViewModel = viewModel(
                    factory = CareTaskViewModelFactory(context.applicationContext as Application, petId)
                )
                CareTaskScreen(
                    viewModel = careTaskViewModel,
                    onAddTaskClick = { navController.navigate("add_care_task/$petId") },
                    onEditTaskClick = { taskId -> navController.navigate("edit_care_task/$petId/$taskId") },
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "add_care_task/{petId}",
                arguments = listOf(navArgument("petId") { type = NavType.LongType })
            ) { backStackEntry ->
                val petId = backStackEntry.arguments?.getLong("petId") ?: 0L
                val context = LocalContext.current
                val careTaskViewModel: CareTaskViewModel = viewModel(
                    factory = CareTaskViewModelFactory(context.applicationContext as Application, petId)
                )
                AddCareTaskScreen(
                    viewModel = careTaskViewModel,
                    pet = careTaskViewModel.pet.collectAsState().value,
                    taskId = 0L,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "edit_care_task/{petId}/{taskId}",
                arguments = listOf(
                    navArgument("petId") { type = NavType.LongType },
                    navArgument("taskId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val petId = backStackEntry.arguments?.getLong("petId") ?: 0L
                val taskId = backStackEntry.arguments?.getLong("taskId") ?: 0L
                val context = LocalContext.current
                val careTaskViewModel: CareTaskViewModel = viewModel(
                    factory = CareTaskViewModelFactory(context.applicationContext as Application, petId)
                )
                AddCareTaskScreen(
                    viewModel = careTaskViewModel,
                    pet = careTaskViewModel.pet.collectAsState().value,
                    taskId = taskId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
