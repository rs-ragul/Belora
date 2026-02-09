package com.rs.campusconnect.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class BeloraSpacing(
	val xs: Dp = 4.dp,
	val sm: Dp = 8.dp,
	val md: Dp = 12.dp,
	val lg: Dp = 16.dp,
	val xl: Dp = 24.dp,
	val xxl: Dp = 32.dp,
	val section: Dp = 36.dp
)

data class BeloraElevation(
	val level0: Dp = 0.dp,
	val level1: Dp = 2.dp,
	val level2: Dp = 4.dp,
	val level3: Dp = 8.dp,
	val level4: Dp = 12.dp,
	val level5: Dp = 16.dp
)

val LocalSpacing = staticCompositionLocalOf { BeloraSpacing() }
val LocalElevation = staticCompositionLocalOf { BeloraElevation() }

val BeloraShapes = Shapes(
	extraSmall = RoundedCornerShape(6.dp),
	small = RoundedCornerShape(10.dp),
	medium = RoundedCornerShape(14.dp),
	large = RoundedCornerShape(20.dp),
	extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BeloraTheme(
	darkTheme: Boolean = isSystemInDarkTheme(),
	dynamicColor: Boolean = true,
	content: @Composable () -> Unit
) {
	val context = LocalContext.current
	val colorScheme = when {
		dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
			if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
		}
		darkTheme -> DarkColorScheme
		else -> LightColorScheme
	}

	val spacing = BeloraSpacing()
	val elevations = BeloraElevation()

	CompositionLocalProvider(
		LocalSpacing provides spacing,
		LocalElevation provides elevations
	) {
		MaterialTheme(
			colorScheme = colorScheme,
			typography = BeloraTypography,
			shapes = BeloraShapes,
			content = content
		)
	}
}
