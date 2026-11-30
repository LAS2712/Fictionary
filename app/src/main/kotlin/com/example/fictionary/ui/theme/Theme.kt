package com.example.fictionary.ui.theme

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

private val LightColorScheme = lightColorScheme(
  primary = ElectricViolet,
  onPrimary = Color.White,
  primaryContainer = ElectricVioletLight,
  onPrimaryContainer = ElectricVioletDark,
  secondary = CoralPunch,
  onSecondary = Color.White,
  secondaryContainer = CoralPunchLight,
  onSecondaryContainer = Color(0xFF7D0020),
  tertiary = MintEmerald,
  onTertiary = Color.White,
  tertiaryContainer = MintEmeraldLight,
  onTertiaryContainer = MintEmeraldDark,
  background = WarmCanvas,
  onBackground = DeepInk,
  surface = SoftCreamSurface,
  onSurface = DeepInk,
  surfaceVariant = SoftCreamVariant,
  onSurfaceVariant = MutedInk,
  outline = Color(0xFFD5C8F5),
  outlineVariant = Color(0xFFE9E1FF),
  error = Color(0xFFE53935),
  onError = Color.White,
  errorContainer = Color(0xFFFFDAD6),
  onErrorContainer = Color(0xFF7F0000),
)

private val DarkColorScheme = darkColorScheme(
  primary = Color(0xFFA58AFF),
  onPrimary = Color(0xFF1D0066),
  primaryContainer = Color(0xFF3E19A8),
  onPrimaryContainer = ElectricVioletLight,
  secondary = Color(0xFFFF7A93),
  onSecondary = Color(0xFF560015),
  secondaryContainer = Color(0xFF8C1432),
  onSecondaryContainer = CoralPunchLight,
  tertiary = Color(0xFF4CE8AE),
  onTertiary = Color(0xFF003824),
  tertiaryContainer = Color(0xFF005C3D),
  onTertiaryContainer = MintEmeraldLight,
  background = DarkCanvas,
  onBackground = LightInk,
  surface = DarkSurface,
  onSurface = LightInk,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = LightMutedInk,
  outline = Color(0xFF534780),
  outlineVariant = Color(0xFF352B5C),
  error = Color(0xFFFF6B6B),
  onError = Color(0xFF5C0000),
  errorContainer = Color(0xFF8A1C1C),
  onErrorContainer = Color(0xFFFFDAD6),
)

val FictionaryShapes = Shapes(
  extraSmall = RoundedCornerShape(10.dp),
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(26.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FictionaryTheme(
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
    typography = FictionaryTypography,
    shapes = FictionaryShapes,
    content = content,
  )
}
