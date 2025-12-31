package com.jarvis.domain

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.*
import java.util.*

/**
 * Android TextToSpeech sarmalayıcı
 * Aynı anda iki konuşma çakışmasını önler
 */
class TTSManager(private val context: Context) {
    
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var initializationJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val speechQueue = mutableListOf<String>()
    private var isSpeaking = false
    
    interface SpeechCallback {
        fun onSpeechComplete()
    }
    
    private var currentCallback: SpeechCallback? = null
    
    /**
     * TTS'i başlat
     */
    fun initialize() {
        if (isInitialized) {
            return
        }
        
        initializationJob = scope.launch {
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale("tr", "TR"))
                    
                    if (result == TextToSpeech.LANG_MISSING_DATA || 
                        result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        Log.w(TAG, "Türkçe dil desteği eksik, varsayılan dil kullanılacak")
                    }
                    
                    // Hız ve ton ayarları
                    tts?.setSpeechRate(0.9f) // Biraz yavaş
                    tts?.setPitch(1.0f) // Normal ton
                    
                    isInitialized = true
                    Log.d(TAG, "TTS başlatıldı")
                    
                    // Kuyruktaki mesajları işle
                    processQueue()
                } else {
                    Log.e(TAG, "TTS başlatılamadı")
                }
            }
        }
    }
    
    /**
     * Metni söyle
     */
    fun speak(text: String, callback: SpeechCallback? = null) {
        if (!isInitialized) {
            // Henüz başlatılmamışsa kuyruğa ekle
            speechQueue.add(text)
            currentCallback = callback
            return
        }
        
        if (isSpeaking) {
            // Zaten konuşuyorsa kuyruğa ekle
            speechQueue.add(text)
            if (callback != null) {
                // Callback'i de kuyruğa eklemek için özel bir mekanizma gerekir
                // Basit implementasyon için sadece son callback'i tutuyoruz
                currentCallback = callback
            }
            return
        }
        
        isSpeaking = true
        currentCallback = callback
        
        scope.launch {
            val utteranceId = UUID.randomUUID().toString()
            
            tts?.setOnUtteranceProgressListener(object : TextToSpeech.OnUtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    Log.d(TAG, "Konuşma başladı: $text")
                }
                
                override fun onDone(utteranceId: String?) {
                    Log.d(TAG, "Konuşma bitti")
                    isSpeaking = false
                    currentCallback?.onSpeechComplete()
                    currentCallback = null
                    
                    // Kuyruktaki bir sonraki mesajı işle
                    processQueue()
                }
                
                override fun onError(utteranceId: String?) {
                    Log.e(TAG, "Konuşma hatası")
                    isSpeaking = false
                    currentCallback?.onSpeechComplete()
                    currentCallback = null
                    
                    // Hata olsa bile kuyruğu işle
                    processQueue()
                }
            })
            
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }
    }
    
    /**
     * Kuyruktaki mesajları işle
     */
    private fun processQueue() {
        if (speechQueue.isNotEmpty() && !isSpeaking) {
            val nextText = speechQueue.removeAt(0)
            speak(nextText, currentCallback)
        }
    }
    
    /**
     * Konuşmayı durdur
     */
    fun stop() {
        tts?.stop()
        isSpeaking = false
        speechQueue.clear()
        currentCallback = null
    }
    
    /**
     * TTS'i serbest bırak
     */
    fun release() {
        stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        initializationJob?.cancel()
        scope.cancel()
    }
    
    companion object {
        private const val TAG = "TTSManager"
    }
}

