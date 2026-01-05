package com.example.midiphone.midi

import android.media.midi.MidiDeviceService
import android.media.midi.MidiDeviceStatus
import android.media.midi.MidiReceiver

class MidiOutputService : MidiDeviceService() {

    private val connectedReceivers = mutableListOf<MidiReceiver>()

    override fun onGetInputPortReceivers(): Array<MidiReceiver> {
        return emptyArray()
    }

    override fun onDeviceStatusChanged(status: MidiDeviceStatus?) {
        super.onDeviceStatusChanged(status)
        status?.let {
            if (it.isOutputPortOpen(0)) {
                deviceInfo?.ports?.find { port -> port.portNumber == 0 }?.let {
                    // Output port opened by external app
                }
            }
        }
    }

    fun sendMidiData(data: ByteArray, offset: Int = 0, count: Int = data.size, timestamp: Long = 0L) {
        outputPortReceivers?.get(0)?.forEach { receiver ->
            try {
                receiver.send(data, offset, count, timestamp)
            } catch (e: Exception) {
                // Receiver may have been disconnected
            }
        }
    }

    companion object {
        @Volatile
        private var instance: MidiOutputService? = null

        fun getInstance(): MidiOutputService? = instance
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
