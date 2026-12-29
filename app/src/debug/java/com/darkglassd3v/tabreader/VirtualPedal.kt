package com.darkglassd3v.tabreader

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.midi.MidiDeviceService
import android.media.midi.MidiReceiver
import android.util.Log

/** Pedale MIDI finto: l'app lo vede come una pedaliera collegata. */
class VirtualPedalService : MidiDeviceService() {
    override fun onCreate() {
        super.onCreate()
        current = this
    }

    override fun onDestroy() {
        current = null
        super.onDestroy()
    }

    override fun onGetInputPortReceivers(): Array<MidiReceiver> = emptyArray()

    fun send(bytes: ByteArray) = outputPortReceivers.forEach { it.send(bytes, 0, bytes.size) }

    companion object {
        var current: VirtualPedalService? = null
    }
}

/** Da adb: «--es hex B0147F» preme il pedale, «--ez collegato false» stacca il cavo. */
class VirtualPedalReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra("hex")?.let { hex ->
            val pedal = VirtualPedalService.current
            Log.i("VirtualPedal", "hex=$hex collegato=${pedal != null}")
            pedal?.send(hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray())
        }
        if (intent.hasExtra("collegato")) {
            val state = if (intent.getBooleanExtra("collegato", true)) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            context.packageManager.setComponentEnabledSetting(
                ComponentName(context, VirtualPedalService::class.java), state, PackageManager.DONT_KILL_APP,
            )
        }
    }
}
