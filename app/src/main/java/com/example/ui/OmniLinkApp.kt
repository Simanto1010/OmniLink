package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.SyncLock
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.SyncLock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AiProviderId
import com.example.model.GoogleUserSession
import com.example.model.OmniLinkTab
import com.example.model.ProviderFilter
import com.example.ui.components.AtmosphericGlassBackdrop
import com.example.ui.components.ConnectedAiCard
import com.example.ui.components.GlassCard3D
import com.example.ui.components.GlassPillBadge
import com.example.ui.components.GlobalQuotaCard
import com.example.ui.components.OAuthLifecycleScreen
import com.example.ui.components.SignInGlassScreen
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.MistGray
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@Composable
fun OmniLinkApp(
    viewModel: OmniLinkViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusBannerMessage) {
        val message = state.statusBannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearBannerMessage()
    }

    AnimatedContent(
        targetState = state.googleSession,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "auth_session_transition",
        modifier = modifier.fillMaxSize()
    ) { session ->
        if (session == null) {
            SignInGlassScreen(
                isSigningIn = state.isSigningIn,
                showConsentSheet = state.showConsentSheet,
                onSignInClicked = viewModel::openGoogleConsentSheet,
                onConsentConfirmed = viewModel::confirmGoogleSignIn,
                onConsentDismissed = viewModel::dismissGoogleConsentSheet
            )
        } else {
            AuthenticatedGlassHub(
                session = session,
                state = state,
                snackbarHostState = snackbarHostState,
                onSelectTab = viewModel::selectTab,
                onSelectFilter = viewModel::selectFilter,
                onSimulateBatch = viewModel::simulateBatchCall,
                onResetMeter = viewModel::resetQuotaMeter,
                onToggleActive = viewModel::toggleProviderActive,
                onPingProvider = viewModel::pingProvider,
                onRotateTokensNow = viewModel::rotateTokensNow,
                onSignOut = viewModel::signOut
            )
        }
    }
}

