package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.model.CameraFraming
import com.example.model.QUICK_IDEA_CHIPS
import com.example.model.WallpaperStyle
import com.example.ui.PromptCraftState
import com.example.ui.WallCraftUiState
import com.example.ui.WallpaperRenderState
import com.example.ui.components.ArchitecturalBadge
import com.example.ui.components.ShimmerViewfinderPlaceholder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.StudioSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    uiState: WallCraftUiState,
    onInputChange: (String) -> Unit,
    onSelectQuickIdea: (String, WallpaperStyle) -> Unit,
    onSelectStyle: (WallpaperStyle) -> Unit,
    onSelectCamera: (CameraFraming) -> Unit,
    onToggleWrapQuotes: (Boolean) -> Unit,
    onCraftPrompt: () -> Unit,
    onCopyPrompt: (String) -> Unit,
    onSharePrompt: (String) -> Unit,
    onRenderWallpaper: () -> Unit,
    onSelectMatch: (Int) -> Unit,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onOpenPreview: () -> Unit,
    onApplyWallpaper: () -> Unit,
    onDownloadWallpaper: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            StudioMasthead()

            VisionInputCard(
                rawInput = uiState.rawInput,
                onInputChange = onInputChange,
                onSelectQuickIdea = onSelectQuickIdea
            )

            StyleDirectionSection(
                selectedStyle = uiState.selectedStyle,
                onSelectStyle = onSelectStyle
            )

            FramingAndFormatSection(
                selectedCamera = uiState.selectedCamera,
                wrapInQuotes = uiState.wrapInQuotes,
                onSelectCamera = onSelectCamera,
                onToggleWrapQuotes = onToggleWrapQuotes
            )

            val isCrafting = uiState.promptState is PromptCraftState.Loading ||
                uiState.promptState is PromptCraftState.Streaming

            Button(
                onClick = onCraftPrompt,
                enabled = !isCrafting,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                ),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("craft_prompt_button")
            ) {
                if (isCrafting) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.action_crafting_prompt),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.action_craft_prompt),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.promptState !is PromptCraftState.Idle,
                enter = fadeIn() + expandVertically()
            ) {
                EngineeredPromptStage(
                    promptState = uiState.promptState,
                    renderState = uiState.renderState,
                    onCopyPrompt = onCopyPrompt,
                    onSharePrompt = onSharePrompt,
                    onRegenerate = onCraftPrompt,
                    onRenderWallpaper = onRenderWallpaper
                )
            }

            AnimatedVisibility(
                visible = uiState.renderState !is WallpaperRenderState.Idle,
                enter = fadeIn() + expandVertically()
            ) {
                RenderedWallpaperStage(
                    renderState = uiState.renderState,
                    isExporting = uiState.isExportingWallpaper,
                    onRetry = onRenderWallpaper,
                    onSelectMatch = onSelectMatch,
                    onPreviousMatch = onPreviousMatch,
                    onNextMatch = onNextMatch,
                    onOpenPreview = onOpenPreview,
                    onApplyWallpaper = onApplyWallpaper,
                    onDownloadWallpaper = onDownloadWallpaper
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StudioMasthead() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.studio_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ArchitecturalBadge(
            text = "9:16 • LOCKSCREEN",
            accentColor = ElectricCyan
        )
    }
}

