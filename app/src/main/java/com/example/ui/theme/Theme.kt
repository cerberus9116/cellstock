package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
  primary = CyanLight,
  onPrimary = DeepSlate,
  primaryContainer = CyanContainerDark,
  onPrimaryContainer = CyanLight,
  secondary = AmberLow,
  onSecondary = DeepSlate,
  secondaryContainer = AmberContainerDark,
  onSecondaryContainer = AmberLow,
  tertiary = EmeraldOk,
  onTertiary = DeepSlate,
  tertiaryContainer = EmeraldContainerDark,
  onTertiaryContainer = EmeraldOk,
  error = CoralCritical,
  onError = Color.White,
  errorContainer = CoralContainerDark,
  onErrorContainer = CoralCritical,
  background = DeepSlate,
  onBackground = TextPrimaryDark,
  surface = SlateSurface,
  onSurface = TextPrimaryDark,
  surfaceVariant = SlateSurfaceVariant,
  onSurfaceVariant = TextSecondaryDark,
  outline = SlateBorder,
  outlineVariant = Color(0xFF1E293B),
)

private val LightColorScheme = lightColorScheme(
  primary = CyanDark,
  onPrimary = Color.White,
  primaryContainer = CyanContainerLight,
  onPrimaryContainer = CyanDark,
  secondary = AmberLow,
  onSecondary = DeepSlate,
  secondaryContainer = AmberContainerLight,
  onSecondaryContainer = Color(0xFF92400E),
  tertiary = EmeraldOk,
  onTertiary = Color.White,
  tertiaryContainer = EmeraldContainerLight,
  onTertiaryContainer = Color(0xFF065F46),
  error = CoralCritical,
  onError = Color.White,
  errorContainer = CoralContainerLight,
  onErrorContainer = Color(0xFF991B1B),
  background = LightBackground,
  onBackground = TextPrimaryLight,
  surface = LightSurface,
  onSurface = TextPrimaryLight,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = TextSecondaryLight,
  outline = LightOutline,
  outlineVariant = Color(0xFFE2E8F0),
)

val CellStockShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CellStockTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
      }
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = CellStockShapes,
    content = content,
  )
}
