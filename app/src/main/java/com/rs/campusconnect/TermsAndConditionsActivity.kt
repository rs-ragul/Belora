package com.rs.campusconnect

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing

class TermsAndConditionsActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContent {
			BeloraTheme {
				TermsScreen(onBack = { finish() })
			}
		}
	}
}

@Composable
private fun TermsScreen(onBack: () -> Unit) {
	val spacing = LocalSpacing.current
	val context = LocalContext.current

	BeloraBackground {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(horizontal = spacing.xl, vertical = spacing.section)
				.verticalScroll(rememberScrollState()),
			verticalArrangement = Arrangement.spacedBy(spacing.lg)
		) {
			BeloraPageHeader(
				title = "Terms and Conditions",
				subtitle = "Please review before using Belora.",
				onBack = onBack
			)

			BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
				Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
					Section(
						title = "1. Community Safety",
						body = "You agree to use Belora respectfully. Abusive behavior, scams, and impersonation are prohibited."
					)
					Section(
						title = "2. Content Responsibility",
						body = "You are responsible for the accuracy of your posts, chats, and profile details."
					)
					Section(
						title = "3. Privacy",
						body = "Belora limits unnecessary personal exposure. Do not share sensitive personal data in public posts."
					)
					androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
						Text(
							text = "For more details, refer to our ",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
						Text(
							text = "Privacy Policy",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.primary,
							modifier = Modifier.clickable {
								val intent = Intent(
									Intent.ACTION_VIEW,
									Uri.parse("https://rscreationstech.vercel.app/privacy-policy")
								)
								context.startActivity(intent)
							}
						)
						Text(
							text = ".",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
					Section(
						title = "4. Eligibility",
						body = "Belora is intended for users aged 13 and above."
					)
					Section(
						title = "5. Moderation",
						body = "Belora may restrict accounts that violate safety policies, including repeated valid reports."
					)
					Section(
						title = "6. Account Responsibility",
						body = "You are responsible for maintaining the security of your account."
					)
					Section(
						title = "7. Service Availability",
						body = "Belora is provided as-is and may evolve over time. Features and policies can be updated."
					)
				}
			}
		}
	}
}

@Composable
private fun Section(title: String, body: String) {
	Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
		Text(
			text = title,
			style = MaterialTheme.typography.titleMedium
		)
		Text(
			text = body,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
	}
}
