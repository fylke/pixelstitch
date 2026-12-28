package dev.pixelstitch

import android.app.Application
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.pixelstitch.data.PaletteColor
import dev.pixelstitch.data.Pattern
import dev.pixelstitch.data.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProjectUiState(
    val projects: List<Project> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val loadError: Int? = null,
    val createError: Int? = null,
    val showCreate: Boolean = false,
    val creationSession: Int = 0,
    val selectedProject: Project? = null,
    val pattern: Pattern? = null,
    val patternLoading: Boolean = false,
    val patternError: Int? = null,
    val progressError: Int? = null,
    val editError: Int? = null,
    val paletteError: Int? = null,
    val projectActionError: Int? = null,
    val exportError: Int? = null,
    val selectedColor: Int? = null,
    val editMode: Boolean = false,
    val editColor: Int? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
)

private sealed interface WorkspaceChange

private data class ProgressChange(
    val index: Int,
    val before: Boolean,
    val after: Boolean,
) : WorkspaceChange

private data class StitchChange(
    val before: Map<Int, Int>,
    val after: Map<Int, Int>,
) : WorkspaceChange

private data class PaletteChange(
    val before: List<PaletteColor>,
    val after: List<PaletteColor>,
    val remap: Map<Int, Int>,
    val beforeStitches: Map<Int, Int>,
    val afterStitches: Map<Int, Int>,
) : WorkspaceChange

class ProjectViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val repository = (application as PixelstitchApplication).projects

    var state by mutableStateOf(ProjectUiState())
        private set
    private val undo = mutableListOf<WorkspaceChange>()
    private val redo = mutableListOf<WorkspaceChange>()

    init {
        loadProjects()
    }

    fun loadProjects() {
        if (state.saving) return
        state = state.copy(loading = true, loadError = null)
        viewModelScope.launch {
            try {
                val projects = withContext(Dispatchers.IO) { repository.list() }
                state = state.copy(projects = projects, loading = false)
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to load projects", error)
                state = state.copy(loading = false, loadError = R.string.projects_load_error)
            }
        }
    }

    fun showCreate() {
        state =
            state.copy(
                showCreate = true,
                createError = null,
                creationSession = state.creationSession + 1,
            )
    }

    fun dismissCreate() {
        if (!state.saving) state = state.copy(showCreate = false, createError = null)
    }

    fun createProject(
        name: String,
        pattern: Pattern,
    ) {
        if (state.saving) return
        if (name.isBlank()) {
            state = state.copy(createError = R.string.project_name_required)
            return
        }
        state = state.copy(saving = true, createError = null)
        viewModelScope.launch {
            try {
                val project =
                    withContext(Dispatchers.IO) { repository.create(name, pattern) }
                state =
                    state.copy(
                        projects = listOf(project) + state.projects,
                        saving = false,
                        showCreate = false,
                    )
                openProject(project)
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to save project", error)
                state = state.copy(saving = false, createError = R.string.project_create_error)
            } catch (error: IllegalArgumentException) {
                Log.e("ProjectViewModel", "Invalid pattern for new project", error)
                state = state.copy(saving = false, createError = R.string.project_create_error)
            }
        }
    }

    fun openProject(project: Project) {
        if (state.saving) return
        undo.clear()
        redo.clear()
        state =
            state.copy(
                selectedProject = project,
                pattern = null,
                patternLoading = true,
                patternError = null,
                progressError = null,
                selectedColor = null,
                canUndo = false,
                canRedo = false,
            )
        viewModelScope.launch {
            try {
                val pattern = withContext(Dispatchers.IO) { repository.loadPattern(project.id) }
                if (state.selectedProject?.id == project.id) {
                    state = state.copy(pattern = pattern, patternLoading = false)
                }
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to load pattern", error)
                if (state.selectedProject?.id == project.id) {
                    state = state.copy(patternLoading = false, patternError = R.string.pattern_load_error)
                }
            }
        }
    }

    fun closeProject() {
        if (!state.saving) {
            undo.clear()
            redo.clear()
            state =
                state.copy(
                    selectedProject = null,
                    pattern = null,
                    editMode = false,
                    editColor = null,
                    editError = null,
                    paletteError = null,
                    canUndo = false,
                    canRedo = false,
                )
        }
    }

    fun renameProject(
        projectId: String,
        name: String,
    ) {
        if (state.saving) return
        state = state.copy(saving = true, projectActionError = null)
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) { repository.rename(projectId, name) }
                state =
                    state.copy(
                        projects = state.projects.map { if (it.id == projectId) updated else it },
                        selectedProject = if (state.selectedProject?.id == projectId) updated else state.selectedProject,
                        saving = false,
                    )
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to rename project", error)
                state = state.copy(saving = false, projectActionError = R.string.project_action_error)
            } catch (error: IllegalArgumentException) {
                Log.e("ProjectViewModel", "Rejected project rename", error)
                state = state.copy(saving = false, projectActionError = R.string.project_action_error)
            }
        }
    }

    fun duplicateProject(projectId: String) {
        if (state.saving) return
        state = state.copy(saving = true, projectActionError = null)
        viewModelScope.launch {
            try {
                val duplicate = withContext(Dispatchers.IO) { repository.duplicate(projectId) }
                state =
                    state.copy(
                        projects = listOf(duplicate) + state.projects,
                        saving = false,
                    )
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to duplicate project", error)
                state = state.copy(saving = false, projectActionError = R.string.project_action_error)
            }
        }
    }

    fun deleteProject(projectId: String) {
        if (state.saving) return
        state = state.copy(saving = true, projectActionError = null)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.delete(projectId) }
                state =
                    state.copy(
                        projects = state.projects.filterNot { it.id == projectId },
                        selectedProject = if (state.selectedProject?.id == projectId) null else state.selectedProject,
                        pattern = if (state.selectedProject?.id == projectId) null else state.pattern,
                        saving = false,
                    )
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to delete project", error)
                state = state.copy(saving = false, projectActionError = R.string.project_action_error)
            }
        }
    }

    fun exportImage() {
        val project = state.selectedProject ?: return
        val pattern = state.pattern ?: return
        state = state.copy(exportError = null)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                PatternExporter.shareImage(getApplication(), project.name, pattern)
            } catch (error: Exception) {
                Log.e("ProjectViewModel", "Failed to export image", error)
                state = state.copy(exportError = R.string.export_error)
            }
        }
    }

    fun exportPdf() {
        val project = state.selectedProject ?: return
        val pattern = state.pattern ?: return
        state = state.copy(exportError = null)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                PatternExporter.sharePdf(getApplication(), project.name, pattern)
            } catch (error: Exception) {
                Log.e("ProjectViewModel", "Failed to export PDF", error)
                state = state.copy(exportError = R.string.export_error)
            }
        }
    }

    fun selectColor(id: Int?) {
        state = state.copy(selectedColor = id)
    }

    fun setEditMode(enabled: Boolean) {
        state =
            state.copy(
                editMode = enabled,
                editColor =
                    if (enabled) {
                        state.editColor ?: state.selectedColor ?: state.pattern
                            ?.palette
                            ?.firstOrNull()
                            ?.id
                    } else {
                        null
                    },
            )
    }

    fun selectEditColor(id: Int?) {
        state = state.copy(editMode = true, editColor = id)
    }

    fun toggleStitch(index: Int) {
        val pattern = state.pattern ?: return
        if (state.saving || index !in pattern.completed.indices) return
        val before = pattern.completed[index] != 0.toByte()
        saveChange(ProgressChange(index, before, !before), isUndo = false, isRedo = false)
    }

    fun editStitches(indices: List<Int>) {
        val pattern = state.pattern ?: return
        if (state.saving) return
        val colorId = state.editColor
        val fallback = pattern.palette.firstOrNull()?.id ?: return
        val before = mutableMapOf<Int, Int>()
        val after = mutableMapOf<Int, Int>()
        indices.distinct().forEach { index ->
            if (index in pattern.stitches.indices) {
                val oldId = pattern.stitches[index].toInt() and 0xffff
                val newId = colorId ?: fallback
                if (oldId != newId) {
                    before[index] = oldId
                    after[index] = newId
                }
            }
        }
        if (before.isNotEmpty()) {
            saveChange(StitchChange(before, after), isUndo = false, isRedo = false)
        }
    }

    fun addPaletteColor(
        name: String,
        argb: Int,
        symbol: String,
    ) {
        val pattern = state.pattern ?: return
        if (state.saving) return
        val nextId = (0..0xffff).firstOrNull { id -> pattern.palette.none { it.id == id } } ?: return
        val before = pattern.palette
        val after = before + PaletteColor(nextId, name.trim(), argb, symbol)
        applyPaletteChange(before, after)
    }

    fun updatePaletteColor(
        id: Int,
        name: String,
        argb: Int,
        symbol: String,
    ) {
        val pattern = state.pattern ?: return
        if (state.saving) return
        val before = pattern.palette
        val after = before.map { if (it.id == id) it.copy(name = name.trim(), argb = argb, symbol = symbol) else it }
        applyPaletteChange(before, after)
    }

    fun movePaletteColor(
        id: Int,
        offset: Int,
    ) {
        val pattern = state.pattern ?: return
        if (state.saving) return
        val before = pattern.palette
        val index = before.indexOfFirst { it.id == id }
        val destination = (index + offset).coerceIn(0, before.lastIndex)
        if (index < 0 || index == destination) return
        val reordered = before.toMutableList()
        val color = reordered.removeAt(index)
        reordered.add(destination, color)
        applyPaletteChange(before, reordered)
    }

    fun removePaletteColor(id: Int) {
        val pattern = state.pattern ?: return
        if (state.saving || pattern.palette.size <= 1) return
        val before = pattern.palette
        val replacement = before.firstOrNull { it.id != id } ?: return
        val after = before.filter { it.id != id }
        val beforeStitches = mutableMapOf<Int, Int>()
        val afterStitches = mutableMapOf<Int, Int>()
        pattern.stitches.forEachIndexed { index, stitch ->
            val oldId = stitch.toInt() and 0xffff
            if (oldId == id) {
                beforeStitches[index] = id
                afterStitches[index] = replacement.id
            }
        }
        applyPaletteChange(before, after, mapOf(id to replacement.id), beforeStitches, afterStitches)
    }

    private fun applyPaletteChange(
        before: List<PaletteColor>,
        after: List<PaletteColor>,
        remap: Map<Int, Int> = emptyMap(),
        beforeStitches: Map<Int, Int> = emptyMap(),
        afterStitches: Map<Int, Int> = emptyMap(),
    ) {
        saveChange(
            PaletteChange(before, after, remap, beforeStitches, afterStitches),
            isUndo = false,
            isRedo = false,
        )
    }

    fun undo() {
        if (!state.saving && undo.isNotEmpty()) saveChange(undo.last(), isUndo = true, isRedo = false)
    }

    fun redo() {
        if (!state.saving && redo.isNotEmpty()) saveChange(redo.last(), isUndo = false, isRedo = true)
    }

    private fun saveChange(
        change: WorkspaceChange,
        isUndo: Boolean,
        isRedo: Boolean,
    ) {
        val project = state.selectedProject ?: return
        state = state.copy(saving = true, progressError = null, editError = null, paletteError = null)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    when (change) {
                        is ProgressChange -> {
                            val value = if (isUndo) change.before else change.after
                            repository.setCompleted(project.id, change.index, value)
                        }
                        is StitchChange -> {
                            val values = if (isUndo) change.before else change.after
                            repository.setStitches(project.id, values)
                        }
                        is PaletteChange -> {
                            if (isUndo) {
                                repository.replacePalette(
                                    project.id,
                                    change.before,
                                    emptyMap(),
                                    change.beforeStitches,
                                )
                            } else {
                                repository.replacePalette(
                                    project.id,
                                    change.after,
                                    change.remap,
                                    change.afterStitches,
                                )
                            }
                        }
                    }
                }
                val pattern = state.pattern ?: return@launch
                val updatedPattern =
                    when (change) {
                        is ProgressChange -> {
                            val value = if (isUndo) change.before else change.after
                            val completed = pattern.completed.copyOf()
                            completed[change.index] = if (value) 1 else 0
                            pattern.copy(completed = completed)
                        }
                        is StitchChange -> {
                            val values = if (isUndo) change.before else change.after
                            val stitches = pattern.stitches.copyOf()
                            values.forEach { (index, colorId) -> stitches[index] = colorId.toShort() }
                            pattern.copy(stitches = stitches)
                        }
                        is PaletteChange -> {
                            val selectedPalette = if (isUndo) change.before else change.after
                            val remap = if (isUndo) emptyMap() else change.remap
                            val stitchChanges = if (isUndo) change.beforeStitches else change.afterStitches
                            val stitches = pattern.stitches.copyOf()
                            stitches.indices.forEach { index ->
                                val oldId = stitches[index].toInt() and 0xffff
                                remap[oldId]?.let { stitches[index] = it.toShort() }
                            }
                            stitchChanges.forEach { (index, colorId) -> stitches[index] = colorId.toShort() }
                            pattern.copy(palette = selectedPalette, stitches = stitches)
                        }
                    }
                when {
                    isUndo -> {
                        undo.removeAt(undo.lastIndex)
                        redo.add(change)
                    }
                    isRedo -> {
                        redo.removeAt(redo.lastIndex)
                        undo.add(change)
                    }
                    else -> {
                        undo.add(change)
                        redo.clear()
                    }
                }
                state =
                    state.copy(
                        pattern = updatedPattern,
                        saving = false,
                        canUndo = undo.isNotEmpty(),
                        canRedo = redo.isNotEmpty(),
                    )
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to save workspace change", error)
                val message =
                    when (change) {
                        is ProgressChange -> R.string.progress_save_error
                        is StitchChange -> R.string.edit_save_error
                        is PaletteChange -> R.string.palette_save_error
                    }
                when (change) {
                    is ProgressChange -> state = state.copy(saving = false, progressError = message)
                    is StitchChange -> state = state.copy(saving = false, editError = message)
                    is PaletteChange -> state = state.copy(saving = false, paletteError = message)
                }
            } catch (error: IllegalArgumentException) {
                Log.e("ProjectViewModel", "Rejected invalid workspace change", error)
                val message =
                    when (change) {
                        is ProgressChange -> R.string.progress_save_error
                        is StitchChange -> R.string.edit_save_error
                        is PaletteChange -> R.string.palette_save_error
                    }
                when (change) {
                    is ProgressChange -> state = state.copy(saving = false, progressError = message)
                    is StitchChange -> state = state.copy(saving = false, editError = message)
                    is PaletteChange -> state = state.copy(saving = false, paletteError = message)
                }
            }
        }
    }
}
