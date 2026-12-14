package com.moladrive.auto

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.moladrive.auto.databinding.ActivityMainBinding
import com.moladrive.auto.service.MolaMediaService
import com.moladrive.auto.voice.VoiceAction
import com.moladrive.auto.voice.VoiceCommandProcessor
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var mediaController: MediaController? = null

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val spokenText = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull() ?: return@registerForActivityResult
            handleVoiceResult(spokenText)
        }
    }

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceRecognition()
        else Toast.makeText(this, "Sesli komut icin mikrofon izni gerekli.", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWebView()
        setupButtons()
    }

    override fun onStart() {
        super.onStart()
        val sessionToken = SessionToken(this, ComponentName(this, MolaMediaService::class.java))
        val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture.addListener({
            mediaController = controllerFuture.get()
            binding.playerView.player = mediaController
        }, MoreExecutors.directExecutor())
    }

    override fun onStop() {
        binding.playerView.player = null
        mediaController?.release()
        mediaController = null
        super.onStop()
    }

    private fun setupWebView() {
        binding.webView.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
        }
    }

    private fun setupButtons() {
        binding.btnRadio.setOnClickListener {
            showNativePlayer()
            mediaController?.seekTo(0, 0L)
            mediaController?.play()
        }

        binding.btnTv.setOnClickListener {
            showNativePlayer()
            mediaController?.seekTo(2, 0L)
            mediaController?.play()
        }

        binding.btnYoutube.setOnClickListener {
            mediaController?.pause()
            binding.playerView.visibility = View.GONE
            binding.webView.visibility = View.VISIBLE
            binding.webView.loadUrl("https://youtube.com")
        }

        binding.btnVoice.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED
            ) {
                startVoiceRecognition()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun showNativePlayer() {
        binding.webView.visibility = View.GONE
        binding.webView.loadUrl("about:blank")
        binding.playerView.visibility = View.VISIBLE
    }

    private fun startVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("tr", "TR"))
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Orn: 'TRT FM ac' veya 'YouTube yol sarkilari'")
        }
        speechLauncher.launch(intent)
    }

    private fun handleVoiceResult(spokenText: String) {
        Toast.makeText(this, "Algilanan: $spokenText", Toast.LENGTH_SHORT).show()
        when (val action = VoiceCommandProcessor.parseCommand(spokenText)) {
            is VoiceAction.PlayChannel -> {
                showNativePlayer()
                val index = listOf("radio_trt_fm", "radio_power_turk", "tv_trt_haber", "ambience_fireplace")
                    .indexOf(action.channel.id)
                if (index >= 0) {
                    mediaController?.seekTo(index, 0L)
                    mediaController?.play()
                }
            }
            is VoiceAction.SearchWebOrYoutube -> {
                mediaController?.pause()
                binding.playerView.visibility = View.GONE
                binding.webView.visibility = View.VISIBLE
                binding.webView.loadUrl("https://youtube.com{Uri.encode(action.query)}")
            }
            VoiceAction.StopPlayback -> mediaController?.pause()
            VoiceAction.NextChannel -> mediaController?.seekToNextMediaItem()
            VoiceAction.Unknown -> Toast.makeText(this, "Komut anlasilamadi.", Toast.LENGTH_SHORT).show()
        }
    }
}
