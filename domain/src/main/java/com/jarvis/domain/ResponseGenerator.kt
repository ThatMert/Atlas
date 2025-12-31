package com.jarvis.domain

import com.jarvis.domain.models.ObdData
import android.util.Log

/**
 * Intent ve OBD verilerine göre Türkçe cevap üretimi
 * Sürüş güvenliği öncelikli, sakin ve dostça ton
 */
class ResponseGenerator {
    
    /**
     * Intent'e göre cevap üret
     */
    fun generateResponse(intent: String, obdData: ObdData? = null): String {
        return when (intent) {
            "speed" -> generateSpeedResponse(obdData)
            "rpm" -> generateRPMResponse(obdData)
            "temperature" -> generateTemperatureResponse(obdData)
            "status" -> generateStatusResponse(obdData)
            "greeting" -> "Merhaba! Size nasıl yardımcı olabilirim?"
            "help" -> "Hız, devir, sıcaklık veya genel durum hakkında soru sorabilirsiniz."
            else -> "Üzgünüm, bunu anlayamadım. Tekrar eder misiniz?"
        }
    }
    
    /**
     * Hız cevabı üret
     */
    private fun generateSpeedResponse(obdData: ObdData?): String {
        val speed = obdData?.speed
        
        return when {
            speed == null -> "Üzgünüm, şu anda hız bilgisi alınamıyor."
            speed == 0 -> "Araç duruyor."
            speed < 50 -> "Şu anda ${speed} kilometre hızla gidiyorsunuz. Güvenli sürüşler!"
            speed < 100 -> "Hızınız ${speed} kilometre. Normal seyir hızındasınız."
            speed < 130 -> "Hızınız ${speed} kilometre. Lütfen hız limitlerine dikkat edin."
            else -> {
                "Hızınız ${speed} kilometre. Bu hız yüksek, lütfen yavaşlayın. Güvenliğiniz için hız limitlerine uyun."
            }
        }
    }
    
    /**
     * RPM cevabı üret
     */
    private fun generateRPMResponse(obdData: ObdData?): String {
        val rpm = obdData?.rpm
        
        return when {
            rpm == null -> "Üzgünüm, şu anda devir bilgisi alınamıyor."
            rpm < 1000 -> "Motor devri ${rpm} RPM. Motor rölantide çalışıyor."
            rpm < 3000 -> "Motor devri ${rpm} RPM. Normal çalışma aralığında."
            rpm < 5000 -> "Motor devri ${rpm} RPM. Yüksek devirde, yakıt tüketimi artabilir."
            else -> {
                "Motor devri ${rpm} RPM. Çok yüksek devirde! Lütfen vites değiştirin veya gaz pedalını bırakın."
            }
        }
    }
    
    /**
     * Sıcaklık cevabı üret
     */
    private fun generateTemperatureResponse(obdData: ObdData?): String {
        val temp = obdData?.temperature
        
        return when {
            temp == null -> "Üzgünüm, şu anda sıcaklık bilgisi alınamıyor."
            temp < 70 -> "Motor soğutma sıcaklığı ${temp} derece. Motor henüz ısınmamış."
            temp < 90 -> "Motor soğutma sıcaklığı ${temp} derece. Normal çalışma sıcaklığında."
            temp < 100 -> "Motor soğutma sıcaklığı ${temp} derece. Biraz yüksek, dikkat edin."
            else -> {
                "Motor soğutma sıcaklığı ${temp} derece! Çok yüksek! Lütfen motoru durdurun ve soğumasını bekleyin."
            }
        }
    }
    
    /**
     * Genel durum cevabı üret
     */
    private fun generateStatusResponse(obdData: ObdData?): String {
        if (obdData == null || !obdData.hasData) {
            return "OBD bağlantısı yok. Araç verileri alınamıyor."
        }
        
        val parts = mutableListOf<String>()
        
        obdData.speed?.let { 
            parts.add("Hız: ${it} km/h")
        }
        
        obdData.rpm?.let { 
            parts.add("Devir: ${it} RPM")
        }
        
        obdData.temperature?.let { 
            parts.add("Sıcaklık: ${it}°C")
        }
        
        val status = parts.joinToString(", ")
        
        // Güvenlik uyarıları
        val warnings = mutableListOf<String>()
        
        obdData.speed?.let { speed ->
            if (speed > 120) {
                warnings.add("Hız limitini aşıyorsunuz")
            }
        }
        
        obdData.rpm?.let { rpm ->
            if (rpm > 5000) {
                warnings.add("Motor çok yüksek devirde")
            }
        }
        
        obdData.temperature?.let { temp ->
            if (temp > 100) {
                warnings.add("Motor aşırı ısınmış")
            }
        }
        
        var response = "Araç durumu: $status."
        
        if (warnings.isNotEmpty()) {
            response += " Uyarı: ${warnings.joinToString(", ")}. Lütfen dikkatli olun."
        } else {
            response += " Her şey normal görünüyor. Güvenli sürüşler!"
        }
        
        return response
    }
    
    /**
     * Hata mesajı üret
     */
    fun generateErrorResponse(error: String): String {
        return when {
            error.contains("bağlantı", ignoreCase = true) -> 
                "OBD cihazına bağlanılamıyor. Lütfen Bluetooth bağlantısını kontrol edin."
            error.contains("mikrofon", ignoreCase = true) -> 
                "Mikrofon erişimi yok. Lütfen izinleri kontrol edin."
            error.contains("tanıma", ignoreCase = true) -> 
                "Konuşmanızı anlayamadım. Tekrar eder misiniz?"
            else -> "Bir hata oluştu: $error. Lütfen tekrar deneyin."
        }
    }
    
    companion object {
        private const val TAG = "ResponseGenerator"
    }
}

