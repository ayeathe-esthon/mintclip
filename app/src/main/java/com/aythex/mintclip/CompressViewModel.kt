package com.aythex.mintclip

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.FrameDropEffect
import androidx.media3.transformer.Effects
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CompressedClip(
    val path: String,
    val sizeBytes: Long,
    val resolutionHeight: Int,
    val videoBitrateBps: Int?,
    val frameRateCapFps: Int?
)

class CompressViewModel(application: Application) : AndroidViewModel(application) {
    var selectedUri by mutableStateOf<Uri?>(null)
        private set
    var selectedFileName by mutableStateOf<String?>(null)
        private set
    var inputSizeBytes by mutableStateOf<Long?>(null)
        private set
    var qualityHeight by mutableStateOf(720)
        private set
    var videoBitrateBps by mutableStateOf<Int?>(null)
        private set
    var frameRateCapFps by mutableStateOf<Int?>(null)
        private set
    var splitIntoClips by mutableStateOf(true)
        private set
    var maxClipLengthSeconds by mutableStateOf(90)
        private set
    var isCompressing by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var currentClipNumber by mutableStateOf(0)
        private set
    var totalClips by mutableStateOf(0)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var outputClips by mutableStateOf<List<CompressedClip>>(emptyList())
        private set

    private var videoDurationMs: Long? = null
    val selectedDurationSeconds: Long?
        get() = videoDurationMs?.div(1_000L)

    private var transformer: Transformer? = null
    private var progressJob: Job? = null
    private var outputFile: File? = null
    private var clipRanges: List<ClipRange> = emptyList()
    private var currentClipIndex = 0

    private data class ClipRange(val startMs: Long, val endMs: Long)

