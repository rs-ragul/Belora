package com.rs.campusconnect

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.rs.campusconnect.ui.screens.HomeScreen
import com.rs.campusconnect.ui.theme.BeloraTheme

class HomeActivity : ComponentActivity() {

	private val scannerLauncher = registerForActivityResult(ScanContract()) { result ->
		val scanned = result.contents ?: return@registerForActivityResult
		handleScannedQr(scanned)
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		val currentUser = FirebaseAuth.getInstance().currentUser
		if (currentUser == null) {
			startActivity(Intent(this, MainActivity::class.java))
			finish()
			return
		}

		val userRef = FirebaseFirestore.getInstance().collection("users").document(currentUser.uid)
		userRef.get(Source.SERVER)
			.addOnSuccessListener { doc ->
				if (ProfileCompletionPolicy.needsSetup(doc)) {
					ProfileRouting.routeToProfileSetup(this)
				} else {
					renderHome()
				}
			}
			.addOnFailureListener {
				userRef.get()
					.addOnSuccessListener { cached ->
						if (ProfileCompletionPolicy.needsSetup(cached)) {
							ProfileRouting.routeToProfileSetup(this)
						} else {
							renderHome()
						}
					}
					.addOnFailureListener {
						ProfileRouting.routeToProfileSetup(this)
					}
			}
	}

	private fun renderHome() {
		val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
		val showTutorial = UserOnboardingPrefs.shouldShowHomeTutorial(this, uid)
		setContent {
			BeloraTheme {
				HomeScreen(
					onNavigateToProfile = { startActivity(Intent(this, ProfileActivity::class.java)) },
					onNavigateToQRScanner = {
						val options = ScanOptions().apply {
							setDesiredBarcodeFormats(ScanOptions.QR_CODE)
							setPrompt("Scan a Belora QR Code")
							setCameraId(0)
							setBeepEnabled(true)
							setBarcodeImageEnabled(true)
						}
						scannerLauncher.launch(options)
					},
					onCreatePost = { startActivity(Intent(this, CreatePostActivity::class.java)) },
					onLostClick = { startActivity(Intent(this, LostPostsActivity::class.java)) },
					onFoundClick = { startActivity(Intent(this, FoundPostsActivity::class.java)) },
					onMyPostsClick = { startActivity(Intent(this, MyPostsActivity::class.java)) },
					onInboxClick = { startActivity(Intent(this, InboxActivity::class.java)) },
					onPostSelected = { postId ->
						val intent = Intent(this, PostDetailsActivity::class.java)
						intent.putExtra("postId", postId)
						startActivity(intent)
					},
					showTutorialInitially = showTutorial,
					onTutorialCompleted = {
						UserOnboardingPrefs.markHomeTutorialShown(this, uid)
					}
				)
			}
		}
	}

	private fun handleScannedQr(rawValue: String) {
		val uri = runCatching { Uri.parse(rawValue) }.getOrNull()
		if (uri == null || !isBeloraQr(uri)) {
			showInvalidQrMessage("This is not a valid Belora QR code.")
			return
		}

		val username = uri.getQueryParameter("user")?.trim().orEmpty()
		if (username.isBlank()) {
			showInvalidQrMessage("Belora QR is missing user details.")
			return
		}

		window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
		val intent = Intent(this, QRRequestActivity::class.java)
		intent.putExtra("username", username)
		startActivity(intent)
	}

	private fun isBeloraQr(uri: Uri): Boolean {
		val host = uri.host?.lowercase().orEmpty()
		val path = uri.path.orEmpty()
		return host == "rscreationstech.vercel.app" && path.startsWith("/apps/belora-lost-and-found")
	}

	private fun showInvalidQrMessage(message: String) {
		Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
	}
}
