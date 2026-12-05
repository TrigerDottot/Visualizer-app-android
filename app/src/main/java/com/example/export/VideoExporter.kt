package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.example.audio.AudioEngine
import com.example.model.AspectRatio
import com.example.model.ProjectState
import com.example.model.QualityPreset
import com.example.render.CompositionRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.roundToInt

object VideoExporter {
    fun resolveExportDimensions(aspectRatio: AspectRatio, quality: QualityPreset): Pair<Int, Int> {
        val shortSide = quality.exportShortSide()
        val rawW: Int
        val rawH: Int
        when (aspectRatio) {
            AspectRatio.RATIO_16_9 -> {
                rawH = shortSide
                rawW = (shortSide * 16f / 9f).roundToInt()
            }
            AspectRatio.RATIO_4_3 -> {
                rawH = shortSide
                rawW = (shortSide * 4f / 3f).roundToInt()
            }
            AspectRatio.RATIO_1_1 -> {
                rawW = shortSide
                rawH = shortSide
            }
        }
        // Align to 16px boundaries for hardware/software H.264 encoder compatibility
        val alignedW = max(320, (rawW / 16) * 16)
        val alignedH = max(320, (rawH / 16) * 16)
        return alignedW to alignedH
    }

    suspend fun exportToMp4Uri(
        context: Context,
        destinationUri: Uri,
        project: ProjectState,
        audioEngine: AudioEngine,
        onProgress: (Float, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val track = audioEngine.currentTrack
            ?: error("Carga un audio válido antes de exportar.")
        val startSec = project.audio.start.coerceAtLeast(0.0)
        val endSec = (if (project.audio.end > startSec) project.audio.end else track.durationSec)
            .coerceAtMost(track.durationSec)
        val durationSec = endSec - startSec
        require(durationSec > 0.05) { "El rango de audio seleccionado es demasiado corto." }

        val (width, height) = resolveExportDimensions(project.aspectRatio, project.quality)
        val fps = project.fps.value
        val totalFrames = max(1, (durationSec * fps).roundToInt())

        val tempMp4 = File(context.cacheDir, "export_${System.currentTimeMillis()}.mp4")
        val renderer = CompositionRenderer(context)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pixels = IntArray(width * height)

        var videoEncoder: MediaCodec? = null
        var audioEncoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, project.quality.exportBitrate())
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            videoEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            val audioSampleRate = track.sampleRate
            val audioChannels = track.channels.coerceIn(1, 2)
            val audioFormat = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                audioSampleRate,
                audioChannels
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            muxer = MediaMuxer(tempMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val vInfo = MediaCodec.BufferInfo()
            val aInfo = MediaCodec.BufferInfo()
            var videoTrackIdx = -1
            var audioTrackIdx = -1

            // First encode all video frames into a holding loop, starting muxer once both tracks report format
            var videoEos = false
            var audioEos = false
            var frameIdx = 0

            val startAudioFrame = (startSec * audioSampleRate).toLong().coerceIn(0L, track.totalFrames)
            val endAudioFrame = (endSec * audioSampleRate).toLong().coerceIn(startAudioFrame, track.totalFrames)
            var currentAudioFrame = startAudioFrame
            val bytesPerSourceFrame = track.channels * 2
            val audioChunkFrames = 1024
            val pcmReadBuf = ByteArray(audioChunkFrames * bytesPerSourceFrame)
            val audioOutBuf = ByteArray(audioChunkFrames * audioChannels * 2)

            RandomAccessFile(track.pcmFile, "r").use { pcmRaf ->
                pcmRaf.seek(startAudioFrame * bytesPerSourceFrame)

                while (!videoEos || !audioEos) {
                    coroutineContext.ensureActive()

                    // Feed Video
                    if (frameIdx <= totalFrames) {
                        val inIdx = videoEncoder.dequeueInputBuffer(5_000)
                        if (inIdx >= 0) {
                            if (frameIdx == totalFrames) {
                                videoEncoder.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    frameIdx * 1_000_000L / fps,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                frameIdx++
                            } else {
                                val timeSec = startSec + frameIdx.toDouble() / fps
                                val analysis = audioEngine.readAnalysisFrame(timeSec)
                                renderer.renderComposition(
                                    canvas = canvas,
                                    project = project,
                                    timeMs = timeSec * 1000.0,
                                    width = width,
                                    height = height,
                                    frequencies = analysis?.frequencies,
                                    sampleRate = analysis?.sampleRate ?: audioSampleRate,
                                    fftSize = analysis?.fftSize ?: 512,
                                    waveform = analysis?.waveform
                                )
                                bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                                val inputImage = videoEncoder.getInputImage(inIdx)
                                if (inputImage != null) {
                                    fillYuv420Image(inputImage, pixels, width, height)
                                    inputImage.close()
                                    val buf = videoEncoder.getInputBuffer(inIdx)
                                    val size = buf?.capacity() ?: (width * height * 3 / 2)
                                    val ptsUs = frameIdx * 1_000_000L / fps
                                    videoEncoder.queueInputBuffer(inIdx, 0, size, ptsUs, 0)
                                } else {
                                    val buf = videoEncoder.getInputBuffer(inIdx)!!
                                    val yuvBytes = argbToNv12(pixels, width, height)
                                    buf.clear()
                                    buf.put(yuvBytes, 0, minOf(yuvBytes.size, buf.remaining()))
                                    val ptsUs = frameIdx * 1_000_000L / fps
                                    videoEncoder.queueInputBuffer(inIdx, 0, minOf(yuvBytes.size, buf.capacity()), ptsUs, 0)
                                }

                                frameIdx++
                                val progress = (frameIdx.toFloat() / totalFrames).coerceIn(0f, 0.96f)
                                onProgress(
                                    progress,
                                    "Exportando video... ${(progress * 100).roundToInt()}% (${formatTime(timeSec - startSec)} / ${formatTime(durationSec)})"
                                )
                            }
                        }
                    }

                    // Feed Audio
                    if (currentAudioFrame <= endAudioFrame) {
                        val aInIdx = audioEncoder.dequeueInputBuffer(5_000)
                        if (aInIdx >= 0) {
                            if (currentAudioFrame >= endAudioFrame) {
                                val ptsUs = ((currentAudioFrame - startAudioFrame) * 1_000_000L) / audioSampleRate
                                audioEncoder.queueInputBuffer(aInIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                currentAudioFrame = endAudioFrame + 1
                            } else {
                                val toRead = minOf(audioChunkFrames.toLong(), endAudioFrame - currentAudioFrame).toInt()
                                val bytesRead = pcmRaf.read(pcmReadBuf, 0, toRead * bytesPerSourceFrame)
                                if (bytesRead <= 0) {
                                    val ptsUs = ((currentAudioFrame - startAudioFrame) * 1_000_000L) / audioSampleRate
                                    audioEncoder.queueInputBuffer(aInIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    currentAudioFrame = endAudioFrame + 1
                                } else {
                                    val framesRead = bytesRead / bytesPerSourceFrame
                                    val inBb = ByteBuffer.wrap(pcmReadBuf, 0, framesRead * bytesPerSourceFrame)
                                        .order(ByteOrder.LITTLE_ENDIAN)
                                    val outBb = ByteBuffer.wrap(audioOutBuf, 0, framesRead * audioChannels * 2)
                                        .order(ByteOrder.LITTLE_ENDIAN)

                                    for (i in 0 until framesRead) {
                                        val frameTime = (currentAudioFrame + i).toDouble() / audioSampleRate
                                        val fadeGain = AudioEngine.computeFadeGain(
                                            timeSec = frameTime,
                                            rangeStart = startSec,
                                            rangeEnd = endSec,
                                            fadeIn = project.audio.fadeIn,
                                            fadeOut = project.audio.fadeOut
                                        )
                                        val gain = (project.audio.volume * fadeGain).coerceIn(0f, 1f)
                                        if (audioChannels == 1) {
                                            val s = (inBb.short * gain).roundToInt().coerceIn(-32768, 32767).toShort()
                                            outBb.putShort(s)
                                        } else {
                                            val left = inBb.short
                                            val right = if (track.channels >= 2) inBb.short else left
                                            for (c in 2 until track.channels) inBb.short
                                            outBb.putShort((left * gain).roundToInt().coerceIn(-32768, 32767).toShort())
                                            outBb.putShort((right * gain).roundToInt().coerceIn(-32768, 32767).toShort())
                                        }
                                    }

                                    val aBuf = audioEncoder.getInputBuffer(aInIdx)!!
                                    aBuf.clear()
                                    val byteCount = framesRead * audioChannels * 2
                                    aBuf.put(audioOutBuf, 0, byteCount)
                                    val ptsUs = ((currentAudioFrame - startAudioFrame) * 1_000_000L) / audioSampleRate
                                    audioEncoder.queueInputBuffer(aInIdx, 0, byteCount, ptsUs, 0)
                                    currentAudioFrame += framesRead
                                }
                            }
                        }
                    }

                    // Drain Video
                    while (!videoEos) {
                        val vOutIdx = videoEncoder.dequeueOutputBuffer(vInfo, 0)
                        when {
                            vOutIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                if (videoTrackIdx == -1) {
                                    videoTrackIdx = muxer.addTrack(videoEncoder.outputFormat)
                                    if (videoTrackIdx >= 0 && audioTrackIdx >= 0 && !muxerStarted) {
                                        muxer.start()
                                        muxerStarted = true
                                    }
                                }
                            }
                            vOutIdx >= 0 -> {
                                val outBuf = videoEncoder.getOutputBuffer(vOutIdx)
                                if (outBuf != null && (vInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && vInfo.size > 0 && muxerStarted) {
                                    outBuf.position(vInfo.offset)
                                    outBuf.limit(vInfo.offset + vInfo.size)
                                    muxer.writeSampleData(videoTrackIdx, outBuf, vInfo)
                                }
                                videoEncoder.releaseOutputBuffer(vOutIdx, false)
                                if ((vInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    videoEos = true
                                }
                                if (!muxerStarted && audioTrackIdx == -1) break
                            }
                            else -> break
                        }
                    }

                    // Drain Audio
                    while (!audioEos) {
                        val aOutIdx = audioEncoder.dequeueOutputBuffer(aInfo, 0)
                        when {
                            aOutIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                if (audioTrackIdx == -1) {
                                    audioTrackIdx = muxer.addTrack(audioEncoder.outputFormat)
                                    if (videoTrackIdx >= 0 && audioTrackIdx >= 0 && !muxerStarted) {
                                        muxer.start()
                                        muxerStarted = true
                                    }
                                }
                            }
                            aOutIdx >= 0 -> {
                                val outBuf = audioEncoder.getOutputBuffer(aOutIdx)
                                if (outBuf != null && (aInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && aInfo.size > 0 && muxerStarted) {
                                    outBuf.position(aInfo.offset)
                                    outBuf.limit(aInfo.offset + aInfo.size)
                                    muxer.writeSampleData(audioTrackIdx, outBuf, aInfo)
                                }
                                audioEncoder.releaseOutputBuffer(aOutIdx, false)
                                if ((aInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    audioEos = true
                                }
                                if (!muxerStarted && videoTrackIdx == -1) break
                            }
                            else -> break
                        }
                    }
                }
            }

            if (muxerStarted) {
                muxer.stop()
                muxerStarted = false
            }
            muxer.release()
            muxer = null

            onProgress(0.98f, "Guardando archivo MP4...")
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                FileInputStream(tempMp4).use { input ->
                    input.copyTo(out)
                }
            } ?: error("No se pudo escribir el archivo MP4 de destino.")
            onProgress(1f, "Video MP4 exportado correctamente.")
        } catch (t: Throwable) {
            tempMp4.delete()
            throw t
        } finally {
            renderer.clearCaches()
            bitmap.recycle()
            runCatching { videoEncoder?.stop() }
            runCatching { videoEncoder?.release() }
            runCatching { audioEncoder?.stop() }
            runCatching { audioEncoder?.release() }
            if (muxer != null) {
                if (muxerStarted) runCatching { muxer.stop() }
                runCatching { muxer.release() }
            }
            tempMp4.delete()
        }
    }

    private fun fillYuv420Image(image: Image, argb: IntArray, width: Int, height: Int) {
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixelStride = yPlane.pixelStride
        val uRowStride = uPlane.rowStride
        val uPixelStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixelStride = vPlane.pixelStride

        for (j in 0 until height) {
            val yRowOffset = j * yRowStride
            val uvRowOffsetU = (j / 2) * uRowStride
            val uvRowOffsetV = (j / 2) * vRowStride
            for (i in 0 until width) {
                val px = argb[j * width + i]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yBuf.put(yRowOffset + i * yPixelStride, y.coerceIn(0, 255).toByte())

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    val uvCol = i / 2
                    uBuf.put(uvRowOffsetU + uvCol * uPixelStride, u.coerceIn(0, 255).toByte())
                    vBuf.put(uvRowOffsetV + uvCol * vPixelStride, v.coerceIn(0, 255).toByte())
                }
            }
        }
    }

    private fun argbToNv12(argb: IntArray, width: Int, height: Int): ByteArray {
        val frameSize = width * height
        val nv12 = ByteArray(frameSize + frameSize / 2)
        var yIndex = 0
        var uvIndex = frameSize
        for (j in 0 until height) {
            for (i in 0 until width) {
                val px = argb[j * width + i]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                nv12[yIndex++] = y.coerceIn(0, 255).toByte()
                if ((j and 1) == 0 && (i and 1) == 0 && uvIndex + 1 < nv12.size) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    nv12[uvIndex++] = u.coerceIn(0, 255).toByte()
                    nv12[uvIndex++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
        return nv12
    }

    private fun formatTime(seconds: Double): String {
        val total = seconds.coerceAtLeast(0.0).toInt()
        val m = total / 60
        val s = total % 60
        return "%02d:%02d".format(m, s)
    }
}