    fun selectVideo(uri: Uri?) {
        if (uri == null) return
        selectedUri = uri
        selectedFileName = "Selected video"
        inputSizeBytes = null
        outputClips = emptyList()
        videoDurationMs = null
        errorMessage = null

        try {
            val resolver = getApplication<Application>().contentResolver
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        selectedFileName = if (nameIndex >= 0) cursor.getString(nameIndex) else "Selected video"
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        inputSizeBytes = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                            cursor.getLong(sizeIndex)
                        } else {
                            null
                        }
                    }
                }
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(getApplication<Application>(), uri)
                videoDurationMs = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
            } finally {
                retriever.release()
            }
        } catch (exception: Exception) {
            errorMessage = "Could not read video details: ${exception.message ?: "unknown error"}"
            selectedFileName = "Selected video"
            inputSizeBytes = null
        }
    }

    fun updateQualityHeight(height: Int) {
        if (height in listOf(480, 540, 720, 1080)) {
            qualityHeight = height
        }
    }

    fun updateVideoBitrateBps(bitrateBps: Int?) {
        if (!isCompressing && (bitrateBps == null || bitrateBps in listOf(
                1_000_000,
                2_000_000,
                4_000_000,
                8_000_000
            ))
        ) {
            videoBitrateBps = bitrateBps
        }
    }

    fun updateFrameRateCapFps(frameRateCapFps: Int?) {
        if (!isCompressing && (frameRateCapFps == null || frameRateCapFps == 30)) {
            this.frameRateCapFps = frameRateCapFps
        }
    }

    fun updateSplitIntoClips(enabled: Boolean) {
        if (!isCompressing) splitIntoClips = enabled
    }

    fun updateMaxClipLengthSeconds(seconds: Int) {
        if (!isCompressing && seconds in listOf(30, 60, 90)) {
            maxClipLengthSeconds = seconds
        }
    }

    fun compress() {
        val uri = selectedUri
        if (uri == null) {
            errorMessage = "Please select a video first."
            return
        }
        if (isCompressing) return

        errorMessage = null
        outputClips = emptyList()
        progress = 0f
        currentClipIndex = 0
        clipRanges = try {
            createClipRanges()
        } catch (exception: IllegalStateException) {
            errorMessage = exception.message
            return
        }
        totalClips = clipRanges.size
        currentClipNumber = 1
        isCompressing = true

        startCurrentClip(uri)
    }

    private fun createClipRanges(): List<ClipRange> {
        if (!splitIntoClips) return listOf(ClipRange(0L, videoDurationMs ?: Long.MAX_VALUE))
        val duration = videoDurationMs
            ?: throw IllegalStateException("Could not determine video duration for splitting.")
        if (duration <= 0L) throw IllegalStateException("The selected video has no valid duration.")

        val clipLengthMs = maxClipLengthSeconds * 1_000L
        return buildList {
            var startMs = 0L
            while (startMs < duration) {
                val endMs = minOf(startMs + clipLengthMs, duration)
                add(ClipRange(startMs, endMs))
                startMs = endMs
            }
        }
    }

    private fun startCurrentClip(uri: Uri) {
        val range = clipRanges[currentClipIndex]
        val destination = File(
            getApplication<Application>().cacheDir,
            "clip_${currentClipIndex + 1}.mp4"
        )
        outputFile = destination
        try {
            destination.delete()
            val outputHeight = qualityHeight
            val requestedVideoBitrateBps = videoBitrateBps
            val outputFrameRateCapFps = frameRateCapFps
            val mediaItem = if (splitIntoClips) {
                MediaItem.Builder()
                    .setUri(uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(range.startMs)
                            .setEndPositionMs(range.endMs)
                            .build()
                    )
                    .build()
            } else {
                MediaItem.fromUri(uri)
            }
            val videoEffects: List<Effect> = buildList {
                add(Presentation.createForHeight(outputHeight))
                outputFrameRateCapFps?.let { frameRate ->
                    add(FrameDropEffect.createDefaultFrameDropEffect(frameRate.toFloat()))
                }
            }
            val editedMediaItem = EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()
            val application = getApplication<Application>()
            val encoderFactoryBuilder = DefaultEncoderFactory.Builder(application)
            requestedVideoBitrateBps?.let { bitrateBps ->
                encoderFactoryBuilder.setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(bitrateBps)
                        .build()
                )
            }
            val currentTransformer = Transformer.Builder(application)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(encoderFactoryBuilder.build())
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, result: ExportResult) {
                        progressJob?.cancel()
                        progressJob = null
                        transformer = null
                        outputClips = outputClips + CompressedClip(
                            destination.absolutePath,
                            destination.length(),
                            outputHeight,
                            requestedVideoBitrateBps,
                            outputFrameRateCapFps
                        )
                        progress = overallProgress(currentClipIndex, 1f)
                        currentClipIndex++
                        if (currentClipIndex < totalClips) {
                            currentClipNumber = currentClipIndex + 1
                            startCurrentClip(uri)
                        } else {
                            progress = 1f
                            isCompressing = false
                            outputFile = null
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        result: ExportResult,
                        exception: ExportException
                    ) {
                        failCompression(exception)
                    }
                })
                .build()
            transformer = currentTransformer
            currentTransformer.start(editedMediaItem, destination.absolutePath)
            startProgressUpdates(currentTransformer, currentClipIndex)
        } catch (exception: Exception) {
            failCompression(exception)
        }
    }

    private fun startProgressUpdates(currentTransformer: Transformer, clipIndex: Int) {
        val progressHolder = ProgressHolder()
        progressJob = viewModelScope.launch {
            while (isActive && isCompressing) {
                if (currentTransformer.getProgress(progressHolder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    progress = overallProgress(clipIndex, progressHolder.progress / 100f)
                }
                delay(500)
            }
        }
    }

    private fun overallProgress(clipIndex: Int, clipProgress: Float): Float {
        if (!splitIntoClips) return clipProgress
        val duration = videoDurationMs ?: return 0f
        val range = clipRanges[clipIndex]
        val clipPositionMs = range.startMs.toDouble() +
            (range.endMs - range.startMs).toDouble() * clipProgress
        return (clipPositionMs / duration).toFloat().coerceIn(0f, 1f)
    }

    private fun failCompression(exception: Throwable) {
        progressJob?.cancel()
        progressJob = null
        transformer = null
        outputFile?.delete()
        outputFile = null
        outputClips.forEach { File(it.path).delete() }
        outputClips = emptyList()
        isCompressing = false
        val details = generateSequence(exception) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
        errorMessage = if (details.contains("no space", ignoreCase = true) ||
            details.contains("enospc", ignoreCase = true) ||
            details.contains("not enough space", ignoreCase = true)
        ) {
            "Not enough storage space to compress the video."
        } else {
            "Compression failed: ${exception.message ?: "Media3 could not export this video."}"
        }
    }

    override fun onCleared() {
        progressJob?.cancel()
        transformer?.cancel()
        super.onCleared()
    }
}
