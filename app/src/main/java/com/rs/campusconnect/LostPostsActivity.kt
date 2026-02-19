package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraCardSkeleton
import com.rs.campusconnect.ui.components.BeloraFeedback
import com.rs.campusconnect.ui.components.BeloraPostImage
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraStatusChip
import com.rs.campusconnect.ui.components.BeloraTextField
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.components.formatTimestampShort
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

class LostPostsActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContent {
			BeloraTheme {
				LostPostsScreen(onBack = { finish() })
			}
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LostPostsScreen(onBack: () -> Unit) {
	val spacing = LocalSpacing.current
	val context = LocalContext.current

	var allPosts by remember { mutableStateOf<List<Post>>(emptyList()) }
	var search by remember { mutableStateOf("") }
	var location by remember { mutableStateOf("") }
	var sort by remember { mutableStateOf("Recent") }
	var categoryFilter by remember { mutableStateOf("All") }
	var loading by remember { mutableStateOf(true) }
	var error by remember { mutableStateOf<String?>(null) }
	val categories = listOf("All", "Electronics", "Accessories", "Clothing", "Books", "ID / Wallet", "Keys", "Other")

	val filteredPosts by remember(allPosts, search, location, sort, categoryFilter) {
		derivedStateOf {
			val query = search.trim()
			val loc = location.trim()
			val result = allPosts.filter {
				val category = if (it.category.isBlank()) "Other" else it.category
				(query.isEmpty() || it.title.contains(query, true) || it.description.contains(query, true)) &&
					(loc.isEmpty() || it.location.contains(loc, true)) &&
					(categoryFilter == "All" || category.equals(categoryFilter, true))
			}
			if (sort == "Oldest") result.sortedBy { it.timestamp?.seconds ?: 0 }
			else result.sortedByDescending { it.timestamp?.seconds ?: 0 }
		}
	}

	suspend fun loadPosts(showLoading: Boolean) {
		try {
			if (showLoading) loading = true
			val snapshot = FirebaseFirestore.getInstance()
				.collection("posts")
				.whereEqualTo("type", "lost")
				.whereEqualTo("resolved", false)
				.orderBy("timestamp", Query.Direction.DESCENDING)
				.get()
				.await()

			allPosts = snapshot.documents.mapNotNull { doc ->
				doc.toObject<Post>()?.copy(id = doc.id)
			}
			error = null
		} catch (e: Exception) {
			Log.e("LostPostsActivity", "Error loading posts", e)
			error = e.message ?: "Failed to load posts"
		} finally {
			loading = false
		}
	}

	val pullState = rememberPullToRefreshState()

	LaunchedEffect(Unit) {
		loadPosts(showLoading = true)
	}

	LaunchedEffect(pullState.isRefreshing) {
		if (pullState.isRefreshing) {
			loadPosts(showLoading = false)
			delay(600)
			pullState.endRefresh()
		}
	}

	BeloraBackground {
		Box(
			modifier = Modifier
				.fillMaxSize()
				.nestedScroll(pullState.nestedScrollConnection)
		) {
			LazyColumn(
				modifier = Modifier.fillMaxSize(),
				contentPadding = androidx.compose.foundation.layout.PaddingValues(
					horizontal = spacing.xl,
					vertical = spacing.section
				),
				verticalArrangement = Arrangement.spacedBy(spacing.lg)
			) {
				item {
					BeloraPageHeader(
						title = "Lost items",
						subtitle = "Browse active reports from the community.",
						onBack = onBack
					)
				}

				item {
					BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
						Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
							BeloraTextField(
								value = search,
								onValueChange = { search = it },
								label = "Search",
								placeholder = "Wallet, keys, headphones",
								leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
							)
							BeloraTextField(
								value = location,
								onValueChange = { location = it },
								label = "Location",
								placeholder = "Library, cafeteria",
								leadingIcon = { Icon(Icons.Filled.Place, contentDescription = null) }
							)

							Row(
								modifier = Modifier.fillMaxWidth(),
								horizontalArrangement = Arrangement.spacedBy(spacing.sm)
							) {
								SortChip(label = "Recent", selected = sort == "Recent") { sort = "Recent" }
								SortChip(label = "Oldest", selected = sort == "Oldest") { sort = "Oldest" }
							}

							Row(
								modifier = Modifier
									.fillMaxWidth()
									.horizontalScroll(rememberScrollState()),
								horizontalArrangement = Arrangement.spacedBy(spacing.sm)
							) {
								categories.forEach { category ->
									SortChip(
										label = category,
										selected = categoryFilter == category
									) { categoryFilter = category }
								}
							}
						}
					}
				}

				if (loading) {
					items(4) {
						BeloraCardSkeleton(modifier = Modifier.fillMaxWidth())
					}
				} else if (error != null) {
					item {
						BeloraFeedback(message = error ?: "Something went wrong", type = FeedbackType.Error)
					}
				} else if (filteredPosts.isEmpty()) {
					item {
						BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
							Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
								Text(
									text = "No active lost items",
									style = MaterialTheme.typography.titleMedium
								)
								Text(
									text = "Check back soon or post your own report to reach the community.",
									style = MaterialTheme.typography.bodyMedium,
									color = MaterialTheme.colorScheme.onSurfaceVariant
								)
							}
						}
					}
				} else {
					items(filteredPosts, key = { it.id }) { post ->
						LostPostCard(
							post = post,
							onOpenDetails = {
								val intent = Intent(context, PostDetailsActivity::class.java)
								intent.putExtra("postId", post.id)
								context.startActivity(intent)
							}
						)
					}
				}

