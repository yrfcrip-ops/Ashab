package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.model.AyahItem
import com.example.model.QuranReciters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlaybackState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val surahNumber: Int = 0,
    val surahName: String = "",
    val ayahInSurah: Int = 0,
    val globalAyahNumber: Int = 0,
    val audioUrl: String = "",
    val reciterName: String = "",
    val progressFraction: Float = 0f,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val errorMessage: String? = null
)

class QuranAudioPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private var queue: List<AyahItem> = emptyList()
    private var queueIndex: Int = -1
    private var queueSurahName: String = ""
    private var queueReciterId: String = "ar.alafasy"
    private var autoPlayNext: Boolean = true

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun playSingleVerse(
        surahNumber: Int,
        surahName: String,
        ayahInSurah: Int,
        globalAyahNumber: Int,
        audioUrl: String,
        reciterName: String
    ) {
        if (state.value.isActive && state.value.globalAyahNumber == globalAyahNumber && state.value.audioUrl == audioUrl) {
            togglePlayPause()
            return
        }
        queue = emptyList()
        queueIndex = -1
        queueSurahName = surahName
        autoPlayNext = false
        startTrack(
            surahNumber = surahNumber,
            surahName = surahName,
            ayahInSurah = ayahInSurah,
            globalAyahNumber = globalAyahNumber,
            audioUrl = audioUrl,
            reciterName = reciterName
        )
    }

    fun playSurahFromVerse(
        surahName: String,
        ayahs: List<AyahItem>,
        startAyahInSurah: Int,
        reciterId: String,
        autoPlayNextVerse: Boolean
    ) {
        val index = ayahs.indexOfFirst { it.numberInSurah == startAyahInSurah }.coerceAtLeast(0)
        startQueueAtIndex(surahName, ayahs, index, reciterId, autoPlayNextVerse)
    }

    fun playQueueFromGlobalNumber(
        titleLabel: String,
        ayahs: List<AyahItem>,
        startGlobalNumber: Int,
        reciterId: String,
        autoPlayNextVerse: Boolean
    ) {
        val index = ayahs.indexOfFirst { it.globalNumber == startGlobalNumber }.coerceAtLeast(0)
        startQueueAtIndex(titleLabel, ayahs, index, reciterId, autoPlayNextVerse)
    }

    private fun startQueueAtIndex(
        label: String,
        ayahs: List<AyahItem>,
        index: Int,
        reciterId: String,
        autoPlayNextVerse: Boolean
    ) {
        val item = ayahs.getOrNull(index) ?: return

        if (state.value.isActive && state.value.globalAyahNumber == item.globalNumber && queueReciterId == reciterId) {
            togglePlayPause()
            return
        }

        queue = ayahs
        queueIndex = index
        queueSurahName = label
        queueReciterId = reciterId
        autoPlayNext = autoPlayNextVerse

        val reciterName = QuranReciters.findById(reciterId).name
        startTrack(
            surahNumber = item.surahNumber,
            surahName = label,
            ayahInSurah = item.numberInSurah,
            globalAyahNumber = item.globalNumber,
            audioUrl = QuranReciters.buildAudioUrl(reciterId, item.globalNumber),
            reciterName = reciterName
        )
    }

    fun setAutoPlayNext(enabled: Boolean) {
        autoPlayNext = enabled
    }

    private fun startTrack(
        surahNumber: Int,
        surahName: String,
        ayahInSurah: Int,
        globalAyahNumber: Int,
        audioUrl: String,
        reciterName: String
    ) {
        releasePlayer()
        _state.value = AudioPlaybackState(
            isActive = true,
            isPlaying = false,
            isLoading = true,
            surahNumber = surahNumber,
            surahName = surahName,
            ayahInSurah = ayahInSurah,
            globalAyahNumber = globalAyahNumber,
            audioUrl = audioUrl,
            reciterName = reciterName,
            progressFraction = 0f,
            positionMs = 0,
            durationMs = 0,
            errorMessage = null
        )

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(audioUrl)
                setOnPreparedListener { mp ->
                    mp.start()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isPlaying = true,
                            durationMs = mp.duration.coerceAtLeast(0),
                            errorMessage = null
                        )
                    }
                    startProgressTicker()
                }
                setOnCompletionListener {
                    stopProgressTicker()
                    if (autoPlayNext && queue.isNotEmpty() && queueIndex in 0 until queue.lastIndex) {
                        playNext()
                    } else {
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                progressFraction = 1f,
                                positionMs = it.durationMs
                            )
                        }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    stopProgressTicker()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isPlaying = false,
                            errorMessage = "Unable to stream recitation audio. Check internet connection."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isLoading = false,
                    isPlaying = false,
                    errorMessage = e.localizedMessage ?: "Audio playback failed"
                )
            }
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        val current = _state.value
        if (current.isLoading) return
        if (player.isPlaying) {
            player.pause()
            stopProgressTicker()
            _state.update { it.copy(isPlaying = false) }
        } else {
            player.start()
            _state.update { it.copy(isPlaying = true, errorMessage = null) }
            startProgressTicker()
        }
    }

    fun canSkipNext(): Boolean = queue.isNotEmpty() && queueIndex in 0 until queue.lastIndex

    fun canSkipPrevious(): Boolean = queue.isNotEmpty() && queueIndex > 0

    fun playNext() {
        if (!canSkipNext()) return
        queueIndex += 1
        val item = queue[queueIndex]
        val reciterName = QuranReciters.findById(queueReciterId).name
        startTrack(
            surahNumber = item.surahNumber,
            surahName = queueSurahName,
            ayahInSurah = item.numberInSurah,
            globalAyahNumber = item.globalNumber,
            audioUrl = QuranReciters.buildAudioUrl(queueReciterId, item.globalNumber),
            reciterName = reciterName
        )
    }

    fun playPrevious() {
        if (!canSkipPrevious()) return
        queueIndex -= 1
        val item = queue[queueIndex]
        val reciterName = QuranReciters.findById(queueReciterId).name
        startTrack(
            surahNumber = item.surahNumber,
            surahName = queueSurahName,
            ayahInSurah = item.numberInSurah,
            globalAyahNumber = item.globalNumber,
            audioUrl = QuranReciters.buildAudioUrl(queueReciterId, item.globalNumber),
            reciterName = reciterName
        )
    }

    fun seekTo(fraction: Float) {
        val player = mediaPlayer ?: return
        val dur = player.duration
        if (dur > 0) {
            val targetMs = (dur * fraction.coerceIn(0f, 1f)).toInt()
            player.seekTo(targetMs)
            _state.update {
                it.copy(
                    positionMs = targetMs,
                    progressFraction = fraction.coerceIn(0f, 1f)
                )
            }
        }
    }

    fun stop() {
        releasePlayer()
        queue = emptyList()
        queueIndex = -1
        _state.value = AudioPlaybackState()
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && mp.isPlaying) {
                    val dur = mp.duration.coerceAtLeast(1)
                    val pos = mp.currentPosition.coerceIn(0, dur)
                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            progressFraction = pos.toFloat() / dur.toFloat()
                        )
                    }
                }
                delay(200L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releasePlayer() {
        stopProgressTicker()
        try {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }
}
