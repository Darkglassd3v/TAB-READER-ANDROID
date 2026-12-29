package com.darkglassd3v.tabreader.logic

/** I messaggi MIDI che una pedaliera può mandare; i canali vanno da 1 a 16. */
sealed interface MidiMessage {
    data class NoteOn(val channel: Int, val note: Int, val velocity: Int) : MidiMessage
    data class NoteOff(val channel: Int, val note: Int) : MidiMessage
    data class ControlChange(val channel: Int, val control: Int, val value: Int) : MidiMessage
    data class ProgramChange(val channel: Int, val program: Int) : MidiMessage
}

/**
 * Legge i byte grezzi di una porta MIDI. Android non li allinea: in un blocco ci possono essere
 * più messaggi o solo un pezzo, e il clock può cadere in mezzo a un messaggio. Per questo tiene
 * lo stato fra un blocco e l'altro: serve un lettore per ogni porta.
 */
class MidiParser {
    private var status = 0
    private var first = -1

    fun feed(data: ByteArray, offset: Int, count: Int): List<MidiMessage> {
        val out = mutableListOf<MidiMessage>()
        for (i in offset until offset + count) {
            val b = data[i].toInt() and 0xFF
            when {
                b >= REAL_TIME -> Unit
                // SysEx e messaggi di sistema annullano lo stato: i loro dati si saltano
                b >= SYSTEM -> { status = 0; first = -1 }
                b >= STATUS -> { status = b; first = -1 }
                status != 0 -> data(b)?.let { out += it }
            }
        }
        return out
    }

    private fun data(b: Int): MidiMessage? {
        val channel = (status and 0x0F) + 1
        val type = status and 0xF0
        if (type == PROGRAM) return MidiMessage.ProgramChange(channel, b)
        if (type == CHANNEL_PRESSURE) return null
        if (first < 0) {
            first = b
            return null
        }
        val number = first
        first = -1
        return when (type) {
            NOTE_ON -> if (b > 0) MidiMessage.NoteOn(channel, number, b) else MidiMessage.NoteOff(channel, number)
            NOTE_OFF -> MidiMessage.NoteOff(channel, number)
            CONTROL -> MidiMessage.ControlChange(channel, number, b)
            else -> null
        }
    }

    private companion object {
        const val STATUS = 0x80
        const val NOTE_OFF = 0x80
        const val NOTE_ON = 0x90
        const val CONTROL = 0xB0
        const val PROGRAM = 0xC0
        const val CHANNEL_PRESSURE = 0xD0
        const val SYSTEM = 0xF0
        const val REAL_TIME = 0xF8
    }
}

/** Decide quali messaggi MIDI valgono come un colpo di pedale, qualunque sia il tipo di pedale. */
class MidiPresses {
    private val values = mutableMapOf<Pair<Int, Int>, Int>()

    fun of(message: MidiMessage, latching: Boolean): Trigger? = when (message) {
        is MidiMessage.NoteOn -> Trigger.note(message.channel, message.note)
        is MidiMessage.NoteOff -> null
        is MidiMessage.ProgramChange -> Trigger.program(message.channel, message.program)
        is MidiMessage.ControlChange -> {
            val before = values.put(message.channel to message.control, message.value)
            Trigger.control(message.channel, message.control).takeIf { pressed(before, message.value, latching) }
        }
    }

    private fun pressed(before: Int?, now: Int, latching: Boolean): Boolean {
        val on = now >= HALF
        val wasOn = before != null && before >= HALF
        if (latching) return before == null || on != wasOn
        // lo stesso valore ripetuto è un pedale che manda sempre 127; valori diversi sopra la metà
        // sono un pedale di espressione che si muove
        return on && (!wasOn || now == before)
    }

    private companion object {
        const val HALF = 64
    }
}
