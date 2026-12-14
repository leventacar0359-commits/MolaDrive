package com.moladrive.auto.voice

import com.moladrive.auto.model.ChannelRepository
import com.moladrive.auto.model.MediaChannel

sealed class VoiceAction {
    data class PlayChannel(val channel: MediaChannel) : VoiceAction()
    data class SearchWebOrYoutube(val query: String) : VoiceAction()
    object StopPlayback : VoiceAction()
    object NextChannel : VoiceAction()
    object Unknown : VoiceAction()
}

object VoiceCommandProcessor {
    fun parseCommand(rawSpeech: String): VoiceAction {
        val text = rawSpeech.lowercase().trim()

        if (text.contains("durdur") || text.contains("kapat") || text.contains("sus")) {
            return VoiceAction.StopPlayback
        }
        if (text.contains("sonraki") || text.contains("degistir") || text.contains("atla")) {
            return VoiceAction.NextChannel
        }

        val cleaned = text
            .replace("ac", "")
            .replace("aç", "")
            .replace("cal", "")
            .replace("çal", "")
            .replace("oynat", "")
            .replace("mola", "")
            .trim()

        val matchedChannel = ChannelRepository.findByVoiceQuery(cleaned)
        if (matchedChannel != null) {
            return VoiceAction.PlayChannel(matchedChannel)
        }

        if (text.isNotEmpty()) {
            return VoiceAction.SearchWebOrYoutube(text)
        }

        return VoiceAction.Unknown
    }
}
