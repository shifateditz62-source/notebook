package com.example.notebook

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

data class Note(val id: Long, val title: String, val body: String)

fun loadNotes(prefs: SharedPreferences): List<Note> {
    val array = JSONArray(prefs.getString("data", "[]"))
    return List(array.length()) { i ->
        val o = array.getJSONObject(i)
        Note(o.getLong("id"), o.getString("title"), o.getString("body"))
    }
}

fun saveNotes(prefs: SharedPreferences, notes: List<Note>) {
    val array = JSONArray()
    notes.forEach {
        array.put(JSONObject().put("id", it.id).put("title", it.title).put("body", it.body))
    }
    prefs.edit().putString("data", array.toString()).apply()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors) { NotebookApp() }
        }
    }
}

@Composable
fun NotebookApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("notes", Context.MODE_PRIVATE) }
    var notes by remember { mutableStateOf(loadNotes(prefs)) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }

    fun update(newList: List<Note>) {
        notes = newList
        saveNotes(prefs, newList)
    }

    val id = openId
    if (id == null) {
        NoteList(notes, onOpen = { openId = it })
    } else {
        NoteEditor(
            note = notes.find { it.id == id } ?: Note(id, "", ""),
            onChange = { note ->
                val others = notes.filter { it.id != note.id }
                // Khali note save hobe na
                val empty = note.title.isBlank() && note.body.isBlank()
                update(if (empty) others else listOf(note) + others)
            },
            onBack = { openId = null },
            onDelete = {
                update(notes.filter { it.id != id })
                openId = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteList(notes: List<Note>, onOpen: (Long) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = notes.filter {
        it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("My Notebook") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { onOpen(System.currentTimeMillis()) }) {
                Text("+", style = MaterialTheme.typography.headlineMedium)
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (shown.isEmpty()) {
                Text("Kono note nei", Modifier.padding(top = 24.dp))
            }
            LazyColumn(contentPadding = PaddingValues(vertical = 12.dp)) {
                items(shown, key = { it.id }) { note ->
                    Card(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { onOpen(note.id) }
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                note.title.ifBlank { "Untitled" },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(note.body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditor(note: Note, onChange: (Note) -> Unit, onBack: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Note") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
                actions = { TextButton(onClick = { confirmDelete = true }) { Text("Delete") } }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp).imePadding()) {
            OutlinedTextField(
                value = note.title,
                onValueChange = { onChange(note.copy(title = it)) },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note.body,
                onValueChange = { onChange(note.copy(body = it)) },
                label = { Text("Ekhane likhun...") },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Note delete korben?") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}