@Composable
private fun AuthenticatedGlassHub(
    session: GoogleUserSession,
    state: OmniLinkUiState,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (OmniLinkTab) -> Unit,
    onSelectFilter: (ProviderFilter) -> Unit,
    onSimulateBatch: () -> Unit,
    onResetMeter: () -> Unit,
    onToggleActive: (AiProviderId) -> Unit,
    onPingProvider: (AiProviderId) -> Unit,
    onRotateTokensNow: () -> Unit,
    onSignOut: () -> Unit
) {
    if (state.activeTab == OmniLinkTab.OAUTH) {
        BackHandler {
            onSelectTab(OmniLinkTab.HUB)
        }
    }

    AtmosphericGlassBackdrop(prismAlpha = 0.22f) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        Surface(
                            color = Color(0xCC0D0D12),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                        ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                contentColor = PureWhite,
                                tonalElevation = 0.dp
                            ) {
                                NavigationBarItem(
                                    selected = state.activeTab == OmniLinkTab.HUB,
                                    onClick = { onSelectTab(OmniLinkTab.HUB) },
                                    icon = {
                                        Icon(
                                            imageVector = if (state.activeTab == OmniLinkTab.HUB) {
                                                Icons.Rounded.Hub
                                            } else {
                                                Icons.Outlined.Hub
                                            },
                                            contentDescription = stringResource(R.string.nav_hub)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_hub)) },
                                    modifier = Modifier.testTag("nav_hub_item"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PureWhite,
                                        selectedTextColor = PureWhite,
                                        indicatorColor = CrimsonPrimary,
                                        unselectedIconColor = MistGray,
                                        unselectedTextColor = MistGray
                                    )
                                )
                                NavigationBarItem(
                                    selected = state.activeTab == OmniLinkTab.OAUTH,
                                    onClick = { onSelectTab(OmniLinkTab.OAUTH) },
                                    icon = {
                                        Icon(
                                            imageVector = if (state.activeTab == OmniLinkTab.OAUTH) {
                                                Icons.Rounded.SyncLock
                                            } else {
                                                Icons.Outlined.SyncLock
                                            },
                                            contentDescription = stringResource(R.string.nav_session)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_session)) },
                                    modifier = Modifier.testTag("nav_oauth_item"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PureWhite,
                                        selectedTextColor = PureWhite,
                                        indicatorColor = CrimsonPrimary,
                                        unselectedIconColor = MistGray,
                                        unselectedTextColor = MistGray
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = Color(0xB30E0E14),
                            contentColor = PureWhite,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            NavigationRailItem(
                                selected = state.activeTab == OmniLinkTab.HUB,
                                onClick = { onSelectTab(OmniLinkTab.HUB) },
                                icon = {
                                    Icon(
                                        imageVector = if (state.activeTab == OmniLinkTab.HUB) {
                                            Icons.Rounded.Hub
                                        } else {
                                            Icons.Outlined.Hub
                                        },
                                        contentDescription = stringResource(R.string.nav_hub)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_hub)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = CrimsonPrimary,
                                    unselectedIconColor = MistGray,
                                    unselectedTextColor = MistGray
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            NavigationRailItem(
                                selected = state.activeTab == OmniLinkTab.OAUTH,
                                onClick = { onSelectTab(OmniLinkTab.OAUTH) },
                                icon = {
                                    Icon(
                                        imageVector = if (state.activeTab == OmniLinkTab.OAUTH) {
                                            Icons.Rounded.SyncLock
                                        } else {
                                            Icons.Outlined.SyncLock
                                        },
                                        contentDescription = stringResource(R.string.nav_session)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_session)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = CrimsonPrimary,
                                    unselectedIconColor = MistGray,
                                    unselectedTextColor = MistGray
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 860.dp)
                        ) {
                            when (state.activeTab) {
                                OmniLinkTab.HUB -> {
                                    GlassHubContent(
                                        session = session,
                                        state = state,
                                        onOpenSessionTab = { onSelectTab(OmniLinkTab.OAUTH) },
                                        onSimulateBatch = onSimulateBatch,
                                        onResetMeter = onResetMeter,
                                        onSelectFilter = onSelectFilter,
                                        onToggleActive = onToggleActive,
                                        onPingProvider = onPingProvider
                                    )
                                }

                                OmniLinkTab.OAUTH -> {
                                    OAuthLifecycleScreen(
                                        session = session,
                                        cipherAlgorithmLabel = state.cipherAlgorithmLabel,
                                        isBackgroundSyncing = state.isBackgroundSyncing,
                                        activeServiceCount = state.activeCount,
                                        auditLog = state.auditLog,
                                        onRotateTokensNow = onRotateTokensNow,
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassHubContent(
    session: GoogleUserSession,
    state: OmniLinkUiState,
    onOpenSessionTab: () -> Unit,
    onSimulateBatch: () -> Unit,
    onResetMeter: () -> Unit,
    onSelectFilter: (ProviderFilter) -> Unit,
    onToggleActive: (AiProviderId) -> Unit,
    onPingProvider: (AiProviderId) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Floating 3D Glass Identity Header
        item {
            GlassCard3D(
                isHighlighted = false,
                cornerRadius = 24.dp,
                onClick = onOpenSessionTab
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(CrimsonPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = session.displayName.firstOrNull()?.toString() ?: "G",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite
                            )
                            Text(
                                text = session.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MistGray
                            )
                        }
                    }

                    GlassPillBadge(
                        label = if (state.isBackgroundSyncing) "SYNCING" else "${state.activeCount}/${state.accounts.size} LIVE",
                        isActive = true
                    )
                }
            }
        }

        // 3D Glass Global Quota Prism
        item {
            GlobalQuotaCard(
                accounts = state.accounts,
                totalTokensUsed = state.totalTokensUsed,
                globalQuotaCap = state.globalQuotaCap,
                totalRequests = state.totalRequests,
                activeCount = state.activeCount,
                onSimulateBatch = onSimulateBatch,
                onResetMeter = onResetMeter
            )
        }

        // Connected Services Filter Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.services_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhite
                        )
                        Text(
                            text = stringResource(R.string.services_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MistGray
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassFilterChip(
                        label = "${stringResource(R.string.filter_all)} (${state.accounts.size})",
                        selected = state.filter == ProviderFilter.ALL,
                        onClick = { onSelectFilter(ProviderFilter.ALL) }
                    )
                    GlassFilterChip(
                        label = "${stringResource(R.string.filter_active)} (${state.activeCount})",
                        selected = state.filter == ProviderFilter.ACTIVE,
                        onClick = { onSelectFilter(ProviderFilter.ACTIVE) }
                    )
                    GlassFilterChip(
                        label = "${stringResource(R.string.filter_inactive)} (${state.inactiveCount})",
                        selected = state.filter == ProviderFilter.INACTIVE,
                        onClick = { onSelectFilter(ProviderFilter.INACTIVE) }
                    )
                }
            }
        }

        items(state.filteredAccounts, key = { it.providerId.name }) { account ->
            ConnectedAiCard(
                account = account,
                isBackgroundSyncing = state.isBackgroundSyncing,
                onToggleActive = { onToggleActive(account.providerId) },
                onPingProvider = { onPingProvider(account.providerId) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall
            )
        },
        shape = RoundedCornerShape(999.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CrimsonPrimary.copy(alpha = 0.85f),
            selectedLabelColor = PureWhite,
            containerColor = Color.White.copy(alpha = 0.06f),
            labelColor = MistGray
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color.White.copy(alpha = 0.16f),
            selectedBorderColor = CrimsonBright
        )
    )
}
