package com.jarvis

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.jarvis.core.PermissionsHelper

/**
 * Basit launcher activity
 * İzinleri kontrol eder ve servisi başlatır
 */
class MainActivity : AppCompatActivity() {
    
    private lateinit var statusText: TextView
    private lateinit var startButton: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        statusText = findViewById(R.id.statusText)
        startButton = findViewById(R.id.startButton)
        
        // İzinleri kontrol et
        checkPermissions()
        
        // Servisi başlat butonu
        startButton.setOnClickListener {
            startJarvisService()
        }
    }
    
    /**
     * İzinleri kontrol et ve iste
     */
    private fun checkPermissions() {
        if (PermissionsHelper.hasAllPermissions(this)) {
            statusText.text = "Tüm izinler verildi. Servis başlatılabilir."
            startJarvisService()
        } else {
            statusText.text = "İzinler gerekli. Lütfen izinleri verin."
            PermissionsHelper.requestMissingPermissions(this)
        }
    }
    
    /**
     * JarvisService'i başlat
     */
    private fun startJarvisService() {
        if (!PermissionsHelper.hasAllPermissions(this)) {
            statusText.text = "Lütfen önce tüm izinleri verin."
            return
        }
        
        val serviceIntent = Intent(this, JarvisService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        
        statusText.text = "Jarvis servisi başlatıldı. Arka planda çalışıyor."
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (PermissionsHelper.handlePermissionResult(requestCode, permissions, grantResults)) {
            statusText.text = "İzinler verildi. Servis başlatılıyor..."
            startJarvisService()
        } else {
            statusText.text = "İzinler reddedildi. Uygulama çalışamaz."
        }
    }
}

