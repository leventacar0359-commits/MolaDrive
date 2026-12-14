package com.moladrive.auto.voice

import com.moladrive.auto.model.DriveState

class VoiceAssistantManager {
    private var lastAnnouncement: String = ""

    fun buildPromptForState(state: DriveState): String {
        lastAnnouncement = when (state) {
            DriveState.IDLE -> "MolaDrive hazır. Sürüş başlatılabilir."
            DriveState.DRIVING -> "Güvenli sürüşler. Süre takip ediliyor."
            DriveState.BREAK_REQUIRED -> "Sürüş süreniz doldu. Lütfen en yakın dinlenme tesisinde mola verin."
        }
        return lastAnnouncement
    }

    fun getLastAnnouncement(): String = lastAnnouncement
}
