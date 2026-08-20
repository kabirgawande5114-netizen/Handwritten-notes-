package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.AppDatabase
import com.example.data.repository.NoteRepository
import com.example.ui.canvas.CanvasScreen
import com.example.ui.home.HomeScreen
import com.example.ui.theme.HandwrittenNotesTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.NoteViewModel
import com.example.ui.viewmodel.NoteViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = NoteRepository(database.noteDao())
        val factory = NoteViewModelFactory(application, repository)

        setContent {
            val viewModel: NoteViewModel = viewModel(factory = factory)
            val isDarkThemeOverride by viewModel.isDarkTheme.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val effectiveDarkTheme = isDarkThemeOverride ?: systemDark

            HandwrittenNotesTheme(darkTheme = effectiveDarkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NotesAppRoot(viewModel = viewModel, repository = repository, isDarkTheme = effectiveDarkTheme)
                }
            }
        }
    }
}

@Composable
fun NotesAppRoot(
    viewModel: NoteViewModel,
    repository: NoteRepository,
    isDarkTheme: Boolean
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val notesList by viewModel.notes.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    Crossfade(targetState = currentScreen, label = "screen_transition") { screen ->
        when (screen) {
            AppScreen.HOME -> {
                HomeScreen(
                    notes = notesList,
                    searchQuery = searchQuery,
                    isDarkTheme = isDarkTheme,
                    noteRepository = repository,
                    onSearchQueryChanged = { query -> viewModel.setSearchQuery(query) },
                    onToggleDarkTheme = { viewModel.toggleDarkMode() },
                    onNoteSelected = { note -> viewModel.loadNote(note) },
                    onCreateNewNote = { style -> viewModel.createNewNote(style) },
                    onDeleteNote = { noteId -> viewModel.deleteNote(noteId) },
                    onTogglePin = { note -> viewModel.togglePinNote(note) },
                    onDuplicateNote = { note -> viewModel.duplicateNote(note) },
                    onExportPdf = { note ->
                        viewModel.loadNote(note)
                        // Canvas screen will handle export
                    }
                )
            }
            AppScreen.CANVAS_EDITOR -> {
                CanvasScreen(viewModel = viewModel)
            }
        }
    }
}
