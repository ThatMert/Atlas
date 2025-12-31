package com.jarvis.domain.models

/**
 * OBD-II veri modeli
 */
data class ObdData(
    val speed: Int? = null, // km/h
    val rpm: Int? = null,
    val temperature: Int? = null // °C
) {
    val hasData: Boolean
        get() = speed != null || rpm != null || temperature != null
}

