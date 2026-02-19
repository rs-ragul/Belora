package com.rs.campusconnect.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import com.journeyapps.barcodescanner.DefaultDecoderFactory
import com.rs.campusconnect.ui.theme.LocalSpacing

@Composable
fun QRScannerScreen(
	onBack: () -> Unit,
	onResult: (String) -> Unit
) {
	val spacing = LocalSpacing.current
	val haptics = LocalHapticFeedback.current
	val context = LocalContext.current
	val lifecycleOwner = LocalLifecycleOwner.current
	var torchOn by remember { mutableStateOf(false) }
	var hasPermission by remember {
		mutableStateOf(
			ContextCompat.checkSelfPermission(
				context,
				Manifest.permission.CAMERA
			) == PackageManager.PERMISSION_GRANTED
		)
	}

	val permissionLauncher = rememberLauncherForActivityResult(
		ActivityResultContracts.RequestPermission()
	) { granted ->
		hasPermission = granted
	}

	LaunchedEffect(Unit) {
		if (!hasPermission) {
			permissionLauncher.launch(Manifest.permission.CAMERA)
		}
	}

	val barcodeView = remember {
		DecoratedBarcodeView(context).apply {
			barcodeView.decoderFactory = DefaultDecoderFactory(listOf(BarcodeFormat.QR_CODE))
			barcodeView.cameraSettings.isAutoFocusEnabled = true
		}
	}

	DisposableEffect(hasPermission) {
		val callback = BarcodeCallback { result: BarcodeResult? ->
			val text = result?.text ?: return@BarcodeCallback
			haptics.performHapticFeedback(HapticFeedbackType.LongPress)
			barcodeView.pause()
			onResult(text)
		}

		if (hasPermission) {
			barcodeView.decodeContinuous(callback)
			barcodeView.resume()
		} else {
			barcodeView.pause()
		}

		val observer = LifecycleEventObserver { _, event ->
			when (event) {
				Lifecycle.Event.ON_RESUME -> if (hasPermission) barcodeView.resume()
				Lifecycle.Event.ON_PAUSE -> barcodeView.pause()
				Lifecycle.Event.ON_DESTROY -> barcodeView.pause()
				else -> Unit
			}
		}
		lifecycleOwner.lifecycle.addObserver(observer)

		onDispose {
			lifecycleOwner.lifecycle.removeObserver(observer)
			barcodeView.pause()
		}
	}

	Box(modifier = Modifier.fillMaxSize()) {
		AndroidView(
			modifier = Modifier.fillMaxSize(),
			factory = {
				barcodeView
			},
			update = { view ->
				if (torchOn) view.setTorchOn() else view.setTorchOff()
			}
		)

		BoxWithConstraints(
			modifier = Modifier
				.fillMaxSize()
				.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
		) {
			val density = LocalDensity.current
			val frameWidth = maxWidth * 0.78f
			val frameHeight = (maxHeight * 0.42f).coerceAtMost(320.dp)
			val frameWidthPx = with(density) { frameWidth.toPx() }
			val frameHeightPx = with(density) { frameHeight.toPx() }
			val left = (with(density) { maxWidth.toPx() } - frameWidthPx) / 2f
			val top = (with(density) { maxHeight.toPx() } - frameHeightPx) / 2f

			Canvas(modifier = Modifier.fillMaxSize()) {
				drawRect(Color.Black.copy(alpha = 0.55f))
				drawRoundRect(
					color = Color.Transparent,
					topLeft = androidx.compose.ui.geometry.Offset(left, top),
					size = androidx.compose.ui.geometry.Size(frameWidthPx, frameHeightPx),
					cornerRadius = androidx.compose.ui.geometry.CornerRadius(30.dp.toPx()),
					blendMode = BlendMode.Clear
				)
			}

			ScannerFrame(
				modifier = Modifier
					.align(Alignment.Center)
					.width(frameWidth)
					.height(frameHeight)
			)
		}

		Column(
			modifier = Modifier
				.fillMaxSize()
				.statusBarsPadding()
				.padding(horizontal = spacing.xl, vertical = spacing.lg)
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.SpaceBetween,
				verticalAlignment = Alignment.CenterVertically
			) {
				Surface(
					shape = MaterialTheme.shapes.large,
					color = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
					border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
				) {
					IconButton(onClick = onBack) {
						Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
					}
				}
				Surface(
					shape = MaterialTheme.shapes.large,
					color = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
					border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
				) {
					IconButton(onClick = { torchOn = !torchOn }) {
						Icon(
							Icons.Filled.FlashOn,
							contentDescription = "Flash",
							tint = if (torchOn) MaterialTheme.colorScheme.primary else Color.White
						)
					}
				}
			}

			if (torchOn) {
				Row(
					modifier = Modifier.fillMaxWidth(),
					horizontalArrangement = Arrangement.End
				) {
					Surface(
						shape = MaterialTheme.shapes.large,
						color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
						border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
					) {
						Text(
							text = "Flash on",
							style = MaterialTheme.typography.labelSmall,
							color = MaterialTheme.colorScheme.primary,
							modifier = Modifier.padding(horizontal = spacing.md, vertical = 4.dp)
						)
					}
				}
			}

			Spacer(modifier = Modifier.height(spacing.lg))

			Column(
				modifier = Modifier.fillMaxWidth(),
				horizontalAlignment = Alignment.CenterHorizontally
			) {
				Surface(
					shape = MaterialTheme.shapes.large,
					color = Color.White.copy(alpha = 0.12f),
					border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
				) {
					Row(
						modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs),
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(spacing.xs)
					) {
						Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = Color.White)
						Text(
							text = "Scan Belora QR",
							style = MaterialTheme.typography.labelLarge,
							color = Color.White
						)
					}
				}
			}

			Spacer(modifier = Modifier.weight(1f))

			Surface(
				modifier = Modifier.fillMaxWidth(),
				shape = MaterialTheme.shapes.extraLarge,
				color = MaterialTheme.colorScheme.surface.copy(alpha = 0.16f),
				border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
			) {
				Column(
					modifier = Modifier.padding(spacing.lg),
					verticalArrangement = Arrangement.spacedBy(spacing.xs)
				) {
					Text(
						text = "Align the QR inside the frame",
						style = MaterialTheme.typography.titleSmall,
						color = Color.White
					)
					Text(
						text = "Only Belora QR codes are supported.",
						style = MaterialTheme.typography.bodySmall,
						color = Color.White.copy(alpha = 0.7f)
					)
				}
			}
		}

		if (!hasPermission) {
			Surface(
				modifier = Modifier
					.align(Alignment.Center)
					.padding(spacing.xl),
				shape = MaterialTheme.shapes.extraLarge,
				color = MaterialTheme.colorScheme.surface
			) {
				Column(
					modifier = Modifier.padding(spacing.lg),
					verticalArrangement = Arrangement.spacedBy(spacing.sm),
					horizontalAlignment = Alignment.CenterHorizontally
				) {
					Text("Camera access needed", style = MaterialTheme.typography.titleMedium)
					Text(
						"Enable camera permission to scan Belora QR codes.",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
					Surface(
						onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
						shape = MaterialTheme.shapes.large,
						color = MaterialTheme.colorScheme.primary
					) {
						Text(
							text = "Allow camera",
							modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.sm),
							style = MaterialTheme.typography.labelLarge,
							color = MaterialTheme.colorScheme.onPrimary
						)
					}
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

	Box(modifier = modifier) {
		Canvas(modifier = Modifier.fillMaxSize()) {
			val strokeWidth = 4.dp.toPx()
			val corner = 26.dp.toPx()
			val w = size.width
			val h = size.height

			val frameStroke = 2.dp.toPx()
			drawRoundRect(
				color = Color.White.copy(alpha = 0.35f),
				style = Stroke(width = frameStroke),
				cornerRadius = androidx.compose.ui.geometry.CornerRadius(30.dp.toPx())
			)

			val lineY = h * linePosition
			drawLine(
				color = Color.White.copy(alpha = 0.75f),
				start = androidx.compose.ui.geometry.Offset(0f, lineY),
				end = androidx.compose.ui.geometry.Offset(w, lineY),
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
