package dev.pixelstitch

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.pixelstitch.data.MAX_CONVERSION_COLORS
import dev.pixelstitch.data.MAX_PATTERN_DIMENSION

@Composable
@Suppress("ktlint:standard:function-naming")
internal fun PatternCreationDialog(
    projectState: ProjectUiState,
    projectModel: ProjectViewModel,
) {
    val model: PatternCreationViewModel = viewModel()
    LaunchedEffect(projectState.creationSession) { model.beginSession(projectState.creationSession) }
    val state = model.state
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) model.setImage(uri)
        }
    val dismiss = {
        model.cancel()
        projectModel.dismissCreate()
    }
    AlertDialog(
        onDismissRequest = { if (!projectState.saving) dismiss() },
        title = { Text(stringResource(R.string.new_project)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CreationBasics(state, model, !projectState.saving)
                if (state.imageMode) {
                    ImageCreationOptions(state, model, !projectState.saving) { picker.launch("image/*") }
                }
                (state.error ?: projectState.createError)?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !projectState.saving && !state.processing && (!state.imageMode || state.preview != null),
                onClick = { model.create(projectModel::createProject) },
            ) { Text(stringResource(R.string.create)) }
        },
        dismissButton = {
            TextButton(onClick = dismiss, enabled = !projectState.saving) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
@Suppress("ktlint:standard:function-naming")
private fun CreationBasics(
    state: PatternCreationUiState,
    model: PatternCreationViewModel,
    enabled: Boolean,
) {
    OutlinedTextField(
        value = state.name,
        onValueChange = model::setName,
        label = { Text(stringResource(R.string.project_name)) },
        singleLine = true,
        enabled = enabled,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !state.imageMode,
            onClick = { model.setImageMode(false) },
            enabled = enabled,
            label = { Text(stringResource(R.string.blank_pattern)) },
        )
        FilterChip(
            selected = state.imageMode,
            onClick = { model.setImageMode(true) },
            enabled = enabled,
            label = { Text(stringResource(R.string.image_pattern)) },
        )
    }
    Text(stringResource(R.string.pattern_dimensions_help, MAX_PATTERN_DIMENSION))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.width,
            onValueChange = model::setWidth,
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.pattern_width)) },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedTextField(
            value = state.height,
            onValueChange = model::setHeight,
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.pattern_height)) },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}

@Composable
@Suppress("ktlint:standard:function-naming")
private fun ImageCreationOptions(
    state: PatternCreationUiState,
    model: PatternCreationViewModel,
    enabled: Boolean,
    selectImage: () -> Unit,
) {
    TextButton(onClick = selectImage, enabled = enabled) {
        Text(stringResource(if (state.imageUri == null) R.string.select_image else R.string.change_image))
    }
    if (state.imageUri != null) Text(stringResource(R.string.image_selected))
    OutlinedTextField(
        value = state.maxColors,
        onValueChange = model::setMaxColors,
        label = { Text(stringResource(R.string.maximum_colors)) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    ThreadSelection(state, model, enabled)
    TextButton(onClick = model::generatePreview, enabled = enabled && !state.processing) {
        Text(stringResource(R.string.preview_pattern))
    }
    if (state.processing) CircularProgressIndicator()
    state.preview?.let { pattern ->
        Text(stringResource(R.string.pattern_preview))
        PatternGrid(
            pattern = pattern,
            selectedColor = null,
            enabled = false,
            onStitchClick = {},
            modifier = Modifier.fillMaxWidth().height(180.dp),
        )
        Text(pattern.palette.joinToString { it.name }, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
@Suppress("ktlint:standard:function-naming")
private fun ThreadSelection(
    state: PatternCreationUiState,
    model: PatternCreationViewModel,
    enabled: Boolean,
) {
    Text(stringResource(R.string.select_threads))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        model.threads.forEach { thread ->
            FilterChip(
                selected = thread.id in state.selectedIds,
                onClick = { model.toggleThread(thread.id) },
                enabled = enabled,
                leadingIcon = { Canvas(Modifier.size(16.dp)) { drawCircle(Color(thread.argb)) } },
                label = { Text(thread.name) },
            )
        }
    }
    Text(stringResource(R.string.thread_selection_help, MAX_CONVERSION_COLORS))
}
