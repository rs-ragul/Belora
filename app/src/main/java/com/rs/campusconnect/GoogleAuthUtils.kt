package com.rs.campusconnect

import android.content.Context

fun resolveGoogleWebClientId(context: Context): String {
	val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
	return if (id != 0) context.getString(id).trim() else ""
}
