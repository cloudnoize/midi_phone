package com.example.midiphone.midi

import android.content.Context
import android.util.Log

class MidiController(context: Context) {

    private val TAG = "MidiController"

    companion object {
        private const val VELOCITY = 100
        private const val CHANNEL = 0
        private const val NOTE_ON = 0x90
        private const val NOTE_OFF = 0x80
        private const val CONTROL_CHANGE = 0xB0
        private const val CC_NUMBER = 1  // Modulation wheel
    }

    private val usbMidiSender = UsbMidiSender(context)
    private var activeNote: Int? = null

    fun onNoteChange(note: Int?, handDetected: Boolean) {
        val currentActive = activeNote

        when {
            // Hand lost - send Note Off for active note
            !handDetected && currentActive != null -> {
                sendNoteOff(currentActive)
                activeNote = null
            }
            // Hand detected with new note
            handDetected && note != null -> {
                if (currentActive != null && currentActive != note) {
                    // Different note - send Note Off first
                    sendNoteOff(currentActive)
                }
                if (currentActive != note) {
                    // Send Note On for new note
                    sendNoteOn(note)
                    activeNote = note
                }
            }
        }
    }

    fun allNotesOff() {
        activeNote?.let { sendNoteOff(it) }
        activeNote = null
    }

    fun close() {
        allNotesOff()
        usbMidiSender.close()
    }

    fun isConnected(): Boolean = usbMidiSender.isConnected()

    fun sendCC(value: Int) {
        val ccValue = value.coerceIn(0, 127)
        val message = byteArrayOf(
            (CONTROL_CHANGE or CHANNEL).toByte(),
            CC_NUMBER.toByte(),
            ccValue.toByte()
        )
        Log.d(TAG, "Sending CC: value=$ccValue, connected=${usbMidiSender.isConnected()}")
        usbMidiSender.send(message)
    }

    private fun sendNoteOn(note: Int) {
        val midiNote = note.coerceIn(0, 127)
        val message = byteArrayOf(
            (NOTE_ON or CHANNEL).toByte(),
            midiNote.toByte(),
            VELOCITY.toByte()
        )
        Log.d(TAG, "Sending Note ON: note=$midiNote, connected=${usbMidiSender.isConnected()}")
        usbMidiSender.send(message)
    }

    private fun sendNoteOff(note: Int) {
        val midiNote = note.coerceIn(0, 127)
        val message = byteArrayOf(
            (NOTE_OFF or CHANNEL).toByte(),
            midiNote.toByte(),
            0.toByte()
        )
        Log.d(TAG, "Sending Note OFF: note=$midiNote")
        usbMidiSender.send(message)
    }
}
