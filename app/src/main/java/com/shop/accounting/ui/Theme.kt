package com.shop.accounting.ui
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val Light = lightColorScheme(
    primary = Color(0xFF0F766E), onPrimary = Color.White, primaryContainer = Color(0xFFCCFBF1), onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF2563EB), tertiary = Color(0xFFD97706), error = Color(0xFFDC2626),
    background = Color(0xFFF5F7F9), surface = Color(0xFFF5F7F9),
    surfaceContainerLow = Color.White, surfaceContainer = Color(0xFFEEF2F5), surfaceContainerHigh = Color(0xFFE6EBEF))
private val Dark = darkColorScheme(
    primary = Color(0xFF2DD4BF), onPrimary = Color(0xFF042F2E), primaryContainer = Color(0xFF134E4A), onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF60A5FA), tertiary = Color(0xFFFBBF24), error = Color(0xFFF87171),
    background = Color(0xFF0E1417), surface = Color(0xFF0E1417),
    surfaceContainerLow = Color(0xFF161F24), surfaceContainer = Color(0xFF1B262C), surfaceContainerHigh = Color(0xFF223038))

@Composable fun ShopTheme(dark: Boolean, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)

@Composable fun incomeColor(): Color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF34D399) else Color(0xFF16A34A)
@Composable fun expenseColor(): Color = MaterialTheme.colorScheme.error
@Composable fun warnColor(): Color = MaterialTheme.colorScheme.tertiary
