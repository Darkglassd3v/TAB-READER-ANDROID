package com.darkglassd3v.tabreader.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darkglassd3v.tabreader.BuildConfig
import com.darkglassd3v.tabreader.MainActivity
import com.darkglassd3v.tabreader.logic.ALL_SONGS
import com.darkglassd3v.tabreader.logic.LastSong
import com.darkglassd3v.tabreader.logic.Library
import com.darkglassd3v.tabreader.logic.LibraryException
import com.darkglassd3v.tabreader.logic.LibraryStore
import com.darkglassd3v.tabreader.logic.LoadedLibrary
import com.darkglassd3v.tabreader.logic.SetlistEntry
import com.darkglassd3v.tabreader.logic.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface Screen {
    data object Home : Screen
    data object Controls : Screen
    data class Songs(val title: String, val subtitle: String, val entries: List<SetlistEntry>?, val setlist: String? = null) : Screen
    data class Viewer(val entries: List<SetlistEntry>, val index: Int, val setlist: String?) : Screen
}

/** Tipi che i gestori di file danno agli zip; octet-stream per chi non riconosce l'estensione. */
private val ZIP_TYPES = arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")

private const val LAST_SONG = "lastSong"

@Composable
fun TabReaderApp(activity: MainActivity) {
    TabReaderTheme {
        val store = remember { LibraryStore(activity.filesDir) }
        var loaded by remember { mutableStateOf<LoadedLibrary?>(null) }
        var busy by remember { mutableStateOf(true) }
        var message by remember { mutableStateOf<String?>(null) }
        val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
        val scope = rememberCoroutineScope()

        // il brano aperto, finché non se ne esce: se Android chiude l'app si riparte da lì
        val prefs = remember { activity.getSharedPreferences("app", Context.MODE_PRIVATE) }
        fun keep(last: LastSong?) = prefs.edit().putString(LAST_SONG, last?.encode()).apply()
        fun back() {
            if (stack.removeAt(stack.lastIndex) is Screen.Viewer) keep(null)
        }

        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) { runCatching { store.load() } }
                .onSuccess {
                    loaded = it
                    val last = LastSong.decode(prefs.getString(LAST_SONG, null))
                    val resumed = if (last != null && stack.size == 1) it?.library?.resume(last) else null
                    if (last != null && resumed != null) {
                        stack.add(Screen.Songs(resumed.title, resumed.subtitle, resumed.entries.takeIf { last.setlist != null }, last.setlist))
                        stack.add(Screen.Viewer(resumed.entries, resumed.index, last.setlist))
                    }
                }
                .onFailure { message = "La libreria salvata non si legge: ${it.message}. Importala di nuovo." }
            busy = false
        }

        fun importFrom(uri: Uri) {
            scope.launch {
                busy = true
                withContext(Dispatchers.IO) {
                    runCatching {
                        val input = activity.contentResolver.openInputStream(uri)
                            ?: throw LibraryException("Non riesco ad aprire il file scelto")
                        input.use { store.import(it) }
                    }
                }.onSuccess {
                    loaded = it
                    keep(null)
                    stack.clear()
                    stack.add(Screen.Home)
                    message = "Libreria importata: ${it.library.songs.size} brani, " +
                        "${it.library.bands.sumOf { b -> b.setlists.size }} scalette."
                }.onFailure {
                    message = "Import non riuscito: ${it.message ?: it.javaClass.simpleName}"
                }
                busy = false
            }
        }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(::importFrom)
        }
        // uno zip arrivato da un'altra app sostituisce la libreria solo dopo una conferma:
        // qualunque app può aprire Tab Reader con un file
        var pending by remember { mutableStateOf<Uri?>(null) }
        val incoming = activity.incomingZip.value
        LaunchedEffect(incoming) {
            if (incoming != null) {
                activity.incomingZip.value = null
                pending = incoming
            }
        }
        pending?.let { uri ->
            AlertDialog(
                onDismissRequest = { pending = null },
                title = { Text("Importare questo file come libreria?") },
                text = { Text("Sostituisce bande, scalette e brani che ci sono adesso.") },
                confirmButton = {
                    TextButton(onClick = { pending = null; importFrom(uri) }) { Text("Importa") }
                },
                dismissButton = { TextButton(onClick = { pending = null }) { Text("Annulla") } },
            )
        }

        BackHandler(enabled = stack.size > 1) { back() }

        when (val screen = stack.last()) {
            Screen.Home -> HomeScreen(
                library = loaded?.library,
                busy = busy,
                message = message,
                onDismissMessage = { message = null },
                onImport = { picker.launch(ZIP_TYPES) },
                onOpen = { stack.add(it) },
            )
            Screen.Controls -> ControlsScreen(activity.input, onBack = ::back)
            is Screen.Songs -> SongsScreen(
                library = loaded?.library ?: Library(),
                screen = screen,
                onBack = ::back,
                onOpen = { entries, index -> stack.add(Screen.Viewer(entries, index, screen.setlist)) },
            )
            is Screen.Viewer -> {
                val current = loaded
                if (current == null || screen.entries.isEmpty()) {
                    LaunchedEffect(screen) { stack.remove(screen) }
                } else {
                    ViewerScreen(
                        activity, current, screen.entries, screen.index,
                        onSong = { keep(LastSong(screen.setlist, screen.entries[it].song.id, it)) },
                        onBack = ::back,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    library: Library?,
    busy: Boolean,
    message: String?,
    onDismissMessage: () -> Unit,
    onImport: () -> Unit,
    onOpen: (Screen) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tab Reader ${BuildConfig.VERSION_NAME}") },
                actions = {
                    TextButton(onClick = { onOpen(Screen.Controls) }) { Text("Comandi") }
                    if (library != null) TextButton(onClick = onImport, enabled = !busy) { Text("Importa") }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (message != null) {
                item {
                    Card(
                        Modifier.fillMaxWidth().padding(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(message, Modifier.weight(1f))
                            TextButton(onClick = onDismissMessage) { Text("OK") }
                        }
                    }
                }
            }
            if (library == null) {
                if (!busy) item { EmptyLibrary(onImport) }
                return@LazyColumn
            }
            library.bands.forEach { band ->
                item {
                    Text(
                        band.name,
                        Modifier.padding(start = 16.dp, top = 20.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                band.setlists.forEach { setlist ->
                    item {
                        val entries = library.entriesOf(setlist)
                        ListRow(setlist.name, "${entries.size} brani") {
                            onOpen(Screen.Songs(setlist.name, band.name, entries, setlist.id))
                        }
                    }
                }
            }
            item {
                HorizontalDivider(Modifier.padding(top = 12.dp))
                ListRow(ALL_SONGS, "${library.songs.size} brani, con la ricerca") {
                    onOpen(Screen.Songs(ALL_SONGS, "", null))
                }
            }
        }
    }
}

@Composable
private fun EmptyLibrary(onImport: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Nessuna libreria", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Importa lo zip della libreria (bande, scalette, accordi e PDF) preparato con " +
                "tools/normalize.py. Puoi anche aprirlo o condividerlo da Telegram, WhatsApp o " +
                "dai File scegliendo Tab Reader.",
        )
        Button(onClick = onImport, Modifier.fillMaxWidth().height(64.dp)) {
            Text("Importa libreria (.zip)", fontSize = 20.sp)
        }
    }
}

@Composable
private fun ListRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongsScreen(
    library: Library,
    screen: Screen.Songs,
    onBack: () -> Unit,
    onOpen: (List<SetlistEntry>, Int) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val numbered = screen.entries != null
    val entries = screen.entries ?: library.search(query).map { SetlistEntry(it, "") }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(screen.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (screen.subtitle.isNotEmpty()) {
                            Text(screen.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Indietro") } },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            if (!numbered) {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Cerca titolo o artista") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                    )
                }
            }
            itemsIndexed(entries, key = { i, e -> "$i-${e.song.id}" }) { index, entry ->
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(entries, index) }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (numbered) {
                        Text(
                            "${index + 1}",
                            Modifier.width(44.dp),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(entry.song.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        val details = listOf(entry.song.artist, entry.song.parts.joinToString(" · ") { it.label })
                            .filter { it.isNotEmpty() }.joinToString("  —  ")
                        if (details.isNotEmpty()) {
                            Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (entry.note.isNotEmpty()) {
                            Text(entry.note, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                HorizontalDivider()
            }
            item { Spacer(Modifier.height(48.dp)) }
        }
    }
}
