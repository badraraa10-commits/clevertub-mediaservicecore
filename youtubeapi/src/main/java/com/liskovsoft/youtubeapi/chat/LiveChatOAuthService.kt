package com.liskovsoft.youtubeapi.chat

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.JsonElement
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.youtubeapi.app.AppService
import io.reactivex.Observable
import retrofit2.Call
import retrofit2.Response

object LiveChatOAuthService {
    private const val PREFS_NAME = "live_chat_oauth"
    private const val KEY_CLIENT_ID = "client_id"
    private const val KEY_CLIENT_SECRET = "client_secret"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_REFRESH_TOKEN = "refresh_token"
    private const val KEY_ACCESS_TOKEN_EXPIRY = "access_token_expiry"
    private const val GRANT_TYPE_DEVICE = "urn:ietf:params:oauth:grant-type:device_code"
    private const val GRANT_TYPE_REFRESH = "refresh_token"
    private const val YOUTUBE_SCOPE = "https://www.googleapis.com/auth/youtube"

    private val api: LiveChatDataApi
        get() = LiveChatDataApiProvider.instance

    private val preferences: SharedPreferences
        get() = AppService.instance().context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @JvmStatic
    fun setClientId(clientId: String) {
        val normalized = clientId.trim()
        synchronized(this) {
            val prefs = preferences
            if (prefs.getString(KEY_CLIENT_ID, null) != normalized) {
                clearTokens(prefs)
            }
            prefs.edit().putString(KEY_CLIENT_ID, normalized).apply()
        }
    }

    @JvmStatic
    fun setClientSecret(clientSecret: String) {
        val normalized = clientSecret.trim()
        synchronized(this) {
            val prefs = preferences
            if (prefs.getString(KEY_CLIENT_SECRET, null) != normalized) {
                clearTokens(prefs)
            }
            prefs.edit().putString(KEY_CLIENT_SECRET, normalized).apply()
        }
    }

    @JvmStatic
    fun hasClientCredentials(): Boolean {
        val prefs = preferences
        return !prefs.getString(KEY_CLIENT_ID, null).isNullOrBlank() &&
            !prefs.getString(KEY_CLIENT_SECRET, null).isNullOrBlank()
    }

    @JvmStatic
    fun isSignedIn(): Boolean = !preferences.getString(KEY_REFRESH_TOKEN, null).isNullOrBlank()

    @JvmStatic
    fun signOut() {
        synchronized(this) {
            clearTokens(preferences)
        }
    }

