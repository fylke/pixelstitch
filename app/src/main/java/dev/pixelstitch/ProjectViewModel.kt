package dev.pixelstitch

import android.app.Application
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.pixelstitch.data.Project
import dev.pixelstitch.data.Pattern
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
    val selectedProject: Project? = null,
    val pattern: Pattern? = null,
    val patternLoading: Boolean = false,
    val patternError: Int? = null,
    val progressError: Int? = null,
    val selectedColor: Int? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
)

private data class ProgressChange(val index: Int, val before: Boolean, val after: Boolean)

class ProjectViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as PixelstitchApplication).projects

    var state by mutableStateOf(ProjectUiState())
        private set
    private val undo = mutableListOf<ProgressChange>()
    private val redo = mutableListOf<ProgressChange>()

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
        state = state.copy(showCreate = true, createError = null)
    }

    fun dismissCreate() {
        if (!state.saving) state = state.copy(showCreate = false, createError = null)
    }

    fun createProject(name: String) {
        if (state.saving) return
        if (name.isBlank()) {
            state = state.copy(createError = R.string.project_name_required)
            return
        }
        state = state.copy(saving = true, createError = null)
        viewModelScope.launch {
            try {
                val project = withContext(Dispatchers.IO) { repository.create(name) }
                state = state.copy(
                    projects = listOf(project) + state.projects,
                    saving = false,
                    showCreate = false,
                )
                openProject(project)
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to save project", error)
                state = state.copy(saving = false, createError = R.string.project_create_error)
            }
        }
    }

    fun openProject(project: Project) {
        if (state.saving) return
        undo.clear()
        redo.clear()
        state = state.copy(
            selectedProject = project, pattern = null, patternLoading = true,
            patternError = null, progressError = null, selectedColor = null,
            canUndo = false, canRedo = false,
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
            state = state.copy(selectedProject = null, pattern = null)
        }
    }

    fun selectColor(id: Int?) {
        state = state.copy(selectedColor = id)
    }

    fun toggleStitch(index: Int) {
        val pattern = state.pattern ?: return
        if (state.saving || index !in pattern.completed.indices) return
        val before = pattern.completed[index] != 0.toByte()
        saveChange(ProgressChange(index, before, !before), isUndo = false, isRedo = false)
    }

    fun undo() {
        if (!state.saving && undo.isNotEmpty()) saveChange(undo.last(), isUndo = true, isRedo = false)
    }

    fun redo() {
        if (!state.saving && redo.isNotEmpty()) saveChange(redo.last(), isUndo = false, isRedo = true)
    }

    private fun saveChange(change: ProgressChange, isUndo: Boolean, isRedo: Boolean) {
        val project = state.selectedProject ?: return
        val value = if (isUndo) change.before else change.after
        state = state.copy(saving = true, progressError = null)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.setCompleted(project.id, change.index, value) }
                val pattern = state.pattern ?: return@launch
                val completed = pattern.completed.copyOf()
                completed[change.index] = if (value) 1 else 0
                when {
                    isUndo -> { undo.removeAt(undo.lastIndex); redo.add(change) }
                    isRedo -> { redo.removeAt(redo.lastIndex); undo.add(change) }
                    else -> { undo.add(change); redo.clear() }
                }
                state = state.copy(
                    pattern = pattern.copy(completed = completed), saving = false,
                    canUndo = undo.isNotEmpty(), canRedo = redo.isNotEmpty(),
                )
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to save stitch progress", error)
                state = state.copy(saving = false, progressError = R.string.progress_save_error)
            }
        }
    }
}
