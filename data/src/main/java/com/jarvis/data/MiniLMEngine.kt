package com.jarvis.data

import android.content.Context
import android.util.Log
import ai.onnxruntime.*
import com.jarvis.core.Constants
import java.io.File
import java.io.FileOutputStream
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.util.*

/**
 * MiniLM ONNX modeli ile text embedding üretimi
 * Thread-safe singleton pattern
 */
class MiniLMEngine private constructor(private val context: Context) {
    
    private var ortEnvironment: OrtEnvironment? = null
    private var ortSession: OrtSession? = null
    private val lock = Any()
    private var isInitialized = false
    
    companion object {
        @Volatile
        private var INSTANCE: MiniLMEngine? = null
        
        fun getInstance(context: Context): MiniLMEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MiniLMEngine(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    /**
     * Modeli başlat
     */
    fun initialize() {
        synchronized(lock) {
            if (isInitialized) {
                Log.d(TAG, "MiniLM zaten başlatılmış")
                return
            }
            
            try {
                ortEnvironment = OrtEnvironment.getEnvironment()
                val modelFile = copyModelToInternalStorage()
                
                val sessionOptions = OrtSession.SessionOptions()
                sessionOptions.setIntraOpNumThreads(2) // CPU thread sayısı
                sessionOptions.setInterOpNumThreads(2)
                
                ortSession = ortEnvironment!!.createSession(
                    modelFile.absolutePath,
                    sessionOptions
                )
                
                isInitialized = true
                Log.d(TAG, "MiniLM modeli yüklendi: ${modelFile.absolutePath}")
            } catch (e: Exception) {
                Log.e(TAG, "MiniLM başlatma hatası", e)
                throw RuntimeException("MiniLM başlatılamadı: ${e.message}", e)
            }
        }
    }
    
    /**
     * Metni embedding'e çevir
     * @param text Girdi metni
     * @return Embedding vektörü (384 boyutlu)
     */
    fun encode(text: String): FloatArray {
        synchronized(lock) {
            if (!isInitialized) {
                throw IllegalStateException("MiniLM başlatılmamış. initialize() çağrılmalı.")
            }
            
            try {
                // Tokenization (basit whitespace tokenization)
                val tokens = preprocessText(text)
                
                // Input tensor oluştur
                val inputIds = LongBuffer.allocate(tokens.size)
                tokens.forEach { token ->
                    // Basit hash-based token ID (gerçek uygulamada tokenizer kullanılmalı)
                    inputIds.put(token.hashCode().toLong() and 0x7FFFFFFF)
                }
                inputIds.rewind()
                
                val inputShape = longArrayOf(1, tokens.size.toLong())
                val inputTensor = OnnxTensor.createTensor(
                    ortEnvironment,
                    inputIds,
                    inputShape
                )
                
                // Model çıktısı
                val inputs = mapOf("input_ids" to inputTensor)
                val outputs = ortSession!!.run(inputs)
                
                // Embedding'i al
                val outputTensor = outputs[0].value as Array<FloatArray>
                val embedding = outputTensor[0]
                
                // Normalize et (cosine similarity için)
                normalize(embedding)
                
                // Temizlik
                inputTensor.close()
                outputs.close()
                
                return embedding
            } catch (e: Exception) {
                Log.e(TAG, "Embedding üretme hatası", e)
                throw RuntimeException("Embedding üretilemedi: ${e.message}", e)
            }
        }
    }
    
    /**
     * Metni tokenize et (basit implementasyon)
     * Gerçek uygulamada HuggingFace tokenizer kullanılmalı
     */
    private fun preprocessText(text: String): List<String> {
        return text.lowercase(Locale.getDefault())
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(128) // Max sequence length
    }
    
    /**
     * Embedding vektörünü normalize et (L2 norm)
     */
    private fun normalize(vector: FloatArray) {
        var sum = 0.0f
        for (value in vector) {
            sum += value * value
        }
        val norm = Math.sqrt(sum.toDouble()).toFloat()
        if (norm > 0) {
            for (i in vector.indices) {
                vector[i] /= norm
            }
        }
    }
    
    /**
     * Model dosyasını internal storage'a kopyala
     */
    private fun copyModelToInternalStorage(): File {
        val fileName = File(Constants.MINILM_MODEL_PATH).name
        val internalFile = File(context.filesDir, fileName)
        
        if (internalFile.exists()) {
            return internalFile
        }
        
        context.assets.open(Constants.MINILM_MODEL_PATH).use { input ->
            FileOutputStream(internalFile).use { output ->
                input.copyTo(output)
            }
        }
        
        return internalFile
    }
    
    /**
     * Kaynakları serbest bırak
     */
    fun release() {
        synchronized(lock) {
            try {
                ortSession?.close()
                ortSession = null
                ortEnvironment?.close()
                ortEnvironment = null
                isInitialized = false
                Log.d(TAG, "MiniLM kaynakları serbest bırakıldı")
            } catch (e: Exception) {
                Log.e(TAG, "MiniLM temizleme hatası", e)
            }
        }
    }
    
    companion object {
        private const val TAG = "MiniLMEngine"
    }
}

