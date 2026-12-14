package com.moladrive.auto

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import com.moladrive.auto.databinding.ActivityMainBinding
import com.moladrive.auto.model.MolaSession
import com.moladrive.auto.service.MolaService
import com.moladrive.auto.voice.VoiceAssistantManager

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val molaService = MolaService()
    private val voiceManager = VoiceAssistantManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)

        val session: MolaSession = molaService.startSession("Sürücü")
        val state = molaService.evaluateBreakNeed(session)
        binding.statusText = voiceManager.buildPromptForState(state)
    }
}
