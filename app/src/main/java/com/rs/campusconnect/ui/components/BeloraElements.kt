package com.rs.campusconnect.ui.components

import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bumptech.glide.Glide
import com.google.firebase.Timestamp
import com.rs.campusconnect.ui.theme.LocalSpacing
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun BeloraStatusChip(
	label: String,
	backgroundColor: Color,
	contentColor: Color,
	modifier: Modifier = Modifier
) {
	val spacing = LocalSpacing.current
	Surface(
		color = backgroundColor,
		shape = RoundedCornerShape(20.dp),
		modifier = modifier
	) {
		Text(
			text = label,
			style = MaterialTheme.typography.labelSmall,
			color = contentColor,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs)
		)
	}
}

@Composable
fun BeloraAvatar(
	name: String,
	modifier: Modifier = Modifier,
	backgroundColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
	contentColor: Color = MaterialTheme.colorScheme.primary
) {
	val initial = name.trim().firstOrNull()?.uppercase() ?: "?"
	Surface(
		modifier = modifier,
		shape = CircleShape,
		color = backgroundColor
	) {
		Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
			Text(
				text = initial,
				style = MaterialTheme.typography.titleMedium,
				color = contentColor
			)
		}
	}
}

@Composable
fun BeloraPostImage(
	imageUrl: String?,
	modifier: Modifier = Modifier,
	height: Dp = 180.dp,
	cornerRadius: Dp = 20.dp,
	scaleType: ImageView.ScaleType = ImageView.ScaleType.CENTER_CROP
) {
	val shape = RoundedCornerShape(cornerRadius)
	Box(
		modifier = modifier
			.fillMaxWidth()
			.height(height)
			.clip(shape)
			.background(MaterialTheme.colorScheme.surfaceVariant),
		contentAlignment = Alignment.Center
	) {
		if (!imageUrl.isNullOrBlank()) {
			AndroidView(
				modifier = Modifier.fillMaxSize(),
				factory = { ctx ->
					ImageView(ctx).apply { this.scaleType = scaleType }
				},
				update = { imageView ->
					imageView.scaleType = scaleType
					Glide.with(imageView).load(imageUrl).into(imageView)
				}
			)
		} else {
			Icon(
				imageVector = Icons.Filled.Image,
				contentDescription = "Image placeholder",
				tint = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.size(42.dp)
			)
		}
	}
}

@Composable
fun BeloraPostThumbnail(
	imageUrl: String?,
	modifier: Modifier = Modifier,
	size: Dp = 92.dp,
	cornerRadius: Dp = 16.dp
) {
	val shape = RoundedCornerShape(cornerRadius)
	Box(
		modifier = modifier
			.size(size)
			.clip(shape)
			.background(MaterialTheme.colorScheme.surfaceVariant),
		contentAlignment = Alignment.Center
	) {
		if (!imageUrl.isNullOrBlank()) {
			AndroidView(
				modifier = Modifier.fillMaxSize(),
				factory = { ctx ->
					ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
				},
				update = { imageView ->
					Glide.with(imageView).load(imageUrl).into(imageView)
				}
			)
		} else {
			Icon(
				imageVector = Icons.Filled.Image,
				contentDescription = "Image placeholder",
				tint = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.size(32.dp)
			)
		}
	}
}

fun formatTimestampShort(timestamp: Timestamp?): String {
	if (timestamp == null) return "Just now"
	val now = System.currentTimeMillis()
	val diff = now - timestamp.toDate().time
	if (diff <= 0L) return "Just now"

	val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
	val hours = TimeUnit.MILLISECONDS.toHours(diff)
	val days = TimeUnit.MILLISECONDS.toDays(diff)

	return when {
		minutes < 1 -> "Just now"
		minutes < 60 -> "${minutes}m ago"
		hours < 24 -> "${hours}h ago"
		days < 7 -> "${days}d ago"
		else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(timestamp.toDate())
	}
}
