package com.rs.campusconnect

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.rs.campusconnect.ui.screens.QRScannerScreen
import com.rs.campusconnect.ui.theme.BeloraTheme

class QRScannerActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContent {
			BeloraTheme {
				QRScannerScreen(
					onBack = { finish() },
					onResult = { result ->
						setResult(
							Activity.RESULT_OK,
							Intent().putExtra(EXTRA_SCAN_RESULT, result)
						)
						finish()
					}
				)
			}
		}
	}

	companion object {
		const val EXTRA_SCAN_RESULT = "scanResult"
	}
}
