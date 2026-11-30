package com.example.fictionary.ui.theme

import androidx.compose.ui.graphics.Color

// Vibrant Party Game Material 3 Expressive Palette
val ElectricViolet = Color(0xFF6C3BFF)
val ElectricVioletLight = Color(0xFFEEE8FF)
val ElectricVioletDark = Color(0xFF4B1FD6)

val CoralPunch = Color(0xFFFF4D6D)
val CoralPunchLight = Color(0xFFFFE5EA)

val SunnyAmber = Color(0xFFFFB703)
val SunnyAmberLight = Color(0xFFFFF4D1)
val SunnyAmberDark = Color(0xFF8A5B00)

val MintEmerald = Color(0xFF00B87C)
val MintEmeraldLight = Color(0xFFD8FAF0)
val MintEmeraldDark = Color(0xFF006B47)

val SkyCyan = Color(0xFF00A8E8)
val SkyCyanLight = Color(0xFFD9F4FF)

val WarmCanvas = Color(0xFFFFF9F2)
val SoftCreamSurface = Color(0xFFFFFFFF)
val SoftCreamVariant = Color(0xFFF3ECFF)
val DeepInk = Color(0xFF1A1433)
val MutedInk = Color(0xFF5D547A)

// Dark mode equivalents
val DarkCanvas = Color(0xFF130F24)
val DarkSurface = Color(0xFF1E1838)
val DarkSurfaceVariant = Color(0xFF2B224F)
val LightInk = Color(0xFFF7F4FF)
val LightMutedInk = Color(0xFFC5BCE3)

// 8 Distinct Vibrant Player / Deck Colors
val PartyPalette = listOf(
  Color(0xFF6C3BFF), // Electric Violet
  Color(0xFFFF4D6D), // Coral Punch
  Color(0xFF00B87C), // Mint Emerald
  Color(0xFFFF8C00), // Tangerine Pop
  Color(0xFF0096FF), // Electric Sky
  Color(0xFFE040FB), // Neon Magenta
  Color(0xFFFFB703), // Golden Sun
  Color(0xFF00BFA5), // Tropical Teal
)

val PartyPaletteContainers = listOf(
  Color(0xFFEEE8FF),
  Color(0xFFFFE5EA),
  Color(0xFFD8FAF0),
  Color(0xFFFFEED9),
  Color(0xFFD9F0FF),
  Color(0xFFFCE4FF),
  Color(0xFFFFF4D1),
  Color(0xFFD6FAF4),
)

val PartyEmojis = listOf(
  "\uD83E\uDD8A", // Fox
  "\uD83D\uDC19", // Octopus
  "\uD83E\uDD89", // Owl
  "\uD83E\uDD81", // Lion
  "\uD83D\uDC38", // Frog
  "\uD83E\uDD84", // Unicorn
  "\uD83D\uDC27", // Penguin
  "\uD83D\uDC1D", // Bee
  "\uD83E\uDD96", // T-Rex
  "\uD83D\uDC31", // Cat
  "\uD83D\uDC36", // Dog
  "\uD83E\uDD8B", // Butterfly
)

val DeckEmojis = listOf(
  "\uD83C\uDFB2", // Die
  "\uD83D\uDCDA", // Books
  "\uD83E\uDDDA", // Fairy
  "\uD83C\uDF3F", // Herb
  "\uD83D\uDD2C", // Microscope
  "\uD83C\uDF73", // Cooking
  "\uD83C\uDFDB\uFE0F", // Classical Building
  "\uD83C\uDFA9", // Top Hat
  "\uD83C\uDF0D", // Globe
  "\u2728", // Sparkles
)

fun partyColor(index: Int): Color = PartyPalette[Math.floorMod(index, PartyPalette.size)]
fun partyContainerColor(index: Int): Color = PartyPaletteContainers[Math.floorMod(index, PartyPaletteContainers.size)]
