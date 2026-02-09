package com.rs.campusconnect.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val BaseFontFamily = FontFamily.SansSerif

val BeloraTypography = Typography(
	displayLarge = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.Bold,
		fontSize = 40.sp,
		lineHeight = 48.sp
	),
	displayMedium = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.Bold,
		fontSize = 32.sp,
		lineHeight = 40.sp
	),
	displaySmall = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.SemiBold,
		fontSize = 26.sp,
		lineHeight = 34.sp
	),
	headlineLarge = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.Bold,
		fontSize = 24.sp,
		lineHeight = 30.sp
	),
	headlineMedium = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.SemiBold,
		fontSize = 20.sp,
		lineHeight = 26.sp
	),
	headlineSmall = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.SemiBold,
		fontSize = 18.sp,
		lineHeight = 24.sp
	),
	titleLarge = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.SemiBold,
		fontSize = 18.sp,
		lineHeight = 24.sp,
		letterSpacing = 0.15.sp
	),
	titleMedium = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.SemiBold,
		fontSize = 16.sp,
		lineHeight = 22.sp,
		letterSpacing = 0.1.sp
	),
	titleSmall = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.Medium,
		fontSize = 14.sp,
		lineHeight = 20.sp,
		letterSpacing = 0.1.sp
	),
	bodyLarge = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.Normal,
		fontSize = 16.sp,
		lineHeight = 24.sp,
		letterSpacing = 0.15.sp
	),
	bodyMedium = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.Normal,
		fontSize = 14.sp,
		lineHeight = 20.sp,
		letterSpacing = 0.25.sp
	),
	bodySmall = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.Normal,
		fontSize = 12.sp,
		lineHeight = 18.sp,
		letterSpacing = 0.4.sp
	),
	labelLarge = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.SemiBold,
		fontSize = 14.sp,
		lineHeight = 20.sp,
		letterSpacing = 0.1.sp
	),
	labelMedium = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.SemiBold,
		fontSize = 12.sp,
		lineHeight = 16.sp,
		letterSpacing = 0.5.sp
	),
	labelSmall = TextStyle(
		fontFamily = BaseFontFamily,
		fontWeight = FontWeight.Medium,
		fontSize = 11.sp,
		lineHeight = 16.sp,
		letterSpacing = 0.5.sp
	)
)
