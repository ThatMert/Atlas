package com.jarvis.domain

import android.content.Context
import android.util.Log
import com.jarvis.BuildConfig
import com.jarvis.data.*
import com.jarvis.domain.models.IntentResult
import com.jarvis.domain.models.ObdData
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Tüm komut akışını yöneten orchestrator
 * Wake word → STT → Intent → OBD → Response → TTS
 */
class CommandOrchestrator(
    private val context: Context
) {
    
    enum class State {
        IDLE,
        WAKE_WORD_LISTENING,
        SPEECH_RECOGNIZING,
        PROCESSING,
        RESPONDING,
        ERROR
    }
    
    private val _state = MutableStateFlow<State>(State.IDLE)
    val state: StateFlow<State> = _state
    
    // Managers
    private lateinit var wakeWordManager: WakeWordManager
    private lateinit var speechRecognizer: VoskSpeechRecognizer
    private lateinit var intentDetector: IntentDetector
    private lateinit var responseGenerator: ResponseGenerator
    private var obdManager: ObdManager? = null
    private var ttsManager: TTSManager? = null
    
    // OBD data cache
    private var cachedObdData: ObdData? = null
    
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    
    interface OrchestratorCallback {
        fun onResponseReady(text: String)
        fun onError(error: String)
    }
    
    private var callback: OrchestratorCallback? = null
    
    /**
     * Orchestrator'ı başlat
     */
    suspend fun initialize(callback: OrchestratorCallback) {
        this.callback = callback
        
        try {
            // MiniLM Engine başlat
            val miniLMEngine = MiniLMEngine.getInstance(context)
            miniLMEngine.initialize()
            
            // Intent Repository ve Detector
            val intentRepository = IntentRepository(context)
            intentDetector = IntentDetector(miniLMEngine, intentRepository)
            intentDetector.initialize()
            
            // Response Generator
            responseGenerator = ResponseGenerator()
            
            // Vosk Speech Recognizer
            speechRecognizer = VoskSpeechRecognizer(context)
            speechRecognizer.initialize()
            
            // TTS Manager
            ttsManager = TTSManager(context)
            ttsManager?.initialize()
            
            // Wake Word Manager
            val accessKey = BuildConfig.PORCUPINE_ACCESS_KEY
            wakeWordManager = WakeWordManager(context, accessKey)
            
            Log.d(TAG, "CommandOrchestrator başlatıldı")
        } catch (e: Exception) {
            Log.e(TAG, "Başlatma hatası", e)
            _state.value = State.ERROR
            callback.onError("Başlatma hatası: ${e.message}")
        }
    }
    
    /**
     * Wake word dinlemeyi başlat
     */
    fun startWakeWordListening() {
        if (_state.value == State.WAKE_WORD_LISTENING) {
            return
        }
        
        _state.value = State.WAKE_WORD_LISTENING
        
        wakeWordManager.startListening(object : WakeWordManager.WakeWordCallback {
            override fun onWakeWordDetected() {
                scope.launch {
                    handleWakeWordDetected()
                }
            }
        })
        
        Log.d(TAG, "Wake word dinleme başlatıldı")
    }
    
    /**
     * Wake word algılandığında
     */
    private suspend fun handleWakeWordDetected() {
        _state.value = State.SPEECH_RECOGNIZING
        
        wakeWordManager.stopListening()
        
        // Konuşma tanımayı başlat
        speechRecognizer.startRecognition(object : VoskSpeechRecognizer.RecognitionCallback {
            override fun onResult(text: String) {
                scope.launch {
                    handleSpeechRecognized(text)
                }
            }
            
            override fun onError(error: String) {
                scope.launch {
                    handleError("Konuşma tanıma hatası: $error")
                }
            }
            
            override fun onTimeout() {
                scope.launch {
                    handleError("Konuşma zaman aşımı")
                }
            }
        })
    }
    
    /**
     * Konuşma tanındığında
     */
    private suspend fun handleSpeechRecognized(text: String) {
        _state.value = State.PROCESSING
        
        speechRecognizer.stopRecognition()
        
        Log.d(TAG, "Tanınan metin: $text")
        
        // Intent algıla
        val intentResult = intentDetector.detectIntent(text)
        
        if (intentResult == null) {
            handleError("Komut anlaşılamadı")
            return
        }
        
        // OBD verisi gerekli mi?
        val needsObdData = intentResult.intent in listOf("speed", "rpm", "temperature", "status")
        
        if (needsObdData) {
            // OBD verisi al (cache'den veya yeni okuma)
            val obdData = getObdData()
            
            // Cevap üret
            val response = responseGenerator.generateResponse(intentResult.intent, obdData)
            handleResponse(response)
        } else {
            // OBD verisi gerekmez
            val response = responseGenerator.generateResponse(intentResult.intent)
            handleResponse(response)
        }
    }
    
    /**
     * OBD verisi al
     */
    private suspend fun getObdData(): ObdData? {
        // Eğer OBD manager yoksa, oluştur ve bağlan
        if (obdManager == null) {
            // Bu örnekte OBD bağlantısı manuel yapılmalı
            // Gerçek uygulamada cihaz adresi kaydedilmiş olmalı
            return cachedObdData
        }
        
        // Cache'den döndür (gerçek zamanlı okuma için obdManager kullanılabilir)
        return cachedObdData
    }
    
    /**
     * OBD manager'ı ayarla ve bağlan
     * @param manager ObdManager instance
     * @param deviceAddress Bluetooth cihaz MAC adresi
     */
    fun setObdManager(manager: ObdManager, deviceAddress: String) {
        this.obdManager = manager
        
        // OBD veri callback'i
        manager.connect(deviceAddress, object : ObdManager.ObdDataCallback {
            override fun onDataReceived(speed: Int?, rpm: Int?, temperature: Int?) {
                cachedObdData = ObdData(speed, rpm, temperature)
            }
            
            override fun onError(error: String) {
                Log.e(TAG, "OBD hatası: $error")
            }
            
            override fun onConnected() {
                Log.d(TAG, "OBD bağlandı")
            }
            
            override fun onDisconnected() {
                Log.d(TAG, "OBD bağlantısı kesildi")
            }
        })
    }
    
    /**
     * Cevabı işle ve TTS ile söyle
     */
    private suspend fun handleResponse(response: String) {
        _state.value = State.RESPONDING
        
        callback?.onResponseReady(response)
        
        // TTS ile söyle
        ttsManager?.speak(response) {
            // Konuşma bittiğinde wake word dinlemeyi tekrar başlat
            scope.launch {
                delay(500) // Kısa bir bekleme
                startWakeWordListening()
            }
        }
    }
    
    /**
     * Hata işle
     */
    private suspend fun handleError(error: String) {
        _state.value = State.ERROR
        
        val errorResponse = responseGenerator.generateErrorResponse(error)
        callback?.onError(errorResponse)
        
        // TTS ile hata mesajını söyle
        ttsManager?.speak(errorResponse) {
            // Hata mesajından sonra wake word dinlemeyi tekrar başlat
            scope.launch {
                delay(500)
                startWakeWordListening()
            }
        }
    }
    
    /**
     * Orchestrator'ı durdur
     */
    fun stop() {
        _state.value = State.IDLE
        
        wakeWordManager.stopListening()
        speechRecognizer.stopRecognition()
        ttsManager?.stop()
        
        Log.d(TAG, "CommandOrchestrator durduruldu")
    }
    
    /**
     * Tüm kaynakları serbest bırak
     */
    fun release() {
        stop()
        
        wakeWordManager.release()
        speechRecognizer.release()
        obdManager?.release()
        ttsManager?.release()
        ttsManager = null
        
        scope.cancel()
    }
    
    companion object {
        private const val TAG = "CommandOrchestrator"
    }
}

