package com.rs.campusconnect.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraCardSkeleton
import com.rs.campusconnect.ui.components.BeloraEmptyState
import com.rs.campusconnect.ui.components.BeloraGradientCard
import com.rs.campusconnect.ui.components.BeloraPostThumbnail
import com.rs.campusconnect.ui.components.BeloraStatusChip
import com.rs.campusconnect.ui.theme.LocalSpacing
import com.rs.campusconnect.viewmodels.AppUpdateInfo
import com.rs.campusconnect.viewmodels.AppUpdateUiState
import com.rs.campusconnect.viewmodels.AppUpdateViewModel
import com.rs.campusconnect.viewmodels.HomeItemData
import com.rs.campusconnect.viewmodels.HomeViewModel
import com.rs.campusconnect.viewmodels.ViewModelFactory
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

private data class HomeTutorialStep(
	val itemIndex: Int,
	val title: String,
	val message: String
)

private val homeTutorialSteps = listOf(
	HomeTutorialStep(
		itemIndex = 0,
		title = "Inbox and profile",
		message = "Use inbox for chat requests and profile for your account settings."
	),
	HomeTutorialStep(
		itemIndex = 1,
		title = "Scan Belora QR",
		message = "Tap this card to scan QR and connect with item owners quickly."
	),
	HomeTutorialStep(
		itemIndex = 3,
		title = "Lost and found lists",
		message = "Browse reported lost and found items from these quick actions."
	),
	HomeTutorialStep(
		itemIndex = 4,
		title = "Create and track",
		message = "Create a new post or manage your own posts from here."
	),
	HomeTutorialStep(
		itemIndex = 6,
		title = "Filter community feed",
		message = "Filter feed by All, Lost, or Found posts."
	)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
	onNavigateToProfile: () -> Unit,
	onNavigateToQRScanner: () -> Unit,
	onCreatePost: () -> Unit,
	onLostClick: () -> Unit = {},
	onFoundClick: () -> Unit = {},
	onMyPostsClick: () -> Unit = {},
	onInboxClick: () -> Unit = {},
	onPostSelected: (String) -> Unit = {},
	showTutorialInitially: Boolean = false,
	onTutorialCompleted: () -> Unit = {},
	viewModel: HomeViewModel = viewModel(factory = ViewModelFactory())
) {
	val spacing = LocalSpacing.current
	val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
	val context = LocalContext.current
	val updateViewModel: AppUpdateViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
	val updateState = updateViewModel.state
	var items by remember { mutableStateOf<List<HomeItemData>>(emptyList()) }
	var isLoading by remember { mutableStateOf(true) }
	var selectedFilter by remember { mutableStateOf("All") }
	var userName by remember { mutableStateOf("there") }
	var unreadChatsCount by remember { mutableIntStateOf(0) }
	var tutorialStep by remember(showTutorialInitially) {
		mutableIntStateOf(if (showTutorialInitially) 0 else -1)
	}
	val tutorialActive = tutorialStep in homeTutorialSteps.indices
	val listState = rememberLazyListState()
	val pullState = rememberPullToRefreshState()
	val pulseTransition = rememberInfiniteTransition(label = "home-tutorial-pulse")
	val tutorialAlpha by pulseTransition.animateFloat(
		initialValue = 0.35f,
		targetValue = 0.9f,
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = 900),
			repeatMode = RepeatMode.Reverse
		),
		label = "home-tutorial-alpha"
	)

	fun completeTutorial() {
		tutorialStep = -1
		onTutorialCompleted()
	}

	LaunchedEffect(Unit) {
		FirebaseAuth.getInstance().currentUser?.let { user ->
			FirebaseFirestore.getInstance().collection("users").document(user.uid).get()
				.addOnSuccessListener { doc ->
					userName = doc.getString("name") ?: "there"
				}
		}
		updateViewModel.checkForUpdates()
		viewModel.loadItems {
			items = it
			isLoading = false
		}
	}

	LaunchedEffect(pullState.isRefreshing) {
		if (pullState.isRefreshing) {
			viewModel.loadItems {
				items = it
				isLoading = false
			}
			delay(600)
			pullState.endRefresh()
		}
	}

	LaunchedEffect(tutorialStep) {
		if (tutorialStep in homeTutorialSteps.indices) {
			listState.animateScrollToItem(homeTutorialSteps[tutorialStep].itemIndex)
		}
	}

	DisposableEffect(Unit) {
		val user = FirebaseAuth.getInstance().currentUser
		if (user == null) {
			onDispose { }
		} else {
			val uid = user.uid
			val db = FirebaseFirestore.getInstance()
			val messageListeners = mutableMapOf<String, ListenerRegistration>()
			val unreadChatIds = mutableSetOf<String>()

			val chatsListener = db.collection("chats")
				.whereArrayContains("participants", uid)
				.addSnapshotListener { snapshot, _ ->
					val chatDocs = snapshot?.documents ?: emptyList()
					val activeChatIds = chatDocs.map { it.id }.toSet()
					val stale = messageListeners.keys.filter { it !in activeChatIds }
					stale.forEach { chatId ->
						messageListeners.remove(chatId)?.remove()
						unreadChatIds.remove(chatId)
					}
					unreadChatsCount = unreadChatIds.size

					chatDocs.forEach { chatDoc ->
						val chatId = chatDoc.id
						if (messageListeners.containsKey(chatId)) return@forEach

						messageListeners[chatId] = db.collection("chats").document(chatId)
							.collection("messages")
							.orderBy("createdAt", Query.Direction.DESCENDING)
							.limit(1)
							.addSnapshotListener { msgSnapshot, _ ->
								val msgDoc = msgSnapshot?.documents?.firstOrNull()
								val senderId = msgDoc?.getString("senderId")
								val readAt = msgDoc?.getTimestamp("readAt")
								val unread = msgDoc != null && senderId != uid && readAt == null
								if (unread) unreadChatIds.add(chatId) else unreadChatIds.remove(chatId)
								unreadChatsCount = unreadChatIds.size
							}
					}
				}

			onDispose {
				chatsListener.remove()
				messageListeners.values.forEach { it.remove() }
				messageListeners.clear()
			}
		}
	}

	BeloraBackground {
		Box(
			modifier = Modifier
				.fillMaxSize()
				.nestedScroll(pullState.nestedScrollConnection)
		) {
			LazyColumn(
				modifier = Modifier
					.fillMaxSize()
					.statusBarsPadding(),
				state = listState,
				contentPadding = androidx.compose.foundation.layout.PaddingValues(
					horizontal = spacing.xl,
					vertical = spacing.lg
				),
				verticalArrangement = Arrangement.spacedBy(spacing.lg)
			) {
				item {
					Row(
						modifier = Modifier
							.fillMaxWidth()
							.padding(top = if (isLight) spacing.sm else 0.dp)
							.then(
								if (tutorialStep == 0) {
									Modifier.border(
										BorderStroke(
											2.dp,
											MaterialTheme.colorScheme.primary.copy(alpha = tutorialAlpha)
										),
										MaterialTheme.shapes.large
									)
								} else {
									Modifier
								}
							),
						horizontalArrangement = Arrangement.spacedBy(spacing.md),
						verticalAlignment = Alignment.CenterVertically
					) {
						Column(modifier = Modifier.weight(1f)) {
							Text(
								text = "Belora",
								style = MaterialTheme.typography.headlineLarge,
								color = MaterialTheme.colorScheme.onBackground,
								maxLines = 1,
								overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
							)
							Text(
								text = "Good to see you, $userName",
								style = MaterialTheme.typography.bodyMedium,
								color = MaterialTheme.colorScheme.onSurfaceVariant,
								maxLines = 1,
								overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
							)
						}
						Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
							HomeTopAction(
								icon = Icons.Filled.Email,
								onClick = onInboxClick,
								badgeCount = unreadChatsCount
							)
							HomeTopAction(icon = Icons.Filled.AccountCircle, onClick = onNavigateToProfile)
						}
					}
				}

				item {
					BeloraGradientCard(
						modifier = Modifier
							.fillMaxWidth()
							.then(
								if (tutorialStep == 1) {
									Modifier.border(
										BorderStroke(
											2.dp,
											Color.White.copy(alpha = tutorialAlpha)
										),
										MaterialTheme.shapes.large
									)
								} else {
									Modifier
								}
							)
					) {
							Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
								Text(
									text = "Scan a Belora QR",
									style = MaterialTheme.typography.titleLarge,
									color = Color.White
								)
								Text(
									text = "Instantly connect with verified owners.",
									style = MaterialTheme.typography.bodyMedium,
									color = Color.White.copy(alpha = 0.9f)
								)
								Spacer(modifier = Modifier.height(spacing.sm))
								Surface(
									shape = MaterialTheme.shapes.large,
									color = Color.White.copy(alpha = 0.18f),
									onClick = onNavigateToQRScanner
								) {
									Row(
										modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.sm),
										horizontalArrangement = Arrangement.spacedBy(spacing.sm),
										verticalAlignment = Alignment.CenterVertically
									) {
										Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = Color.White)
										Text(
											text = "Open scanner",
											style = MaterialTheme.typography.labelLarge,
											color = Color.White
										)
									}
								}
							}
					}
				}

				item {
					Text(
						text = "Quick actions",
						style = MaterialTheme.typography.titleMedium,
						color = MaterialTheme.colorScheme.onBackground
					)
				}

				item {
					Row(
						modifier = Modifier.fillMaxWidth(),
						horizontalArrangement = Arrangement.spacedBy(spacing.md)
					) {
						ActionTile(
							modifier = Modifier.weight(1f),
							icon = Icons.Filled.Search,
							title = "Lost Items",
							subtitle = "See lost reports",
							onClick = onLostClick,
							highlighted = tutorialStep == 2,
							highlightAlpha = tutorialAlpha
						)
						ActionTile(
							modifier = Modifier.weight(1f),
							icon = Icons.Filled.CheckCircle,
							title = "Found Items",
							subtitle = "See found reports",
							onClick = onFoundClick,
							highlighted = tutorialStep == 2,
							highlightAlpha = tutorialAlpha
						)
					}
				}

				item {
					Row(
						modifier = Modifier.fillMaxWidth(),
						horizontalArrangement = Arrangement.spacedBy(spacing.md)
					) {
						ActionTile(
							modifier = Modifier.weight(1f),
							icon = Icons.Filled.Add,
							title = "Create post",
							subtitle = "Share details",
							onClick = onCreatePost,
							highlighted = tutorialStep == 3,
							highlightAlpha = tutorialAlpha
						)
						ActionTile(
							modifier = Modifier.weight(1f),
							icon = Icons.Filled.List,
							title = "My posts",
							subtitle = "Track updates",
							onClick = onMyPostsClick,
							highlighted = tutorialStep == 3,
							highlightAlpha = tutorialAlpha
						)
					}
				}

				item {
					Text(
						text = "Community feed",
						style = MaterialTheme.typography.titleMedium,
						color = MaterialTheme.colorScheme.onBackground
					)
				}

				item {
					FilterTabs(
						selected = selectedFilter,
						onSelected = { selectedFilter = it },
						highlighted = tutorialStep == 4,
						highlightAlpha = tutorialAlpha
					)
				}

				if (isLoading) {
					items(3) {
						BeloraCardSkeleton(modifier = Modifier.fillMaxWidth())
					}
				} else {
					val filtered = items.filter {
						when (selectedFilter) {
							"Lost" -> it.isLost
							"Found" -> !it.isLost
							else -> true
						}
					}
					if (filtered.isEmpty()) {
						item {
							BeloraEmptyState(
								icon = Icons.Filled.Search,
								title = "No matching posts",
								message = "Try a different filter or create a new post."
							)
						}
					} else {
						items(filtered) { item ->
							HomeCard(item = item, onClick = { onPostSelected(item.id) })
						}
					}
				}

				item { Spacer(modifier = Modifier.height(80.dp)) }
			}

			PullToRefreshContainer(
				state = pullState,
				modifier = Modifier.align(Alignment.TopCenter)
			)

			if (tutorialActive) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.background(Color.Black.copy(alpha = 0.16f))
						.clickable(
							indication = null,
							interactionSource = remember { MutableInteractionSource() }
						) { }
				)
				val step = homeTutorialSteps[tutorialStep]
				Surface(
					modifier = Modifier
						.align(Alignment.BottomCenter)
						.padding(horizontal = spacing.xl, vertical = spacing.xl),
					shape = MaterialTheme.shapes.extraLarge,
					tonalElevation = 8.dp,
					shadowElevation = 8.dp
				) {
					Column(
						modifier = Modifier.padding(spacing.lg),
						verticalArrangement = Arrangement.spacedBy(spacing.sm)
					) {
						Text(
							text = "Quick tour ${tutorialStep + 1}/${homeTutorialSteps.size}",
							style = MaterialTheme.typography.labelLarge,
							color = MaterialTheme.colorScheme.primary
						)
						Text(
							text = step.title,
							style = MaterialTheme.typography.titleLarge,
							fontWeight = FontWeight.SemiBold,
							color = MaterialTheme.colorScheme.onSurface
						)
						Text(
							text = step.message,
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
						Row(
							modifier = Modifier.fillMaxWidth(),
							horizontalArrangement = Arrangement.SpaceBetween,
							verticalAlignment = Alignment.CenterVertically
						) {
							TextButton(onClick = { completeTutorial() }) {
								Text("Skip")
							}
							Button(
								onClick = {
									if (tutorialStep == homeTutorialSteps.lastIndex) {
										completeTutorial()
									} else {
										tutorialStep += 1
									}
								}
							) {
								Text(if (tutorialStep == homeTutorialSteps.lastIndex) "Finish" else "Next")
							}
						}
					}
				}
			}

		}
	}

	if (updateState is AppUpdateUiState.Available) {
		AppUpdateDialog(
			info = updateState.info,
			onUpdate = {
				val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateState.info.downloadUrl))
				context.startActivity(intent)
			},
			onLater = { updateViewModel.dismiss() }
		)
	}
}

