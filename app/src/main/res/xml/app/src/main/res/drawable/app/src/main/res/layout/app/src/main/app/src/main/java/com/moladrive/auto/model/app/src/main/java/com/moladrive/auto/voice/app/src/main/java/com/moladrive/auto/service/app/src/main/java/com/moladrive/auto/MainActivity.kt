package com.moladrive.auto

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.moladrive.auto.databinding.ActivityMainBinding
import com.moladrive.auto.model.ChannelRepository
import com.moladrive.auto.service.MolaMediaService
import com.moladrive.auto.voice.VoiceAction
import com.moladrive.auto.voice.VoiceCommandProcessor
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var mediaController: MediaController? = null
    private var fallbackPlayer: ExoPlayer? = null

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

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.RECORD_AUDIO] == true) {
            startVoiceRecognition()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Beklenmedik bir hata olursa uygulamanın sessizce kapanmasını engeller ve sebebi gösterir
        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            runOnUiThread {
                AlertDialog.Builder(this)
                    .setTitle("Hata Detayi")
                    .setMessage(throwable.stackTraceToString().take(800))
                    .setPositiveButton("Tamam", null)
                    .show()
            }
        }

        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

            requestAndroid14Permissions()
            initFallbackPlayer()
            setupWebView()
            setupButtons()
        } catch (e: Exception) {
            Toast.makeText(this, "Baslatma hatasi: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun requestAndroid14Permissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun initFallbackPlayer() {
        fallbackPlayer = ExoPlayer.Builder(this).build().apply {
            val items = ChannelRepository.channels.map { MediaItem.fromUri(it.streamUrl) }
            setMediaItems(items)
            prepare()
        }
        binding.playerView.player = fallbackPlayer
    }

    override fun onStart() {
        super.onStart()
        try {
            val sessionToken = SessionToken(this, ComponentName(this, MolaMediaService::class.java))
            val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
            controllerFuture.addListener({
                try {
                    val controller = controllerFuture.get()
                    mediaController = controller
                    fallbackPlayer?.release()
                    fallbackPlayer = null
                    binding.playerView.player = controller
                } catch (_: Exception) {
                    // Servis baglanamazsa yerel oynatici (fallbackPlayer) aktif kalir
                }
            }, MoreExecutors.directExecutor())
        } catch (_: Exception) {
            // Yerel oynatici ile devam et
        }
    }

    override fun onStop() {
        binding.playerView.player = null
        mediaController?.release()
        mediaController = null
        fallbackPlayer?.release()
        fallbackPlayer = null
        super.onStop()
    }

    private fun activePlayer() = mediaController ?: fallbackPlayer

    private fun setupWebView() {
        try {
            binding.webView.apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
            }
        } catch (_: Exception) {
            binding.btnYoutube.isEnabled = false
        }
    }

    private fun setupButtons() {
        binding.btnRadio.setOnClickListener {
            showNativePlayer()
            activePlayer()?.seekTo(0, 0L)
            activePlayer()?.play()
            Toast.makeText(this, "TRT FM baslatiliyor...", Toast.LENGTH_SHORT).show()
        }

        binding.btnTv.setOnClickListener {
            showNativePlayer()
            activePlayer()?.seekTo(2, 0L)
            activePlayer()?.play()
            Toast.makeText(this, "TRT Haber Canli baslatiliyor...", Toast.LENGTH_SHORT).show()
        }

        binding.btnYoutube.setOnClickListener {
            activePlayer()?.pause()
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
                permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
            }
        }
    }

    private fun showNativePlayer() {
        binding.webView.visibility = View.GONE
        binding.webView.loadUrl("about:blank")
        binding.playerView.visibility = View.VISIBLE
    }

    private fun startVoiceRecognition() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("tr", "TR"))
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Orn: 'TRT FM ac' veya 'YouTube yol sarkilari'")
            }
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Cihazda sesli arama servisi bulunamadi.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleVoiceResult(spokenText: String) {
        Toast.makeText(this, "Algilanan: $spokenText", Toast.LENGTH_SHORT).show()
        when (val action = VoiceCommandProcessor.parseCommand(spokenText)) {
            is VoiceAction.PlayChannel -> {
                showNativePlayer()
                val index = listOf("radio_trt_fm", "radio_power_turk", "tv_trt_haber", "ambience_fireplace")
                    .indexOf(action.channel.id)
                if (index >= 0) {
                    activePlayer()?.seekTo(index, 0L)
                    activePlayer()?.play()
                }
            }
            is VoiceAction.SearchWebOrYoutube -> {
                activePlayer()?.pause()
                binding.playerView.visibility = View.GONE
                binding.webView.visibility = View.VISIBLE
                binding.webView.loadUrl("https://youtube.com{Uri.encode(action.query)}")
            }
            VoiceAction.StopPlayback -> activePlayer()?.pause()
            VoiceAction.NextChannel -> activePlayer()?.seekToNextMediaItem()
            VoiceAction.Unknown -> Toast.makeText(this, "Komut anlasilamadi.", Toast.LENGTH_SHORT).show()
        }
    }
}
