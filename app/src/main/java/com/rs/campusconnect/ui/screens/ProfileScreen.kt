package com.rs.campusconnect.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraFeedback
import com.rs.campusconnect.ui.components.BeloraPrimaryButton
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.theme.LocalSpacing
import com.rs.campusconnect.viewmodels.ProfileData
import com.rs.campusconnect.viewmodels.ProfileViewModel
import com.rs.campusconnect.viewmodels.ViewModelFactory

@Composable
fun ProfileScreen(
	onBack: () -> Unit,
	onNavigateToScanner: () -> Unit,
	viewModel: ProfileViewModel = viewModel(factory = ViewModelFactory())
) {
	val spacing = LocalSpacing.current
	var profile by remember { mutableStateOf<ProfileData?>(null) }
	var isLoading by remember { mutableStateOf(true) }
	var downloadSuccess by remember { mutableStateOf(false) }

	LaunchedEffect(Unit) {
		viewModel.loadUserProfile {
			profile = it
			isLoading = false
		}
	}

	BeloraBackground {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(horizontal = spacing.xl, vertical = spacing.section),
			verticalArrangement = Arrangement.spacedBy(spacing.lg)
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.SpaceBetween
			) {
				IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
				Text(text = "Profile QR", style = MaterialTheme.typography.titleLarge)
				IconButton(onClick = onNavigateToScanner) { Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan") }
			}

			AnimatedVisibility(
				visible = downloadSuccess,
				enter = fadeIn() + scaleIn(),
				exit = fadeOut() + scaleOut()
			) {
				BeloraFeedback(message = "QR saved to device", type = FeedbackType.Success)
			}

			BeloraCard(
				modifier = Modifier.fillMaxWidth()
			) {
				Box(
					modifier = Modifier
						.fillMaxWidth()
						.height(280.dp)
						.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), shape = RoundedCornerShape(24.dp))
						.padding(spacing.lg),
					contentAlignment = Alignment.Center
				) {
					QRPlaceholder(glowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
				}
			}

			Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
				Text(text = profile?.fullName ?: if (isLoading) "Loading..." else "Belora member", style = MaterialTheme.typography.headlineSmall)
				Text(text = profile?.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
				Text(
					text = "Show this QR to quickly share your contact for lost and found items.",
					style = MaterialTheme.typography.bodyMedium
				)
			}

			BeloraPrimaryButton(
				label = "Download QR",
				leadingIcon = { Icon(Icons.Filled.SaveAlt, contentDescription = null, tint = Color.White) },
				onClick = {
					profile?.let {
						viewModel.downloadQRCode(it.userId, onSuccess = {
							downloadSuccess = true
						}, onError = { downloadSuccess = false })
					}
				}
			)
		}
	}
}

@Composable
private fun QRPlaceholder(glowColor: Color) {
	val spacing = LocalSpacing.current
	val primaryColor = MaterialTheme.colorScheme.primary
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.height(220.dp)
			.background(glowColor.copy(alpha = 0.12f), shape = RoundedCornerShape(24.dp))
			.padding(spacing.lg),
		contentAlignment = Alignment.Center
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth(0.72f)
				.aspectRatio(1f)
				.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
				.border(2.dp, primaryColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
		) {
			Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
				val step = size.width / 6f
				for (i in 0..5) {
					drawLine(
						color = primaryColor.copy(alpha = 0.35f),
						start = androidx.compose.ui.geometry.Offset(x = i * step, y = 0f),
						end = androidx.compose.ui.geometry.Offset(x = i * step, y = size.height),
						strokeWidth = 2.dp.toPx()
					)
					drawLine(
						color = primaryColor.copy(alpha = 0.35f),
						start = androidx.compose.ui.geometry.Offset(x = 0f, y = i * step),
						end = androidx.compose.ui.geometry.Offset(x = size.width, y = i * step),
						strokeWidth = 2.dp.toPx()
					)
				}
				drawRoundRect(
					color = primaryColor,
					style = Stroke(width = 4.dp.toPx()),
					cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx())
				)
			}
		}
	}
}
