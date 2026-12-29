package com.darkglassd3v.tabreader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.darkglassd3v.tabreader.StageInput
import com.darkglassd3v.tabreader.logic.Command
import com.darkglassd3v.tabreader.logic.ControlSettings

/** Tasti che valgono anche senza imparare niente, da mostrare accanto al comando. */
private val DEFAULT_KEYS = mapOf(
    Command.PAGE_NEXT to "frecce destra e giù, PagGiù, spazio, invio, volume giù",
    Command.PAGE_PREV to "frecce sinistra e su, PagSu, volume su",
)

/** Comandi della pedaliera: per ogni comando «Impara» aspetta un tasto o un messaggio MIDI. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlsScreen(input: StageInput, onBack: () -> Unit) {
    var learning by remember { mutableStateOf<Command?>(null) }
    val settings = input.settings
    DisposableEffect(learning) {
        val command = learning
        if (command != null) {
            input.learner = { trigger ->
                input.update(input.settings.learn(trigger, command))
                learning = null
            }
        }
        onDispose { input.learner = null }
    }
    BackHandler(enabled = learning != null) { learning = null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Comandi") },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Indietro") } },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item { Signals(input) }
            items(Command.entries, key = { it.name }) { command ->
                CommandRow(
                    command = command,
                    settings = settings,
                    learning = learning == command,
                    onLearn = { learning = if (learning == command) null else command },
                    onForget = { input.update(settings.forget(command)) },
                )
                HorizontalDivider()
            }
            item { HoldChoice(settings, input::update) }
            item {
                SwitchRow(
                    "Program Change apre il brano",
                    "Il programma 0 apre il primo brano della scaletta, 1 il secondo e così via. Molte pedaliere contano da 1.",
                    settings.programOpensSong,
                ) { input.update(settings.copy(programOpensSong = it)) }
            }
            item {
                SwitchRow(
                    "Pedale MIDI a interruttore",
                    "Da accendere se il pedale funziona solo un colpo sì e uno no.",
                    settings.latching,
                ) { input.update(settings.copy(latching = it)) }
            }
            item { Spacer(Modifier.height(48.dp)) }
        }
    }
}

/** Che cosa è collegato e che cosa arriva: per capire se la pedaliera parla con l'app. */
@Composable
private fun Signals(input: StageInput) {
    val devices = input.midiDevices
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Tocca «Impara», poi premi il pedale: va bene qualsiasi pedaliera bluetooth che si presenta come tastiera o MIDI via USB.")
        Text(
            if (devices.isEmpty()) "Nessun dispositivo MIDI collegato" else "MIDI collegato: ${devices.joinToString()}",
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            "Ultimo segnale ricevuto: ${input.lastSignal?.label ?: "nessuno"}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CommandRow(command: Command, settings: ControlSettings, learning: Boolean, onLearn: () -> Unit, onForget: () -> Unit) {
    val triggers = settings.triggersOf(command)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(command.label, style = MaterialTheme.typography.titleMedium)
            if (learning) {
                Text("Premi il pedale o il pulsante…", color = MaterialTheme.colorScheme.primary)
            } else {
                triggers.forEach { Text(it.label, color = MaterialTheme.colorScheme.primary) }
                DEFAULT_KEYS[command]?.let {
                    Text("Sempre: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (triggers.isNotEmpty() && !learning) {
            TextButton(onClick = onForget, Modifier.semantics { contentDescription = "Togli ${command.label}" }) { Text("Togli") }
        }
        Button(
            onClick = onLearn,
            Modifier.semantics { contentDescription = if (learning) "Annulla ${command.label}" else "Impara ${command.label}" },
        ) { Text(if (learning) "Annulla" else "Impara") }
    }
}

@Composable
private fun HoldChoice(settings: ControlSettings, onChange: (ControlSettings) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text("Quanto tenere premuto per cambiare brano", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ControlSettings.HOLD_CHOICES_MS.forEach { ms ->
                FilterChip(
                    selected = settings.holdMs == ms,
                    onClick = { onChange(settings.copy(holdMs = ms)) },
                    label = { Text("${ms / 1000},${ms % 1000 / 100} s") },
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, details: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onCheckedChange = null)
    }
}
