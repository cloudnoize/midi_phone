package com.example.midiphone.midi

class MidiController {

    companion object {
        private const val VELOCITY = 100
        private const val NUM_CHANNELS = 16
        private const val NOTE_ON = 0x90
        private const val NOTE_OFF = 0x80
    }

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

    private fun sendNoteOn(note: Int) {
        for (channel in 0 until NUM_CHANNELS) {
            val message = buildNoteMessage(NOTE_ON, channel, note, VELOCITY)
            MidiOutputService.getInstance()?.sendMidiData(message)
        }
    }

    private fun sendNoteOff(note: Int) {
        for (channel in 0 until NUM_CHANNELS) {
            val message = buildNoteMessage(NOTE_OFF, channel, note, 0)
            MidiOutputService.getInstance()?.sendMidiData(message)
        }
    }

    private fun buildNoteMessage(status: Int, channel: Int, note: Int, velocity: Int): ByteArray {
        return byteArrayOf(
            (status or channel).toByte(),
            note.toByte(),
            velocity.toByte()
        )
    }
}
