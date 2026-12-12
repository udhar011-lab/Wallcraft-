package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.WallCraftTab
import com.example.ui.WallCraftViewModel
import com.example.ui.components.ApplyWallpaperDialog
import com.example.ui.components.StudioAmbientBackdrop
import com.example.ui.screens.LockscreenPreviewOverlay
import com.example.ui.screens.ShowcaseScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.WallCraftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or AI calls
        configureAppCheck(this, intent)

        // STEP 2: Enable dark edge-to-edge system bars for Obsidian Cinema Studio aesthetic
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            WallCraftTheme {
                WallCraftRoot()
            }
        }
    }
}

private data class NavDestination(
    val tab: WallCraftTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun WallCraftRoot(
    viewModel: WallCraftViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val vaultEntries by viewModel.vaultEntries.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val destinations = remember {
        listOf(
            NavDestination(
                tab = WallCraftTab.STUDIO,
                labelRes = R.string.nav_studio,
                selectedIcon = Icons.Filled.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                testTag = "nav_studio"
            ),
            NavDestination(
                tab = WallCraftTab.SHOWCASE,
                labelRes = R.string.nav_showcase,
                selectedIcon = Icons.Filled.PhotoLibrary,
                unselectedIcon = Icons.Outlined.PhotoLibrary,
                testTag = "nav_showcase"
            ),
            NavDestination(
                tab = WallCraftTab.VAULT,
                labelRes = R.string.nav_vault,
                selectedIcon = Icons.Filled.CollectionsBookmark,
                unselectedIcon = Icons.Outlined.CollectionsBookmark,
                testTag = "nav_vault"
            )
        )
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(uiState.fallbackOpenUrl) {
        val url = uiState.fallbackOpenUrl
        if (!url.isNullOrBlank()) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
            viewModel.clearFallbackUrl()
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("WallCraft 9:16 Prompt", text))
        viewModel.showMessage(context.getString(R.string.msg_prompt_copied))
    }

    fun sharePromptText(text: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "WallCraft 9:16 Wallpaper Prompt")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share 9:16 Wallpaper Prompt"))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        StudioAmbientBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 700.dp

                if (useNavigationRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            destinations.forEach { dest ->
                                val selected = uiState.activeTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = {
                                SnackbarHost(hostState = snackbarHostState) { data ->
                                    Snackbar(
                                        snackbarData = data,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        ) { innerPadding ->
                            WallCraftTabContent(
                                uiState = uiState,
                                vaultEntries = vaultEntries,
                                viewModel = viewModel,
                                onCopyPrompt = ::copyToClipboard,
                                onSharePrompt = ::sharePromptText,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        bottomBar = {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                destinations.forEach { dest ->
                                    val selected = uiState.activeTab == dest.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        WallCraftTabContent(
                            uiState = uiState,
                            vaultEntries = vaultEntries,
                            viewModel = viewModel,
                            onCopyPrompt = ::copyToClipboard,
                            onSharePrompt = ::sharePromptText,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }

        // Full-Screen Live Lockscreen Preview Overlay
        uiState.previewPayload?.let { payload ->
            LockscreenPreviewOverlay(
                payload = payload,
                onDismiss = viewModel::dismissPreview,
                onApplyWallpaper = viewModel::requestApplyPreviewWallpaper,
                onSaveGallery = viewModel::savePreviewToGallery,
                onCopyPrompt = { copyToClipboard(payload.engineeredPrompt) }
            )
        }

        // Home / Lock / Both Wallpaper Application Dialog
        if (uiState.pendingApplyBitmap != null) {
            ApplyWallpaperDialog(
                isApplying = uiState.isApplyingWallpaper,
                onDismiss = viewModel::dismissApplyDialog,
                onSelectTarget = viewModel::confirmApplyWallpaper
            )
        }
    }
}

@Composable
private fun WallCraftTabContent(
    uiState: com.example.ui.WallCraftUiState,
    vaultEntries: List<com.example.data.WallpaperEntry>,
    viewModel: WallCraftViewModel,
    onCopyPrompt: (String) -> Unit,
    onSharePrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = uiState.activeTab,
        label = "wallcraft_tab_transition",
        modifier = modifier
    ) { tab ->
        when (tab) {
            WallCraftTab.STUDIO -> StudioScreen(
                uiState = uiState,
                onInputChange = viewModel::updateRawInput,
                onSelectQuickIdea = viewModel::applyQuickIdea,
                onSelectStyle = viewModel::selectStyle,
                onSelectCamera = viewModel::selectCamera,
                onToggleWrapQuotes = viewModel::toggleWrapInQuotes,
                onCraftPrompt = viewModel::craftPrompt,
                onCopyPrompt = onCopyPrompt,
                onSharePrompt = onSharePrompt,
                onRenderWallpaper = viewModel::renderCurrentPrompt,
                onSelectMatch = viewModel::selectMatch,
                onPreviousMatch = viewModel::previousMatch,
                onNextMatch = viewModel::nextMatch,
                onOpenPreview = viewModel::openStudioPreview,
                onApplyWallpaper = viewModel::requestApplyCurrentStudioWallpaper,
                onDownloadWallpaper = viewModel::downloadCurrentStudioWallpaper
            )

            WallCraftTab.SHOWCASE -> ShowcaseScreen(
                onOpenPreview = viewModel::openShowcasePreview,
                onCopyPrompt = onCopyPrompt,
                onRemixPreset = { preset ->
                    viewModel.remixInStudio(preset.rawInput, preset.style.displayName)
                }
            )

            WallCraftTab.VAULT -> VaultScreen(
                entries = vaultEntries,
                activeFilter = uiState.vaultFilter,
                onSelectFilter = viewModel::selectVaultFilter,
                onOpenInStudio = viewModel::loadVaultEntryIntoStudio,
                onOpenPreview = viewModel::openVaultPreview,
                onCopyPrompt = onCopyPrompt,
                onToggleFavorite = viewModel::toggleFavorite,
                onDeleteEntry = viewModel::deleteEntry,
                onGoToStudio = { viewModel.selectTab(WallCraftTab.STUDIO) }
            )
        }
    }
}
