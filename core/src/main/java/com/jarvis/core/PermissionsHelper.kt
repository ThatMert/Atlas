package com.jarvis.core

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object PermissionsHelper {
    
    // Android 12+ için yeni Bluetooth izinleri
    private val BLUETOOTH_PERMISSIONS_12_PLUS = arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT
    )
    
    // Android 11 ve altı için eski Bluetooth izinleri
    private val BLUETOOTH_PERMISSIONS_LEGACY = arrayOf(
        Manifest.permission.BLUETOOTH,
        Manifest.permission.BLUETOOTH_ADMIN
    )
    
    // Temel izinler
    private val BASIC_PERMISSIONS = arrayOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.FOREGROUND_SERVICE,
        Manifest.permission.FOREGROUND_SERVICE_MICROPHONE
    )
    
    /**
     * Tüm gerekli izinlerin kontrolü
     */
    fun hasAllPermissions(context: Context): Boolean {
        return hasBasicPermissions(context) && hasBluetoothPermissions(context)
    }
    
    /**
     * Temel izinlerin kontrolü (Audio, Foreground Service)
     */
    fun hasBasicPermissions(context: Context): Boolean {
        return BASIC_PERMISSIONS.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Bluetooth izinlerinin kontrolü (Android versiyonuna göre)
     */
    fun hasBluetoothPermissions(context: Context): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BLUETOOTH_PERMISSIONS_12_PLUS
        } else {
            BLUETOOTH_PERMISSIONS_LEGACY
        }
        
        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Eksik izinleri iste
     */
    fun requestMissingPermissions(activity: Activity) {
        val missingPermissions = getMissingPermissions(activity)
        if (missingPermissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                activity,
                missingPermissions.toTypedArray(),
                Constants.PERMISSION_REQUEST_CODE
            )
        }
    }
    
    /**
     * Eksik izinleri döndür
     */
    fun getMissingPermissions(context: Context): List<String> {
        val missing = mutableListOf<String>()
        
        // Temel izinler
        BASIC_PERMISSIONS.forEach { permission ->
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(permission)
            }
        }
        
        // Bluetooth izinleri
        val bluetoothPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BLUETOOTH_PERMISSIONS_12_PLUS
        } else {
            BLUETOOTH_PERMISSIONS_LEGACY
        }
        
        bluetoothPermissions.forEach { permission ->
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(permission)
            }
        }
        
        return missing
    }
    
    /**
     * İzin açıklama mesajları
     */
    fun getPermissionExplanation(permission: String): String {
        return when (permission) {
            Manifest.permission.RECORD_AUDIO -> 
                "Mikrofon erişimi, sesli komutları algılamak için gereklidir."
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT -> 
                "Bluetooth erişimi, OBD-II cihazına bağlanmak için gereklidir."
            Manifest.permission.FOREGROUND_SERVICE,
            Manifest.permission.FOREGROUND_SERVICE_MICROPHONE -> 
                "Arka plan servisi, sürekli dinleme için gereklidir."
            else -> "Bu izin uygulamanın çalışması için gereklidir."
        }
    }
    
    /**
     * İzin sonuçlarını kontrol et
     */
    fun handlePermissionResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ): Boolean {
        if (requestCode == Constants.PERMISSION_REQUEST_CODE) {
            return grantResults.all { it == PackageManager.PERMISSION_GRANTED }
        }
        return false
    }
}

