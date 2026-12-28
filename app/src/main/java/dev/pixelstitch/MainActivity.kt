package dev.pixelstitch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PixelstitchScreen()
                }
            }
        }
    }
}

@Composable
private fun PixelstitchScreen(model: ProjectViewModel = viewModel()) {
    val state = model.state
    val selected = state.selectedProject
    var projectSearch by remember { mutableStateOf("") }
    var renameProjectId by remember { mutableStateOf<String?>(null) }
    var renameName by remember { mutableStateOf("") }
    var deleteProjectId by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = selected != null) { model.closeProject() }

    Scaffold { padding ->
        if (selected != null) {
            PatternWorkspace(state, model, Modifier.padding(padding))
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.projects_title), style = MaterialTheme.typography.headlineMedium)
                Button(
                    onClick = model::showCreate,
                    enabled = !state.loading && state.loadError == null,
                ) {
                    Text(stringResource(R.string.create_from_image))
                }
                OutlinedTextField(
                    value = projectSearch,
                    onValueChange = { projectSearch = it },
                    label = { Text(stringResource(R.string.search_projects)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                when {
                    state.loading -> CircularProgressIndicator()
                    state.loadError != null -> {
                        Text(stringResource(state.loadError), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = model::loadProjects) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                    state.projects.isEmpty() -> Text(stringResource(R.string.projects_empty))
                    else -> LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val filteredProjects = state.projects.filter {
                            it.name.contains(projectSearch, ignoreCase = true)
                        }
                        items(filteredProjects, key = { it.id }) { project ->
                            Card(modifier = Modifier.fillMaxWidth().clickable { model.openProject(project) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        project.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = {
                                        renameProjectId = project.id
                                        renameName = project.name
                                    }) { Text(stringResource(R.string.rename)) }
                                    TextButton(onClick = { model.duplicateProject(project.id) }) {
                                        Text(stringResource(R.string.duplicate))
                                    }
                                    TextButton(onClick = { deleteProjectId = project.id }) {
                                        Text(stringResource(R.string.delete))
                                    }
                                }
                            }
                        }
                    }
                }
                state.projectActionError?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (state.showCreate) {
        PatternCreationDialog(state, model)
    }
    renameProjectId?.let { projectId ->
        AlertDialog(
            onDismissRequest = { renameProjectId = null },
            title = { Text(stringResource(R.string.rename_project)) },
            text = {
                OutlinedTextField(
                    value = renameName,
                    onValueChange = { renameName = it },
                    label = { Text(stringResource(R.string.project_name)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    model.renameProject(projectId, renameName)
                    renameProjectId = null
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { renameProjectId = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    deleteProjectId?.let { projectId ->
        AlertDialog(
            onDismissRequest = { deleteProjectId = null },
            title = { Text(stringResource(R.string.delete_project)) },
            text = { Text(stringResource(R.string.delete_project_confirmation)) },
            confirmButton = {
                TextButton(onClick = {
                    model.deleteProject(projectId)
                    deleteProjectId = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteProjectId = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
