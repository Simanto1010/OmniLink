package com.example.model

enum class AiProviderId(
    val displayName: String,
    val vendor: String,
    val modelLineup: String,
    val tokenPrefix: String,
    val storageKey: String,
    val defaultActiveOnSignIn: Boolean,
    val scopes: List<String>
) {
    GEMINI(
        displayName = "Gemini",
        vendor = "Google AI",
        modelLineup = "Gemini 2.5 Pro • Flash",
        tokenPrefix = "ya29.omni.gem.",
        storageKey = "omnilink.oauth.gemini",
        defaultActiveOnSignIn = true,
        scopes = listOf("generativelanguage.stream", "quota.telemetry")
    ),
    CHATGPT(
        displayName = "ChatGPT",
        vendor = "OpenAI",
        modelLineup = "GPT-4o • o3-mini",
        tokenPrefix = "oa.omni.gpt.",
        storageKey = "omnilink.oauth.chatgpt",
        defaultActiveOnSignIn = true,
        scopes = listOf("responses.invoke", "models.read")
    ),
    CLAUDE(
        displayName = "Claude",
        vendor = "Anthropic",
        modelLineup = "Claude 3.7 Sonnet",
        tokenPrefix = "ant.omni.cld.",
        storageKey = "omnilink.oauth.claude",
        defaultActiveOnSignIn = false,
        scopes = listOf("messages.stream", "workspace.link")
    )
}

data class GoogleUserSession(
    val displayName: String,
    val email: String,
    val grantId: String,
    val scopes: List<String>,
    val signedInAtMillis: Long,
    val lastBackgroundRefreshMillis: Long
)

data class ConnectedAiAccount(
    val providerId: AiProviderId,
    val oauthSessionId: String,
    val isActive: Boolean,
    val isSyncing: Boolean = false,
    val tokensUsed: Int,
    val requestsCount: Int,
    val connectedAtMillis: Long,
    val lastRefreshedMillis: Long,
    val expiresAtMillis: Long,
    val scopes: List<String>
)

data class VaultAuditEntry(
    val id: String,
    val timestampMillis: Long,
    val action: String,
    val detail: String
)

enum class ProviderFilter {
    ALL,
    ACTIVE,
    INACTIVE
}

enum class OmniLinkTab {
    HUB,
    OAUTH
}
