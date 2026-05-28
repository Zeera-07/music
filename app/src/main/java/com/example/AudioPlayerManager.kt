package com.example

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AudioPlayerManager {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var mediaPlayer: MediaPlayer? = null
    private var progressTrackingJob: Job? = null

    // Track state
    private val _currentTrack = MutableStateFlow<Song?>(null)
    val currentTrack: StateFlow<Song?> = _currentTrack

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _progress = MutableStateFlow(0f) // 0.0 to 1.0
    val progress: StateFlow<Float> = _progress

    private val _currentPositionMs = MutableStateFlow(0)
    val currentPositionMs: StateFlow<Int> = _currentPositionMs

    private val _durationMs = MutableStateFlow(0)
    val durationMs: StateFlow<Int> = _durationMs

    private val _volume = MutableStateFlow(0.8f) // 0.0 to 1.0
    val volume: StateFlow<Float> = _volume

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled

    private val _isRepeatEnabled = MutableStateFlow(false)
    val isRepeatEnabled: StateFlow<Boolean> = _isRepeatEnabled

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue

    private var originalQueue: List<Song> = emptyList()

    init {
        setupMediaPlayer()
    }

    private fun setupMediaPlayer() {
        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setOnPreparedListener { mp ->
                    _isLoading.value = false
                    _isPlaying.value = true
                    _durationMs.value = mp.duration
                    mp.start()
                    startProgressTracker()
                }
                setOnCompletionListener {
                    handleTrackCompletion()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e("AudioPlayerManager", "MediaPlayer error: what = $what, extra = $extra")
                    _isLoading.value = false
                    _isPlaying.value = false
                    stopProgressTracker()
                    false
                }
            }
        } catch (e: Exception) {
            Log.e("AudioPlayerManager", "Failed to setup media player", e)
        }
    }

    fun setQueue(songs: List<Song>) {
        originalQueue = songs
        if (_isShuffleEnabled.value) {
            _queue.value = songs.shuffled()
        } else {
            _queue.value = songs
        }
    }

    fun playSong(song: Song) {
        try {
            stopProgressTracker()
            _isLoading.value = true
            _isPlaying.value = false
            _currentTrack.value = song
            _progress.value = 0f
            _currentPositionMs.value = 0
            _durationMs.value = 0

            mediaPlayer?.reset()
            mediaPlayer?.apply {
                setDataSource(song.audio_url)
                val currentVol = if (_isMuted.value) 0f else _volume.value
                setVolume(currentVol, currentVol)
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e("AudioPlayerManager", "Error playing song: ${song.title}", e)
            _isLoading.value = false
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (_isLoading.value) return

        if (_currentTrack.value == null && _queue.value.isNotEmpty()) {
            playSong(_queue.value.first())
            return
        }

        if (mp.isPlaying) {
            mp.pause()
            _isPlaying.value = false
            stopProgressTracker()
        } else {
            try {
                mp.start()
                _isPlaying.value = true
                startProgressTracker()
            } catch (e: Exception) {
                Log.e("AudioPlayerManager", "Error starting media player", e)
            }
        }
    }

    fun seekTo(progressVal: Float) {
        val mp = mediaPlayer ?: return
        if (_isLoading.value) return
        val duration = _durationMs.value
        if (duration > 0) {
            val seekTarget = (progressVal * duration).toInt()
            mp.seekTo(seekTarget)
            _currentPositionMs.value = seekTarget
            _progress.value = progressVal
        }
    }

    fun setVolume(volValue: Float) {
        val vol = volValue.coerceIn(0f, 1f)
        _volume.value = vol
        if (!_isMuted.value) {
            mediaPlayer?.setVolume(vol, vol)
        }
    }

    fun toggleMute() {
        val muted = !_isMuted.value
        _isMuted.value = muted
        val currentVol = if (muted) 0f else _volume.value
        mediaPlayer?.setVolume(currentVol, currentVol)
    }

    fun toggleShuffle() {
        val shuffle = !_isShuffleEnabled.value
        _isShuffleEnabled.value = shuffle
        val current = _currentTrack.value
        if (shuffle) {
            val list = originalQueue.shuffled().toMutableList()
            if (current != null) {
                list.remove(current)
                list.add(0, current)
            }
            _queue.value = list
        } else {
            _queue.value = originalQueue
        }
    }

    fun toggleRepeat() {
        _isRepeatEnabled.value = !_isRepeatEnabled.value
    }

    fun nextTrack() {
        val currentList = _queue.value
        if (currentList.isEmpty()) return

        val currentIdx = currentList.indexOf(_currentTrack.value)
        val nextIdx = if (currentIdx != -1 && currentIdx + 1 < currentList.size) {
            currentIdx + 1
        } else {
            0 // wrap around
        }
        playSong(currentList[nextIdx])
    }

    fun previousTrack() {
        val currentList = _queue.value
        if (currentList.isEmpty()) return

        // If the song has play time > 3 seconds, we restart the same track
        if (_currentPositionMs.value > 3000) {
            seekTo(0f)
            return
        }

        val currentIdx = currentList.indexOf(_currentTrack.value)
        val prevIdx = if (currentIdx != -1 && currentIdx - 1 >= 0) {
            currentIdx - 1
        } else {
            currentList.size - 1 // wrap to end
        }
        playSong(currentList[prevIdx])
    }

    private fun handleTrackCompletion() {
        if (_isRepeatEnabled.value) {
            _currentTrack.value?.let { playSong(it) }
        } else {
            nextTrack()
        }
    }

    private fun startProgressTracker() {
        progressTrackingJob?.cancel()
        progressTrackingJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _isPlaying.value) {
                    try {
                        val current = mp.currentPosition
                        val duration = mp.duration
                        if (duration > 0) {
                            _currentPositionMs.value = current
                            _progress.value = current.toFloat() / duration.toFloat()
                        }
                    } catch (e: Exception) {
                        // ignore exceptions in session
                    }
                }
                delay(100)
            }
        }
    }

    private fun stopProgressTracker() {
        progressTrackingJob?.cancel()
        progressTrackingJob = null
    }

    fun release() {
        stopProgressTracker()
        scope.cancel()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
