package com.rs.campusconnect.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Core palette - trust-forward blues with calm neutrals
val TrustBlue = Color(0xFF2D6CFF)
val TrustBlueDark = Color(0xFF1E4FD6)
val TrustBlueContainer = Color(0xFFE8F0FF)

val TrustGreen = Color(0xFF2FBF71)
val TrustGreenContainer = Color(0xFFE5F7EE)

val AccentIndigo = Color(0xFF5B6CFF)

val SurfaceLight = Color(0xFFF7F8FB)
val SurfaceVariantLight = Color(0xFFF0F2F7)
val OnSurfaceLight = Color(0xFF1E2430)
val OnSurfaceVariantLight = Color(0xFF5C6470)
val OutlineLight = Color(0xFFD9DEE7)
val OutlineVariantLight = Color(0xFFC7CEDA)

val ErrorPrimary = Color(0xFFE5484D)

val SurfaceDark = Color(0xFF0F1218)
val SurfaceVariantDark = Color(0xFF171B23)
val OnSurfaceDark = Color(0xFFE6EAF2)
val OnSurfaceVariantDark = Color(0xFFB7C0CE)
val OutlineDark = Color(0xFF2B3140)
val OutlineVariantDark = Color(0xFF3A4252)

// Gradients for premium feel (kept subtle)
val PrimaryGradient = listOf(Color(0xFF2D6CFF), Color(0xFF7CB6FF))
val SurfaceGradientLight = listOf(Color(0xFFF4F8FF), Color(0xFFDCE8FF))
val SurfaceGradientDark = listOf(Color(0xFF0F1218), Color(0xFF101A2A))
val AccentGradient = listOf(Color(0xFF6EC7FF), Color(0xFF7C8BFF))

val LightColorScheme: ColorScheme = lightColorScheme(
	primary = TrustBlue,
	onPrimary = Color.White,
	primaryContainer = TrustBlueContainer,
	onPrimaryContainer = TrustBlueDark,
	secondary = TrustGreen,
	onSecondary = Color.White,
	secondaryContainer = TrustGreenContainer,
	onSecondaryContainer = Color(0xFF0B2A1A),
	tertiary = AccentIndigo,
	onTertiary = Color.White,
	tertiaryContainer = Color(0xFFE1E4FF),
	onTertiaryContainer = Color(0xFF1F2A66),
	error = ErrorPrimary,
	onError = Color.White,
	errorContainer = Color(0xFFFDE0E1),
	onErrorContainer = Color(0xFF6B1014),
	background = SurfaceLight,
	onBackground = OnSurfaceLight,
	surface = SurfaceLight,
	onSurface = OnSurfaceLight,
	surfaceVariant = SurfaceVariantLight,
	onSurfaceVariant = OnSurfaceVariantLight,
	outline = OutlineLight,
	outlineVariant = OutlineVariantLight,
	scrim = Color(0x66000000),
	inversePrimary = Color(0xFF8FB4FF)
)

val DarkColorScheme: ColorScheme = darkColorScheme(
	primary = Color(0xFF8FB4FF),
	onPrimary = Color(0xFF101826),
	primaryContainer = Color(0xFF14244A),
	onPrimaryContainer = Color(0xFFCFE0FF),
	secondary = Color(0xFF7DE3A9),
	onSecondary = Color(0xFF0B1D13),
	secondaryContainer = Color(0xFF103120),
	onSecondaryContainer = Color(0xFFB6F0CF),
	tertiary = Color(0xFF9AA6FF),
	onTertiary = Color(0xFF111633),
	tertiaryContainer = Color(0xFF1A2147),
	onTertiaryContainer = Color(0xFFD7DDFF),
	error = Color(0xFFFF8A8F),
	onError = Color(0xFF3A0B0E),
	errorContainer = Color(0xFF4A1418),
	onErrorContainer = Color(0xFFFFDAD9),
	background = SurfaceDark,
	onBackground = OnSurfaceDark,
	surface = SurfaceDark,
	onSurface = OnSurfaceDark,
	surfaceVariant = SurfaceVariantDark,
	onSurfaceVariant = OnSurfaceVariantDark,
	outline = OutlineDark,
	outlineVariant = OutlineVariantDark,
	scrim = Color(0x99000000),
	inversePrimary = TrustBlue
)
