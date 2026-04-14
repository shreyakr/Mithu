package com.mithuseekho.audio

import android.content.Context
import androidx.annotation.RawRes
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Wraps Media3 ExoPlayer to provide a coroutine-friendly API for audio playback.
 *
 * Bridges ExoPlayer's callback-based API to suspend functions so that callers can
 * simply write `playerWrapper.playResource(R.raw.audio_laal)` and suspend until
 * playback completes. This makes sequential audio cue playback straightforward.
 *
 * Lifecycle: create one instance per logical "player" and call [release] when done.
 * The underlying ExoPlayer is lazily created on first [playResource] call.
 *
 * This class is `open` to allow test doubles via subclassing or mocking.
 *
 * @param context Application context used to create the ExoPlayer instance.
 *                Must be an application context to avoid Activity leaks.
 */
open class AudioPlayerWrapper(private val context: Context) {

    private var player: ExoPlayer? = null

    /**
     * Plays an audio resource and suspends until playback completes.
     *
     * Creates the ExoPlayer lazily on first call. If the coroutine is cancelled
     * (e.g. the sequence is stopped), playback is stopped and the player is reset
     * so it's ready for the next call.
     *
     * @param resId Raw resource ID pointing to an audio file (e.g. R.raw.audio_laal)
     * @throws IllegalStateException if the player has been released
     */
    open suspend fun playResource(@RawRes resId: Int) {
        val exoPlayer = getOrCreatePlayer()
        val uri = RawResourceDataSource.buildRawResourceUri(resId)
        val mediaItem = MediaItem.fromUri(uri)

        suspendCancellableCoroutine { continuation ->
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        exoPlayer.removeListener(this)
                        if (continuation.isActive) {
                            continuation.resume(Unit)
                        }
                    }
                }
            }

            exoPlayer.addListener(listener)
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.play()

            continuation.invokeOnCancellation {
                exoPlayer.removeListener(listener)
                exoPlayer.stop()
            }
        }
    }

    /**
     * Stops any current playback immediately.
     * The player remains available for future [playResource] calls.
     */
    open fun stop() {
        player?.stop()
    }

    /**
     * Releases the underlying ExoPlayer and frees all resources.
     * After calling this, the wrapper cannot be used again.
     */
    open fun release() {
        player?.release()
        player = null
    }

    private fun getOrCreatePlayer(): ExoPlayer {
        return player ?: ExoPlayer.Builder(context).build().also {
            player = it
        }
    }
}
