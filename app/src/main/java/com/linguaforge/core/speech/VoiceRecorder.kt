package com.linguaforge.core.speech

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.max

/**
 * Records the learner's own voice and plays it back.
 *
 * This exists so the comparison between his speech and the native audio is his own ears
 * rather than a score: no model, no network, no account. It also produces the WAV file
 * that the online pronunciation assessment uploads when a key is configured, so the two
 * features share one recording path.
 *
 * 16 kHz, 16-bit, mono PCM in a plain WAV container: what the short-audio REST endpoint
 * expects, and what MediaPlayer plays back without a codec.
 */
class VoiceRecorder(private val context: Context) {

    companion object {
        const val SAMPLE_RATE = 16000
        private const val MAX_SECONDS = 12
        private const val HEADER_BYTES = 44
    }

    private var record: AudioRecord? = null
    private var thread: Thread? = null
    private var player: MediaPlayer? = null
    private var track: AudioTrack? = null

    @Volatile
    private var recording = false

    var lastFile: File? = null
        private set

    val isRecording: Boolean get() = recording

    /** Starts recording. Returns false when the mic is busy or unavailable. */
    fun start(): Boolean {
        if (recording) return false
        stopPlayback()
        val bufferSize = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (bufferSize <= 0) return false
        val audioRecord = try {
            @Suppress("MissingPermission")
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                max(bufferSize * 2, 4096)
            )
        } catch (t: Throwable) {
            return false
        }
        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { audioRecord.release() }
            return false
        }
        val file = File(context.cacheDir, "self-" + System.nanoTime() + ".wav")
        return try {
            audioRecord.startRecording()
            record = audioRecord
            lastFile = file
            recording = true
            thread = Thread {
                writeLoop(audioRecord, file, bufferSize)
            }.also { it.isDaemon = true; it.start() }
            true
        } catch (t: Throwable) {
            runCatching { audioRecord.release() }
            record = null
            recording = false
            false
        }
    }

    private fun writeLoop(audioRecord: AudioRecord, file: File, bufferSize: Int) {
        val pcm = ByteArray(bufferSize)
        var written = 0
        var headerWritten = false
        try {
            RandomAccessFile(file, "rw").use { out ->
                out.write(ByteArray(HEADER_BYTES))
                headerWritten = true
                val limit = SAMPLE_RATE * 2 * MAX_SECONDS
                while (recording && written < limit) {
                    val read = audioRecord.read(pcm, 0, pcm.size)
                    if (read <= 0) continue
                    out.write(pcm, 0, read)
                    written += read
                }
                out.seek(0)
                out.write(wavHeader(written))
            }
        } catch (t: Throwable) {
            // A failed write leaves a short file; the UI treats it as "no recording".
        } finally {
            if (!headerWritten) runCatching { file.delete() }
            runCatching { audioRecord.stop() }
            runCatching { audioRecord.release() }
            if (record === audioRecord) record = null
        }
    }

    private fun wavHeader(dataBytes: Int): ByteArray {
        val out = ByteArray(HEADER_BYTES)
        fun putInt(offset: Int, value: Int) {
            out[offset] = (value and 0xFF).toByte()
            out[offset + 1] = ((value shr 8) and 0xFF).toByte()
            out[offset + 2] = ((value shr 16) and 0xFF).toByte()
            out[offset + 3] = ((value shr 24) and 0xFF).toByte()
        }
        fun putShort(offset: Int, value: Int) {
            out[offset] = (value and 0xFF).toByte()
            out[offset + 1] = ((value shr 8) and 0xFF).toByte()
        }
        "RIFF".toByteArray().copyInto(out, 0)
        putInt(4, 36 + dataBytes)
        "WAVE".toByteArray().copyInto(out, 8)
        "fmt ".toByteArray().copyInto(out, 12)
        putInt(16, 16)
        putShort(20, 1) // PCM
        putShort(22, 1) // mono
        putInt(24, SAMPLE_RATE)
        putInt(28, SAMPLE_RATE * 2)
        putShort(32, 2)
        putShort(34, 16)
        "data".toByteArray().copyInto(out, 36)
        putInt(40, dataBytes)
        return out
    }

    /** Stops recording and returns the finished WAV file, or null when nothing was captured. */
    fun stop(): File? {
        if (!recording) return lastFile?.takeIf { it.exists() && it.length() > HEADER_BYTES }
        recording = false
        runCatching { thread?.join(1500) }
        thread = null
        val file = lastFile
        return file?.takeIf { it.exists() && it.length() > HEADER_BYTES }
    }

    fun discard() {
        recording = false
        runCatching { thread?.join(800) }
        thread = null
        lastFile?.delete()
        lastFile = null
    }

    /** Plays [file] back, calling [onDone] when it finishes or fails. */
    fun play(file: File, onDone: () -> Unit = {}): Boolean {
        stopPlayback()
        return try {
            val mp = MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.prepare()
            player = mp
            mp.setOnCompletionListener {
                runCatching { it.release() }
                if (player === it) player = null
                onDone()
            }
            mp.start()
            true
        } catch (t: Throwable) {
            stopPlayback()
            onDone()
            false
        }
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        runCatching { track?.stop() }
        runCatching { track?.release() }
        track = null
    }

    fun release() {
        discard()
        stopPlayback()
    }
}
