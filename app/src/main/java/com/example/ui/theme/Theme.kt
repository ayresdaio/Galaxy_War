package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = GeoIceBlue,
    onPrimary = GeoBackground,
    secondary = GeoSlate,
    onSecondary = GeoBackground,
    tertiary = GeoHeaterRed,
    onTertiary = GeoBackground,
    background = GeoBackground,
    surface = GeoDarkPanel,
    surfaceVariant = GeoBorder,
    onBackground = GeoText,
    onSurface = GeoText
  )

private val LightColorScheme = DarkColorScheme // Always use space mode for tactical gameplay

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force space theme
  dynamicColor: Boolean = false, // Disable dynamic colors to preserve tactical aesthetics
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
