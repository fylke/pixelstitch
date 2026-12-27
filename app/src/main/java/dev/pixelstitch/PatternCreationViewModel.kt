package dev.pixelstitch

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.pixelstitch.data.PaletteColor
import dev.pixelstitch.data.Pattern
import dev.pixelstitch.data.blankPattern
import dev.pixelstitch.data.requireValidDimensions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

@Suppress("MagicNumber")
private val threadColors =
    listOf(
        0xfff5f5f5,
        0xff222222,
        0xff888888,
        0xff8b4513,
        0xffd83b3b,
        0xffee8b2c,
        0xffffdc45,
        0xff709b45,
        0xff287248,
        0xff249b9b,
        0xff4779c7,
        0xff263c80,
        0xff8d62b3,
        0xffe98eb0,
        0xffdfc5a1,
        0xffb49b72,
    )

data class PatternCreationUiState(
    val name: String = "",
    val width: String = "24",
    val height: String = "24",
    val imageMode: Boolean = false,
    val imageUri: Uri? = null,
    val maxColors: String = "8",
    val selectedIds: Set<Int> = emptySet(),
    val preview: Pattern? = null,
    val processing: Boolean = false,
    val error: Int? = null,
)

@Suppress("TooManyFunctions")
class PatternCreationViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val names = context.resources.getStringArray(R.array.creation_thread_names)
    val threads =
        threadColors.mapIndexed { index, color ->
            PaletteColor(index, names[index], color.toInt(), 'A' + index)
        }

    var state by mutableStateOf(initialState())
        private set
    private var session = -1
    private var generation = 0
    private var previewJob: Job? = null

    fun beginSession(id: Int) {
        if (session != id) {
            cancelPreview()
            session = id
            state = initialState()
        }
    }

    private fun initialState() = PatternCreationUiState(selectedIds = threads.map { it.id }.toSet())

    fun setName(value: String) {
        state = state.copy(name = value, error = null)
    }

    fun setWidth(value: String) = updateSettings { copy(width = value) }

    fun setHeight(value: String) = updateSettings { copy(height = value) }

    fun setImageMode(value: Boolean) = updateSettings { copy(imageMode = value) }

    fun setImage(uri: Uri) = updateSettings { copy(imageUri = uri) }

    fun setMaxColors(value: String) = updateSettings { copy(maxColors = value) }

    fun toggleThread(id: Int) =
        updateSettings {
            copy(selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id)
        }

    private fun updateSettings(update: PatternCreationUiState.() -> PatternCreationUiState) {
        cancelPreview()
        state = state.update().copy(preview = null, processing = false, error = null)
    }

    private fun cancelPreview() {
        generation++
        previewJob?.cancel()
        previewJob = null
    }

    fun cancel() {
        cancelPreview()
        state = state.copy(processing = false, preview = null)
    }

    fun generatePreview() {
        val dimensions = validDimensions()
        val uri = state.imageUri
        val selected = threads.filter { it.id in state.selectedIds }
        val count = state.maxColors.toIntOrNull()
        when {
            dimensions == null -> return
            uri == null -> state = state.copy(error = R.string.image_required)
            count == null || count !in 1..selected.size ->
                state = state.copy(error = R.string.invalid_conversion_colors)
            else -> startPreview(uri, ImageConversionRequest(dimensions.first, dimensions.second, selected, count))
        }
    }

    private fun startPreview(
        uri: Uri,
        request: ImageConversionRequest,
    ) {
        cancelPreview()
        val currentGeneration = generation
        state = state.copy(preview = null, processing = true, error = null)
        previewJob =
            viewModelScope.launch {
                try {
                    val preview = withContext(Dispatchers.IO) { createImagePattern(context, uri, request) }
                    if (generation == currentGeneration) state = state.copy(preview = preview)
                } catch (failure: IOException) {
                    reportImageFailure(failure, currentGeneration)
                } catch (failure: SecurityException) {
                    reportImageFailure(failure, currentGeneration)
                } catch (failure: IllegalArgumentException) {
                    reportImageFailure(failure, currentGeneration)
                } finally {
                    if (generation == currentGeneration) state = state.copy(processing = false)
                }
            }
    }

    private fun reportImageFailure(
        failure: Exception,
        currentGeneration: Int,
    ) {
        Log.e("PatternCreation", "Could not read or process selected image", failure)
        if (generation == currentGeneration) state = state.copy(error = R.string.image_processing_error)
    }

    fun create(onCreate: (String, Pattern) -> Unit) {
        if (state.name.isBlank()) {
            state = state.copy(error = R.string.project_name_required)
            return
        }
        val dimensions = validDimensions() ?: return
        val pattern =
            if (state.imageMode) {
                state.preview
            } else {
                blankPattern(dimensions.first, dimensions.second, context.getString(R.string.blank_thread_name))
            }
        if (pattern == null) {
            state = state.copy(error = R.string.preview_required)
        } else {
            onCreate(state.name, pattern)
        }
    }

    private fun validDimensions(): Pair<Int, Int>? {
        val width = state.width.toIntOrNull()
        val height = state.height.toIntOrNull()
        if (width == null || height == null) {
            state = state.copy(error = R.string.invalid_pattern_dimensions)
            return null
        }
        return try {
            requireValidDimensions(width, height)
            width to height
        } catch (_: IllegalArgumentException) {
            state = state.copy(error = R.string.invalid_pattern_dimensions)
            null
        }
    }
}
