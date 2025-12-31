package com.jarvis.data

import android.content.Context
import android.util.Log
import com.jarvis.core.Constants
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream

/**
 * Assets'ten intent embeddings JSON dosyasını okur
 */
class IntentRepository(private val context: Context) {
    
    data class IntentData(
        val name: String,
        val embeddings: FloatArray,
        val examples: List<String>
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (javaClass != other?.javaClass) return false
            
            other as IntentData
            
            if (name != other.name) return false
            if (!embeddings.contentEquals(other.embeddings)) return false
            if (examples != other.examples) return false
            
            return true
        }
        
        override fun hashCode(): Int {
            var result = name.hashCode()
            result = 31 * result + embeddings.contentHashCode()
            result = 31 * result + examples.hashCode()
            return result
        }
    }
    
    /**
     * Intent embeddings'leri yükle
     */
    fun loadIntents(): List<IntentData> {
        return try {
            val inputStream: InputStream = context.assets.open(Constants.INTENT_EMBEDDINGS_PATH)
            val json = inputStream.bufferedReader().use { it.readText() }
            val jsonObject = JSONObject(json)
            val intentsArray = jsonObject.getJSONArray("intents")
            
            val intents = mutableListOf<IntentData>()
            
            for (i in 0 until intentsArray.length()) {
                val intentObj = intentsArray.getJSONObject(i)
                val name = intentObj.getString("name")
                val embeddingsArray = intentObj.getJSONArray("embeddings")
                val examplesArray = intentObj.optJSONArray("examples")
                
                val embeddings = FloatArray(embeddingsArray.length())
                for (j in 0 until embeddingsArray.length()) {
                    embeddings[j] = embeddingsArray.getDouble(j).toFloat()
                }
                
                val examples = mutableListOf<String>()
                if (examplesArray != null) {
                    for (j in 0 until examplesArray.length()) {
                        examples.add(examplesArray.getString(j))
                    }
                }
                
                intents.add(IntentData(name, embeddings, examples))
            }
            
            Log.d(TAG, "${intents.size} intent yüklendi")
            intents
        } catch (e: Exception) {
            Log.e(TAG, "Intent yükleme hatası", e)
            emptyList()
        }
    }
    
    companion object {
        private const val TAG = "IntentRepository"
    }
}

