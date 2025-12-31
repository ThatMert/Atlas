package com.jarvis.core

object Constants {
    // Notification
    const val NOTIFICATION_CHANNEL_ID = "jarvis_service_channel"
    const val NOTIFICATION_CHANNEL_NAME = "Jarvis AI Assistant"
    const val NOTIFICATION_ID = 1001
    
    // Permissions
    const val PERMISSION_REQUEST_CODE = 100
    const val BLUETOOTH_PERMISSION_REQUEST_CODE = 101
    
    // Audio
    const val AUDIO_SAMPLE_RATE = 16000
    const val AUDIO_BUFFER_SIZE = 4096
    
    // Wake Word
    const val WAKE_WORD_MODEL_PATH = "porcupine/jarvis_android.ppn"
    
    // Vosk
    const val VOSK_MODEL_PATH = "vosk/model"
    
    // MiniLM
    const val MINILM_MODEL_PATH = "minilm/minilm-l6-v2.onnx"
    
    // Intent Detection
    const val INTENT_EMBEDDINGS_PATH = "intents.json"
    const val MIN_INTENT_CONFIDENCE = 0.7f
    
    // OBD
    const val OBD_TIMEOUT_MS = 5000L
    const val OBD_RECONNECT_DELAY_MS = 3000L
    
    // Speech Recognition
    const val SILENCE_THRESHOLD = 500.0 // Energy threshold for silence detection
    const val SPEECH_TIMEOUT_MS = 10000L
    const val MIN_SPEECH_DURATION_MS = 500L
    
    // Update
    const val UPDATE_CHECK_INTERVAL_MS = 3600000L // 1 saat
    const val DEFAULT_UPDATE_URL = "https://your-server.com/api/update/check"
}

