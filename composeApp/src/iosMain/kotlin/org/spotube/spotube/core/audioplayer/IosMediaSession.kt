/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

@file:OptIn(ExperimentalForeignApi::class)

package org.spotube.spotube.core.audioplayer

import kotlinx.coroutines.*
import org.spotube.spotube.mediaKit
import org.spotube.spotube.mediaContext
import org.spotube.spotube.decodeZhinArt
import org.spotube.spotube.core.ui.image.detailedImageUrl
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionModeDefault
import platform.AVFAudio.setActive
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemPropertyAlbumTitle
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusCommandFailed
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

internal class IosMediaSession {
    private val audioSession = AVAudioSession.sharedInstance()
    private val nowPlayingInfoCenter = MPNowPlayingInfoCenter.defaultCenter()
    private val remoteCommandCenter = MPRemoteCommandCenter.sharedCommandCenter()

    private var configured = false
    private val notificationCenter = NSNotificationCenter.defaultCenter()
    private val notificationTokens = mutableListOf<Any>()
    private val remoteCommandTokens = mutableListOf<Pair<MPRemoteCommand, Any>>()
    private var onPlay: (() -> Unit)? = null
    private var onPause: (() -> Unit)? = null
    private var onSeek: ((Double) -> Unit)? = null
    private var onNext: (() -> Unit)? = null
    private var onPrevious: (() -> Unit)? = null

    fun configure(
        onPlay: () -> Unit,
        onPause: () -> Unit,
        onSeek: (Double) -> Unit,
        onNext: () -> Unit,
        onPrevious: () -> Unit
    ) {
        this.onPlay = onPlay
        this.onPause = onPause
        this.onSeek = onSeek
        this.onNext = onNext
        this.onPrevious = onPrevious

        if (configured) return
        configured = true

        // Installing controls at launch must not take ownership of audio during the intro.
        registerAudioSessionNotifications()
        registerRemoteCommands()
    }

    fun activate() {
        audioSession.setCategory(
            category = AVAudioSessionCategoryPlayback,
            mode = AVAudioSessionModeDefault,
            options = 0u,
            error = null)
        audioSession.setActive(true, error = null)
    }

    fun deactivate() {
        audioSession.setActive(false, error = null)
    }

    private val publications = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var artJob: Job? = null
    private var subject: MediaItem? = null
    private var artwork: Any? = null
    private var fields = emptyMap<Any?, Any?>()

    private fun resetArtwork() {
        artJob?.cancel()
        artJob = null
        artwork = null
        subject = null
        fields = emptyMap()
        nowPlayingInfoCenter.nowPlayingInfo = null
    }

    private fun publish() {
        val art = artwork
        nowPlayingInfoCenter.nowPlayingInfo = if (art == null) fields
            else fields + (MPMediaItemPropertyArtwork to art)
    }

    fun update(
        item: MediaItem?,
        positionSeconds: Double,
        durationSeconds: Double,
        isPlaying: Boolean
    ) {
        publications.launch {
            if (item == null) resetArtwork()
            else applyUpdate(item, positionSeconds, durationSeconds, isPlaying)
        }
    }

    private fun applyUpdate(item: MediaItem, positionSeconds: Double, durationSeconds: Double, isPlaying: Boolean) {
        val previous = subject
        if (previous == null || previous.url != item.url || previous.coverURL != item.coverURL ||
            previous.coverBytes !== item.coverBytes || previous.title != item.title) {
            artJob?.cancel()
            subject = item
            artwork = mediaKit?.mediaArtwork(null)
            artJob = publications.launch {
                val context = mediaContext ?: return@launch
                val images = buildList<Any> {
                    item.coverBytes?.takeIf { it.isNotEmpty() }?.let { add(it) }
                    if (item.coverURL.isNotBlank()) {
                        add(detailedImageUrl(item.coverURL))
                        if (last() != item.coverURL) add(item.coverURL)
                    }
                }
                for (model in images) {
                    val image = try { decodeZhinArt(context, model, 1024) }
                        catch (e: CancellationException) { throw e }
                        catch (_: Exception) { null } ?: continue
                    ensureActive()
                    if (subject !== item) return@launch
                    artwork = mediaKit?.mediaArtwork(image) ?: artwork
                    publish()
                    break
                }
            }
        }
        fields = buildMap<Any?, Any?> {
            put(MPMediaItemPropertyTitle, item.title)
            put(MPMediaItemPropertyArtist, item.artist)
            item.album.takeIf { it.isNotBlank() }?.let {
                put(MPMediaItemPropertyAlbumTitle, it)
            }
            if (durationSeconds.isFinite() && durationSeconds > 0) {
                put(MPMediaItemPropertyPlaybackDuration, durationSeconds)
            }
            if (positionSeconds.isFinite() && positionSeconds >= 0) {
                put(MPNowPlayingInfoPropertyElapsedPlaybackTime, positionSeconds)
            }
            put(MPNowPlayingInfoPropertyPlaybackRate, if (isPlaying) 1.0 else 0.0)
        }
        publish()
    }

    fun clear() {
        publications.launch { resetArtwork() }
        notificationTokens.forEach { notificationCenter.removeObserver(it) }
        notificationTokens.clear()
        remoteCommandTokens.forEach { (command, token) -> command.removeTarget(token) }
        remoteCommandTokens.clear()
        configured = false
        onPlay = null
        onPause = null
        onSeek = null
        onNext = null
        onPrevious = null
    }

    private fun registerAudioSessionNotifications() {
        notificationCenter.addObserverForName(
            name = platform.AVFAudio.AVAudioSessionInterruptionNotification,
            `object` = audioSession,
            queue = NSOperationQueue.mainQueue()) { notification ->
            val type = notification?.userInfo?.get(
                platform.AVFAudio.AVAudioSessionInterruptionTypeKey) as? NSNumber
            if (type?.unsignedLongValue == platform.AVFAudio.AVAudioSessionInterruptionTypeBegan) {
                onPause?.invoke()
            } else if (type?.unsignedLongValue == platform.AVFAudio.AVAudioSessionInterruptionTypeEnded) {
                activate()
                val options = notification?.userInfo?.get(
                    platform.AVFAudio.AVAudioSessionInterruptionOptionKey) as? NSNumber
                val shouldResume = options?.unsignedLongValue
                    ?.and(platform.AVFAudio.AVAudioSessionInterruptionOptionShouldResume)
                    ?.let { it != 0UL } == true
                if (shouldResume) onPlay?.invoke()
            }
        }?.let { notificationTokens += it }
    }

    private fun registerRemoteCommands() {
        fun register(command: MPRemoteCommand, handler: (platform.MediaPlayer.MPRemoteCommandEvent?) -> platform.MediaPlayer.MPRemoteCommandHandlerStatus) {
            command.addTargetWithHandler(handler)?.let {
                remoteCommandTokens += command to it
            }
        }

        register(remoteCommandCenter.playCommand) {
            onPlay?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
        register(remoteCommandCenter.pauseCommand) {
            onPause?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
        register(remoteCommandCenter.changePlaybackPositionCommand) { event ->
            val position = (event as? MPChangePlaybackPositionCommandEvent)?.positionTime
            if (position != null && position.isFinite() && position >= 0) {
                onSeek?.invoke(position)
                MPRemoteCommandHandlerStatusSuccess
            } else {
                MPRemoteCommandHandlerStatusCommandFailed
            }
        }
        register(remoteCommandCenter.nextTrackCommand) {
            onNext?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
        register(remoteCommandCenter.previousTrackCommand) {
            onPrevious?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
    }
}
