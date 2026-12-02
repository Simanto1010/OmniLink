package com.example

import com.example.data.VaultRepository
import com.example.model.AiProviderId
import com.example.model.ConnectedAiAccount
import com.example.model.GoogleUserSession
import com.example.model.ProviderFilter
import com.example.model.VaultAuditEntry
import com.example.ui.OmniLinkViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `google sign in auto-links services rotates background oauth tokens and meters quota`() = runTest {
        val fakeRepo = FakeVaultRepository()
        val viewModel = OmniLinkViewModel(fakeRepo, enableBackgroundTicker = false)

        val collectJob = launch { viewModel.uiState.collect() }
        runCurrent()

        assertNull(viewModel.uiState.value.googleSession)

        // Open Google Sign-In consent sheet & approve
        viewModel.openGoogleConsentSheet()
        runCurrent()
        assertTrue(viewModel.uiState.value.showConsentSheet)

        viewModel.confirmGoogleSignIn("Bidhan M.", "mbidhan474@gmail.com")
        advanceTimeBy(600)
        advanceUntilIdle()

        val signedInState = viewModel.uiState.value
        assertNotNull(signedInState.googleSession)
        assertEquals("mbidhan474@gmail.com", signedInState.googleSession?.email)
        assertEquals(3, signedInState.accounts.size)
        // Gemini & ChatGPT auto-connected on sign-in, Claude in standby
        assertEquals(2, signedInState.activeCount)
        assertEquals(1, signedInState.inactiveCount)

        // Toggle Claude active seamlessly without manual API keys
        viewModel.toggleProviderActive(AiProviderId.CLAUDE)
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.activeCount)

        // Filter to active services
        viewModel.selectFilter(ProviderFilter.ACTIVE)
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.filteredAccounts.size)

        // Run unified pulse across all 3 active services (2100 + 1850 + 1650 = 5600)
        viewModel.simulateBatchCall()
        advanceUntilIdle()
        assertEquals(5_600, viewModel.uiState.value.totalTokensUsed)
        assertEquals(3, viewModel.uiState.value.totalRequests)

        // Trigger silent background OAuth token rotation
        viewModel.rotateTokensNow()
        advanceTimeBy(500)
        advanceUntilIdle()
        assertTrue(fakeRepo.rotationsCount >= 1)

        // Sign out clears session cleanly
        viewModel.signOut()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.googleSession)
        assertTrue(viewModel.uiState.value.accounts.isEmpty())

        collectJob.cancel()
    }

    private class FakeVaultRepository : VaultRepository {
        private val sessionFlow = MutableStateFlow<GoogleUserSession?>(null)
        private val accountsFlow = MutableStateFlow<List<ConnectedAiAccount>>(emptyList())
        private val auditFlow = MutableStateFlow<List<VaultAuditEntry>>(emptyList())
        private val capFlow = MutableStateFlow(100_000)

        var rotationsCount = 0
            private set

        override val cipherAlgorithmLabel: String = "AES-256-GCM (Test)"

        override fun observeGoogleSession(): Flow<GoogleUserSession?> = sessionFlow
        override fun observeAccounts(): Flow<List<ConnectedAiAccount>> = accountsFlow
        override fun observeAuditLog(): Flow<List<VaultAuditEntry>> = auditFlow
        override fun observeGlobalQuotaCap(): Flow<Int> = capFlow

        override suspend fun signInWithGoogleConsent(displayName: String, email: String): GoogleUserSession {
            val now = 1_000L
            val session = GoogleUserSession(
                displayName = displayName,
                email = email,
                grantId = "grant_test",
                scopes = listOf("openid", "email"),
                signedInAtMillis = now,
                lastBackgroundRefreshMillis = now
            )
            sessionFlow.value = session
            accountsFlow.value = AiProviderId.entries.map { provider ->
                ConnectedAiAccount(
                    providerId = provider,
                    oauthSessionId = "sid_${provider.name}",
                    isActive = provider.defaultActiveOnSignIn,
                    tokensUsed = 0,
                    requestsCount = 0,
                    connectedAtMillis = now,
                    lastRefreshedMillis = now,
                    expiresAtMillis = now + 3_600_000L,
                    scopes = provider.scopes
                )
            }
            return session
        }

        override suspend fun refreshBackgroundOAuthTokens(): Int {
            rotationsCount++
            return accountsFlow.value.count { it.isActive }
        }

        override suspend fun toggleProviderActive(providerId: AiProviderId) {
            accountsFlow.value = accountsFlow.value.map {
                if (it.providerId == providerId) it.copy(isActive = !it.isActive) else it
            }
        }

        override suspend fun recordUsage(providerId: AiProviderId, tokensDelta: Int) {
            accountsFlow.value = accountsFlow.value.map {
                if (it.providerId == providerId && it.isActive) {
                    it.copy(tokensUsed = it.tokensUsed + tokensDelta, requestsCount = it.requestsCount + 1)
                } else it
            }
        }

        override suspend fun simulateBatchUsage(): Int {
            var total = 0
            accountsFlow.value = accountsFlow.value.map {
                if (it.isActive) {
                    val delta = when (it.providerId) {
                        AiProviderId.GEMINI -> 2_100
                        AiProviderId.CHATGPT -> 1_850
                        AiProviderId.CLAUDE -> 1_650
                    }
                    total += delta
                    it.copy(tokensUsed = it.tokensUsed + delta, requestsCount = it.requestsCount + 1)
                } else it
            }
            return total
        }

        override suspend fun resetUsageCounters() {
            accountsFlow.value = accountsFlow.value.map { it.copy(tokensUsed = 0, requestsCount = 0) }
        }

        override suspend fun signOutAndClearSession() {
            sessionFlow.value = null
            accountsFlow.value = emptyList()
            auditFlow.value = emptyList()
        }
    }
}