@Composable
private fun FilterTabs(
	selected: String,
	onSelected: (String) -> Unit,
	highlighted: Boolean = false,
	highlightAlpha: Float = 0f
) {
	val spacing = LocalSpacing.current
	val filters = listOf("All", "Lost", "Found")
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.then(
				if (highlighted) {
					Modifier.border(
						BorderStroke(
							2.dp,
							MaterialTheme.colorScheme.primary.copy(alpha = highlightAlpha)
						),
						MaterialTheme.shapes.large
					)
				} else {
					Modifier
				}
			),
		horizontalArrangement = Arrangement.spacedBy(spacing.sm)
	) {
		filters.forEach { filter ->
			val isSelected = filter == selected
			Surface(
				shape = MaterialTheme.shapes.large,
				color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
				onClick = { onSelected(filter) }
			) {
				Text(
					text = filter,
					style = MaterialTheme.typography.labelLarge,
					color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.sm)
				)
			}
		}
	}
}

@Composable
private fun ActionTile(
	modifier: Modifier = Modifier,
	icon: androidx.compose.ui.graphics.vector.ImageVector,
	title: String,
	subtitle: String,
	onClick: () -> Unit,
	highlighted: Boolean = false,
	highlightAlpha: Float = 0f
) {
	val spacing = LocalSpacing.current
	BeloraCard(
		modifier = modifier
			.heightIn(min = 72.dp)
			.then(
				if (highlighted) {
					Modifier.border(
						BorderStroke(
							2.dp,
							MaterialTheme.colorScheme.primary.copy(alpha = highlightAlpha)
						),
						MaterialTheme.shapes.large
					)
				} else {
					Modifier
				}
			),
		onClick = onClick
	) {
		Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.CenterVertically) {
			Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
			Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(text = title, style = MaterialTheme.typography.titleSmall)
				Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}
	}
}

