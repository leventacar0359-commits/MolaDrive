package com.moladrive.auto.service

import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.*
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.moladrive.auto.model.ChannelRepository
import com.moladrive.auto.model.MediaChannel
import com.moladrive.auto.voice.VoiceAction
import com.moladrive.auto.voice.VoiceCommandProcessor

class MolaMediaService : MediaLibraryService() {

    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var player: ExoPlayer

    companion object {
        private const val ROOT_ID = "root_id"
    }

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        val mediaItems = ChannelRepository.channels.map { it.toMediaItem() }
        player.setMediaItems(mediaItems)
        player.prepare()

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, LibraryCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onDestroy() {
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        super.onDestroy()
    }

    private fun MediaChannel.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
            .build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(streamUrl))
            .setMediaMetadata(metadata)
            .build()
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val rootMetadata = MediaMetadata.Builder()
                .setTitle("MolaDrive")
                .setIsBrowsable(true)
                .setIsPlayable(false)
                .build()

            val rootItem = MediaItem.Builder()
                .setMediaId(ROOT_ID)
                .setMediaMetadata(rootMetadata)
                .build()

            return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val items = when (parentId) {
                ROOT_ID -> MediaChannel.Category.values().map { category ->
                    MediaItem.Builder()
                        .setMediaId(category.name)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(category.title)
                                .setIsBrowsable(true)
                                .setIsPlayable(false)
                                .build()
                        ).build()
                }
                else -> ChannelRepository.channels
                    .filter { it.category.name == parentId }
                    .map { it.toMediaItem() }
            }
            return Futures.immediateFuture(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val items = ChannelRepository.channels.map { it.toMediaItem() }
            return Futures.immediateFuture(
                MediaSession.MediaItemsWithStartPosition(items, 0, 0L)
            )
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val updatedItems = mediaItems.map { item ->
                val query = item.requestMetadata.searchQuery
                if (!query.isNullOrEmpty()) {
                    when (val action = VoiceCommandProcessor.parseCommand(query)) {
                        is VoiceAction.PlayChannel -> action.channel.toMediaItem()
                        else -> item
                    }
                } else {
                    ChannelRepository.channels.find { it.id == item.mediaId }?.toMediaItem() ?: item
                }
            }.toMutableList()

            return Futures.immediateFuture(updatedItems)
        }
    }
}