@Composable
private fun VisionInputCard(
    rawInput: String,
    onInputChange: (String) -> Unit,
    onSelectQuickIdea: (String, WallpaperStyle) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.input_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Hindi • Hinglish • EN",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarAmber
                )
            }

            OutlinedTextField(
                value = rawInput,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.input_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                },
                trailingIcon = {
                    if (rawInput.isNotEmpty()) {
                        IconButton(
                            onClick = { onInputChange("") },
                            modifier = Modifier.testTag("clear_input_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "Clear prompt input",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SolarAmber,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                    cursorColor = SolarAmber
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("raw_idea_input")
            )

            Text(
                text = stringResource(R.string.quick_ideas_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(QUICK_IDEA_CHIPS) { chip ->
                    Surface(
                        onClick = { onSelectQuickIdea(chip.rawPrompt, chip.suggestedStyle) },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("quick_chip_${chip.label.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = chip.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleDirectionSection(
    selectedStyle: WallpaperStyle,
    onSelectStyle: (WallpaperStyle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.style_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = selectedStyle.accentHexLabel,
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(WallpaperStyle.entries) { style ->
                val isSelected = style == selectedStyle
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectStyle(style) },
                    label = {
                        Text(
                            text = style.displayName,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("style_chip_${style.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun FramingAndFormatSection(
    selectedCamera: CameraFraming,
    wrapInQuotes: Boolean,
    onSelectCamera: (CameraFraming) -> Unit,
    onToggleWrapQuotes: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.camera_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CameraFraming.entries.forEach { framing ->
                    val selected = framing == selectedCamera
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCamera(framing) },
                        label = {
                            Text(
                                text = framing.displayName,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.testTag("camera_chip_${framing.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.quote_wrap_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Switch(
                    checked = wrapInQuotes,
                    onCheckedChange = onToggleWrapQuotes,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("wrap_quotes_switch")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EngineeredPromptStage(
    promptState: PromptCraftState,
    renderState: WallpaperRenderState,
    onCopyPrompt: (String) -> Unit,
    onSharePrompt: (String) -> Unit,
    onRegenerate: () -> Unit,
    onRenderWallpaper: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    SolarAmber.copy(alpha = 0.55f),
                    ElectricCyan.copy(alpha = 0.45f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.prompt_result_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = SolarAmber
                )
                if (promptState is PromptCraftState.Streaming || promptState is PromptCraftState.Loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan)
                        )
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }

            when (promptState) {
                is PromptCraftState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = ElectricCyan,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Translating concept into 9:16 art direction…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is PromptCraftState.Streaming -> {
                    Text(
                        text = promptState.partialPrompt,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                is PromptCraftState.Success -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ArchitecturalBadge(
                            text = stringResource(R.string.badge_ratio),
                            accentColor = ElectricCyan
                        )
                        ArchitecturalBadge(
                            text = stringResource(R.string.badge_headspace),
                            accentColor = SolarAmber
                        )
                        ArchitecturalBadge(
                            text = stringResource(R.string.badge_clean),
                            accentColor = StudioSuccess
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(14.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Text(
                            text = promptState.prompt,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("engineered_prompt_text")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onCopyPrompt(promptState.prompt) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("copy_prompt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy prompt",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_copy_prompt))
                        }
                        OutlinedButton(
                            onClick = { onSharePrompt(promptState.prompt) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("share_prompt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share prompt",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_share_prompt))
                        }
                        IconButton(
                            onClick = onRegenerate,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .testTag("regenerate_prompt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Regenerate prompt",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val isSearching = renderState is WallpaperRenderState.Loading
                    Button(
                        onClick = onRenderWallpaper,
                        enabled = !isSearching,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("render_wallpaper_button")
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onSecondary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.ImageSearch,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSearching) {
                                stringResource(R.string.action_rendering_wallpaper)
                            } else {
                                stringResource(R.string.action_render_wallpaper)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is PromptCraftState.Error -> {
                    ErrorNoticeRow(
                        message = promptState.message,
                        onRetry = onRegenerate
                    )
                }

                PromptCraftState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun RenderedWallpaperStage(
    renderState: WallpaperRenderState,
    isExporting: Boolean,
    onRetry: () -> Unit,
    onSelectMatch: (Int) -> Unit,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onOpenPreview: () -> Unit,
    onApplyWallpaper: () -> Unit,
    onDownloadWallpaper: () -> Unit
) {
    when (renderState) {
        is WallpaperRenderState.Loading -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ShimmerViewfinderPlaceholder(
                    statusText = stringResource(R.string.action_rendering_wallpaper),
                    modifier = Modifier.widthIn(max = 320.dp)
                )
                Text(
                    text = stringResource(R.string.render_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        is WallpaperRenderState.MatchesFound -> {
            val active = renderState.currentMatch
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Search Query + Match Summary Pill Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArchitecturalBadge(
                        text = "QUERY: ${renderState.searchQuery.uppercase()}",
                        accentColor = SolarAmber
                    )
                    ArchitecturalBadge(
                        text = "${renderState.selectedIndex + 1} / ${renderState.matches.size} • ${active.source.uppercase()}",
                        accentColor = ElectricCyan
                    )
                }

                // Strict 9:16 Vertical Preview Frame with Prev/Next Controls
                Box(
                    modifier = Modifier
                        .widthIn(max = 330.dp)
                        .fillMaxWidth()
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(
                            width = 2.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    SolarAmber.copy(alpha = 0.7f),
                                    ElectricCyan.copy(alpha = 0.7f),
                                    NebulaViolet.copy(alpha = 0.6f)
                                )
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .clickable(onClick = onOpenPreview)
                        .testTag("rendered_wallpaper_card")
                ) {
                    SubcomposeAsyncImage(
                        model = active.imageUrl,
                        contentDescription = active.title,
                        contentScale = ContentScale.Crop,
                        loading = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF0C1020)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = ElectricCyan,
                                    strokeWidth = 3.dp
                                )
                            }
                        },
                        error = {
                            // Fall back to thumbnail if full URL is unavailable
                            AsyncImage(
                                model = active.thumbnailUrl,
                                contentDescription = active.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top-right 1080x1920 Auto-Crop badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "1080×1920 • 9:16",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    // Previous / Next floating arrows when multiple matches exist
                    if (renderState.matches.size > 1) {
                        IconButton(
                            onClick = onPreviousMatch,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 8.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f))
                                .testTag("previous_match_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous wallpaper match",
                                tint = Color.White
                            )
                        }

                        IconButton(
                            onClick = onNextMatch,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 8.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f))
                                .testTag("next_match_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next wallpaper match",
                                tint = Color.White
                            )
                        }
                    }

                    // Bottom lockscreen preview pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Tap for Lockscreen Preview",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }

                // Subtle title & attribution
                Text(
                    text = "${active.title} • ${active.creator} (${active.source})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                // Horizontal 9:16 Thumbnail Picker Strip
                if (renderState.matches.size > 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(renderState.matches, key = { _, item -> item.id }) { index, match ->
                            val isSelected = index == renderState.selectedIndex
                            Box(
                                modifier = Modifier
                                    .width(58.dp)
                                    .aspectRatio(9f / 16f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) SolarAmber else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectMatch(index) }
                                    .testTag("match_thumb_$index")
                            ) {
                                AsyncImage(
                                    model = match.thumbnailUrl,
                                    contentDescription = "Wallpaper option ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Primary Actions: Set Wallpaper & Download 1080x1920 9:16 JPG
                WallpaperActionButtonsRow(
                    isExporting = isExporting,
                    onApplyWallpaper = onApplyWallpaper,
                    onDownloadWallpaper = onDownloadWallpaper
                )
            }
        }

        is WallpaperRenderState.LocalSaved -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            width = 2.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    SolarAmber.copy(alpha = 0.7f),
                                    ElectricCyan.copy(alpha = 0.7f)
                                )
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .clickable(onClick = onOpenPreview)
                        .testTag("rendered_wallpaper_card")
                ) {
                    Image(
                        bitmap = renderState.bitmap.asImageBitmap(),
                        contentDescription = "Saved 9:16 vertical mobile wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Tap for Lockscreen Preview",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }

                WallpaperActionButtonsRow(
                    isExporting = isExporting,
                    onApplyWallpaper = onApplyWallpaper,
                    onDownloadWallpaper = onDownloadWallpaper
                )
            }
        }

        is WallpaperRenderState.Error -> {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                ErrorNoticeRow(
                    message = renderState.message,
                    onRetry = onRetry,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        WallpaperRenderState.Idle -> Unit
    }
}

@Composable
private fun WallpaperActionButtonsRow(
    isExporting: Boolean,
    onApplyWallpaper: () -> Unit,
    onDownloadWallpaper: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onApplyWallpaper,
            enabled = !isExporting,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("studio_apply_wallpaper_button")
        ) {
            if (isExporting) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Wallpaper,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_apply_wallpaper))
        }
        OutlinedButton(
            onClick = onDownloadWallpaper,
            enabled = !isExporting,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("studio_save_wallpaper_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Download,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_save_gallery))
        }
    }
}

@Composable
private fun ErrorNoticeRow(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
        OutlinedButton(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("retry_ai_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Retry")
        }
    }
}
