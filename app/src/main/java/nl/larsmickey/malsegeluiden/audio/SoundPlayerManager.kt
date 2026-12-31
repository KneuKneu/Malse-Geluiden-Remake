package nl.larsmickey.malsegeluiden.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.larsmickey.malsegeluiden.data.local.SoundItem
import java.io.File

class SoundPlayerManager(private val context: Context) {

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
        .build()

    private val primaryPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(audioAttributes, true)
        .build()

    private val overlapPlayers = mutableListOf<ExoPlayer>()

    private val _playingSoundId = MutableStateFlow<String?>(null)
    val playingSoundId: StateFlow<String?> = _playingSoundId.asStateFlow()

    init {
        primaryPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                    _playingSoundId.value = null
                }
            }
        })
    }

    fun playOrToggle(sound: SoundItem, allowOverlap: Boolean) {
        val uri = resolveUri(sound)

        if (!allowOverlap) {
            if (_playingSoundId.value == sound.id && primaryPlayer.isPlaying) {
                stopAll()
                return
            }
            stopOverlapPlayers()
            primaryPlayer.stop()
            primaryPlayer.setMediaItem(MediaItem.fromUri(uri))
            primaryPlayer.prepare()
            primaryPlayer.play()
            _playingSoundId.value = sound.id
        } else {
            // Overlap mode: spawn a lightweight temporary player that self-releases on completion
            val player = ExoPlayer.Builder(context)
                .setAudioAttributes(audioAttributes, false)
                .build()
            overlapPlayers += player
            _playingSoundId.value = sound.id
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        player.release()
                        overlapPlayers.remove(player)
                        if (overlapPlayers.isEmpty() && !primaryPlayer.isPlaying) {
                            _playingSoundId.value = null
                        }
                    }
                }
            })
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            player.play()
        }
    }

    fun stopAll() {
        primaryPlayer.stop()
        stopOverlapPlayers()
        _playingSoundId.value = null
    }

    private fun stopOverlapPlayers() {
        overlapPlayers.forEach {
            it.stop()
            it.release()
        }
        overlapPlayers.clear()
    }

    private fun resolveUri(sound: SoundItem): Uri {
        val local = sound.localPath?.let(::File)
        return if (local != null && local.exists()) {
            Uri.fromFile(local)
        } else {
            Uri.parse("asset:///sounds/${sound.file}")
        }
    }

    fun release() {
        stopAll()
        primaryPlayer.release()
    }
}
