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
)

class ProjectViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as PixelstitchApplication).projects

    var state by mutableStateOf(ProjectUiState())
        private set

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
                    selectedProject = project,
                )
            } catch (error: SQLiteException) {
                Log.e("ProjectViewModel", "Failed to save project", error)
                state = state.copy(saving = false, createError = R.string.project_create_error)
            }
        }
    }

    fun openProject(project: Project) {
        state = state.copy(selectedProject = project)
    }

    fun closeProject() {
        state = state.copy(selectedProject = null)
    }
}
