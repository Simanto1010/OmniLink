package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.VaultRepository
import com.example.model.AiProviderId
import com.example.model.ConnectedAiAccount
import com.example.model.GoogleUserSession
import com.example.model.OmniLinkTab
import com.example.model.ProviderFilter
import com.example.model.VaultAuditEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class OmniLinkUiState(
    val googleSession: GoogleUserSession? = null,
    val activeTab: OmniLinkTab = OmniLinkTab.HUB,
    val filter: ProviderFilter = ProviderFilter.ALL,
    val accounts: List<ConnectedAiAccount> = emptyList(),
    val auditLog: List<VaultAuditEntry> = emptyList(),
    val globalQuotaCap: Int = 100_000,
    val cipherAlgorithmLabel: String = "AES-256-GCM (Android Keystore)",
    val showConsentSheet: Boolean = false,
    val isSigningIn: Boolean = false,
    val isBackgroundSyncing: Boolean = false,
    val statusBannerMessage: String? = null
) {
    val totalTokensUsed: Int
        get() = accounts.sumOf { it.tokensUsed }

    val totalRequests: Int
        get() = accounts.sumOf { it.requestsCount }

    val activeCount: Int
        get() = accounts.count { it.isActive }

    val inactiveCount: Int
        get() = accounts.count { !it.isActive }

    val filteredAccounts: List<ConnectedAiAccount>
        get() = when (filter) {
            ProviderFilter.ALL -> accounts
            ProviderFilter.ACTIVE -> accounts.filter { it.isActive }
            ProviderFilter.INACTIVE -> accounts.filter { !it.isActive }
        }
}

private data class LocalUiControls(
    val activeTab: OmniLinkTab = OmniLinkTab.HUB,
    val filter: ProviderFilter = ProviderFilter.ALL,
    val showConsentSheet: Boolean = false,
    val isSigningIn: Boolean = false,
    val isBackgroundSyncing: Boolean = false,
    val statusBannerMessage: String? = null
)

class OmniLinkViewModel(
    private val repository: VaultRepository,
    private val enableBackgroundTicker: Boolean = true
) : ViewModel() {

    private val controls = MutableStateFlow(LocalUiControls())
    private var backgroundRotationJob: Job? = null

    val uiState: StateFlow<OmniLinkUiState> = combine(
        repository.observeGoogleSession(),
        repository.observeAccounts(),
        repository.observeAuditLog(),
        repository.observeGlobalQuotaCap(),
        controls
    ) { session, accounts, auditLog, quotaCap, uiControls ->
        if (session != null) {
            ensureBackgroundCoordinatorRunning()
        } else {
            stopBackgroundCoordinator()
        }

        OmniLinkUiState(
            googleSession = session,
            activeTab = uiControls.activeTab,
            filter = uiControls.filter,
            accounts = accounts,
            auditLog = auditLog,
            globalQuotaCap = quotaCap,
            cipherAlgorithmLabel = repository.cipherAlgorithmLabel,
            showConsentSheet = uiControls.showConsentSheet,
            isSigningIn = uiControls.isSigningIn,
            isBackgroundSyncing = uiControls.isBackgroundSyncing,
            statusBannerMessage = uiControls.statusBannerMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OmniLinkUiState(cipherAlgorithmLabel = repository.cipherAlgorithmLabel)
    )

    private fun ensureBackgroundCoordinatorRunning() {
        if (!enableBackgroundTicker || backgroundRotationJob?.isActive == true) return
        backgroundRotationJob = viewModelScope.launch {
            while (isActive) {
                delay(45_000)
                performSilentRotation(announce = false)
            }
        }
    }

    private fun stopBackgroundCoordinator() {
        backgroundRotationJob?.cancel()
        backgroundRotationJob = null
    }

    fun openGoogleConsentSheet() {
        controls.update { it.copy(showConsentSheet = true, isSigningIn = false) }
    }

    fun dismissGoogleConsentSheet() {
        if (controls.value.isSigningIn) return
        controls.update { it.copy(showConsentSheet = false) }
    }

    fun confirmGoogleSignIn(displayName: String, email: String) {
        if (controls.value.isSigningIn) return
        viewModelScope.launch {
            controls.update { it.copy(isSigningIn = true) }
            delay(480)
            repository.signInWithGoogleConsent(displayName, email)
            controls.update {
                it.copy(
                    showConsentSheet = false,
                    isSigningIn = false,
                    activeTab = OmniLinkTab.HUB,
                    statusBannerMessage = "Signed in with Google. Background OAuth tokens synced."
                )
            }
        }
    }

    fun rotateTokensNow() {
        if (controls.value.isBackgroundSyncing) return
        viewModelScope.launch {
            performSilentRotation(announce = true)
        }
    }

    private suspend fun performSilentRotation(announce: Boolean) {
        controls.update { it.copy(isBackgroundSyncing = true) }
        delay(350)
        val count = repository.refreshBackgroundOAuthTokens()
        controls.update {
            it.copy(
                isBackgroundSyncing = false,
                statusBannerMessage = if (announce && count > 0) {
                    "Rotated $count OAuth tokens natively in background."
                } else {
                    it.statusBannerMessage
                }
            )
        }
    }

    fun selectTab(tab: OmniLinkTab) {
        controls.update { it.copy(activeTab = tab) }
    }

    fun selectFilter(filter: ProviderFilter) {
        controls.update { it.copy(filter = filter) }
    }

    fun toggleProviderActive(providerId: AiProviderId) {
        viewModelScope.launch {
            repository.toggleProviderActive(providerId)
        }
    }

    fun pingProvider(providerId: AiProviderId) {
        viewModelScope.launch {
            val delta = when (providerId) {
                AiProviderId.GEMINI -> 2_100
                AiProviderId.CHATGPT -> 1_850
                AiProviderId.CLAUDE -> 1_650
            }
            repository.recordUsage(providerId, delta)
            controls.update {
                it.copy(statusBannerMessage = "${providerId.displayName} pulse routed (+$delta tokens).")
            }
        }
    }

    fun simulateBatchCall() {
        viewModelScope.launch {
            val added = repository.simulateBatchUsage()
            controls.update {
                val msg = if (added > 0) {
                    "Unified AI pulse completed (+$added tokens)."
                } else {
                    "Enable at least one service to route a pulse."
                }
                it.copy(statusBannerMessage = msg)
            }
        }
    }

    fun resetQuotaMeter() {
        viewModelScope.launch {
            repository.resetUsageCounters()
            controls.update {
                it.copy(statusBannerMessage = "Global quota meter reset.")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            stopBackgroundCoordinator()
            repository.signOutAndClearSession()
            controls.update {
                LocalUiControls(
                    statusBannerMessage = "Signed out & cleared OAuth session."
                )
            }
        }
    }

    fun clearBannerMessage() {
        controls.update { it.copy(statusBannerMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        stopBackgroundCoordinator()
    }

    class Factory(private val repository: VaultRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OmniLinkViewModel(repository) as T
        }
    }
}
