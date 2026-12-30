package com.example.adhan

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import com.example.model.Muezzin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AdhanPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val activeLabel: String = "",
    val muezzinId: String = "makkah",
)

object AdhanAudioController {
    private val _state = MutableStateFlow(AdhanPlaybackState())
    val state: StateFlow<AdhanPlaybackState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null

    fun play(
        context: Context,
        muezzinId: String,
        label: String,
        isTest: Boolean = false,
    ) {
        stop()
        val muezzin = Muezzin.byId(muezzinId)
        _state.value = AdhanPlaybackState(
            isPlaying = false,
            isBuffering = true,
            activeLabel = if (isTest) "معاينة: ${muezzin.nameAr}" else label,
            muezzinId = muezzin.id,
        )

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(muezzin.audioUrl)
                setOnPreparedListener { prepared ->
                    try {
                        prepared.start()
                        _state.value = _state.value.copy(
                            isPlaying = true,
                            isBuffering = false,
                        )
                    } catch (_: Exception) {
                        playFallbackTone(context, label, muezzin.id)
                    }
                }
                setOnCompletionListener {
                    stop()
                }
                setOnErrorListener { _, _, _ ->
                    playFallbackTone(context, label, muezzin.id)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            playFallbackTone(context, label, muezzin.id)
        }
    }

    private fun playFallbackTone(context: Context, label: String, muezzinId: String) {
        releaseMediaPlayer()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)
            if (ringtone != null) {
                ringtone.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                ringtone.play()
                fallbackRingtone = ringtone
                _state.value = AdhanPlaybackState(
                    isPlaying = true,
                    isBuffering = false,
                    activeLabel = label,
                    muezzinId = muezzinId,
                )
            } else {
                _state.value = AdhanPlaybackState(muezzinId = muezzinId)
            }
        } catch (_: Exception) {
            _state.value = AdhanPlaybackState(muezzinId = muezzinId)
        }
    }

    fun stop() {
        releaseMediaPlayer()
        try {
            fallbackRingtone?.stop()
        } catch (_: Exception) {
        }
        fallbackRingtone = null
        _state.value = AdhanPlaybackState(muezzinId = _state.value.muezzinId)
    }

    private fun releaseMediaPlayer() {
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
