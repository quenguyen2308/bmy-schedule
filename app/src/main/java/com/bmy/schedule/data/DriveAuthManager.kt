package com.bmy.schedule.data

import android.app.PendingIntent
import android.content.Context
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import com.google.api.client.http.HttpRequestInitializer
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import java.util.concurrent.TimeUnit

sealed interface DriveAuthState {
    data class Authorized(val accessToken: String, val accountEmail: String?) : DriveAuthState
    data class NeedsResolution(val pendingIntent: PendingIntent) : DriveAuthState
    data class Error(val message: String) : DriveAuthState
}

class DriveAuthManager(private val context: Context) {

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    var cachedEmail: String? = null
        private set

    private val authRequest: AuthorizationRequest = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(DriveScopes.DRIVE_APPDATA)))
        .build()

    fun setSession(accessToken: String, email: String?) {
        cachedToken = accessToken
        if (!email.isNullOrBlank()) {
            cachedEmail = email
        }
    }

    fun clearSession() {
        cachedToken = null
        cachedEmail = null
    }

    fun authorizeBlocking(silentOnly: Boolean = true): DriveAuthState {
        cachedToken?.let { token ->
            return DriveAuthState.Authorized(token, cachedEmail)
        }
        return try {
            val authClient = Identity.getAuthorizationClient(context.applicationContext)
            val result = Tasks.await(authClient.authorize(authRequest), 8, TimeUnit.SECONDS)
            if (result.hasResolution()) {
                val pending = result.pendingIntent
                if (!silentOnly && pending != null) {
                    DriveAuthState.NeedsResolution(pending)
                } else {
                    DriveAuthState.Error("Cần cấp quyền Google Drive.")
                }
            } else {
                val token = result.accessToken
                val account = result.toGoogleSignInAccount()
                val email = account?.email ?: cachedEmail
                if (!token.isNullOrEmpty()) {
                    setSession(token, email)
                    DriveAuthState.Authorized(token, email)
                } else {
                    DriveAuthState.Error("Không nhận được access token từ Google.")
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Drive authorize failed: ${e.message}")
            DriveAuthState.Error(e.localizedMessage ?: "Không thể kết nối Google Drive.")
        }
    }

    fun buildDriveService(accessToken: String): Drive {
        val initializer = HttpRequestInitializer { request ->
            request.headers.authorization = "Bearer $accessToken"
        }
        return Drive.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            initializer
        ).setApplicationName("BMYSchedule").build()
    }

    companion object {
        private const val TAG = "DriveAuthManager"
    }
}
