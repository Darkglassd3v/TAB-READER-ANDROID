package com.darkglassd3v.tabreader

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.darkglassd3v.tabreader.logic.MidiParser
import com.darkglassd3v.tabreader.logic.MidiPresses
import java.io.IOException

/**
 * Pedaliere MIDI collegate al telefono (USB con un adattatore OTG). Ascolta tutte quelle che
 * mandano messaggi, senza scegliere; se il cavo si stacca e si riattacca si ricollega da solo.
 */
class MidiInput(context: Context, private val input: StageInput) {
    private val manager: MidiManager? =
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)) context.getSystemService(MidiManager::class.java) else null
    private val main = Handler(Looper.getMainLooper())

    /** Dispositivi visti: null finché l'apertura, che è asincrona, non è finita. */
    private val devices = mutableMapOf<Int, MidiDevice?>()
    private var running = false

    /** Cambia a ogni avvio: un'apertura chiesta prima di una pausa e finita dopo va buttata. */
    private var session = 0

    private val callback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(info: MidiDeviceInfo) = connect(info)

        override fun onDeviceRemoved(info: MidiDeviceInfo) {
            close(devices.remove(info.id))
            publish()
        }
    }

    // Le versioni senza Handler esistono solo da Android 13; queste vanno bene da Android 8 in poi.
    @Suppress("DEPRECATION")
    fun start() {
        if (running || manager == null) return
        running = true
        session++
        manager.registerDeviceCallback(callback, main)
        manager.devices.forEach(::connect)
    }

    fun stop() {
        if (!running) return
        running = false
        manager?.unregisterDeviceCallback(callback)
        devices.values.forEach(::close)
        devices.clear()
        publish()
    }

    private fun connect(info: MidiDeviceInfo) {
        // le porte «di uscita» sono quelle da cui il dispositivo manda i messaggi
        if (!running || info.outputPortCount == 0 || info.id in devices) return
        devices[info.id] = null
        val asked = session
        try {
            manager?.openDevice(info, { opened(info, it, asked) }, main)
        } catch (e: RuntimeException) {
            Log.w(TAG, "MIDI: non riesco ad aprire ${name(info)}", e)
            devices.remove(info.id)
        }
    }

    private fun opened(info: MidiDeviceInfo, device: MidiDevice?, asked: Int) {
        // staccato, o app messa da parte, mentre si apriva: tenerlo farebbe contare doppio ogni colpo
        if (!running || asked != session || info.id !in devices) return close(device)
        if (device == null) {
            Log.w(TAG, "MIDI: ${name(info)} non si apre")
            devices.remove(info.id)
            return
        }
        devices[info.id] = device
        for (port in 0 until info.outputPortCount) device.openOutputPort(port)?.connect(PortReceiver())
        Log.i(TAG, "MIDI collegato: ${name(info)}")
        publish()
    }

    private fun close(device: MidiDevice?) {
        try {
            device?.close()
        } catch (e: IOException) {
            Log.w(TAG, "MIDI: chiusura non riuscita", e)
        }
    }

    private fun publish() {
        input.midiDevices = devices.values.filterNotNull().map { name(it.info) }
    }

    private fun name(info: MidiDeviceInfo): String =
        info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
            ?: info.properties.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
            ?: "dispositivo ${info.id}"

    /** Riceve su un thread di Android: legge i byte lì e passa i messaggi all'interfaccia. */
    private inner class PortReceiver : MidiReceiver() {
        private val parser = MidiParser()
        private val presses = MidiPresses()

        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            val messages = parser.feed(msg, offset, count)
            if (messages.isEmpty()) return
            main.post { messages.forEach { input.midi(it, presses, SystemClock.uptimeMillis()) } }
        }
    }

    private companion object {
        const val TAG = "TabReader"
    }
}
