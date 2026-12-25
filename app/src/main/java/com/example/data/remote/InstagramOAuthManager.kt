package com.example.data.remote

import android.net.Uri
import android.util.Base64
import com.example.BuildConfig
import com.example.data.security.SecureAuthStore
import com.example.data.security.UrlValidator
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.SecureRandom

/**
 * Handles official Instagram OAuth 2.0 authorization URL generation, CSRF state validation,
 * redirect parsing, and secure backend code-to-token exchange.
 * No Instagram client secrets or user passwords are ever handled by this app.
 */
class InstagramOAuthManager(
    private val secureAuthStore: SecureAuthStore,
    private val okHttpClient: OkHttpClient,
    private val moshi: Moshi
) {

    data class OAuthConfigStatus(
        val isAppIdConfigured: Boolean,
        val isRedirectConfigured: Boolean,
        val isTokenExchangeConfigured: Boolean,
        val appIdDisplay: String,
        val redirectUri: String,
        val tokenExchangeUrl: String
    ) {
        val isReadyForOAuth: Boolean
            get() = isAppIdConfigured && isRedirectConfigured && isTokenExchangeConfigured
    }

    sealed class CallbackResult {
        data class Success(val accessToken: String, val userId: String?) : CallbackResult()
        data class Error(val message: String) : CallbackResult()
    }

    fun getConfigStatus(): OAuthConfigStatus {
        val appId = BuildConfig.INSTAGRAM_APP_ID.trim()
        val redirectUri = BuildConfig.INSTAGRAM_REDIRECT_URI.trim()
        val exchangeUrl = BuildConfig.INSTAGRAM_TOKEN_EXCHANGE_URL.trim()

        val validAppId = appId.isNotEmpty() && !appId.contains("YOUR_INSTAGRAM_APP_ID", ignoreCase = true)
        val validRedirect = redirectUri.isNotEmpty() && Uri.parse(redirectUri).scheme != null
        val validExchange = exchangeUrl.startsWith("https://") &&
            !exchangeUrl.contains("your-backend.example.com", ignoreCase = true) &&
            UrlValidator.validateDownloadUrl(exchangeUrl) is UrlValidator.ValidationResult.Valid

        return OAuthConfigStatus(
            isAppIdConfigured = validAppId,
            isRedirectConfigured = validRedirect,
            isTokenExchangeConfigured = validExchange,
            appIdDisplay = if (validAppId) appId else "Not configured",
            redirectUri = redirectUri.ifBlank { DEFAULT_REDIRECT_URI },
            tokenExchangeUrl = if (validExchange) exchangeUrl else "Not configured"
        )
    }

    fun buildAuthorizationUri(): Uri? {
        val status = getConfigStatus()
        if (!status.isAppIdConfigured || !status.isRedirectConfigured) return null

        val stateBytes = ByteArray(24)
        SecureRandom().nextBytes(stateBytes)
        val state = Base64.encodeToString(stateBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        secureAuthStore.savePendingOAuthState(state)

        return Uri.parse(AUTHORIZE_ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", BuildConfig.INSTAGRAM_APP_ID.trim())
            .appendQueryParameter("redirect_uri", status.redirectUri)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", OAUTH_SCOPE)
            .appendQueryParameter("state", state)
            .build()
    }

    suspend fun handleOAuthRedirect(uri: Uri): CallbackResult {
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            val desc = uri.getQueryParameter("error_description") ?: "Instagram sign-in was cancelled or denied."
            return CallbackResult.Error(desc)
        }

        val receivedState = uri.getQueryParameter("state")
        if (!secureAuthStore.consumeAndVerifyOAuthState(receivedState)) {
            return CallbackResult.Error("Security verification failed for the sign-in callback. Please try again.")
        }

        val code = uri.getQueryParameter("code")?.trim()?.removeSuffix("#_")
        if (code.isNullOrBlank()) {
            return CallbackResult.Error("Missing authorization code in Instagram callback.")
        }

        val status = getConfigStatus()
        if (!status.isTokenExchangeConfigured) {
            return CallbackResult.Error(
                "Authorization code received, but INSTAGRAM_TOKEN_EXCHANGE_URL is not configured yet. Configure your secure backend proxy in Secrets."
            )
        }

        return exchangeCodeWithBackend(
            exchangeUrl = status.tokenExchangeUrl,
            code = code,
            redirectUri = status.redirectUri
        )
    }

    private suspend fun exchangeCodeWithBackend(
        exchangeUrl: String,
        code: String,
        redirectUri: String
    ): CallbackResult = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("code", code)
                put("redirect_uri", redirectUri)
            }.toString()

            val request = Request.Builder()
                .url(exchangeUrl)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Accept", "application/json")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext CallbackResult.Error(
                        "Token exchange failed (HTTP ${response.code}). Verify your backend proxy configuration."
                    )
                }
                val adapter = moshi.adapter(TokenExchangeResponse::class.java)
                val parsed = adapter.fromJson(body)
                if (parsed == null || parsed.accessToken.isBlank()) {
                    return@withContext CallbackResult.Error("Invalid token response from auth server.")
                }
                secureAuthStore.saveAccessToken(parsed.accessToken)
                parsed.userId?.let { secureAuthStore.saveUserId(it) }
                CallbackResult.Success(parsed.accessToken, parsed.userId)
            }
        }.getOrElse { ex ->
            CallbackResult.Error(ex.message ?: "Unable to reach token exchange endpoint.")
        }
    }

    companion object {
        private const val AUTHORIZE_ENDPOINT = "https://www.instagram.com/oauth/authorize"
        private const val OAUTH_SCOPE = "instagram_business_basic"
        const val DEFAULT_REDIRECT_URI = "instasavepro://oauth/callback"
    }
}
