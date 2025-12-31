package com.jarvis

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.jarvis.BuildConfig
import com.jarvis.core.Constants
import com.jarvis.core.GitHubUpdateManager
import com.jarvis.core.NotificationHelper
import com.jarvis.domain.CommandOrchestrator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Foreground Service - Uygulama açılışında başlar ve sürekli çalışır
 * Wake word dinleyicisini yönetir
 */
class JarvisService : LifecycleService() {
    
    private var orchestrator: CommandOrchestrator? = null
    private var updateManager: GitHubUpdateManager? = null
    
    override fun onCreate() {
        super.onCreate()
        
        // Notification channel oluştur
        NotificationHelper.createNotificationChannel(this)
        
        // Foreground notification başlat
        val notification = NotificationHelper.createForegroundServiceNotification(
            this,
            "Jarvis AI",
            "Arka planda çalışıyor, hazır"
        )
        startForeground(com.jarvis.core.Constants.NOTIFICATION_ID, notification)
        
        Log.d(TAG, "JarvisService oluşturuldu")
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        
        lifecycleScope.launch {
            startService()
        }
        
        // Service'i yeniden başlat
        return START_STICKY
    }
    
    /**
     * Servisi başlat
     */
    private suspend fun startService() {
        try {
            // CommandOrchestrator'ı başlat
            orchestrator = CommandOrchestrator(this@JarvisService)
            
            orchestrator?.initialize(object : CommandOrchestrator.OrchestratorCallback {
                override fun onResponseReady(text: String) {
                    Log.d(TAG, "Cevap hazır: $text")
                    // Bildirimi güncelle
                    updateNotification("Cevap: $text")
                }
                
                override fun onError(error: String) {
                    Log.e(TAG, "Hata: $error")
                    updateNotification("Hata: $error")
                }
            })
            
            // Wake word dinlemeyi başlat
            orchestrator?.startWakeWordListening()
            
            // Güncelleme kontrolünü başlat
            startUpdateChecker()
            
            Log.d(TAG, "JarvisService başlatıldı")
        } catch (e: Exception) {
            Log.e(TAG, "Servis başlatma hatası", e)
        }
    }
    
    /**
     * Periyodik güncelleme kontrolü (GitHub Releases)
     */
    private fun startUpdateChecker() {
        // GitHub repository bilgileri (BuildConfig'den veya Constants'tan)
        val githubOwner = BuildConfig.GITHUB_OWNER.ifEmpty { "YOUR_GITHUB_USERNAME" }
        val githubRepo = BuildConfig.GITHUB_REPO.ifEmpty { "YOUR_REPO_NAME" }
        
        updateManager = GitHubUpdateManager(this, githubOwner, githubRepo)
        
        lifecycleScope.launch {
            // İlk kontrol (5 saniye sonra)
            delay(5000)
            checkForUpdate()
            
            // Periyodik kontrol (her 1 saatte bir)
            while (true) {
                delay(Constants.UPDATE_CHECK_INTERVAL_MS)
                checkForUpdate()
            }
        }
    }
    
    /**
     * GitHub'dan güncelleme kontrolü
     */
    private fun checkForUpdate() {
        updateManager?.checkAndUpdate(object : GitHubUpdateManager.UpdateCallback {
            override fun onUpdateAvailable(
                versionName: String,
                versionCode: Int,
                downloadUrl: String,
                releaseNotes: String
            ) {
                Log.d(TAG, "Güncelleme mevcut: $versionName ($versionCode)")
                updateNotification("Güncelleme indiriliyor: $versionName")
            }
            
            override fun onUpdateDownloading(progress: Int) {
                updateNotification("Güncelleme indiriliyor: %$progress")
            }
            
            override fun onUpdateDownloaded(apkFile: File) {
                Log.d(TAG, "Güncelleme indirildi, yükleniyor...")
                updateNotification("Güncelleme yükleniyor...")
            }
            
            override fun onUpdateInstalled() {
                Log.d(TAG, "Güncelleme yüklendi")
                updateNotification("Güncelleme yüklendi, yeniden başlatılıyor...")
            }
            
            override fun onError(error: String) {
                Log.e(TAG, "Güncelleme hatası: $error")
                // Hata durumunda sessizce devam et
            }
        })
    }
    
    /**
     * Bildirimi güncelle
     */
    private fun updateNotification(content: String) {
        val notification = NotificationHelper.createForegroundServiceNotification(
            this,
            "Jarvis AI",
            content
        )
        val notificationManager = getSystemService(android.app.NotificationManager::class.java)
        notificationManager.notify(com.jarvis.core.Constants.NOTIFICATION_ID, notification)
    }
    
    override fun onDestroy() {
        super.onDestroy()
        
        // Orchestrator'ı temizle
        orchestrator?.release()
        orchestrator = null
        
        // Update manager'ı temizle
        updateManager?.release()
        updateManager = null
        
        Log.d(TAG, "JarvisService durduruldu")
    }
    
    override fun onBind(intent: Intent?): IBinder? {
        super.onBind(intent)
        return null
    }
    
    companion object {
        private const val TAG = "JarvisService"
    }
}

