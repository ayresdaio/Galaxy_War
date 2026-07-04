package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.game.GameScreen
import com.example.game.ShipConfig
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.LevelMapScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        GalaxyDefenderApp()
      }
    }
  }
}

@Composable
fun GalaxyDefenderApp() {
    val navController = rememberNavController()
    var shipConfig by remember { mutableStateOf(ShipConfig()) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        NavHost(navController = navController, startDestination = "menu") {
            composable("menu") {
                MainMenuScreen(
                    onPlayClick = { navController.navigate("game") },
                    onCustomizeClick = { navController.navigate("customize") },
                    onMapClick = { navController.navigate("map") },
                    shipConfig = shipConfig,
                    onConfigChange = { shipConfig = it }
                )
            }
            composable("customize") {
                CustomizationScreen(
                    currentConfig = shipConfig,
                    onConfigChange = { shipConfig = it },
                    onBack = { navController.popBackStack() }
                )
            }
            composable("map") {
                LevelMapScreen(
                    currentConfig = shipConfig,
                    onConfigChange = { shipConfig = it },
                    onBack = { navController.popBackStack() },
                    onPlayClick = { navController.navigate("game") }
                )
            }
            composable("game") {
                GameScreen(
                    config = shipConfig,
                    onBack = {
                        navController.navigate("menu") {
                            popUpTo("menu") { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
