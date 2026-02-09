package com.rs.campusconnect.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraPrimaryButton
import com.rs.campusconnect.ui.theme.LocalSpacing
import com.rs.campusconnect.ui.theme.PrimaryGradient

@Composable
fun QRScannerScreen(
	onBack: () -> Unit,
	onResult: (String) -> Unit
) {
	val spacing = LocalSpacing.current
	val haptics = LocalHapticFeedback.current
	var hasResult by remember { mutableStateOf(false) }

	Box(
		modifier = Modifier
			.fillMaxSize()
			.background(Color.Black)
	) {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(spacing.lg),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.SpaceBetween
			) {
				IconButton(onClick = onBack) {
					Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
				}
				IconButton(onClick = { /* toggle flash */ }) {
					Icon(Icons.Filled.FlashOn, contentDescription = "Flash", tint = Color.White)
				}
			}

			Spacer(modifier = Modifier.height(spacing.md))

			Box(
				modifier = Modifier
					.fillMaxWidth()
					.weight(1f)
					.padding(vertical = spacing.lg)
					.clip(RoundedCornerShape(28.dp))
					.background(Color.DarkGray.copy(alpha = 0.6f)),
				contentAlignment = Alignment.Center
			) {
				ScannerFrame(
					modifier = Modifier
						.fillMaxWidth(0.78f)
						.height(280.dp)
						.clip(RoundedCornerShape(28.dp))
				)

				Text(
					text = "Align the QR inside the frame",
					color = Color.White,
					style = MaterialTheme.typography.bodyMedium,
					modifier = Modifier
						.align(Alignment.BottomCenter)
						.padding(bottom = spacing.lg)
				)
			}

			BeloraPrimaryButton(
				label = "Simulate scan",
				onClick = {
					hasResult = true
					haptics.performHapticFeedback(HapticFeedbackType.LongPress)
					onResult("demo-id")
				},
				modifier = Modifier.fillMaxWidth()
			)
		}

		AnimatedVisibility(
			visible = hasResult,
			enter = slideInVertically { it } + fadeIn(),
			exit = slideOutVertically { it } + fadeOut(),
			modifier = Modifier.align(Alignment.BottomCenter)
		) {
			BeloraCard(
				modifier = Modifier
					.fillMaxWidth()
					.padding(spacing.lg)
			) {
				Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
					Text("Belora Trust", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
					Text("Owner verified", style = MaterialTheme.typography.titleLarge)
					Text("Secure request ready", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
					BeloraPrimaryButton(label = "Request Owner", onClick = { /* request action */ })
				}
			}
		}
	}
}

@Composable
private fun ScannerFrame(modifier: Modifier = Modifier) {
	val infiniteTransition = rememberInfiniteTransition(label = "scanner")
	val linePosition by infiniteTransition.animateFloat(
		initialValue = 0f,
		targetValue = 1f,
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = 1800, easing = LinearEasing),
			repeatMode = RepeatMode.Restart
		),
		label = "scan-line"
	)

	Box(
		modifier = modifier.background(Brush.linearGradient(PrimaryGradient.map { it.copy(alpha = 0.18f) }))
	) {
		androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
			val strokeWidth = 4.dp.toPx()
			val corner = 26.dp.toPx()
			val w = size.width
			val h = size.height

			drawRoundRect(
				color = Color.White.copy(alpha = 0.2f),
				style = Stroke(width = 2.dp.toPx()),
				cornerRadius = androidx.compose.ui.geometry.CornerRadius(28.dp.toPx())
			)

			drawLine(
				color = Color.White.copy(alpha = 0.75f),
				start = androidx.compose.ui.geometry.Offset(0f, h * linePosition),
				end = androidx.compose.ui.geometry.Offset(w, h * linePosition),
				strokeWidth = strokeWidth,
				cap = StrokeCap.Round
			)

			val highlight = Color.White.copy(alpha = 0.8f)
			drawLine(highlight, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(corner, 0f), strokeWidth)
			drawLine(highlight, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(0f, corner), strokeWidth)
			drawLine(highlight, androidx.compose.ui.geometry.Offset(w - corner, 0f), androidx.compose.ui.geometry.Offset(w, 0f), strokeWidth)
			drawLine(highlight, androidx.compose.ui.geometry.Offset(w, 0f), androidx.compose.ui.geometry.Offset(w, corner), strokeWidth)
			drawLine(highlight, androidx.compose.ui.geometry.Offset(0f, h), androidx.compose.ui.geometry.Offset(corner, h), strokeWidth)
			drawLine(highlight, androidx.compose.ui.geometry.Offset(0f, h - corner), androidx.compose.ui.geometry.Offset(0f, h), strokeWidth)
			drawLine(highlight, androidx.compose.ui.geometry.Offset(w - corner, h), androidx.compose.ui.geometry.Offset(w, h), strokeWidth)
			drawLine(highlight, androidx.compose.ui.geometry.Offset(w, h - corner), androidx.compose.ui.geometry.Offset(w, h), strokeWidth)
		}
	}
}
