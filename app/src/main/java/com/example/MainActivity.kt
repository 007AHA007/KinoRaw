package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.ContactSheetScreen
import com.example.ui.screens.DarkroomScreen
import com.example.ui.screens.PhotoDetailScreen
import com.example.ui.theme.KinoRawTheme
import com.example.viewmodel.KinoViewModel

private const val ROUTE_CAMERA = "camera"
private const val ROUTE_CONTACT_SHEET = "contact_sheet"
private const val ROUTE_DARKROOM = "darkroom"
private const val ROUTE_PHOTO_DETAIL = "photo_detail/{photoId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val viewModel: KinoViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.darkroomThemeMode) {
                if (state.darkroomThemeMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            KinoRawTheme(darkroomMode = state.darkroomThemeMode) {
                KinoNavGraph(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun KinoNavGraph(viewModel: KinoViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ROUTE_CAMERA
    ) {
        composable(ROUTE_CAMERA) {
            CameraScreen(
                viewModel = viewModel,
                onOpenContactSheet = { navController.navigate(ROUTE_CONTACT_SHEET) },
                onOpenDarkroom = { navController.navigate(ROUTE_DARKROOM) }
            )
        }
        composable(ROUTE_CONTACT_SHEET) {
            ContactSheetScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenPhoto = { photoId -> navController.navigate("photo_detail/$photoId") },
                onOpenDarkroom = { navController.navigate(ROUTE_DARKROOM) }
            )
        }
        composable(ROUTE_DARKROOM) {
            DarkroomScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSavedToDetail = { savedId ->
                    navController.navigate("photo_detail/$savedId") {
                        popUpTo(ROUTE_DARKROOM) { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = ROUTE_PHOTO_DETAIL,
            arguments = listOf(navArgument("photoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val photoId = backStackEntry.arguments?.getString("photoId").orEmpty()
            PhotoDetailScreen(
                photoId = photoId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenDarkroom = { navController.navigate(ROUTE_DARKROOM) }
            )
        }
    }
}
