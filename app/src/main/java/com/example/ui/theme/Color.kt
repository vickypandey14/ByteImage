package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Sleek Interface premium AMOLED dark palette
val AmoledBlack = Color(0xFF000000)
val SleekContainer = Color(0xFF1C1B1F) // Sleek container background
val SleekActiveContainer = Color(0xFF2B2930) // Elevated active background
val SleekBorder = Color(0xFF49454F) // Border and outline lines

val PurplePrimary = Color(0xFFD0BCFF) // Gorgeous active purple accent
val PurpleSecondary = Color(0xFFE8DEF8) // Soft lavender accent
val PurpleOnContainer = Color(0xFF381E72) // Low-contrast deep purple text for light container

val TextSleekPrimary = Color(0xFFE6E1E5) // Pure light text
val TextSleekSecondary = Color(0xFFCAC4D0) // Medium-contrast lavender gray

// Clean Light palette (as required fallback, light neutral palette with violet-tinted backgrounds)
val LightBackground = Color(0xFFFEF7FF)
val LightSurface = Color(0xFFFFFFFF)
val LightPrimary = Color(0xFF6750A4)
val LightSecondary = Color(0xFF625B71)

// Theme mapping variables for Sleek Interface backward compatibility
val CyanPrimary = PurplePrimary
val CyanSecondary = PurpleSecondary
val AccentTeal = PurplePrimary
val DarkGrey80 = SleekContainer
val DarkGrey70 = SleekActiveContainer
val DividerDark = SleekBorder
val TextPrimaryDark = TextSleekPrimary
val TextSecondaryDark = TextSleekSecondary

