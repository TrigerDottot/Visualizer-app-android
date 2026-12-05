package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

data class DecodedAudioTrack(
    val sourcePath: String,
    val pcmFile: File,
    val sampleRate: Int,
    val channels: Int,
    val totalFrames: Long,
    val durationSec: Double
)

data class AudioAnalysisFrame(
    val frequencies: IntArray,
    val waveform: FloatArray,
    val sampleRate: Int,
    val fftSize: Int
)

class AudioEngine(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private var playbackJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile
    var currentVolume: Float = 1f
        private set

    @Volatile
    var currentTrack: DecodedAudioTrack? = null
        private set

    @Volatile
    var isPlaying: Boolean = false
        private set

    fun updateVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
    }

    suspend fun loadAudio(sourcePath: String): DecodedAudioTrack = withContext(Dispatchers.IO) {
        stopPlayback()
        val file = File(sourcePath)
        require(file.exists()) { "El archivo de audio no existe." }

        val pcmOut = File(context.cacheDir, "decoded_${file.name.hashCode()}_${file.length()}.pcm")
        val decoded = decodeToPcmFile(sourcePath, pcmOut)
        currentTrack = decoded
        decoded
    }

    private fun decodeToPcmFile(sourcePath: String, pcmOut: File): DecodedAudioTrack {
        val extractor = MediaExtractor()
        extractor.setDataSource(sourcePath)
        var trackIndex = -1
        var inputFormat: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith("audio/")) {
                trackIndex = i
                inputFormat = fmt
                break
            }
        }
        require(trackIndex >= 0 && inputFormat != null) { "No se encontró una pista de audio compatible." }
        extractor.selectTrack(trackIndex)

        val mime = inputFormat.getString(MediaFormat.KEY_MIME)!!
        var sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
            inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        } else 44100
        var channels = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
            inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        } else 2
        var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(inputFormat, null, null, 0)
        codec.start()

        var totalBytesWritten = 0L
        val bufferInfo = MediaCodec.BufferInfo()
        var sawInputEos = false
        var sawOutputEos = false

        BufferedOutputStream(FileOutputStream(pcmOut), 65536).use { out ->
            val shortScratch = ByteArray(16384)
            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            if (pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                                val floatCount = bufferInfo.size / 4
                                val fb = outBuf.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                                var pos = 0
                                while (pos < floatCount) {
                                    val chunk = minOf(floatCount - pos, shortScratch.size / 2)
                                    for (i in 0 until chunk) {
                                        val s = (fb.get().coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                                        shortScratch[i * 2] = (s.toInt() and 0xFF).toByte()
                                        shortScratch[i * 2 + 1] = ((s.toInt() ushr 8) and 0xFF).toByte()
                                    }
                                    out.write(shortScratch, 0, chunk * 2)
                                    totalBytesWritten += chunk * 2L
                                    pos += chunk
                                }
                            } else {
                                var remaining = bufferInfo.size
                                while (remaining > 0) {
                                    val chunk = minOf(remaining, shortScratch.size)
                                    outBuf.get(shortScratch, 0, chunk)
                                    out.write(shortScratch, 0, chunk)
                                    totalBytesWritten += chunk.toLong()
                                    remaining -= chunk
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                }
            }
        }

        codec.stop()
        codec.release()
        extractor.release()

        val safeChannels = channels.coerceAtLeast(1)
        val totalFrames = totalBytesWritten / (2L * safeChannels)
        val durationSec = totalFrames.toDouble() / sampleRate.toDouble()
        return DecodedAudioTrack(
            sourcePath = sourcePath,
            pcmFile = pcmOut,
            sampleRate = sampleRate,
            channels = safeChannels,
            totalFrames = totalFrames,
            durationSec = durationSec
        )
    }

    fun readAnalysisFrame(timeSec: Double, fftSize: Int = 512): AudioAnalysisFrame? {
        val track = currentTrack ?: return null
        if (!track.pcmFile.exists() || track.totalFrames <= 0) return null
        val waveform = FloatArray(fftSize)
        val frameOffset = (timeSec * track.sampleRate).toLong().coerceIn(0L, track.totalFrames)
        val startFrame = (frameOffset - fftSize).coerceAtLeast(0L)
        val framesToRead = (frameOffset - startFrame).toInt().coerceIn(0, fftSize)

        if (framesToRead > 0) {
            val bytesPerFrame = track.channels * 2
            val byteBuf = ByteArray(framesToRead * bytesPerFrame)
            runCatching {
                RandomAccessFile(track.pcmFile, "r").use { raf ->
                    raf.seek(startFrame * bytesPerFrame)
                    raf.readFully(byteBuf)
                }
                val bb = ByteBuffer.wrap(byteBuf).order(ByteOrder.LITTLE_ENDIAN)
                val pad = fftSize - framesToRead
                for (f in 0 until framesToRead) {
                    var sum = 0f
                    for (c in 0 until track.channels) {
                        sum += bb.short / 32768f
                    }
                    waveform[pad + f] = (sum / track.channels).coerceIn(-1f, 1f)
                }
            }
        }

        val frequencies = FftAnalyzer.computeFrequencies(waveform)
        return AudioAnalysisFrame(
            frequencies = frequencies,
            waveform = waveform,
            sampleRate = track.sampleRate,
            fftSize = fftSize
        )
    }

    suspend fun startPlayback(
        startSec: Double,
        endSec: Double,
        rangeStartSec: Double,
        rangeEndSec: Double,
        fadeInSec: Double,
        fadeOutSec: Double,
        onPositionChanged: (Double) -> Unit,
        onCompleted: () -> Unit
    ) {
        stopPlayback()
        val track = currentTrack ?: return
        if (!track.pcmFile.exists()) return

        val channelConfig = if (track.channels == 1) {
            AudioFormat.CHANNEL_OUT_MONO
        } else {
            AudioFormat.CHANNEL_OUT_STEREO
        }
        val outChannels = if (track.channels == 1) 1 else 2
        val minBufSize = AudioTrack.getMinBufferSize(
            track.sampleRate,
            channelConfig,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(8192)

        val player = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(track.sampleRate)
                    .setChannelMask(channelConfig)
                    .build()
            )
            .setBufferSizeInBytes(minBufSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = player
        isPlaying = true

        playbackJob = scope.launch {
            try {
                player.play()
                val startFrame = (startSec * track.sampleRate).toLong().coerceIn(0L, track.totalFrames)
                val endFrame = (endSec * track.sampleRate).toLong().coerceIn(startFrame, track.totalFrames)
                val bytesPerSourceFrame = track.channels * 2
                val chunkFrames = 1024
                val readBuffer = ByteArray(chunkFrames * bytesPerSourceFrame)
                val outBuffer = ByteArray(chunkFrames * outChannels * 2)
                var currentFrame = startFrame

                RandomAccessFile(track.pcmFile, "r").use { raf ->
                    raf.seek(currentFrame * bytesPerSourceFrame)
                    while (isActive && currentFrame < endFrame) {
                        val toRead = minOf(chunkFrames.toLong(), endFrame - currentFrame).toInt()
                        val bytesToRead = toRead * bytesPerSourceFrame
                        val actuallyRead = raf.read(readBuffer, 0, bytesToRead)
                        if (actuallyRead <= 0) break

                        val framesRead = actuallyRead / bytesPerSourceFrame
                        val inBb = ByteBuffer.wrap(readBuffer, 0, framesRead * bytesPerSourceFrame)
                            .order(ByteOrder.LITTLE_ENDIAN)
                        val outBb = ByteBuffer.wrap(outBuffer, 0, framesRead * outChannels * 2)
                            .order(ByteOrder.LITTLE_ENDIAN)

                        for (i in 0 until framesRead) {
                            val frameTime = (currentFrame + i).toDouble() / track.sampleRate
                            val fadeGain = computeFadeGain(
                                timeSec = frameTime,
                                rangeStart = rangeStartSec,
                                rangeEnd = rangeEndSec,
                                fadeIn = fadeInSec,
                                fadeOut = fadeOutSec
                            )
                            val totalGain = (currentVolume * fadeGain).coerceIn(0f, 1f)
                            if (outChannels == 1) {
                                val s = (inBb.short * totalGain).roundToInt().coerceIn(-32768, 32767).toShort()
                                outBb.putShort(s)
                            } else {
                                val left = inBb.short
                                val right = if (track.channels >= 2) inBb.short else left
                                for (c in 2 until track.channels) {
                                    inBb.short
                                }
                                outBb.putShort((left * totalGain).roundToInt().coerceIn(-32768, 32767).toShort())
                                outBb.putShort((right * totalGain).roundToInt().coerceIn(-32768, 32767).toShort())
                            }
                        }

                        player.write(outBuffer, 0, framesRead * outChannels * 2)
                        currentFrame += framesRead
                        onPositionChanged(currentFrame.toDouble() / track.sampleRate)
                    }
                }
                if (isActive) {
                    onCompleted()
                }
            } finally {
                isPlaying = false
                runCatching {
                    player.pause()
                    player.flush()
                    player.release()
                }
                if (audioTrack === player) {
                    audioTrack = null
                }
            }
        }
    }

    suspend fun stopPlayback() {
        isPlaying = false
        val job = playbackJob
        playbackJob = null
        if (job != null) {
            runCatching {
                audioTrack?.pause()
                audioTrack?.flush()
            }
            job.cancelAndJoin()
        }
        runCatching { audioTrack?.release() }
        audioTrack = null
    }

    fun release() {
        isPlaying = false
        playbackJob?.cancel()
        runCatching { audioTrack?.release() }
        audioTrack = null
    }

    companion object {
        fun computeFadeGain(
            timeSec: Double,
            rangeStart: Double,
            rangeEnd: Double,
            fadeIn: Double,
            fadeOut: Double
        ): Float {
            var gain = 1.0
            if (fadeIn > 0.0) {
                val elapsed = (timeSec - rangeStart).coerceAtLeast(0.0)
                if (elapsed < fadeIn) {
                    gain *= (elapsed / fadeIn).coerceIn(0.0, 1.0)
                }
            }
            if (fadeOut > 0.0) {
                val remaining = (rangeEnd - timeSec).coerceAtLeast(0.0)
                if (remaining < fadeOut) {
                    gain *= (remaining / fadeOut).coerceIn(0.0, 1.0)
                }
            }
            return gain.toFloat()
        }
    }
}
