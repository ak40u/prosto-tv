package pro.volkov.prostotv.ui

import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pro.volkov.prostotv.BuildConfig
import pro.volkov.prostotv.ProstoTvApp
import pro.volkov.prostotv.data.AppUpdater
import pro.volkov.prostotv.data.StreamResolver
import pro.volkov.prostotv.data.UpdateInfo
import pro.volkov.prostotv.data.WebConfigServer
import pro.volkov.prostotv.databinding.ActivityMainBinding
import pro.volkov.prostotv.databinding.DialogSettingsBinding
import pro.volkov.prostotv.model.Channel
import pro.volkov.prostotv.model.ChannelCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var app: ProstoTvApp
    private lateinit var adapter: ChannelAdapter

    private var currentCategory: ChannelCategory = ChannelCategory.FAVORITES
    private var navViews: Map<ChannelCategory, TextView> = emptyMap()
    private val clockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private var autoPlayedOnStart = false
    private var resumedAtMs: Long = 0L
    private var lastBackPressMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        app = application as ProstoTvApp

        navViews = mapOf(
            ChannelCategory.FAVORITES to binding.navFavorites,
            ChannelCategory.FEDERAL to binding.navFederal,
            ChannelCategory.ENTERTAINMENT to binding.navEntertainment,
            ChannelCategory.MUSIC to binding.navMusic,
            ChannelCategory.KIDS_EN to binding.navKidsEn,
            ChannelCategory.ALL to binding.navAll
        )

        adapter = ChannelAdapter(
            epgRepository = app.epgRepository,
            isFavorite = { id -> app.prefs.favoriteIds.contains(id) },
            onClick = { channel -> openChannel(channel) },
            onLongClick = { channel -> toggleFavorite(channel) }
        )

        binding.rvChannels.layoutManager = GridLayoutManager(this, 3)
        binding.rvChannels.adapter = adapter
        binding.rvChannels.itemAnimator = null

        navViews.forEach { (cat, view) ->
            view.setOnClickListener {
                selectCategory(cat)
                binding.rvChannels.post {
                    binding.rvChannels.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()
                }
            }
            view.setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus && currentCategory != cat) {
                    selectCategory(cat)
                }
            }
        }

        binding.navUpdate.setOnClickListener { checkForAppUpdate(manual = true) }
        binding.navSettings.setOnClickListener { showSettingsDialog() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleExitBackPress()
            }
        })

        selectCategory(ChannelCategory.FAVORITES)
        binding.rvChannels.post {
            binding.rvChannels.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()
                ?: binding.navFavorites.requestFocus()
        }

        startClockAndPeriodicUiRefresh()
        refreshDataInBackground(force = false)
        checkForAppUpdate(manual = false)

        if (savedInstanceState == null && !autoPlayedOnStart && app.prefs.autoPlayLastChannel) {
            autoPlayedOnStart = true
            val last = app.playlistRepository.findById(app.prefs.lastChannelId)
            if (last != null) {
                openChannel(last)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumedAtMs = System.currentTimeMillis()
        refreshGrid()
        focusLastWatchedChannel()
    }

    private fun focusLastWatchedChannel() {
        val lastId = app.prefs.lastChannelId ?: return
        val list = app.playlistRepository.getChannelsForCategory(currentCategory)
        val idx = list.indexOfFirst { it.id == lastId }
        if (idx >= 0) {
            binding.rvChannels.post {
                binding.rvChannels.scrollToPosition(idx)
                binding.rvChannels.post {
                    binding.rvChannels.findViewHolderForAdapterPosition(idx)?.itemView?.requestFocus()
                }
            }
        }
    }

    private fun selectCategory(category: ChannelCategory) {
        currentCategory = category
        navViews.forEach { (cat, view) ->
            view.isSelected = (cat == category)
        }
        refreshGrid()
    }

    private fun refreshGrid() {
        val list = app.playlistRepository.getChannelsForCategory(currentCategory)
        binding.tvCategoryHeader.text = "${currentCategory.title} (${list.size})"
        adapter.submitList(list)
    }

    private fun toggleFavorite(channel: Channel) {
        val added = app.prefs.toggleFavorite(channel.id)
        val msg = if (added) "★ ${channel.name} — в избранном" else "${channel.name} — убрано из избранного"
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        refreshGrid()
    }

    private fun openChannel(channel: Channel) {
        app.prefs.lastChannelId = channel.id
        if (app.prefs.useExternalVlc) {
            openInExternalVlc(channel)
            return
        }
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra(PlayerActivity.EXTRA_CHANNEL_ID, channel.id)
            putExtra(PlayerActivity.EXTRA_CATEGORY_ID, currentCategory.id)
        }
        startActivity(intent)
    }

    private fun openInExternalVlc(channel: Channel) {
        lifecycleScope.launch {
            val firstSource = channel.sources.firstOrNull() ?: return@launch
            val resolved = StreamResolver.resolve(firstSource) ?: firstSource
            val vlcIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(resolved.url), "video/*")
                putExtra("title", channel.name)
                setPackage("org.videolan.vlc")
            }
            try {
                startActivity(vlcIntent)
            } catch (_: Exception) {
                // Fallback to any installed video player or built-in player
                val genericIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(resolved.url), "video/*")
                }
                try {
                    startActivity(genericIntent)
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "VLC не найден, открываю встроенный плеер", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this@MainActivity, PlayerActivity::class.java).apply {
                        putExtra(PlayerActivity.EXTRA_CHANNEL_ID, channel.id)
                        putExtra(PlayerActivity.EXTRA_CATEGORY_ID, currentCategory.id)
                    }
                    startActivity(intent)
                }
            }
        }
    }

    private fun refreshDataInBackground(force: Boolean) {
        lifecycleScope.launch {
            binding.tvStatusHint.text = "Обновление каналов и телепрограммы…"
            app.playlistRepository.refreshIfNeeded(force)
            refreshGrid()

            val wantedIds = app.playlistRepository.channels.value
                .mapNotNull { it.epgId }
                .toSet()
            val epgUpdated = app.epgRepository.refreshIfNeeded(wantedIds, force)
            if (epgUpdated) {
                refreshGrid()
            }
            binding.tvStatusHint.text = "OK — смотреть  •  Долгое OK — в избранное"
        }
    }

    private fun startClockAndPeriodicUiRefresh() {
        lifecycleScope.launch {
            while (isActive) {
                binding.tvClock.text = clockFormat.format(Date())
                adapter.notifyDataSetChanged()
                delay(60_000L)
            }
        }
    }

    private fun showSettingsDialog() {
        val dialog = Dialog(this)
        val db = DialogSettingsBinding.inflate(layoutInflater)
        dialog.setContentView(db.root)

        fun updateLabels() {
            val autoText = if (app.prefs.autoPlayLastChannel) "Вкл" else "Выкл"
            db.btnToggleAutoplay.text = "▶  Открывать последний канал при запуске: $autoText"
            val vlcText = if (app.prefs.useExternalVlc) "Вкл (VLC)" else "Выкл (встроенный ExoPlayer)"
            db.btnToggleVlc.text = "🎬  Внешний плеер (VLC): $vlcText"
        }

        val webServer = WebConfigServer(
            prefs = app.prefs,
            onConfigUpdated = {
                runOnUiThread {
                    updateLabels()
                    refreshDataInBackground(force = true)
                }
            }
        )
        val configUrl = webServer.start()
        db.tvWebConfigInfo.text = "Настройка своего M3U с телефона (пока открыто это окно):\n$configUrl"
        updateLabels()

        db.btnRefreshAll.setOnClickListener {
            Toast.makeText(this, "Обновляю плейлист и телепрограмму…", Toast.LENGTH_SHORT).show()
            refreshDataInBackground(force = true)
            dialog.dismiss()
        }

        db.btnCheckUpdate.text = "⬇  Обновить приложение (текущая v${BuildConfig.VERSION_NAME})"
        db.btnCheckUpdate.setOnClickListener {
            dialog.dismiss()
            checkForAppUpdate(manual = true)
        }

        db.btnToggleAutoplay.setOnClickListener {
            app.prefs.autoPlayLastChannel = !app.prefs.autoPlayLastChannel
            updateLabels()
        }

        db.btnToggleVlc.setOnClickListener {
            app.prefs.useExternalVlc = !app.prefs.useExternalVlc
            updateLabels()
        }

        db.btnCloseSettings.setOnClickListener { dialog.dismiss() }
        dialog.setOnDismissListener { webServer.stop() }
        dialog.show()
        db.btnRefreshAll.requestFocus()
    }

    private fun checkForAppUpdate(manual: Boolean) {
        lifecycleScope.launch {
            if (manual) {
                Toast.makeText(this@MainActivity, "Проверяю обновления…", Toast.LENGTH_SHORT).show()
            }
            val info = AppUpdater.checkForUpdate()
            if (info == null) {
                if (manual) {
                    Toast.makeText(
                        this@MainActivity,
                        "У вас последняя версия (v${BuildConfig.VERSION_NAME})",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                return@launch
            }
            showUpdateDialog(info)
        }
    }

    private fun showUpdateDialog(info: UpdateInfo) {
        val msg = buildString {
            append("Доступна новая версия v${info.versionName} (сейчас v${BuildConfig.VERSION_NAME}).")
            if (info.notes.isNotBlank()) {
                append("\n\n")
                append(info.notes)
            }
        }
        AlertDialog.Builder(this)
            .setTitle("Обновление Просто ТВ")
            .setMessage(msg)
            .setPositiveButton("Установить") { _, _ ->
                downloadAndInstallUpdate(info.apkUrl)
            }
            .setNegativeButton("Позже", null)
            .show()
    }

    private fun downloadAndInstallUpdate(apkUrl: String) {
        val progressDialog = AlertDialog.Builder(this)
            .setTitle("Загрузка обновления")
            .setMessage("Подготовка…")
            .setCancelable(false)
            .create()
        progressDialog.show()

        lifecycleScope.launch {
            val apkFile = AppUpdater.downloadApk(this@MainActivity, apkUrl) { pct ->
                runOnUiThread {
                    progressDialog.setMessage("Загружено: $pct%")
                }
            }
            progressDialog.dismiss()
            if (apkFile != null) {
                AppUpdater.launchInstaller(this@MainActivity, apkFile)
            } else {
                Toast.makeText(
                    this@MainActivity,
                    "Не удалось скачать обновление",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun handleExitBackPress() {
        val now = System.currentTimeMillis()
        // Ignore accidental bounce right after returning from PlayerActivity
        if (now - resumedAtMs < 600L) return
        if (now - lastBackPressMs < 2000L) {
            finish()
        } else {
            lastBackPressMs = now
            Toast.makeText(this, "Нажмите НАЗАД ещё раз для выхода", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showSettingsDialog()
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_ESCAPE && (event?.repeatCount ?: 0) == 0) {
            handleExitBackPress()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
