package com.example.service

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

private const val TAG = "AudioRecorderHelper"

class AudioRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    fun startRecording(): File? {
        stopRecording()
        return try {
            val outFile = File(context.cacheDir, "voice_kauri_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64_000)
                setAudioSamplingRate(16_000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            currentFile = outFile
            outFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start audio recording", e)
            releaseSafely()
            null
        }
    }

    fun stopRecording(): File? {
        val file = currentFile
        val mr = recorder
        recorder = null
        currentFile = null
        if (mr != null) {
            try {
                mr.stop()
            } catch (e: Exception) {
                Log.w(TAG, "Stop recording exception (possibly too short)", e)
                file?.delete()
                mr.release()
                return null
            }
            try {
                mr.release()
            } catch (_: Exception) {
            }
        }
        return file?.takeIf { it.exists() && it.length() > 200L }
    }

    fun getMaxAmplitude(): Int {
        return try {
            recorder?.maxAmplitude ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun releaseSafely() {
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        currentFile = null
    }
}
