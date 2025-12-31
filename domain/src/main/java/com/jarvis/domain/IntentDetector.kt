package com.jarvis.domain

import com.jarvis.core.Constants
import com.jarvis.data.IntentRepository
import com.jarvis.data.MiniLMEngine
import com.jarvis.domain.models.IntentResult
import android.util.Log

/**
 * Cosine similarity kullanarak intent algılama
 */
class IntentDetector(
    private val miniLMEngine: MiniLMEngine,
    private val intentRepository: IntentRepository
) {
    
    private var intents: List<IntentRepository.IntentData> = emptyList()
    
    /**
     * Intent embeddings'leri yükle
     */
    fun initialize() {
        intents = intentRepository.loadIntents()
        Log.d(TAG, "${intents.size} intent yüklendi")
    }
    
    /**
     * Metni analiz et ve en uygun intent'i bul
     */
    fun detectIntent(text: String): IntentResult? {
        if (intents.isEmpty()) {
            Log.w(TAG, "Intent listesi boş")
            return null
        }
        
        try {
            // Metni embedding'e çevir
            val textEmbedding = miniLMEngine.encode(text)
            
            // Tüm intent'lerle karşılaştır
            var bestIntent: IntentRepository.IntentData? = null
            var bestScore = -1f
            
            for (intent in intents) {
                val similarity = cosineSimilarity(textEmbedding, intent.embeddings)
                
                if (similarity > bestScore) {
                    bestScore = similarity
                    bestIntent = intent
                }
            }
            
            // Confidence threshold kontrolü
            if (bestScore >= Constants.MIN_INTENT_CONFIDENCE && bestIntent != null) {
                Log.d(TAG, "Intent algılandı: ${bestIntent.name} (confidence: $bestScore)")
                return IntentResult(bestIntent.name, bestScore)
            } else {
                Log.d(TAG, "Intent algılanamadı (en yüksek skor: $bestScore)")
                return null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Intent algılama hatası", e)
            return null
        }
    }
    
    /**
     * Cosine similarity hesapla
     */
    private fun cosineSimilarity(vec1: FloatArray, vec2: FloatArray): Float {
        if (vec1.size != vec2.size) {
            throw IllegalArgumentException("Vektör boyutları eşit olmalı")
        }
        
        var dotProduct = 0f
        var norm1 = 0f
        var norm2 = 0f
        
        for (i in vec1.indices) {
            dotProduct += vec1[i] * vec2[i]
            norm1 += vec1[i] * vec1[i]
            norm2 += vec2[i] * vec2[i]
        }
        
        val denominator = Math.sqrt((norm1 * norm2).toDouble()).toFloat()
        return if (denominator > 0) {
            dotProduct / denominator
        } else {
            0f
        }
    }
    
    companion object {
        private const val TAG = "IntentDetector"
    }
}

