package com.rs.campusconnect.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rs.campusconnect.ui.theme.LocalSpacing

enum class FeedbackType { Success, Error, Warning, Info }

data class BeloraBannerMessage(
	val text: String,
	val type: FeedbackType = FeedbackType.Info
)

@Composable
fun BeloraBannerHost(
	banner: BeloraBannerMessage?,
	modifier: Modifier = Modifier
) {
	AnimatedVisibility(
		visible = banner != null,
		enter = fadeIn() + expandVertically(),
		exit = fadeOut() + shrinkVertically()
	) {
		banner?.let {
			BeloraFeedback(
				message = it.text,
				type = it.type,
				modifier = modifier
			)
		}
	}
}

@Composable
fun BeloraFeedback(
	message: String,
	modifier: Modifier = Modifier,
	type: FeedbackType = FeedbackType.Info,
	visible: Boolean = true
) {
	val spacing = LocalSpacing.current
	val (bg, content, icon) = when (type) {
		FeedbackType.Success -> Triple(
			MaterialTheme.colorScheme.secondaryContainer,
			MaterialTheme.colorScheme.onSecondaryContainer,
			Icons.Filled.CheckCircle
		)
		FeedbackType.Error -> Triple(
			MaterialTheme.colorScheme.errorContainer,
			MaterialTheme.colorScheme.onErrorContainer,
			Icons.Filled.Error
		)
		FeedbackType.Warning -> Triple(
			MaterialTheme.colorScheme.tertiaryContainer,
			MaterialTheme.colorScheme.onTertiaryContainer,
			Icons.Filled.Warning
		)
		FeedbackType.Info -> Triple(
			MaterialTheme.colorScheme.primaryContainer,
			MaterialTheme.colorScheme.onPrimaryContainer,
			Icons.Filled.Info
		)
	}

	AnimatedVisibility(
		visible = visible,
		enter = fadeIn() + expandVertically(),
		exit = fadeOut() + shrinkVertically()
	) {
		val shape = MaterialTheme.shapes.large
		val shadowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
		val spotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
		Surface(
			modifier = modifier
				.fillMaxWidth()
				.shadow(6.dp, shape = shape, ambientColor = shadowColor, spotColor = spotColor, clip = false),
			color = bg,
			contentColor = content,
			shape = shape
		) {
			Row(
				modifier = Modifier.padding(spacing.lg),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.Start
			) {
				Icon(imageVector = icon, contentDescription = null)
				Spacer(modifier = Modifier.width(spacing.sm))
				Text(
					text = message,
					style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
				)
			}
		}
	}
}
