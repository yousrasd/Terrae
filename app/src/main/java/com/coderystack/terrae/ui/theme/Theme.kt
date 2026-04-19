package com.coderystack.terrae.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val TerraColorScheme = lightColorScheme(
    primary = TerraPrimary,
    onPrimary = TerraOnPrimary,
    secondary = TerraSecondary,
    onSecondary = TerraOnSecondary,
    background = TerraBackground,
    surface = TerraSurface,
    onBackground = TerraOnBackground,
    onSurface = TerraOnSurface,
    error = TerraError,
    onError = TerraOnError,
)

@Composable
fun TerraeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TerraColorScheme,
        typography = Typography,
        content = content
    )
}