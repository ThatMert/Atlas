package com.jarvis.data

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.util.Log
import com.github.eltonvs.obd.command.ObdCommand
import com.github.eltonvs.obd.command.engine.EngineCoolantTemperatureCommand
import com.github.eltonvs.obd.command.engine.EngineRPMCommand
import com.github.eltonvs.obd.command.vehicle.SpeedCommand
import com.jarvis.core.Constants
import kotlinx.coroutines.*
import java.io.IOException
import java.util.*

/**
 * Bluetooth ELM327 ile OBD-II bağlantısı ve veri okuma
 */
class ObdManager(private val context: Context) {
    
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var socket: BluetoothSocket? = null
    private var isConnected = false
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var reconnectJob: Job? = null
    
    interface ObdDataCallback {
        fun onDataReceived(speed: Int?, rpm: Int?, temperature: Int?)
        fun onError(error: String)
        fun onConnected()
        fun onDisconnected()
    }
    
    private var callback: ObdDataCallback? = null
    
    /**
     * Bluetooth cihazına bağlan
     */
    fun connect(deviceAddress: String, callback: ObdDataCallback) {
        this.callback = callback
        
        scope.launch {
            try {
                bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
                if (bluetoothAdapter == null) {
                    callback.onError("Bluetooth desteklenmiyor")
                    return@launch
                }
                
                if (!bluetoothAdapter!!.isEnabled) {
                    callback.onError("Bluetooth kapalı")
                    return@launch
                }
                
                val device = bluetoothAdapter!!.getRemoteDevice(deviceAddress)
                connectToDevice(device)
            } catch (e: Exception) {
                Log.e(TAG, "Bağlantı hatası", e)
                callback.onError("Bağlantı hatası: ${e.message}")
            }
        }
    }
    
    /**
     * Cihaza bağlan
     */
    private suspend fun connectToDevice(device: BluetoothDevice) = withContext(Dispatchers.IO) {
        try {
            // RFCOMM UUID (ELM327 standard)
            val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
            socket = device.createRfcommSocketToServiceRecord(uuid)
            
            socket?.connect()
            isConnected = true
            
            // ELM327 initialization
            initializeElm327()
            
            callback?.onConnected()
            Log.d(TAG, "OBD cihazına bağlanıldı")
            
            // Veri okuma döngüsünü başlat
            startReadingData()
        } catch (e: IOException) {
            Log.e(TAG, "Socket bağlantı hatası", e)
            callback?.onError("Bağlantı hatası: ${e.message}")
            disconnect()
        }
    }
    
    /**
     * ELM327'yi başlat
     */
    private suspend fun initializeElm327() = withContext(Dispatchers.IO) {
        try {
            val socketInstance = socket ?: return@withContext
            
            // Reset komutu
            sendCommand("ATZ")
            delay(1000)
            
            // Echo kapat
            sendCommand("ATE0")
            delay(100)
            
            // Auto protocol
            sendCommand("ATSP0")
            delay(100)
            
            Log.d(TAG, "ELM327 başlatıldı")
        } catch (e: Exception) {
            Log.e(TAG, "ELM327 başlatma hatası", e)
        }
    }
    
    /**
     * OBD komutu gönder
     */
    private suspend fun sendCommand(command: String): String? = withContext(Dispatchers.IO) {
        try {
            val socketInstance = socket ?: return@withContext null
            
            val commandBytes = "$command\r".toByteArray()
            socketInstance.outputStream.write(commandBytes)
            socketInstance.outputStream.flush()
            
            delay(200) // Response bekle
            
            val buffer = ByteArray(1024)
            val bytesRead = socketInstance.inputStream.read(buffer)
            
            if (bytesRead > 0) {
                val response = String(buffer, 0, bytesRead)
                    .replace("\r", "")
                    .replace("\n", "")
                    .replace(">", "")
                    .trim()
                return@withContext response
            }
            
            null
        } catch (e: Exception) {
            Log.e(TAG, "Komut gönderme hatası: $command", e)
            null
        }
    }
    
    /**
     * Veri okuma döngüsünü başlat
     */
    private fun startReadingData() {
        scope.launch {
            while (isConnected && isActive) {
                try {
                    val speed = readSpeed()
                    val rpm = readRPM()
                    val temperature = readTemperature()
                    
                    callback?.onDataReceived(speed, rpm, temperature)
                    
                    delay(2000) // 2 saniyede bir oku
                } catch (e: Exception) {
                    Log.e(TAG, "Veri okuma hatası", e)
                    if (isConnected) {
                        callback?.onError("Veri okuma hatası: ${e.message}")
                        attemptReconnect()
                    }
                    break
                }
            }
        }
    }
    
    /**
     * Hızı oku (km/h)
     */
    private suspend fun readSpeed(): Int? {
        val response = sendCommand("010D")
        return if (response != null && response.length >= 4) {
            try {
                val value = response.substring(2, 4).toInt(16)
                value
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
    
    /**
     * RPM'i oku
     */
    private suspend fun readRPM(): Int? {
        val response = sendCommand("010C")
        return if (response != null && response.length >= 6) {
            try {
                val a = response.substring(2, 4).toInt(16)
                val b = response.substring(4, 6).toInt(16)
                (a * 256 + b) / 4
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
    
    /**
     * Motor soğutma sıcaklığını oku (°C)
     */
    private suspend fun readTemperature(): Int? {
        val response = sendCommand("0105")
        return if (response != null && response.length >= 4) {
            try {
                val value = response.substring(2, 4).toInt(16)
                value - 40 // Offset
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
    
    /**
     * Yeniden bağlanmayı dene
     */
    private fun attemptReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(Constants.OBD_RECONNECT_DELAY_MS)
            if (!isConnected) {
                callback?.onError("Bağlantı koptu, yeniden bağlanılıyor...")
                // Yeniden bağlanma mantığı buraya eklenebilir
            }
        }
    }
    
    /**
     * Bağlantıyı kes
     */
    fun disconnect() {
        isConnected = false
        reconnectJob?.cancel()
        
        try {
            socket?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Socket kapatma hatası", e)
        }
        socket = null
        
        callback?.onDisconnected()
        Log.d(TAG, "OBD bağlantısı kesildi")
    }
    
    /**
     * Tüm kaynakları serbest bırak
     */
    fun release() {
        disconnect()
        scope.cancel()
    }
    
    companion object {
        private const val TAG = "ObdManager"
    }
}

