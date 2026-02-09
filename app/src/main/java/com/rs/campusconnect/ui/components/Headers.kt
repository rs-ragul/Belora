package com.rs.campusconnect.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rs.campusconnect.ui.theme.LocalSpacing

@Composable
fun BeloraPageHeader(
	title: String,
	subtitle: String? = null,
	onBack: (() -> Unit)? = null,
	trailing: (@Composable (() -> Unit))? = null
) {
	val spacing = LocalSpacing.current
	Column(
		modifier = Modifier
			.statusBarsPadding()
			.padding(top = spacing.xs),
		verticalArrangement = Arrangement.spacedBy(spacing.sm)
	) {
		Row(
			modifier = Modifier.fillMaxWidth(),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.SpaceBetween
		) {
			if (onBack != null) {
				IconButton(onClick = onBack) {
					Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
				}
			} else {
				Spacer(modifier = Modifier.size(48.dp))
			}

			Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
				Surface(
					shape = MaterialTheme.shapes.extraLarge,
					color = MaterialTheme.colorScheme.surface,
					tonalElevation = 3.dp
				) {
					Column(
						modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
						horizontalAlignment = Alignment.CenterHorizontally
					) {
						Text(text = title, style = MaterialTheme.typography.headlineSmall)
						if (!subtitle.isNullOrBlank()) {
							Text(
								text = subtitle,
								style = MaterialTheme.typography.bodyMedium,
								color = MaterialTheme.colorScheme.onSurfaceVariant
							)
						}
					}
				}
			}

			if (trailing != null) {
				trailing()
			} else {
				Spacer(modifier = Modifier.size(48.dp))
			}
		}
	}
}
