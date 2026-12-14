package com.moladrive.auto

import com.moladrive.auto.model.DriveState
import com.moladrive.auto.model.MolaSession
import com.moladrive.auto.service.MolaService
import com.moladrive.auto.voice.VoiceAssistantManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MolaDriveUnitTest {

    @Test
    fun `120 dakika ve uzeri suruste mola uyarisi tetiklenir`() {
        val service = MolaService()
        val voiceManager = VoiceAssistantManager()

        val longSession = MolaSession(
            id = "test-1",
            driverName = "Levent",
            elapsedMinutes = 125
        )

        val state = service.evaluateBreakNeed(longSession)
        val message = voiceManager.buildPromptForState(state)

        assertEquals(DriveState.BREAK_REQUIRED, state)
        assertTrue(message.contains("mola verin"))
    }
}
