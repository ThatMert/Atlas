package com.jarvis.data

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import ai.picovoice.porcupine.Porcupine
import ai.picovoice.porcupine.PorcupineException
import com.jarvis.core.Constants
import kotlinx.coroutines.*
import java.io.File
import java.io.FileOutputStream

/**
 * Porcupine kullanarak wake word algılama yöneticisi
 * Düşük CPU kullanımı için optimize edilmiş
 */
class WakeWordManager(
    private val context: Context,
    private val accessKey: String,
    private val modelPath: String = Constants.WAKE_WORD_MODEL_PATH
) {
    
    private var porcupine: Porcupine? = null
    private var audioRecord: AudioRecord? = null
    private var isListening = false
    private var listeningJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    interface WakeWordCallback {
        fun onWakeWordDetected()
    }
    
    private var callback: WakeWordCallback? = null
    
    /**
     * Wake word dinlemeyi başlat
     */
    fun startListening(callback: WakeWordCallback) {
        if (isListening) {
            Log.w(TAG, "Wake word dinleme zaten aktif")
            return
        }
        
        this.callback = callback
        
        try {
            initializePorcupine()
            initializeAudioRecord()
            
            isListening = true
            listeningJob = scope.launch {
                listenForWakeWord()
            }
            
            Log.d(TAG, "Wake word dinleme başlatıldı")
        } catch (e: Exception) {
            Log.e(TAG, "Wake word başlatma hatası", e)
            cleanup()
            throw e
        }
    }
    
    /**
     * Wake word dinlemeyi durdur
     */
    fun stopListening() {
        if (!isListening) return
        
        isListening = false
        listeningJob?.cancel()
        listeningJob = null
        callback = null
        
        cleanup()
        Log.d(TAG, "Wake word dinleme durduruldu")
    }
    
    /**
     * Porcupine'ı başlat ve modeli yükle
     */
    private fun initializePorcupine() {
        try {
            // Model dosyasını assets'ten internal storage'a kopyala
            val modelFile = copyAssetToInternalStorage(modelPath)
            
            porcupine = Porcupine.Builder()
                .setAccessKey(accessKey)
                .setKeywordPath(modelFile.absolutePath)
                .build()
                
            Log.d(TAG, "Porcupine başlatıldı: ${modelFile.absolutePath}")
        } catch (e: PorcupineException) {
            Log.e(TAG, "Porcupine başlatma hatası", e)
            throw RuntimeException("Porcupine başlatılamadı: ${e.message}", e)
        }
    }
    
    /**
     * AudioRecord'u başlat
     */
    private fun initializeAudioRecord() {
        val sampleRate = porcupine?.sampleRate ?: Constants.AUDIO_SAMPLE_RATE
        val bufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ) * 2
        
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )
        
        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            throw RuntimeException("AudioRecord başlatılamadı")
        }
        
        audioRecord?.startRecording()
        Log.d(TAG, "AudioRecord başlatıldı: sampleRate=$sampleRate, bufferSize=$bufferSize")
    }
    
    /**
     * Wake word dinleme döngüsü
     */
    private suspend fun listenForWakeWord() {
        val porcupineInstance = porcupine ?: return
        val audioRecordInstance = audioRecord ?: return
        val frameLength = porcupineInstance.frameLength
        val buffer = ShortArray(frameLength)
        
        while (isListening && isActive) {
            try {
                val samplesRead = audioRecordInstance.read(buffer, 0, frameLength)
                
                if (samplesRead == frameLength) {
                    val keywordIndex = porcupineInstance.process(buffer)
                    
                    if (keywordIndex >= 0) {
                        Log.d(TAG, "Wake word algılandı!")
                        callback?.onWakeWordDetected()
                    }
                } else if (samplesRead < 0) {
                    Log.e(TAG, "AudioRecord okuma hatası: $samplesRead")
                    break
                }
            } catch (e: Exception) {
                Log.e(TAG, "Wake word dinleme hatası", e)
                break
            }
        }
    }
    
    /**
     * Assets'ten dosyayı internal storage'a kopyala
     */
    private fun copyAssetToInternalStorage(assetPath: String): File {
        val fileName = File(assetPath).name
        val internalFile = File(context.filesDir, fileName)
        
        if (internalFile.exists()) {
            return internalFile
        }
        
        context.assets.open(assetPath).use { input ->
            FileOutputStream(internalFile).use { output ->
                input.copyTo(output)
            }
        }
        
        return internalFile
    }
    
    /**
     * Kaynakları temizle
     */
    private fun cleanup() {
        try {
            audioRecord?.stop()
            audioRecord?.release()
            audioRecord = null
        } catch (e: Exception) {
            Log.e(TAG, "AudioRecord temizleme hatası", e)
        }
        
        try {
            porcupine?.delete()
            porcupine = null
        } catch (e: Exception) {
            Log.e(TAG, "Porcupine temizleme hatası", e)
        }
    }
    
    /**
     * Tüm kaynakları serbest bırak
     */
    fun release() {
        stopListening()
        scope.cancel()
    }
    
    companion object {
        private const val TAG = "WakeWordManager"
    }
}

