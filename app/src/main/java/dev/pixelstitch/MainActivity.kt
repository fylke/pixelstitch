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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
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
    BackHandler(enabled = selected != null) { model.closeProject() }

    Scaffold { padding ->
        if (selected != null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TextButton(onClick = model::closeProject) {
                    Text(stringResource(R.string.back))
                }
                Text(selected.name, style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.workspace_placeholder))
            }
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
                    Text(stringResource(R.string.new_project))
                }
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
                        items(state.projects, key = { it.id }) { project ->
                            Card(modifier = Modifier.fillMaxWidth().clickable { model.openProject(project) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(project.name, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showCreate) {
        var name by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = model::dismissCreate,
            title = { Text(stringResource(R.string.new_project)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.project_name)) },
                        singleLine = true,
                        enabled = !state.saving,
                        isError = state.createError != null,
                    )
                    state.createError?.let {
                        Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { model.createProject(name) }, enabled = !state.saving) {
                    Text(stringResource(R.string.create))
                }
            },
            dismissButton = {
                TextButton(onClick = model::dismissCreate, enabled = !state.saving) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