@Composable
private fun HomeTopAction(
	icon: androidx.compose.ui.graphics.vector.ImageVector,
	onClick: () -> Unit,
	badgeCount: Int = 0
) {
	Surface(
		onClick = onClick,
		shape = MaterialTheme.shapes.large,
		color = MaterialTheme.colorScheme.surface,
		tonalElevation = 3.dp,
		border = androidx.compose.foundation.BorderStroke(
			1.dp,
			MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
		)
	) {
		Box(
			modifier = Modifier.size(48.dp),
			contentAlignment = Alignment.Center
		) {
			Icon(
				imageVector = icon,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.primary
			)
			if (badgeCount > 0) {
				Surface(
					shape = CircleShape,
					color = MaterialTheme.colorScheme.error,
					modifier = Modifier
						.align(Alignment.TopEnd)
						.size(18.dp)
				) {
					Box(contentAlignment = Alignment.Center) {
						Text(
							text = if (badgeCount > 9) "9+" else badgeCount.toString(),
							style = MaterialTheme.typography.labelSmall,
							color = MaterialTheme.colorScheme.onError
						)
					}
				}
			}
		}
	}
}

@Composable
private fun HomeCard(item: HomeItemData, onClick: () -> Unit) {
	val spacing = LocalSpacing.current
	val colors = MaterialTheme.colorScheme
	val isDark = colors.background.luminance() < 0.5f
	val containerColor = if (isDark) colors.primary.copy(alpha = 0.18f) else null
	val statusBg = if (item.isLost) colors.primaryContainer else colors.secondaryContainer
	val statusContent = if (item.isLost) colors.onPrimaryContainer else colors.onSecondaryContainer
	BeloraCard(
		modifier = Modifier.fillMaxWidth(),
		tonal = !isDark,
		containerColor = containerColor,
		onClick = onClick
	) {
		Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.CenterVertically) {
			BeloraPostThumbnail(imageUrl = item.imageUrl)

			Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
				Row(
					horizontalArrangement = Arrangement.spacedBy(spacing.xs),
					verticalAlignment = Alignment.CenterVertically
				) {
					BeloraStatusChip(
						label = if (item.isLost) "Lost" else "Found",
						backgroundColor = statusBg,
						contentColor = statusContent
					)
					Text(
						text = formatTimeAgoMillis(item.createdAt),
						style = MaterialTheme.typography.labelSmall,
						color = colors.onSurfaceVariant
					)
				}

				Text(
					text = item.title,
					style = MaterialTheme.typography.titleMedium,
					color = colors.onSurface,
					maxLines = 1
				)
				Text(
					text = item.location,
					style = MaterialTheme.typography.bodySmall,
					color = colors.onSurfaceVariant,
					maxLines = 1
				)
				if (item.postedBy.isNotBlank()) {
					Text(
						text = "by @${item.postedBy}",
						style = MaterialTheme.typography.labelSmall,
						color = colors.onSurfaceVariant,
						maxLines = 1
					)
				}
			}
		}
	}
}

