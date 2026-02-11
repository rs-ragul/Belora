package com.rs.campusconnect.viewmodels

import android.app.Application
import android.os.Build
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class AppUpdateInfo(
	val versionCode: Int,
	val versionName: String,
	val downloadUrl: String,
	val forceUpdate: Boolean,
	val changelog: String
)

sealed interface AppUpdateUiState {
	data object Idle : AppUpdateUiState
	data class Available(val info: AppUpdateInfo) : AppUpdateUiState
}

class AppUpdateViewModel(application: Application) : AndroidViewModel(application) {

	private val client = OkHttpClient()
	private var hasChecked = false
	var state by mutableStateOf<AppUpdateUiState>(AppUpdateUiState.Idle)
		private set

	fun checkForUpdates() {
		if (hasChecked) return
		hasChecked = true
		viewModelScope.launch {
			val appContext = getApplication<Application>()
			val packageManager = appContext.packageManager
			val packageName = appContext.packageName
			val packageInfo = packageManager.getPackageInfo(packageName, 0)
			val currentVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
				packageInfo.longVersionCode.toInt()
			} else {
				@Suppress("DEPRECATION")
				packageInfo.versionCode
			}
			Log.d("AppUpdate", "Current versionCode=$currentVersionCode")

			val update = fetchRemoteUpdateInfo() ?: return@launch
			Log.d("AppUpdate", "Server versionCode=${update.versionCode}")

			if (update.versionCode > currentVersionCode) {
				state = AppUpdateUiState.Available(update)
			}
		}
	}

	fun dismiss() {
		state = AppUpdateUiState.Idle
	}

	private suspend fun fetchRemoteUpdateInfo(): AppUpdateInfo? {
		return withContext(Dispatchers.IO) {
			try {
				val request = Request.Builder()
					.url("https://rscreationstech.vercel.app/apps/belora-lost-and-found/version.json")
					.get()
					.build()
				client.newCall(request).execute().use { response ->
					if (!response.isSuccessful) return@withContext null
					val body = response.body?.string().orEmpty()
					if (body.isBlank()) return@withContext null

					val json = JSONObject(body)
					AppUpdateInfo(
						versionCode = json.optInt("versionCode", 0),
						versionName = json.optString("versionName", ""),
						downloadUrl = json.optString("downloadUrl", ""),
						forceUpdate = json.optBoolean("forceUpdate", false),
						changelog = json.optString("changelog", "")
					)
				}
			} catch (e: Exception) {
				Log.w("AppUpdate", "Failed to parse update json", e)
				null
			}
		}
	}
}
