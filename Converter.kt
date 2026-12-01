package com.sesli.sticker

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File

object Converter {
    /** Ana thread'den çağır. Videoyu 512x512, H.264 + AAC, en fazla 10 sn MP4'e çevirir. */
    fun convert(ctx: Context, src: Uri, out: File, onDone: (String?) -> Unit) {
        val clip = MediaItem.ClippingConfiguration.Builder().setEndPositionMs(10_000).build()
        val item = MediaItem.Builder().setUri(src).setClippingConfiguration(clip).build()
        val effects = Effects(
            emptyList(),
            listOf(Presentation.createForWidthAndHeight(512, 512, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP))
        )
        val edited = EditedMediaItem.Builder(item).setEffects(effects).build()
        val encoder = DefaultEncoderFactory.Builder(ctx)
            .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(700_000).build())
            .build()
        Transformer.Builder(ctx)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(encoder)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) = onDone(null)
                override fun onError(composition: Composition, exportResult: ExportResult, e: ExportException) =
                    onDone(e.message ?: "bilinmeyen hata")
            })
            .build()
            .start(edited, out.absolutePath)
    }
}
