package com.darkglassd3v.tabreader.logic

import android.view.KeyEvent
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Quello che si può comandare dal palco con un pedale o un pulsante. */
enum class Command(val label: String) {
    PAGE_NEXT("Pagina avanti"),
    PAGE_PREV("Pagina indietro"),
    SONG_NEXT("Brano dopo"),
    SONG_PREV("Brano prima"),
    SONG_TOP("Inizio del brano"),
    NEXT_PART("Cambia parte (accordi, PDF)"),
    TEXT_BIGGER("Ingrandisci (A+)"),
    TEXT_SMALLER("Rimpicciolisci (A−)"),
}

/** Un tasto (bluetooth, USB, volume) o un messaggio MIDI, di qualsiasi pedaliera. */
@Serializable
data class Trigger(val kind: Kind, val number: Int, val channel: Int = 0) {
    enum class Kind { KEY, NOTE, CONTROL, PROGRAM }

    /** Nome da mostrare a chi configura la pedaliera. */
    val label: String
        get() = when (kind) {
            Kind.KEY -> "Tasto " + KeyEvent.keyCodeToString(number).removePrefix("KEYCODE_").replace('_', ' ')
            Kind.NOTE -> "MIDI nota $number, canale $channel"
            Kind.CONTROL -> "MIDI control $number, canale $channel"
            Kind.PROGRAM -> "MIDI program $number, canale $channel"
        }

    companion object {
        fun key(code: Int) = Trigger(Kind.KEY, code)
        fun note(channel: Int, number: Int) = Trigger(Kind.NOTE, number, channel)
        fun control(channel: Int, number: Int) = Trigger(Kind.CONTROL, number, channel)
        fun program(channel: Int, number: Int) = Trigger(Kind.PROGRAM, number, channel)
    }
}

@Serializable
data class Binding(val trigger: Trigger, val command: Command)

/**
 * Comandi della pedaliera. Non si parte da un modello: ogni tasto o messaggio si impara premendolo.
 * I tasti non imparati fanno quello di sempre ([PageTurn.forKey]).
 */
@Serializable
data class ControlSettings(
    val bindings: List<Binding> = emptyList(),
    /** Quanto va tenuto premuto un pedale o un pulsante per cambiare brano. */
    val holdMs: Int = DEFAULT_HOLD_MS,
    /** Program Change N apre il brano N della scaletta. */
    val programOpensSong: Boolean = false,
    /** Pedale a interruttore: un colpo accende e quello dopo spegne, contano tutti e due. */
    val latching: Boolean = false,
) {
    val usesMidi: Boolean
        get() = programOpensSong || bindings.any { it.trigger.kind != Trigger.Kind.KEY }

    fun commandFor(trigger: Trigger): Command? {
        bindings.firstOrNull { it.trigger == trigger }?.let { return it.command }
        if (trigger.kind != Trigger.Kind.KEY) return null
        return when (PageTurn.forKey(trigger.number)) {
            Turn.NEXT -> Command.PAGE_NEXT
            Turn.PREV -> Command.PAGE_PREV
            null -> null
        }
    }

    /** Indice del brano scelto da un Program Change; il programma 0 è il primo brano. */
    fun songFor(trigger: Trigger, count: Int): Int? = trigger.number.takeIf {
        programOpensSong && trigger.kind == Trigger.Kind.PROGRAM && commandFor(trigger) == null && it in 0 until count
    }

    fun triggersOf(command: Command): List<Trigger> = bindings.filter { it.command == command }.map { it.trigger }

    /** Un tasto fa un comando solo: imparandolo di nuovo passa a quello nuovo. */
    fun learn(trigger: Trigger, command: Command): ControlSettings =
        copy(bindings = bindings.filter { it.trigger != trigger } + Binding(trigger, command))

    fun forget(command: Command): ControlSettings = copy(bindings = bindings.filter { it.command != command })

    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        const val DEFAULT_HOLD_MS = 800
        val HOLD_CHOICES_MS = listOf(500, 800, 1200)
        private val json = Json { ignoreUnknownKeys = true }

        /** Un testo che non si legge vale le impostazioni di partenza: sul palco l'app si apre comunque. */
        fun decode(text: String?): ControlSettings =
            text?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() } ?: ControlSettings()
    }
}