    @JvmStatic
    fun signInObserve(): Observable<LiveChatSignInCode> = RxHelper.createLong { emitter ->
        val prefs = preferences
        val clientId = prefs.getString(KEY_CLIENT_ID, null)
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Set the Chat OAuth client ID and secret in Account settings.")
        val clientSecret = prefs.getString(KEY_CLIENT_SECRET, null)
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Set the Chat OAuth client ID and secret in Account settings.")

        val deviceCodeResult = execute(api.getDeviceCode(clientId, YOUTUBE_SCOPE), "device authorization")
        val deviceCode = deviceCodeResult.stringValue("device_code")
            ?: throw IllegalStateException("Google did not return a device code.")
        val userCode = deviceCodeResult.stringValue("user_code")
            ?.replace("-", " ")
            ?: throw IllegalStateException("Google did not return a user code.")
        val verificationUrl = deviceCodeResult.stringValue("verification_url")
            ?: deviceCodeResult.stringValue("verification_uri")
            ?: throw IllegalStateException("Google did not return a verification URL.")
        val expiresIn = deviceCodeResult.intValue("expires_in")
            ?.takeIf { it > 0 }
            ?: throw IllegalStateException("Google returned an invalid device-code expiry.")
        var intervalSeconds = deviceCodeResult.intValue("interval")
            ?.coerceAtLeast(1)
            ?: 5

        emitter.onNext(LiveChatSignInCode(userCode, verificationUrl))
        val deadline = System.currentTimeMillis() + expiresIn * 1_000L
        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(intervalSeconds * 1_000L)
            if (emitter.isDisposed) {
                return@createLong
            }

            val response = api.pollDeviceToken(
                clientId,
                clientSecret,
                deviceCode,
                GRANT_TYPE_DEVICE
            ).execute()
            if (response.isSuccessful) {
                val token = response.body()
                    ?: throw IllegalStateException("Google returned an empty chat sign-in token.")
                persistToken(token, previousRefreshToken = null)
                emitter.onComplete()
                return@createLong
            }

            val apiError = LiveChatDataApiParams.getApiError(response.errorBody()?.string())
            when (apiError.reason) {
                "authorization_pending" -> Unit
                "slow_down" -> intervalSeconds += 5
                "access_denied" -> throw IllegalStateException("Live-chat sign-in was denied.")
                "expired_token" -> throw IllegalStateException("The live-chat sign-in code expired. Start sign-in again.")
                else -> throw oauthFailure("device-token exchange", response.code(), apiError)
            }
        }
        throw IllegalStateException("The live-chat sign-in code expired. Start sign-in again.")
    }

    @JvmStatic
    fun getAccessToken(): String = synchronized(this) {
        val prefs = preferences
        requireClientCredentials(prefs)
        val refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null)
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Sign in to the live-chat account from Account settings.")
        val accessToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        val expiry = prefs.getLong(KEY_ACCESS_TOKEN_EXPIRY, 0)
        if (!accessToken.isNullOrBlank() && expiry > System.currentTimeMillis() + 60_000L) {
            return@synchronized accessToken
        }
        refreshToken(prefs, refreshToken)
    }

    @JvmStatic
    fun refreshAccessToken(): String = synchronized(this) {
        val prefs = preferences
        requireClientCredentials(prefs)
        val refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null)
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Sign in to the live-chat account from Account settings.")
        refreshToken(prefs, refreshToken)
    }

    private fun refreshToken(prefs: SharedPreferences, refreshToken: String): String {
        val clientId = prefs.getString(KEY_CLIENT_ID, null)!!
        val clientSecret = prefs.getString(KEY_CLIENT_SECRET, null)!!
        val response = api.refreshDeviceToken(
            clientId,
            clientSecret,
            GRANT_TYPE_REFRESH,
            refreshToken
        ).execute()
        if (!response.isSuccessful) {
            val apiError = LiveChatDataApiParams.getApiError(response.errorBody()?.string())
            if (apiError.reason == "invalid_grant") {
                clearTokens(prefs)
                throw IllegalStateException("Live-chat sign-in expired. Sign in again from Account settings.")
            }
            throw oauthFailure("token refresh", response.code(), apiError)
        }

        val token = response.body()
            ?: throw IllegalStateException("Google returned an empty refreshed chat token.")
        persistToken(token, refreshToken)
        return token.stringValue("access_token")
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google returned no access token for live chat.")
    }

    private fun execute(call: Call<JsonElement?>, operation: String): JsonElement {
        val response = call.execute()
        if (!response.isSuccessful) {
            val apiError = LiveChatDataApiParams.getApiError(response.errorBody()?.string())
            throw oauthFailure(operation, response.code(), apiError)
        }
        return response.body() ?: throw IllegalStateException("Google returned an empty response for $operation.")
    }

    private fun persistToken(token: JsonElement, previousRefreshToken: String?) {
        val accessToken = token.stringValue("access_token")
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google returned no live-chat access token.")
        val refreshToken = token.stringValue("refresh_token")
            ?.takeIf { it.isNotBlank() }
            ?: previousRefreshToken
            ?: throw IllegalStateException("Google returned no live-chat refresh token.")
        val expiresIn = token.intValue("expires_in")
            ?.takeIf { it > 0 }
            ?: 3_600
        preferences.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putLong(KEY_ACCESS_TOKEN_EXPIRY, System.currentTimeMillis() + expiresIn * 1_000L)
            .apply()
    }

    private fun requireClientCredentials(prefs: SharedPreferences) {
        if (prefs.getString(KEY_CLIENT_ID, null).isNullOrBlank() ||
            prefs.getString(KEY_CLIENT_SECRET, null).isNullOrBlank()) {
            throw IllegalStateException("Set the Chat OAuth client ID and secret in Account settings.")
        }
    }

    private fun clearTokens(prefs: SharedPreferences) {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_ACCESS_TOKEN_EXPIRY)
            .apply()
    }

    private fun oauthFailure(operation: String, httpCode: Int, error: LiveChatDataApiError): IllegalStateException {
        return IllegalStateException(
            "Live-chat OAuth $operation failed (HTTP $httpCode${error.reason?.let { ", $it" }.orEmpty()}): " +
                (error.message?.takeIf { it.isNotBlank() } ?: "Google rejected the request.")
        )
    }

    private fun JsonElement.stringValue(name: String): String? =
        takeIf { it.isJsonObject }
            ?.asJsonObject
            ?.get(name)
            ?.takeIf { it.isJsonPrimitive }
            ?.asString

    private fun JsonElement.intValue(name: String): Int? =
        takeIf { it.isJsonObject }
            ?.asJsonObject
            ?.get(name)
            ?.takeIf { it.isJsonPrimitive }
            ?.asInt
}
