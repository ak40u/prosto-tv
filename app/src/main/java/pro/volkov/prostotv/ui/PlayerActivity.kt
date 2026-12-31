package pro.volkov.prostotv.ui

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.annotation.OptIn
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pro.volkov.prostotv.ProstoTvApp
import pro.volkov.prostotv.data.StreamResolver
import pro.volkov.prostotv.databinding.ActivityPlayerBinding
import pro.volkov.prostotv.model.Channel
import pro.volkov.prostotv.model.ChannelCategory
import pro.volkov.prostotv.model.StreamSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
class PlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlayerBinding
    private lateinit var app: ProstoTvApp
    private var player: ExoPlayer? = null

    private var channelList: List<Channel> = emptyList()
    private var currentIndex: Int = 0
    private var currentSourceIndex: Int = 0
    private var failedAttemptsOnChannel: Int = 0

    private var isWebPlayerActive: Boolean = false
    private var webPlayerInitialized: Boolean = false

    private var playJob: Job? = null
    private var osdHideJob: Job? = null
    private var stallWatchdogJob: Job? = null
    private var digitJob: Job? = null
    private val digitBuffer = StringBuilder()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        app = application as ProstoTvApp

        val categoryId = intent.getStringExtra(EXTRA_CATEGORY_ID)
        val category = ChannelCategory.entries.firstOrNull { it.id == categoryId } ?: ChannelCategory.ALL
        channelList = app.playlistRepository.getChannelsForCategory(category)
        if (channelList.isEmpty()) {
            channelList = app.playlistRepository.channels.value
        }

        val startChannelId = intent.getStringExtra(EXTRA_CHANNEL_ID)
        currentIndex = channelList.indexOfFirst { it.id == startChannelId }.takeIf { it >= 0 } ?: 0

        initPlayer()
        tuneToCurrentChannel(resetSource = true)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                returnToChannelList()
            }
        })
    }

    private fun initPlayer() {
        // Buffer tuning for smooth playback without freezes on Android 7.1 TV
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 10_000,
                /* maxBufferMs = */ 30_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000
            )
            .build()

        player = ExoPlayer.Builder(this)
            .setLoadControl(loadControl)
            .build()
            .also { exo ->
                binding.playerView.player = exo
                exo.playWhenReady = true
                exo.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        when (state) {
                            Player.STATE_BUFFERING -> {
                                binding.pbLoading.visibility = View.VISIBLE
                                startStallWatchdog()
                            }
                            Player.STATE_READY -> {
                                binding.pbLoading.visibility = View.GONE
                                stallWatchdogJob?.cancel()
                                failedAttemptsOnChannel = 0
                                val ch = currentChannel() ?: return
                                app.prefs.setPreferredSourceIndex(ch.id, currentSourceIndex)
                                hideStatusPill()
                            }
                            Player.STATE_ENDED -> {
                                tryNextSource("Поток завершился, переподключение…")
                            }
                            Player.STATE_IDLE -> Unit
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        stallWatchdogJob?.cancel()
                        tryNextSource("Переключаю на резервный источник…")
                    }
                })
            }
    }

    private fun currentChannel(): Channel? = channelList.getOrNull(currentIndex)

    private fun tuneToCurrentChannel(resetSource: Boolean) {
        val ch = currentChannel() ?: return
        app.prefs.lastChannelId = ch.id

        if (resetSource) {
            failedAttemptsOnChannel = 0
            val savedIdx = app.prefs.getPreferredSourceIndex(ch.id)
            currentSourceIndex = if (savedIdx in ch.sources.indices) savedIdx else 0
        }

        showOsd(ch)
        playCurrentSource(ch)
    }

    private fun playCurrentSource(ch: Channel) {
        playJob?.cancel()
        stallWatchdogJob?.cancel()
        binding.pbLoading.visibility = View.VISIBLE

        val source = ch.sources.getOrNull(currentSourceIndex)
        if (source == null) {
            showStatusPill("Нет доступных источников для ${ch.name}")
            binding.pbLoading.visibility = View.GONE
            return
        }

        playJob = lifecycleScope.launch {
            if (source.url.startsWith("web://")) {
                startWebPlayer(source)
                return@launch
            }
            stopWebPlayer()
            val resolved = StreamResolver.resolve(source)
            if (resolved == null) {
                tryNextSource("Источник недоступен, пробую резерв…")
                return@launch
            }
            startExoWithSource(resolved)
        }
    }

    private fun initWebPlayerIfNeeded() {
        if (webPlayerInitialized) return
        webPlayerInitialized = true
        val wv = binding.webPlayerView
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            loadWithOverviewMode = true
            useWideViewPort = true
            userAgentString =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        }
        wv.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
                request?.let { req ->
                    val protectedMedia = req.resources.filter {
                        it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                    }.toTypedArray()
                    if (protectedMedia.isNotEmpty()) {
                        req.grant(protectedMedia)
                    } else {
                        req.deny()
                    }
                }
            }
        }
        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                binding.pbLoading.visibility = View.GONE
                val ch = currentChannel()
                if (ch != null) {
                    app.prefs.setPreferredSourceIndex(ch.id, currentSourceIndex)
                }
                // Try to auto-play and unmute embedded video element
                view?.evaluateJavascript(
                    """
                    (function(){
                      setInterval(function(){
                        var v = document.querySelector('video');
                        if (v) {
                          v.muted = false;
                          if (v.paused) { v.play().catch(function(){}); }
                        }
                      }, 1500);
                    })();
                    """.trimIndent(),
                    null
                )
            }
        }
    }

    private fun startWebPlayer(source: StreamSource) {
        player?.stop()
        player?.clearMediaItems()
        initWebPlayerIfNeeded()
        isWebPlayerActive = true
        binding.playerView.visibility = View.GONE
        binding.webPlayerView.visibility = View.VISIBLE
        binding.pbLoading.visibility = View.VISIBLE
        val webUrl = source.url.removePrefix("web://").trim()
        val headers = mutableMapOf<String, String>()
        source.referer?.let { headers["Referer"] = it }
        binding.webPlayerView.onResume()
        binding.webPlayerView.loadUrl(webUrl, headers)
    }

    private fun stopWebPlayer() {
        if (!isWebPlayerActive) return
        isWebPlayerActive = false
        binding.webPlayerView.stopLoading()
        binding.webPlayerView.loadUrl("about:blank")
        binding.webPlayerView.onPause()
        binding.webPlayerView.visibility = View.GONE
        binding.playerView.visibility = View.VISIBLE
    }

    private fun startExoWithSource(source: StreamSource) {
        val exo = player ?: return
        val headers = mutableMapOf<String, String>()
        source.referer?.let { headers["Referer"] = it }

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(
                source.userAgent
                    ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/144.0.0.0 Safari/537.36"
            )
            .setDefaultRequestProperties(headers)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(10_000)

        val mediaItem = MediaItem.fromUri(source.url)
        val mediaSource = if (source.url.contains(".m3u8", ignoreCase = true) ||
            source.url.contains("hls", ignoreCase = true) ||
            source.url.contains("stream?", ignoreCase = true)
        ) {
            HlsMediaSource.Factory(httpFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(mediaItem)
        } else {
            DefaultMediaSourceFactory(httpFactory).createMediaSource(mediaItem)
        }

        exo.setMediaSource(mediaSource)
        exo.prepare()
        exo.playWhenReady = true
    }

    private fun startStallWatchdog() {
        stallWatchdogJob?.cancel()
        stallWatchdogJob = lifecycleScope.launch {
            delay(14_000L)
            if (player?.playbackState == Player.STATE_BUFFERING) {
                tryNextSource("Поток завис, пробую резервный источник…")
            }
        }
    }

    private fun tryNextSource(reason: String) {
        val ch = currentChannel() ?: return
        failedAttemptsOnChannel++
        if (ch.sources.size > 1 && failedAttemptsOnChannel < ch.sources.size * 2) {
            currentSourceIndex = (currentSourceIndex + 1) % ch.sources.size
            showStatusPill("$reason (${currentSourceIndex + 1}/${ch.sources.size})")
            updateOsdSourceLabel(ch)
            playCurrentSource(ch)
        } else if (failedAttemptsOnChannel <= ch.sources.size + 1) {
            // One final reconnect attempt on current source
            showStatusPill("Переподключение к ${ch.name}…")
            playJob?.cancel()
            playJob = lifecycleScope.launch {
                delay(2000L)
                playCurrentSource(ch)
            }
        } else {
            binding.pbLoading.visibility = View.GONE
            showStatusPill("Канал временно недоступен. Нажмите ◄► или ▲▼")
        }
    }

    private fun switchSourceManually(delta: Int) {
        val ch = currentChannel() ?: return
        if (ch.sources.size <= 1) {
            showStatusPill("У канала только 1 источник")
            return
        }
        failedAttemptsOnChannel = 0
        currentSourceIndex = (currentSourceIndex + delta + ch.sources.size) % ch.sources.size
        showOsd(ch)
        showStatusPill("Источник ${currentSourceIndex + 1}/${ch.sources.size}: ${ch.sources[currentSourceIndex].label}")
        playCurrentSource(ch)
    }

    private fun zapChannel(delta: Int) {
        if (channelList.isEmpty()) return
        currentIndex = (currentIndex + delta + channelList.size) % channelList.size
        hideStatusPill()
        tuneToCurrentChannel(resetSource = true)
    }

    private fun showOsd(ch: Channel) {
        val badgeBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 8f * resources.displayMetrics.density
            setColor(ch.badgeColor)
        }
        binding.tvOsdBadge.background = badgeBg
        binding.tvOsdBadge.text = ch.shortBadge
        binding.tvOsdChannel.text = "${ch.number}. ${ch.name}"
        updateOsdSourceLabel(ch)

        val nowMs = System.currentTimeMillis()
        val epg = app.epgRepository.getNowNext(ch.epgId, nowMs)
        val cur = epg.current
        if (cur != null) {
            val t = "${timeFormat.format(Date(cur.startMs))}–${timeFormat.format(Date(cur.endMs))}"
            binding.tvOsdNow.text = "$t  ${cur.title}"
            binding.pbOsd.progress = (cur.progressFraction(nowMs) * 100f).toInt()
            binding.pbOsd.visibility = View.VISIBLE
        } else {
            binding.tvOsdNow.text = "Прямой эфир"
            binding.pbOsd.progress = 0
            binding.pbOsd.visibility = View.INVISIBLE
        }

        val nxt = epg.next
        binding.tvOsdNext.text = if (nxt != null) {
            "Далее ${timeFormat.format(Date(nxt.startMs))}: ${nxt.title}"
        } else {
            ""
        }

        binding.osdPanel.visibility = View.VISIBLE
        osdHideJob?.cancel()
        osdHideJob = lifecycleScope.launch {
            delay(5_000L)
            binding.osdPanel.visibility = View.GONE
        }
    }

    private fun updateOsdSourceLabel(ch: Channel) {
        val src = ch.sources.getOrNull(currentSourceIndex)
        binding.tvOsdSource.text = if (src != null) {
            "${src.label} (${currentSourceIndex + 1}/${ch.sources.size})"
        } else ""
    }

    private fun showStatusPill(text: String) {
        binding.tvStatusPill.text = text
        binding.tvStatusPill.visibility = View.VISIBLE
    }

    private fun hideStatusPill() {
        binding.tvStatusPill.visibility = View.GONE
    }

    private fun handleDigit(digit: Int) {
        if (digitBuffer.length >= 3) digitBuffer.clear()
        digitBuffer.append(digit)
        binding.tvDigitOverlay.text = digitBuffer.toString()
        binding.tvDigitOverlay.visibility = View.VISIBLE

        digitJob?.cancel()
        digitJob = lifecycleScope.launch {
            delay(1_200L)
            val num = digitBuffer.toString().toIntOrNull()
            digitBuffer.clear()
            binding.tvDigitOverlay.visibility = View.GONE
            if (num != null) {
                val target = app.playlistRepository.findByNumber(num)
                if (target != null) {
                    val idxInCurrent = channelList.indexOfFirst { it.id == target.id }
                    if (idxInCurrent >= 0) {
                        currentIndex = idxInCurrent
                    } else {
                        channelList = app.playlistRepository.channels.value
                        currentIndex = channelList.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
                    }
                    tuneToCurrentChannel(resetSource = true)
                } else {
                    showStatusPill("Канал №$num не найден")
                }
            }
        }
    }

    private fun showQuickMenu() {
        val ch = currentChannel() ?: return
        val isFav = app.prefs.favoriteIds.contains(ch.id)
        val items = arrayOf(
            if (isFav) "Убрать из избранного" else "★ Добавить в избранное",
            "Переключить источник потока (${currentSourceIndex + 1}/${ch.sources.size})",
            "Открыть в VLC плеере"
        )
        AlertDialog.Builder(this)
            .setTitle("${ch.number}. ${ch.name}")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> {
                        val added = app.prefs.toggleFavorite(ch.id)
                        Toast.makeText(
                            this,
                            if (added) "Добавлено в избранное" else "Убрано из избранного",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    1 -> switchSourceManually(+1)
                    2 -> openCurrentInVlc(ch)
                }
            }
            .show()
    }

    private fun openCurrentInVlc(ch: Channel) {
        lifecycleScope.launch {
            val src = ch.sources.getOrNull(currentSourceIndex) ?: return@launch
            val resolved = StreamResolver.resolve(src) ?: src
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(resolved.url), "video/*")
                putExtra("title", ch.name)
                setPackage("org.videolan.vlc")
            }
            try {
                startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(this@PlayerActivity, "VLC плеер не найден", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> {
                zapChannel(+1)
                true
            }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                zapChannel(-1)
                true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                switchSourceManually(+1)
                true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                switchSourceManually(-1)
                true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_INFO -> {
                if (binding.osdPanel.visibility == View.VISIBLE) {
                    binding.osdPanel.visibility = View.GONE
                    osdHideJob?.cancel()
                } else {
                    currentChannel()?.let { showOsd(it) }
                }
                true
            }
            KeyEvent.KEYCODE_MENU -> {
                showQuickMenu()
                true
            }
            KeyEvent.KEYCODE_ESCAPE -> {
                if ((event?.repeatCount ?: 0) == 0) {
                    returnToChannelList()
                }
                true
            }
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> {
                handleDigit(keyCode - KeyEvent.KEYCODE_0)
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    private fun returnToChannelList() {
        player?.playWhenReady = false
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    override fun onStop() {
        super.onStop()
        player?.playWhenReady = false
        if (isWebPlayerActive) binding.webPlayerView.onPause()
    }

    override fun onStart() {
        super.onStart()
        if (isWebPlayerActive) {
            binding.webPlayerView.onResume()
        } else {
            player?.playWhenReady = true
        }
    }

    override fun onDestroy() {
        playJob?.cancel()
        osdHideJob?.cancel()
        stallWatchdogJob?.cancel()
        digitJob?.cancel()
        if (webPlayerInitialized) {
            binding.webPlayerView.stopLoading()
            binding.webPlayerView.loadUrl("about:blank")
            binding.webPlayerView.destroy()
        }
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_CHANNEL_ID = "extra_channel_id"
        const val EXTRA_CATEGORY_ID = "extra_category_id"
    }
}
