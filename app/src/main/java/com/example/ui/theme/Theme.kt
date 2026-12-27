package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
  primary = AugustaEmerald,
  onPrimary = Color.White,
  primaryContainer = TelemetryMintSoft,
  onPrimaryContainer = AugustaDeep,
  secondary = WimbledonPurple,
  onSecondary = Color.White,
  secondaryContainer = WimbledonSoft,
  onSecondaryContainer = WimbledonPurple,
  tertiary = ChampionshipGold,
  onTertiary = Color.White,
  tertiaryContainer = ChampagneWash,
  onTertiaryContainer = Color(0xFF78350F),
  background = IvoryCanvas,
  onBackground = SlateInk,
  surface = AlabasterCard,
  onSurface = SlateInk,
  surfaceVariant = LinenSurface,
  onSurfaceVariant = SlateMuted,
  outline = DividerStone,
  outlineVariant = Color(0xFFECE8DF),
  error = AlertCrimson,
  onError = Color.White,
  errorContainer = AlertSoft,
  onErrorContainer = AlertCrimson
)

private val DarkColors = darkColorScheme(
  primary = TelemetryMint,
  onPrimary = AugustaDeep,
  primaryContainer = AugustaEmerald,
  onPrimaryContainer = TelemetryMintSoft,
  secondary = WimbledonTint,
  onSecondary = WimbledonPurple,
  secondaryContainer = WimbledonPurple,
  onSecondaryContainer = WimbledonSoft,
  tertiary = BurnishedAmber,
  onTertiary = Color(0xFF451A03),
  tertiaryContainer = Color(0xFF78350F),
  onTertiaryContainer = ChampagneWash,
  background = NightCanvas,
  onBackground = Color(0xFFF1F5F9),
  surface = NightCard,
  onSurface = Color(0xFFF1F5F9),
  surfaceVariant = NightElevated,
  onSurfaceVariant = Color(0xFF94A3B8),
  outline = NightBorder,
  outlineVariant = Color(0xFF1F362E),
  error = Color(0xFFF87171),
  onError = Color(0xFF450A0A),
  errorContainer = Color(0xFF7F1D1D),
  onErrorContainer = Color(0xFFFEE2E2)
)

val GildedShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun GildedTourTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val colors = if (darkTheme) DarkColors else LightColors
  MaterialTheme(
    colorScheme = colors,
    typography = GildedTypography,
    shapes = GildedShapes,
    content = content
  )
}
