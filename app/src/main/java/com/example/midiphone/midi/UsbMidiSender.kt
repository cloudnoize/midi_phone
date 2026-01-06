package com.example.midiphone.midi

import android.content.Context
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.os.Handler
import android.os.Looper
import android.util.Log

class UsbMidiSender(context: Context) {

    companion object {
        private const val TAG = "UsbMidiSender"
    }

    private val midiManager: MidiManager = context.getSystemService(Context.MIDI_SERVICE) as MidiManager
    private var midiDevice: MidiDevice? = null
    private var midiInputPort: MidiInputPort? = null
    private val handler = Handler(Looper.getMainLooper())

    init {
        openUsbMidiDevice()

        // Listen for device changes
        midiManager.registerDeviceCallback(object : MidiManager.DeviceCallback() {
            override fun onDeviceAdded(device: MidiDeviceInfo) {
                if (midiInputPort == null) {
                    openUsbMidiDevice()
                }
            }

            override fun onDeviceRemoved(device: MidiDeviceInfo) {
                if (device == midiDevice?.info) {
                    close()
                    openUsbMidiDevice()
                }
            }
        }, handler)
    }

    private fun openUsbMidiDevice() {
        val devices = midiManager.devices

        for (deviceInfo in devices) {
            // Look for USB MIDI device (type = TYPE_USB)
            if (deviceInfo.type == MidiDeviceInfo.TYPE_USB) {
                // Find a device with input ports (where we send data TO the host)
                val inputPortCount = deviceInfo.inputPortCount
                if (inputPortCount > 0) {
                    Log.d(TAG, "Found USB MIDI device: ${deviceInfo.properties}")

                    midiManager.openDevice(deviceInfo, { device ->
                        if (device != null) {
                            midiDevice = device
                            midiInputPort = device.openInputPort(0)
                            if (midiInputPort != null) {
                                Log.d(TAG, "USB MIDI input port opened successfully")
                            } else {
                                Log.e(TAG, "Failed to open USB MIDI input port")
                            }
                        } else {
                            Log.e(TAG, "Failed to open USB MIDI device")
                        }
                    }, handler)
                    return
                }
            }
        }

        Log.d(TAG, "No USB MIDI device found")
    }

    fun send(data: ByteArray, offset: Int = 0, count: Int = data.size, timestamp: Long = 0L) {
        try {
            midiInputPort?.send(data, offset, count, timestamp)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending MIDI data", e)
        }
    }

    fun isConnected(): Boolean = midiInputPort != null

    fun close() {
        try {
            midiInputPort?.close()
            midiDevice?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing MIDI", e)
        }
        midiInputPort = null
        midiDevice = null
    }
}
