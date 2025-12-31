package com.jarvis.data

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import com.jarvis.core.Constants
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Vosk kullanarak offline konuşma tanıma
 * Sessizlik algılama ile otomatik kayıt durdurma
 */
class VoskSpeechRecognizer(
    private val context: Context,
    private val modelPath: String = Constants.VOSK_MODEL_PATH
) {
    
    private var model: com.alphacephei.vosk.Model? = null
    private var recognizer: com.alphacephei.vosk.Recognizer? = null
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var recognitionJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    interface RecognitionCallback {
        fun onResult(text: String)
        fun onError(error: String)
        fun onTimeout()
    }
    
    private var callback: RecognitionCallback? = null
    
    /**
     * Modeli yükle
     */
    fun initialize() {
        try {
            val modelDir = copyModelToInternalStorage()
            model = com.alphacephei.vosk.Model(modelDir.absolutePath)
            recognizer = com.alphacephei.vosk.Recognizer(model, Constants.AUDIO_SAMPLE_RATE.toFloat())
            recognizer?.setWords(true)
            Log.d(TAG, "Vosk modeli yüklendi")
        } catch (e: Exception) {
            Log.e(TAG, "Vosk modeli yükleme hatası", e)
            throw RuntimeException("Vosk başlatılamadı: ${e.message}", e)
        }
    }
    
    /**
     * Konuşma tanımayı başlat
     */
    fun startRecognition(callback: RecognitionCallback) {
        if (isRecording) {
            Log.w(TAG, "Tanıma zaten aktif")
            return
        }
        
        this.callback = callback
        
        try {
            initializeAudioRecord()
            isRecording = true
            
            recognitionJob = scope.launch {
                recognizeSpeech()
            }
            
            Log.d(TAG, "Konuşma tanıma başlatıldı")
        } catch (e: Exception) {
            Log.e(TAG, "Tanıma başlatma hatası", e)
            callback.onError(e.message ?: "Bilinmeyen hata")
            cleanup()
        }
    }
    
    /**
     * Konuşma tanımayı durdur
     */
    fun stopRecognition() {
        if (!isRecording) return
        
        isRecording = false
        recognitionJob?.cancel()
        recognitionJob = null
        callback = null
        
        cleanup()
        Log.d(TAG, "Konuşma tanıma durduruldu")
    }
    
    /**
     * AudioRecord'u başlat
     */
    private fun initializeAudioRecord() {
        val bufferSize = AudioRecord.getMinBufferSize(
            Constants.AUDIO_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ) * 2
        
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            Constants.AUDIO_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )
        
        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            throw RuntimeException("AudioRecord başlatılamadı")
        }
        
        audioRecord?.startRecording()
        Log.d(TAG, "AudioRecord başlatıldı")
    }
    
    /**
     * Konuşma tanıma döngüsü
     */
    private suspend fun recognizeSpeech() {
        val recognizerInstance = recognizer ?: return
        val audioRecordInstance = audioRecord ?: return
        val buffer = ByteArray(4096)
        var silenceStartTime = System.currentTimeMillis()
        var speechStartTime: Long? = null
        var lastEnergy = 0.0
        
        val timeoutJob = launch {
            delay(Constants.SPEECH_TIMEOUT_MS)
            if (isRecording) {
                callback?.onTimeout()
                stopRecognition()
            }
        }
        
        while (isRecording && isActive) {
            try {
                val samplesRead = audioRecordInstance.read(buffer, 0, buffer.size)
                
                if (samplesRead > 0) {
                    // Enerji hesapla (sessizlik algılama için)
                    val energy = calculateEnergy(buffer, samplesRead)
                    
                    if (energy > Constants.SILENCE_THRESHOLD) {
                        // Konuşma algılandı
                        if (speechStartTime == null) {
                            speechStartTime = System.currentTimeMillis()
                        }
                        silenceStartTime = System.currentTimeMillis()
                        lastEnergy = energy
                    } else {
                        // Sessizlik
                        val silenceDuration = System.currentTimeMillis() - silenceStartTime
                        val speechDuration = speechStartTime?.let { 
                            System.currentTimeMillis() - it 
                        } ?: 0
                        
                        // Minimum konuşma süresi kontrolü
                        if (speechDuration > Constants.MIN_SPEECH_DURATION_MS && 
                            silenceDuration > 1000) {
                            // Sessizlik algılandı, sonucu al
                            val result = recognizerInstance.finalResult
                            processResult(result)
                            break
                        }
                    }
                    
                    // Vosk'e veri gönder
                    if (recognizerInstance.acceptWaveForm(buffer, samplesRead)) {
                        // Kısmi sonuç
                        val partialResult = recognizerInstance.partialResult
                        Log.d(TAG, "Kısmi sonuç: $partialResult")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Tanıma hatası", e)
                callback?.onError(e.message ?: "Tanıma hatası")
                break
            }
        }
        
        timeoutJob.cancel()
        
        // Final sonuç
        try {
            val finalResult = recognizerInstance.finalResult
            processResult(finalResult)
        } catch (e: Exception) {
            Log.e(TAG, "Final sonuç alma hatası", e)
        }
    }
    
    /**
     * Ses enerjisini hesapla
     */
    private fun calculateEnergy(buffer: ByteArray, length: Int): Double {
        var sum = 0.0
        for (i in 0 until length step 2) {
            if (i + 1 < length) {
                val sample = (buffer[i].toInt() and 0xFF) or 
                            ((buffer[i + 1].toInt() and 0xFF) shl 8)
                val signedSample = if (sample > 32767) sample - 65536 else sample
                sum += signedSample * signedSample
            }
        }
        return Math.sqrt(sum / (length / 2))
    }
    
    /**
     * Vosk sonucunu işle
     */
    private fun processResult(result: String) {
        try {
            val json = JSONObject(result)
            val text = json.optString("text", "").trim()
            
            if (text.isNotEmpty()) {
                Log.d(TAG, "Tanınan metin: $text")
                callback?.onResult(text)
            } else {
                Log.d(TAG, "Boş sonuç")
                callback?.onError("Konuşma algılanamadı")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Sonuç işleme hatası", e)
            callback?.onError("Sonuç işlenemedi")
        }
    }
    
    /**
     * Vosk modelini internal storage'a kopyala
     */
    private fun copyModelToInternalStorage(): File {
        val modelDir = File(context.filesDir, "vosk_model")
        if (modelDir.exists()) {
            return modelDir
        }
        
        modelDir.mkdirs()
        
        // Assets'teki tüm dosyaları kopyala
        context.assets.list(modelPath)?.forEach { fileName ->
            context.assets.open("$modelPath/$fileName").use { input ->
                FileOutputStream(File(modelDir, fileName)).use { output ->
                    input.copyTo(output)
                }
            }
        }
        
        return modelDir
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
    }
    
    /**
     * Tüm kaynakları serbest bırak
     */
    fun release() {
        stopRecognition()
        recognizer?.close()
        recognizer = null
        model?.close()
        model = null
        scope.cancel()
    }
    
    companion object {
        private const val TAG = "VoskSpeechRecognizer"
    }
}

