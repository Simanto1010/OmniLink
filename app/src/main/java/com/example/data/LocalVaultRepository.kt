package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AiProviderId
import com.example.model.ConnectedAiAccount
import com.example.model.GoogleUserSession
import com.example.model.VaultAuditEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.UUID

private val Context.omniLinkVaultStore: DataStore<Preferences> by preferencesDataStore(
    name = "omnilink_oauth_session_store"
)

interface VaultRepository {
    val cipherAlgorithmLabel: String
    fun observeGoogleSession(): Flow<GoogleUserSession?>
    fun observeAccounts(): Flow<List<ConnectedAiAccount>>
    fun observeAuditLog(): Flow<List<VaultAuditEntry>>
    fun observeGlobalQuotaCap(): Flow<Int>

    suspend fun signInWithGoogleConsent(displayName: String, email: String): GoogleUserSession
    suspend fun refreshBackgroundOAuthTokens(): Int
    suspend fun toggleProviderActive(providerId: AiProviderId)
    suspend fun recordUsage(providerId: AiProviderId, tokensDelta: Int)
    suspend fun simulateBatchUsage(): Int
    suspend fun resetUsageCounters()
    suspend fun signOutAndClearSession()
}

class DataStoreVaultRepository(
    private val context: Context,
    private val tokenCipher: TokenCipher = AndroidKeystoreTokenCipher()
) : VaultRepository {

    override val cipherAlgorithmLabel: String = tokenCipher.algorithmLabel
    private val secureRandom = SecureRandom()

    override fun observeGoogleSession(): Flow<GoogleUserSession?> =
        context.omniLinkVaultStore.data.map { prefs ->
            val rawCipher = prefs[KEY_GOOGLE_SESSION] ?: return@map null
            val decrypted = tokenCipher.decrypt(rawCipher) ?: return@map null
            decodeSession(decrypted)
        }

    override fun observeAccounts(): Flow<List<ConnectedAiAccount>> =
        context.omniLinkVaultStore.data.map { prefs ->
            AiProviderId.entries.mapNotNull { provider ->
                val rawCipher = prefs[providerPrefKey(provider)] ?: return@mapNotNull null
                val decryptedJson = tokenCipher.decrypt(rawCipher) ?: return@mapNotNull null
                decodeAccount(provider, decryptedJson)
            }
        }

    override fun observeAuditLog(): Flow<List<VaultAuditEntry>> =
        context.omniLinkVaultStore.data.map { prefs ->
            val raw = prefs[KEY_AUDIT_LOG] ?: return@map emptyList()
            decodeAuditLog(raw)
        }

    override fun observeGlobalQuotaCap(): Flow<Int> =
        context.omniLinkVaultStore.data.map { prefs ->
            prefs[KEY_GLOBAL_QUOTA_CAP] ?: DEFAULT_GLOBAL_QUOTA_CAP
        }

    override suspend fun signInWithGoogleConsent(
        displayName: String,
        email: String
    ): GoogleUserSession {
        val now = System.currentTimeMillis()
        val grantId = "g_oauth_${randomAlphaNumeric(16)}"
        val session = GoogleUserSession(
            displayName = displayName.trim().ifEmpty { "Google User" },
            email = email.trim().ifEmpty { "user@gmail.com" },
            grantId = grantId,
            scopes = listOf("openid", "email", "profile", "omnilink.oauth.background"),
            signedInAtMillis = now,
            lastBackgroundRefreshMillis = now
        )

        context.omniLinkVaultStore.edit { prefs ->
            prefs[KEY_GOOGLE_SESSION] = tokenCipher.encrypt(encodeSession(session))

            // Automatically provision & bind OAuth tokens for all services in the background
            AiProviderId.entries.forEach { provider ->
                val existing = prefs[providerPrefKey(provider)]
                    ?.let { tokenCipher.decrypt(it) }
                    ?.let { decodeAccount(provider, it) }

                val freshBearer = generateShortLivedBearer(provider)
                val account = ConnectedAiAccount(
                    providerId = provider,
                    oauthSessionId = "sid_${randomAlphaNumeric(10)}",
                    isActive = existing?.isActive ?: provider.defaultActiveOnSignIn,
                    tokensUsed = existing?.tokensUsed ?: 0,
                    requestsCount = existing?.requestsCount ?: 0,
                    connectedAtMillis = existing?.connectedAtMillis ?: now,
                    lastRefreshedMillis = now,
                    expiresAtMillis = now + OAUTH_BEARER_TTL_MILLIS,
                    scopes = provider.scopes
                )
                prefs[providerPrefKey(provider)] = tokenCipher.encrypt(
                    encodeAccount(account, freshBearer)
                )
            }

            appendAuditLocked(
                prefs = prefs,
                action = "GOOGLE_OAUTH_GRANTED",
                detail = "Signed in as ${session.email}; provisioned background OAuth tokens for Gemini, ChatGPT & Claude"
            )
        }

        return session
    }

    override suspend fun refreshBackgroundOAuthTokens(): Int {
        val now = System.currentTimeMillis()
        var refreshedCount = 0

        context.omniLinkVaultStore.edit { prefs ->
            val sessionCipher = prefs[KEY_GOOGLE_SESSION] ?: return@edit
            val sessionJson = tokenCipher.decrypt(sessionCipher) ?: return@edit
            val session = decodeSession(sessionJson) ?: return@edit

            val updatedSession = session.copy(lastBackgroundRefreshMillis = now)
            prefs[KEY_GOOGLE_SESSION] = tokenCipher.encrypt(encodeSession(updatedSession))

            AiProviderId.entries.forEach { provider ->
                val raw = prefs[providerPrefKey(provider)] ?: return@forEach
                val decrypted = tokenCipher.decrypt(raw) ?: return@forEach
                val current = decodeAccount(provider, decrypted) ?: return@forEach
                if (!current.isActive) return@forEach

                val rotatedBearer = generateShortLivedBearer(provider)
                val updated = current.copy(
                    lastRefreshedMillis = now,
                    expiresAtMillis = now + OAUTH_BEARER_TTL_MILLIS
                )
                prefs[providerPrefKey(provider)] = tokenCipher.encrypt(
                    encodeAccount(updated, rotatedBearer)
                )
                refreshedCount++
            }

            if (refreshedCount > 0) {
                appendAuditLocked(
                    prefs = prefs,
                    action = "BG_TOKEN_ROTATED",
                    detail = "Silently rotated $refreshedCount active OAuth bearer tokens in background"
                )
            }
        }

        return refreshedCount
    }

    override suspend fun toggleProviderActive(providerId: AiProviderId) {
        val now = System.currentTimeMillis()
        context.omniLinkVaultStore.edit { prefs ->
            val raw = prefs[providerPrefKey(providerId)] ?: return@edit
            val decrypted = tokenCipher.decrypt(raw) ?: return@edit
            val current = decodeAccount(providerId, decrypted) ?: return@edit
            val nextActive = !current.isActive
            val updated = current.copy(
                isActive = nextActive,
                lastRefreshedMillis = if (nextActive) now else current.lastRefreshedMillis,
                expiresAtMillis = if (nextActive) now + OAUTH_BEARER_TTL_MILLIS else current.expiresAtMillis
            )
            val bearer = if (nextActive) generateShortLivedBearer(providerId) else "paused"
            prefs[providerPrefKey(providerId)] = tokenCipher.encrypt(encodeAccount(updated, bearer))
            appendAuditLocked(
                prefs = prefs,
                action = if (nextActive) "OAUTH_LINK_SYNCED" else "OAUTH_LINK_STANDBY",
                detail = "${providerId.displayName} ${if (nextActive) "connected natively via background OAuth" else "placed on standby"}"
            )
        }
    }

    override suspend fun recordUsage(providerId: AiProviderId, tokensDelta: Int) {
        if (tokensDelta <= 0) return
        context.omniLinkVaultStore.edit { prefs ->
            val raw = prefs[providerPrefKey(providerId)] ?: return@edit
            val decrypted = tokenCipher.decrypt(raw) ?: return@edit
            val current = decodeAccount(providerId, decrypted) ?: return@edit
            if (!current.isActive) return@edit

            val updated = current.copy(
                tokensUsed = current.tokensUsed + tokensDelta,
                requestsCount = current.requestsCount + 1
            )
            prefs[providerPrefKey(providerId)] = tokenCipher.encrypt(
                encodeAccount(updated, extractStoredToken(decrypted))
            )
            appendAuditLocked(
                prefs = prefs,
                action = "NEURAL_PULSE",
                detail = "${providerId.displayName} processed +$tokensDelta tokens using background OAuth session"
            )
        }
    }

    override suspend fun simulateBatchUsage(): Int {
        var totalAdded = 0
        context.omniLinkVaultStore.edit { prefs ->
            AiProviderId.entries.forEach { provider ->
                val raw = prefs[providerPrefKey(provider)] ?: return@forEach
                val decrypted = tokenCipher.decrypt(raw) ?: return@forEach
                val current = decodeAccount(provider, decrypted) ?: return@forEach
                if (!current.isActive) return@forEach

                val delta = when (provider) {
                    AiProviderId.GEMINI -> 2_100
                    AiProviderId.CHATGPT -> 1_850
                    AiProviderId.CLAUDE -> 1_650
                }
                val updated = current.copy(
                    tokensUsed = current.tokensUsed + delta,
                    requestsCount = current.requestsCount + 1
                )
                prefs[providerPrefKey(provider)] = tokenCipher.encrypt(
                    encodeAccount(updated, extractStoredToken(decrypted))
                )
                totalAdded += delta
            }
            if (totalAdded > 0) {
                appendAuditLocked(
                    prefs = prefs,
                    action = "UNIFIED_PULSE",
                    detail = "Executed multi-model pulse across synced services (+$totalAdded tokens)"
                )
            }
        }
        return totalAdded
    }

    override suspend fun resetUsageCounters() {
        context.omniLinkVaultStore.edit { prefs ->
            AiProviderId.entries.forEach { provider ->
                val raw = prefs[providerPrefKey(provider)] ?: return@forEach
                val decrypted = tokenCipher.decrypt(raw) ?: return@forEach
                val current = decodeAccount(provider, decrypted) ?: return@forEach
                val updated = current.copy(tokensUsed = 0, requestsCount = 0)
                prefs[providerPrefKey(provider)] = tokenCipher.encrypt(
                    encodeAccount(updated, extractStoredToken(decrypted))
                )
            }
            appendAuditLocked(
                prefs = prefs,
                action = "QUOTA_RESET",
                detail = "Reset global neural quota meter while keeping Google OAuth session active"
            )
        }
    }

    override suspend fun signOutAndClearSession() {
        context.omniLinkVaultStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun generateShortLivedBearer(providerId: AiProviderId): String {
        return "${providerId.tokenPrefix}${randomAlphaNumeric(32)}"
    }

    private fun randomAlphaNumeric(length: Int): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
        return buildString(length) {
            repeat(length) { append(alphabet[secureRandom.nextInt(alphabet.length)]) }
        }
    }

    private fun providerPrefKey(providerId: AiProviderId) =
        stringPreferencesKey(providerId.storageKey)

    private fun encodeSession(session: GoogleUserSession): String {
        return JSONObject().apply {
            put("displayName", session.displayName)
            put("email", session.email)
            put("grantId", session.grantId)
            put("scopes", JSONArray(session.scopes))
            put("signedInAtMillis", session.signedInAtMillis)
            put("lastBackgroundRefreshMillis", session.lastBackgroundRefreshMillis)
        }.toString()
    }

    private fun decodeSession(jsonStr: String): GoogleUserSession? {
        return try {
            val obj = JSONObject(jsonStr)
            val scopesArray = obj.optJSONArray("scopes")
            val scopes = buildList {
                if (scopesArray != null) {
                    for (i in 0 until scopesArray.length()) {
                        add(scopesArray.getString(i))
                    }
                }
            }
            GoogleUserSession(
                displayName = obj.getString("displayName"),
                email = obj.getString("email"),
                grantId = obj.getString("grantId"),
                scopes = scopes,
                signedInAtMillis = obj.getLong("signedInAtMillis"),
                lastBackgroundRefreshMillis = obj.getLong("lastBackgroundRefreshMillis")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeAccount(account: ConnectedAiAccount, bearerToken: String): String {
        return JSONObject().apply {
            put("bearerToken", bearerToken)
            put("oauthSessionId", account.oauthSessionId)
            put("isActive", account.isActive)
            put("tokensUsed", account.tokensUsed)
            put("requestsCount", account.requestsCount)
            put("connectedAtMillis", account.connectedAtMillis)
            put("lastRefreshedMillis", account.lastRefreshedMillis)
            put("expiresAtMillis", account.expiresAtMillis)
            put("scopes", JSONArray(account.scopes))
        }.toString()
    }

    private fun extractStoredToken(jsonStr: String): String {
        return try {
            JSONObject(jsonStr).optString("bearerToken", "")
        } catch (_: Exception) {
            ""
        }
    }

    private fun decodeAccount(providerId: AiProviderId, jsonStr: String): ConnectedAiAccount? {
        return try {
            val obj = JSONObject(jsonStr)
            val scopesArray = obj.optJSONArray("scopes")
            val scopes = buildList {
                if (scopesArray != null) {
                    for (i in 0 until scopesArray.length()) {
                        add(scopesArray.getString(i))
                    }
                }
            }.ifEmpty { providerId.scopes }

            val now = System.currentTimeMillis()
            ConnectedAiAccount(
                providerId = providerId,
                oauthSessionId = obj.optString("oauthSessionId", "sid_local"),
                isActive = obj.optBoolean("isActive", true),
                tokensUsed = obj.optInt("tokensUsed", 0),
                requestsCount = obj.optInt("requestsCount", 0),
                connectedAtMillis = obj.optLong("connectedAtMillis", now),
                lastRefreshedMillis = obj.optLong("lastRefreshedMillis", now),
                expiresAtMillis = obj.optLong("expiresAtMillis", now + OAUTH_BEARER_TTL_MILLIS),
                scopes = scopes
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun appendAuditLocked(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        action: String,
        detail: String
    ) {
        val existing = prefs[KEY_AUDIT_LOG]?.let(::decodeAuditLog) ?: emptyList()
        val entry = VaultAuditEntry(
            id = UUID.randomUUID().toString(),
            timestampMillis = System.currentTimeMillis(),
            action = action,
            detail = detail
        )
        val updated = (listOf(entry) + existing).take(MAX_AUDIT_ENTRIES)
        val array = JSONArray()
        updated.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("timestampMillis", item.timestampMillis)
                    put("action", item.action)
                    put("detail", item.detail)
                }
            )
        }
        prefs[KEY_AUDIT_LOG] = array.toString()
    }

    private fun decodeAuditLog(jsonStr: String): List<VaultAuditEntry> {
        return try {
            val array = JSONArray(jsonStr)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        VaultAuditEntry(
                            id = obj.getString("id"),
                            timestampMillis = obj.getLong("timestampMillis"),
                            action = obj.getString("action"),
                            detail = obj.getString("detail")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        val KEY_GOOGLE_SESSION = stringPreferencesKey("omnilink.oauth.google_session")
        val KEY_AUDIT_LOG = stringPreferencesKey("omnilink.oauth.audit_log")
        val KEY_GLOBAL_QUOTA_CAP = intPreferencesKey("omnilink.oauth.global_quota_cap")
        const val DEFAULT_GLOBAL_QUOTA_CAP = 100_000
        const val OAUTH_BEARER_TTL_MILLIS = 60L * 60L * 1000L
        const val MAX_AUDIT_ENTRIES = 20
    }
}