				item { Spacer(modifier = Modifier.height(80.dp)) }
			}

			PullToRefreshContainer(
				state = pullState,
				modifier = Modifier.align(Alignment.TopCenter)
			)
		}
	}
}

@Composable
private fun SortChip(label: String, selected: Boolean, onSelect: () -> Unit) {
	val container = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
	val content = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
	BeloraStatusChip(
		label = label,
		backgroundColor = container,
		contentColor = content,
		modifier = Modifier.clickable { onSelect() }
	)
}

@Composable
private fun LostPostCard(
	post: Post,
	onOpenDetails: () -> Unit
) {
	val spacing = LocalSpacing.current
	val context = LocalContext.current
	val colors = MaterialTheme.colorScheme
	val statusLabel = if (post.resolved) "Resolved" else "Active"
	val statusBg = if (post.resolved) colors.secondaryContainer else colors.surfaceVariant
	val statusContent = if (post.resolved) colors.onSecondaryContainer else colors.onSurfaceVariant
	val categoryLabel = if (post.category.isBlank()) "Other" else post.category

	BeloraCard(onClick = onOpenDetails, modifier = Modifier.fillMaxWidth()) {
		Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
			BeloraPostImage(imageUrl = post.imageUrl, height = 168.dp, cornerRadius = 18.dp)

			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.SpaceBetween,
				verticalAlignment = Alignment.Top
			) {
				Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
					Text(
						text = post.title,
						style = MaterialTheme.typography.titleLarge,
						color = colors.onSurface,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis
					)
					Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
						Icon(
							imageVector = Icons.Filled.Place,
							contentDescription = null,
							tint = colors.onSurfaceVariant
						)
						Text(
							text = post.location,
							style = MaterialTheme.typography.bodySmall,
							color = colors.onSurfaceVariant,
							maxLines = 1,
							overflow = TextOverflow.Ellipsis
						)
					}
					Text(
						text = formatTimestampShort(post.timestamp),
						style = MaterialTheme.typography.labelSmall,
						color = colors.onSurfaceVariant
					)
				}

				Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
					BeloraStatusChip(label = statusLabel, backgroundColor = statusBg, contentColor = statusContent)
					BeloraStatusChip(
						label = "Lost",
						backgroundColor = colors.primaryContainer,
						contentColor = colors.onPrimaryContainer
					)
					BeloraStatusChip(
						label = categoryLabel,
						backgroundColor = colors.surfaceVariant,
						contentColor = colors.onSurfaceVariant
					)
				}
			}

			if (post.description.isNotBlank()) {
				Text(
					text = post.description,
					style = MaterialTheme.typography.bodyMedium,
					color = colors.onSurfaceVariant,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis
				)
			}

			Text(
				text = "Reported by @${post.username}",
				style = MaterialTheme.typography.labelMedium,
				color = colors.primary,
				modifier = Modifier.clickable(enabled = post.userId.isNotBlank()) {
					val intent = Intent(context, UserProfileActivity::class.java)
					intent.putExtra("userId", post.userId)
					context.startActivity(intent)
				}
			)
		}
	}
}

