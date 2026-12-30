package com.darkglassd3v.tabreader

import android.content.SharedPreferences
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.darkglassd3v.tabreader.logic.Command
import com.darkglassd3v.tabreader.logic.ControlSettings
import com.darkglassd3v.tabreader.logic.KeyPresses
import com.darkglassd3v.tabreader.logic.MidiMessage
import com.darkglassd3v.tabreader.logic.MidiPresses
import com.darkglassd3v.tabreader.logic.Press
import com.darkglassd3v.tabreader.logic.Step
import com.darkglassd3v.tabreader.logic.Trigger
import com.darkglassd3v.tabreader.logic.Turn

/** Il visore aperto, comandato da pedali, tasti e MIDI. */
interface Stage {
    val songCount: Int
    fun turn(turn: Turn, press: Press): Step
    fun run(command: Command)
    fun openSong(index: Int)
}

/**
 * Tasti (pedale bluetooth, volume) e messaggi MIDI in un punto solo: li porta al visore aperto o,
 * mentre si configura la pedaliera, a chi sta imparando. Si usa solo dal thread dell'interfaccia.
 */
class StageInput(private val prefs: SharedPreferences) {
    var settings by mutableStateOf(ControlSettings.decode(prefs.getString(KEY, null)))
        private set

    /** Nomi dei dispositivi MIDI collegati adesso. */
    var midiDevices by mutableStateOf(emptyList<String>())

    /** Ultimo tasto o messaggio arrivato: dice se la pedaliera manda qualcosa e che cosa. */
    var lastSignal by mutableStateOf<Trigger?>(null)
        private set

    var stage: Stage? = null

    /** Chi aspetta il prossimo tasto o messaggio per impararlo. */
    var learner: ((Trigger) -> Unit)? = null
    private var learningKey: Int? = null
    private val presses = KeyPresses()

    fun update(new: ControlSettings) {
        settings = new
        prefs.edit().putString(KEY, new.encode()).apply()
    }

    /** true se il tasto è stato usato e Android non deve farne altro. */
    fun key(event: KeyEvent): Boolean {
        // il tasto indietro resta di Android: esce dal visore e annulla l'ascolto
        if (event.keyCode == KeyEvent.KEYCODE_BACK) return false
        val trigger = Trigger.key(event.keyCode)
        val pressed = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
        if (pressed) lastSignal = trigger
        if (learner != null || learningKey == event.keyCode) {
            // si impara al rilascio: così il rilascio non arriva a un pulsante a schermo
            if (pressed) learningKey = event.keyCode
            if (event.action == KeyEvent.ACTION_UP && learningKey == event.keyCode) {
                learningKey = null
                learned(trigger)
            }
            return true
        }
        val stage = stage ?: return false
        val command = settings.commandFor(trigger) ?: return false
        val turn = when (command) {
            Command.PAGE_NEXT -> Turn.NEXT
            Command.PAGE_PREV -> Turn.PREV
            else -> {
                if (pressed) stage.run(command)
                return true
            }
        }
        // pagina al rilascio del tasto; tenuto giù, o due pressioni a fine brano, cambia brano
        val heldMs = event.eventTime - event.downTime
        val press = when (event.action) {
            KeyEvent.ACTION_DOWN -> presses.down(turn, event.repeatCount, heldMs, settings.holdMs)
            // un rilascio annullato da Android non è una pressione
            KeyEvent.ACTION_UP -> presses.up(turn, event.eventTime, heldMs, settings.holdMs).takeUnless { event.isCanceled }
            else -> null
        }
        if (press != null) presses.stepped(turn, stage.turn(turn, press), event.eventTime)
        return true
    }

    /** Un messaggio da una porta MIDI; [ports] ricorda i valori dei controlli di quella porta. */
    fun midi(message: MidiMessage, ports: MidiPresses, now: Long) {
        val trigger = ports.of(message, settings.latching) ?: return
        lastSignal = trigger
        if (learner != null) return learned(trigger)
        val stage = stage ?: return
        when (val command = settings.commandFor(trigger)) {
            null -> settings.songFor(trigger, stage.songCount)?.let(stage::openSong)
            Command.PAGE_NEXT -> tap(stage, Turn.NEXT, now)
            Command.PAGE_PREV -> tap(stage, Turn.PREV, now)
            else -> stage.run(command)
        }
    }

    /** Si impara un segnale solo: molte pedaliere ne mandano più di uno per colpo. */
    private fun learned(trigger: Trigger) {
        val learn = learner
        learner = null
        learn?.invoke(trigger)
    }

    private fun tap(stage: Stage, turn: Turn, now: Long) {
        presses.stepped(turn, stage.turn(turn, presses.tap(turn, now)), now)
    }

    companion object {
        const val PREFS = "controls"
        private const val KEY = "settings"
    }
}
