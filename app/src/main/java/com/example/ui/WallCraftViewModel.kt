package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.WallpaperAiRepository
import com.example.data.WallpaperDatabase
import com.example.data.WallpaperEntry
import com.example.data.WallpaperVaultRepository
import com.example.model.CameraFraming
import com.example.model.ShowcasePreset
import com.example.model.WallpaperApplyTarget
import com.example.model.WallpaperStyle
import com.example.model.WebWallpaperMatch
import com.example.util.WallpaperSystemActions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "WallCraftViewModel"

enum class WallCraftTab { STUDIO, SHOWCASE, VAULT }

enum class VaultFilter(val label: String) {
    ALL("All"),
    WITH_ART("With 9:16 Art"),
    FAVORITES("Favorites")
}

sealed interface PromptCraftState {
    data object Idle : PromptCraftState
    data object Loading : PromptCraftState
    data class Streaming(val partialPrompt: String) : PromptCraftState
    data class Success(val prompt: String, val entryId: Long?) : PromptCraftState
    data class Error(val message: String) : PromptCraftState
}

sealed interface WallpaperRenderState {
    data object Idle : WallpaperRenderState
    data object Loading : WallpaperRenderState
    data class MatchesFound(
        val searchQuery: String,
        val matches: List<WebWallpaperMatch>,
        val selectedIndex: Int = 0
    ) : WallpaperRenderState {
        val currentMatch: WebWallpaperMatch
            get() = matches[selectedIndex.coerceIn(0, matches.lastIndex)]
    }
    data class LocalSaved(val bitmap: Bitmap, val localPath: String?) : WallpaperRenderState
    data class Error(val message: String) : WallpaperRenderState
}

data class PreviewPayload(
    val title: String,
    val rawInput: String,
    val engineeredPrompt: String,
    val styleName: String,
    val bitmap: Bitmap? = null,
    val localImagePath: String? = null,
    val remoteImageUrl: String? = null,
    @DrawableRes val drawableRes: Int? = null
)

data class WallCraftUiState(
    val activeTab: WallCraftTab = WallCraftTab.STUDIO,
    val rawInput: String = "",
    val selectedStyle: WallpaperStyle = WallpaperStyle.AUTO_CINEMATIC,
    val selectedCamera: CameraFraming = CameraFraming.AUTO,
    val wrapInQuotes: Boolean = false,
    val promptState: PromptCraftState = PromptCraftState.Idle,
    val renderState: WallpaperRenderState = WallpaperRenderState.Idle,
    val vaultFilter: VaultFilter = VaultFilter.ALL,
    val previewPayload: PreviewPayload? = null,
    val pendingApplyBitmap: Bitmap? = null,
    val isApplyingWallpaper: Boolean = false,
    val isExportingWallpaper: Boolean = false,
    val fallbackOpenUrl: String? = null,
    val snackbarMessage: String? = null
)

class WallCraftViewModel(application: Application) : AndroidViewModel(application) {

    private val aiRepository = WallpaperAiRepository()
    private val vaultRepository = WallpaperVaultRepository(
        context = application.applicationContext,
        dao = WallpaperDatabase.getInstance(application.applicationContext).wallpaperDao()
    )

    private val _uiState = MutableStateFlow(WallCraftUiState())
    val uiState: StateFlow<WallCraftUiState> = _uiState.asStateFlow()

    val vaultEntries: StateFlow<List<WallpaperEntry>> = vaultRepository.entries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private var craftJob: Job? = null
    private var renderJob: Job? = null

