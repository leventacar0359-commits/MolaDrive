package com.moladrive.auto

import com.moladrive.auto.voice.VoiceAction
import com.moladrive.auto.voice.VoiceCommandProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandProcessorTest {

    @Test
    fun matchesRegisteredRadioChannel() {
        val result = VoiceCommandProcessor.parseCommand("Mola TRT FM acar misin")
        assertTrue(result is VoiceAction.PlayChannel)
        assertEquals("radio_trt_fm", (result as VoiceAction.PlayChannel).channel.id)
    }

    @Test
    fun detectsStopCommand() {
        val result = VoiceCommandProcessor.parseCommand("yayini durdur")
        assertEquals(VoiceAction.StopPlayback, result)
    }

    @Test
    fun routesUnknownQueryToYoutube() {
        val result = VoiceCommandProcessor.parseCommand("uzun yol turkuleri")
        assertTrue(result is VoiceAction.SearchWebOrYoutube)
    }
}