private fun formatTimeAgoMillis(timeMillis: Long): String {
	if (timeMillis <= 0L) return "just now"
	val diff = System.currentTimeMillis() - timeMillis
	if (diff <= 0L) return "just now"
	val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
	val hours = TimeUnit.MILLISECONDS.toHours(diff)
	val days = TimeUnit.MILLISECONDS.toDays(diff)
	return when {
		minutes < 1 -> "just now"
		minutes < 60 -> "${minutes}m ago"
		hours < 24 -> "${hours}h ago"
		days < 7 -> "${days}d ago"
		else -> "${days}d ago"
	}
}

@Composable
private fun AppUpdateDialog(
	info: AppUpdateInfo,
	onUpdate: () -> Unit,
	onLater: () -> Unit
) {
	val changelog = info.changelog.trim()
	AlertDialog(
		onDismissRequest = {
			if (!info.forceUpdate) onLater()
		},
		title = { Text("Update available") },
		text = {
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				Text(
					text = "Version ${info.versionName}",
					style = MaterialTheme.typography.titleSmall
				)
				if (changelog.isNotBlank()) {
					Text(
						text = changelog,
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}
		},
		confirmButton = {
			Button(onClick = onUpdate) {
				Text(if (info.forceUpdate) "Update Now" else "Update")
			}
		},
		dismissButton = if (info.forceUpdate) {
			null
		} else {
			{
				TextButton(onClick = onLater) {
					Text("Later")
				}
			}
		}
	)
}
