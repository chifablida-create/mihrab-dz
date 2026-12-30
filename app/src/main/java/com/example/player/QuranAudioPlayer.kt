package com.example.player

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.model.AyahItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val surahNumber: Int = 0,
    val surahName: String = "",
    val reciterId: String = "ar.alafasy",
    val currentAyahIndex: Int = -1,
    val currentAyahNumber: Int = 0,
    val totalAyahs: Int = 0,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val errorMessage: String? = null,
)

class QuranAudioPlayer(
    private val scope: CoroutineScope,
    private val onAyahChanged: (surahNumber: Int, surahName: String, ayahNumber: Int) -> Unit = { _, _, _ -> },
) {
    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var playlist: List<AyahItem> = emptyList()
    private var activeSurahNumber: Int = 0
    private var activeSurahName: String = ""
    private var activeReciterId: String = "ar.alafasy"
    private var playGeneration: Int = 0

    fun playSurahFromAyah(
        surahNumber: Int,
        surahName: String,
        reciterId: String,
        ayahs: List<AyahItem>,
        startIndex: Int,
    ) {
        if (ayahs.isEmpty()) return
        val clamped = startIndex.coerceIn(0, ayahs.lastIndex)
        playlist = ayahs
        activeSurahNumber = surahNumber
        activeSurahName = surahName
        activeReciterId = reciterId
        startAyah(clamped)
    }

    fun togglePlayPause() {
        val current = _state.value
        val player = mediaPlayer
        if (player != null && current.currentAyahIndex >= 0 && !current.isBuffering) {
            try {
                if (player.isPlaying) {
                    player.pause()
                    progressJob?.cancel()
                    _state.value = current.copy(isPlaying = false)
                } else {
                    player.start()
                    _state.value = current.copy(isPlaying = true, errorMessage = null)
                    startProgressPolling()
                }
            } catch (_: IllegalStateException) {
                if (playlist.isNotEmpty() && current.currentAyahIndex in playlist.indices) {
                    startAyah(current.currentAyahIndex)
                }
            }
        } else if (playlist.isNotEmpty()) {
            val idx = current.currentAyahIndex.coerceAtLeast(0).coerceAtMost(playlist.lastIndex)
            startAyah(idx)
        }
    }

    fun pause() {
        val player = mediaPlayer ?: return
        try {
            if (player.isPlaying) {
                player.pause()
            }
        } catch (_: IllegalStateException) {
        }
        progressJob?.cancel()
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun skipNext() {
        if (playlist.isEmpty()) return
        val nextIdx = _state.value.currentAyahIndex + 1
        if (nextIdx in playlist.indices) {
            startAyah(nextIdx)
        } else {
            stop()
        }
    }

    fun skipPrevious() {
        if (playlist.isEmpty()) return
        val prevIdx = (_state.value.currentAyahIndex - 1).coerceAtLeast(0)
        startAyah(prevIdx)
    }

    fun seekTo(positionMs: Int) {
        val player = mediaPlayer ?: return
        try {
            val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
            player.seekTo(clamped)
            _state.value = _state.value.copy(positionMs = clamped)
        } catch (_: Exception) {
        }
    }

    fun stop() {
        playGeneration++
        progressJob?.cancel()
        releasePlayer()
        _state.value = AudioPlaybackState(reciterId = activeReciterId)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun release() {
        stop()
    }

    private fun startAyah(index: Int) {
        val ayah = playlist.getOrNull(index) ?: return
        val url = ayah.audioUrl
        if (url.isNullOrBlank()) {
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = "الرابط الصوتي غير متوفر لهذه الآية",
            )
            return
        }

        val generation = ++playGeneration
        progressJob?.cancel()
        releasePlayer()

        _state.value = AudioPlaybackState(
            isPlaying = false,
            isBuffering = true,
            surahNumber = activeSurahNumber,
            surahName = activeSurahName,
            reciterId = activeReciterId,
            currentAyahIndex = index,
            currentAyahNumber = ayah.numberInSurah,
            totalAyahs = playlist.size,
            positionMs = 0,
            durationMs = 0,
            errorMessage = null,
        )
        onAyahChanged(activeSurahNumber, activeSurahName, ayah.numberInSurah)

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build(),
                )
                setDataSource(url)
                setOnPreparedListener { prepared ->
                    if (generation != playGeneration) return@setOnPreparedListener
                    try {
                        val dur = prepared.duration.coerceAtLeast(0)
                        prepared.start()
                        _state.value = _state.value.copy(
                            isPlaying = true,
                            isBuffering = false,
                            durationMs = dur,
                            errorMessage = null,
                        )
                        startProgressPolling()
                    } catch (_: Exception) {
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "تعذر تشغيل التلاوة",
                        )
                    }
                }
                setOnCompletionListener {
                    if (generation != playGeneration) return@setOnCompletionListener
                    val next = index + 1
                    if (next in playlist.indices) {
                        startAyah(next)
                    } else {
                        progressJob?.cancel()
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            positionMs = _state.value.durationMs,
                        )
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (generation != playGeneration) return@setOnErrorListener true
                    progressJob?.cancel()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "تعذر تحميل التلاوة الصوتية — تحقق من الاتصال بالإنترنت",
                    )
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = "تعذر تهيئة المشغل الصوتي",
            )
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null) {
                    try {
                        if (player.isPlaying) {
                            _state.value = _state.value.copy(
                                positionMs = player.currentPosition.coerceAtLeast(0),
                                durationMs = player.duration.coerceAtLeast(_state.value.durationMs),
                            )
                        }
                    } catch (_: IllegalStateException) {
                    }
                }
                delay(180L)
            }
        }
    }

    private fun releasePlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                mp.setOnPreparedListener(null)
                mp.setOnCompletionListener(null)
                mp.setOnErrorListener(null)
                mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
    }
}