    fun selectTab(tab: WallCraftTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateRawInput(text: String) {
        _uiState.update { it.copy(rawInput = text) }
    }

    fun selectStyle(style: WallpaperStyle) {
        _uiState.update { it.copy(selectedStyle = style) }
    }

    fun selectCamera(camera: CameraFraming) {
        _uiState.update { it.copy(selectedCamera = camera) }
    }

    fun toggleWrapInQuotes(enabled: Boolean) {
        _uiState.update { it.copy(wrapInQuotes = enabled) }
    }

    fun selectVaultFilter(filter: VaultFilter) {
        _uiState.update { it.copy(vaultFilter = filter) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun clearFallbackUrl() {
        _uiState.update { it.copy(fallbackOpenUrl = null) }
    }

    fun applyQuickIdea(rawPrompt: String, style: WallpaperStyle) {
        _uiState.update {
            it.copy(
                rawInput = rawPrompt,
                selectedStyle = style
            )
        }
    }

    fun remixInStudio(rawInput: String, styleName: String) {
        val matchedStyle = WallpaperStyle.entries.firstOrNull {
            it.displayName.equals(styleName, ignoreCase = true) || it.name == styleName
        } ?: WallpaperStyle.AUTO_CINEMATIC
        _uiState.update {
            it.copy(
                activeTab = WallCraftTab.STUDIO,
                rawInput = rawInput,
                selectedStyle = matchedStyle,
                previewPayload = null
            )
        }
    }

    fun craftPrompt() {
        val current = _uiState.value
        val cleaned = current.rawInput.trim()
        if (cleaned.isEmpty()) {
            showMessage("Enter a wallpaper idea in Hindi, Hinglish, or English first.")
            return
        }

        craftJob?.cancel()
        renderJob?.cancel()

        craftJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    promptState = PromptCraftState.Loading,
                    renderState = WallpaperRenderState.Idle
                )
            }
            try {
                val finalPrompt = aiRepository.streamEngineeredPrompt(
                    rawIdea = cleaned,
                    style = current.selectedStyle,
                    cameraFraming = current.selectedCamera,
                    wrapInQuotes = current.wrapInQuotes,
                    onPartialUpdate = { partial ->
                        _uiState.update { state ->
                            state.copy(promptState = PromptCraftState.Streaming(partial))
                        }
                    }
                )

                val entryId = vaultRepository.saveCraftedPrompt(
                    rawInput = cleaned,
                    styleName = current.selectedStyle.displayName,
                    cameraFraming = current.selectedCamera.displayName,
                    engineeredPrompt = finalPrompt
                )

                _uiState.update {
                    it.copy(
                        promptState = PromptCraftState.Success(
                            prompt = finalPrompt,
                            entryId = entryId
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Prompt crafting timed out", e)
                _uiState.update {
                    it.copy(
                        promptState = PromptCraftState.Error(
                            "Prompt engineering timed out. Check your connection and try again."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prompt crafting failed", e)
                _uiState.update {
                    it.copy(
                        promptState = PromptCraftState.Error(
                            e.localizedMessage ?: "Could not engineer prompt. Please retry."
                        )
                    )
                }
            }
        }
    }

    fun renderCurrentPrompt() {
        val current = _uiState.value
        if (current.promptState !is PromptCraftState.Success) return
        val idea = current.rawInput.trim().ifBlank { current.promptState.prompt.take(120) }
        renderJob?.cancel()

        renderJob = viewModelScope.launch {
            _uiState.update { it.copy(renderState = WallpaperRenderState.Loading) }
            try {
                val searchResult = aiRepository.searchVerticalWallpapers(
                    rawIdea = idea,
                    style = current.selectedStyle
                )
                _uiState.update {
                    it.copy(
                        renderState = WallpaperRenderState.MatchesFound(
                            searchQuery = searchResult.searchQuery,
                            matches = searchResult.matches,
                            selectedIndex = 0
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Web wallpaper search timed out", e)
                _uiState.update {
                    it.copy(
                        renderState = WallpaperRenderState.Error(
                            "Wallpaper search timed out. Tap retry to search again."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Web wallpaper search failed", e)
                _uiState.update {
                    it.copy(
                        renderState = WallpaperRenderState.Error(
                            e.localizedMessage ?: "Could not load vertical wallpapers. Please retry."
                        )
                    )
                }
            }
        }
    }

    fun selectMatch(index: Int) {
        _uiState.update { state ->
            val current = state.renderState as? WallpaperRenderState.MatchesFound ?: return@update state
            if (current.matches.isEmpty()) return@update state
            val wrapped = ((index % current.matches.size) + current.matches.size) % current.matches.size
            state.copy(renderState = current.copy(selectedIndex = wrapped))
        }
    }

    fun nextMatch() {
        val current = _uiState.value.renderState as? WallpaperRenderState.MatchesFound ?: return
        selectMatch(current.selectedIndex + 1)
    }

    fun previousMatch() {
        val current = _uiState.value.renderState as? WallpaperRenderState.MatchesFound ?: return
        selectMatch(current.selectedIndex - 1)
    }

    fun openStudioPreview() {
        val current = _uiState.value
        val promptSuccess = current.promptState as? PromptCraftState.Success ?: return
        when (val render = current.renderState) {
            is WallpaperRenderState.MatchesFound -> {
                val selected = render.currentMatch
                _uiState.update {
                    it.copy(
                        previewPayload = PreviewPayload(
                            title = selected.title,
                            rawInput = current.rawInput.trim(),
                            engineeredPrompt = promptSuccess.prompt,
                            styleName = "${current.selectedStyle.displayName} • ${selected.source}",
                            remoteImageUrl = selected.imageUrl
                        )
                    )
                }
            }

            is WallpaperRenderState.LocalSaved -> {
                _uiState.update {
                    it.copy(
                        previewPayload = PreviewPayload(
                            title = current.rawInput.trim().ifBlank { "Studio Wallpaper" },
                            rawInput = current.rawInput.trim(),
                            engineeredPrompt = promptSuccess.prompt,
                            styleName = current.selectedStyle.displayName,
                            bitmap = render.bitmap,
                            localImagePath = render.localPath
                        )
                    )
                }
            }

            else -> Unit
        }
    }

    fun openShowcasePreview(preset: ShowcasePreset) {
        _uiState.update {
            it.copy(
                previewPayload = PreviewPayload(
                    title = preset.title,
                    rawInput = preset.rawInput,
                    engineeredPrompt = preset.engineeredPrompt,
                    styleName = preset.style.displayName,
                    drawableRes = preset.imageRes
                )
            )
        }
    }

    fun openVaultPreview(entry: WallpaperEntry) {
        if (entry.localImagePath == null) return
        _uiState.update {
            it.copy(
                previewPayload = PreviewPayload(
                    title = entry.rawInput,
                    rawInput = entry.rawInput,
                    engineeredPrompt = entry.engineeredPrompt,
                    styleName = entry.styleName,
                    localImagePath = entry.localImagePath
                )
            )
        }
    }

    fun loadVaultEntryIntoStudio(entry: WallpaperEntry) {
        val matchedStyle = WallpaperStyle.entries.firstOrNull {
            it.displayName.equals(entry.styleName, ignoreCase = true)
        } ?: WallpaperStyle.AUTO_CINEMATIC
        val matchedCamera = CameraFraming.entries.firstOrNull {
            it.displayName.equals(entry.cameraFraming, ignoreCase = true)
        } ?: CameraFraming.AUTO

        viewModelScope.launch {
            val decodedBitmap = entry.localImagePath?.let { path ->
                WallpaperSystemActions.decodeLocalFile(path)
            }
            _uiState.update {
                it.copy(
                    activeTab = WallCraftTab.STUDIO,
                    rawInput = entry.rawInput,
                    selectedStyle = matchedStyle,
                    selectedCamera = matchedCamera,
                    promptState = PromptCraftState.Success(
                        prompt = entry.engineeredPrompt,
                        entryId = entry.id
                    ),
                    renderState = if (decodedBitmap != null) {
                        WallpaperRenderState.LocalSaved(decodedBitmap, entry.localImagePath)
                    } else {
                        WallpaperRenderState.Idle
                    },
                    previewPayload = null
                )
            }
        }
    }

    fun dismissPreview() {
        _uiState.update { it.copy(previewPayload = null) }
    }

    fun toggleFavorite(entry: WallpaperEntry) {
        viewModelScope.launch {
            vaultRepository.toggleFavorite(entry)
        }
    }

    fun deleteEntry(entry: WallpaperEntry) {
        viewModelScope.launch {
            vaultRepository.deleteEntry(entry)
            showMessage("Removed from Vault")
        }
    }

    fun requestApplyCurrentStudioWallpaper() {
        when (val render = _uiState.value.renderState) {
            is WallpaperRenderState.LocalSaved -> requestApplyBitmap(render.bitmap)
            is WallpaperRenderState.MatchesFound -> requestApplyRemoteUrl(render.currentMatch.imageUrl)
            else -> Unit
        }
    }

    fun downloadCurrentStudioWallpaper() {
        when (val render = _uiState.value.renderState) {
            is WallpaperRenderState.LocalSaved -> saveBitmapToGallery(render.bitmap)
            is WallpaperRenderState.MatchesFound -> downloadAndSaveRemoteUrl(render.currentMatch.imageUrl)
            else -> Unit
        }
    }

    fun requestApplyPreviewWallpaper() {
        val payload = _uiState.value.previewPayload ?: return
        if (payload.remoteImageUrl != null && payload.bitmap == null) {
            requestApplyRemoteUrl(payload.remoteImageUrl)
            return
        }
        viewModelScope.launch {
            val bitmap = resolveLocalOrDrawableBitmap(payload)
            if (bitmap != null) {
                _uiState.update { it.copy(pendingApplyBitmap = bitmap) }
            } else {
                showMessage("Unable to load wallpaper image.")
            }
        }
    }

    fun requestApplyBitmap(bitmap: Bitmap) {
        _uiState.update { it.copy(pendingApplyBitmap = bitmap) }
    }

    private fun requestApplyRemoteUrl(imageUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingWallpaper = true) }
            val result = WallpaperSystemActions.downloadAndCenterCrop1080x1920(imageUrl)
            _uiState.update { it.copy(isExportingWallpaper = false) }
            result.onSuccess { croppedBitmap ->
                attachToCurrentVaultEntryIfPresent(croppedBitmap)
                _uiState.update { it.copy(pendingApplyBitmap = croppedBitmap) }
            }.onFailure {
                // Graceful fallback: open original image in browser without showing a scary error
                _uiState.update { it.copy(fallbackOpenUrl = imageUrl) }
            }
        }
    }

    private fun downloadAndSaveRemoteUrl(imageUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingWallpaper = true) }
            val downloadResult = WallpaperSystemActions.downloadAndCenterCrop1080x1920(imageUrl)
            val cropped = downloadResult.getOrNull()
            if (cropped == null) {
                // Graceful fallback: open original image URL without displaying an error
                _uiState.update {
                    it.copy(
                        isExportingWallpaper = false,
                        fallbackOpenUrl = imageUrl
                    )
                }
                return@launch
            }

            attachToCurrentVaultEntryIfPresent(cropped)
            val saveResult = WallpaperSystemActions.saveBitmapToGallery(
                context = getApplication(),
                bitmap = cropped
            )
            _uiState.update {
                it.copy(
                    isExportingWallpaper = false,
                    snackbarMessage = if (saveResult.isSuccess) {
                        "Saved 1080×1920 JPG to Pictures/WallCraft"
                    } else {
                        saveResult.exceptionOrNull()?.localizedMessage ?: "Could not save JPG."
                    }
                )
            }
        }
    }

    private suspend fun attachToCurrentVaultEntryIfPresent(bitmap: Bitmap) {
        val entryId = (_uiState.value.promptState as? PromptCraftState.Success)?.entryId ?: return
        runCatching { vaultRepository.attachRenderedBitmap(entryId, bitmap) }
    }

    fun dismissApplyDialog() {
        _uiState.update { it.copy(pendingApplyBitmap = null) }
    }

    fun confirmApplyWallpaper(target: WallpaperApplyTarget) {
        val bitmap = _uiState.value.pendingApplyBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingWallpaper = true) }
            val result = WallpaperSystemActions.applyWallpaper(
                context = getApplication(),
                bitmap = bitmap,
                target = target
            )
            _uiState.update {
                it.copy(
                    isApplyingWallpaper = false,
                    pendingApplyBitmap = null,
                    snackbarMessage = if (result.isSuccess) {
                        "Applied 9:16 wallpaper to ${target.label}"
                    } else {
                        result.exceptionOrNull()?.localizedMessage ?: "Failed to apply wallpaper."
                    }
                )
            }
        }
    }

    fun savePreviewToGallery() {
        val payload = _uiState.value.previewPayload ?: return
        if (payload.remoteImageUrl != null && payload.bitmap == null) {
            downloadAndSaveRemoteUrl(payload.remoteImageUrl)
            return
        }
        viewModelScope.launch {
            val bitmap = resolveLocalOrDrawableBitmap(payload)
            if (bitmap != null) {
                saveBitmapToGallery(bitmap)
            } else {
                showMessage("Unable to load wallpaper image.")
            }
        }
    }

    fun saveBitmapToGallery(bitmap: Bitmap) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingWallpaper = true) }
            val result = WallpaperSystemActions.saveBitmapToGallery(
                context = getApplication(),
                bitmap = bitmap
            )
            _uiState.update {
                it.copy(
                    isExportingWallpaper = false,
                    snackbarMessage = if (result.isSuccess) {
                        "Saved 1080×1920 JPG to Pictures/WallCraft"
                    } else {
                        result.exceptionOrNull()?.localizedMessage ?: "Failed to save wallpaper."
                    }
                )
            }
        }
    }

    private suspend fun resolveLocalOrDrawableBitmap(payload: PreviewPayload): Bitmap? {
        if (payload.bitmap != null) return payload.bitmap
        if (payload.localImagePath != null) {
            return WallpaperSystemActions.decodeLocalFile(payload.localImagePath)
        }
        if (payload.drawableRes != null) {
            return WallpaperSystemActions.decodeDrawable(getApplication(), payload.drawableRes)
        }
        return null
    }
}
