package com.jarvis.core

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * OTA (Over-The-Air) güncelleme yöneticisi
 * Servis üzerinden versiyon kontrolü yapar ve APK indirip yükler
 */
class UpdateManager(private val context: Context) {
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    interface UpdateCallback {
        fun onUpdateAvailable(versionName: String, versionCode: Int, downloadUrl: String)
        fun onUpdateDownloading(progress: Int)
        fun onUpdateDownloaded(apkFile: File)
        fun onUpdateInstalled()
        fun onError(error: String)
    }
    
    /**
     * Güncelleme kontrolü yap
     * @param updateUrl API endpoint URL (JSON döndürmeli)
     */
    suspend fun checkForUpdate(updateUrl: String): UpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val url = URL(updateUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            
            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.e(TAG, "Update check failed: HTTP $responseCode")
                return@withContext null
            }
            
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            
            val versionCode = json.getInt("versionCode")
            val versionName = json.getString("versionName")
            val downloadUrl = json.getString("downloadUrl")
            val minVersionCode = json.optInt("minVersionCode", 0)
            val releaseNotes = json.optString("releaseNotes", "")
            val forceUpdate = json.optBoolean("forceUpdate", false)
            
            val currentVersionCode = context.packageManager
                .getPackageInfo(context.packageName, 0).longVersionCode.toInt()
            
            if (versionCode > currentVersionCode) {
                Log.d(TAG, "Yeni versiyon bulundu: $versionName ($versionCode)")
                return@withContext UpdateInfo(
                    versionCode = versionCode,
                    versionName = versionName,
                    downloadUrl = downloadUrl,
                    minVersionCode = minVersionCode,
                    releaseNotes = releaseNotes,
                    forceUpdate = forceUpdate
                )
            } else {
                Log.d(TAG, "Güncel versiyon: $currentVersionCode")
                return@withContext null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Update check hatası", e)
            return@withContext null
        }
    }
    
    /**
     * APK'yı indir
     */
    fun downloadApk(
        downloadUrl: String,
        callback: UpdateCallback
    ) {
        scope.launch {
            try {
                val url = URL(downloadUrl)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 30000
                connection.readTimeout = 30000
                
                val contentLength = connection.contentLength
                val inputStream = connection.inputStream
                
                // APK dosyasını kaydet
                val apkFile = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                    "jarvis-update.apk"
                )
                
                // Eski APK'yı sil
                if (apkFile.exists()) {
                    apkFile.delete()
                }
                
                FileOutputStream(apkFile).use { output ->
                    val buffer = ByteArray(8192)
                    var totalBytesRead = 0
                    var bytesRead: Int
                    
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalBytesRead += bytesRead
                        
                        // Progress callback
                        if (contentLength > 0) {
                            val progress = (totalBytesRead * 100 / contentLength).toInt()
                            withContext(Dispatchers.Main) {
                                callback.onUpdateDownloading(progress)
                            }
                        }
                    }
                }
                
                inputStream.close()
                
                Log.d(TAG, "APK indirildi: ${apkFile.absolutePath}")
                withContext(Dispatchers.Main) {
                    callback.onUpdateDownloaded(apkFile)
                }
            } catch (e: Exception) {
                Log.e(TAG, "APK indirme hatası", e)
                withContext(Dispatchers.Main) {
                    callback.onError("İndirme hatası: ${e.message}")
                }
            }
        }
    }
    
    /**
     * APK'yı yükle
     */
    fun installApk(apkFile: File) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    // Android 7.0+ için FileProvider kullan
                    val apkUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        apkFile
                    )
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    // Eski Android versiyonları
                    setDataAndType(Uri.fromFile(apkFile), "application/vnd.android.package-archive")
                }
            }
            
            context.startActivity(intent)
            Log.d(TAG, "APK yükleme başlatıldı")
        } catch (e: Exception) {
            Log.e(TAG, "APK yükleme hatası", e)
            throw RuntimeException("APK yüklenemedi: ${e.message}", e)
        }
    }
    
    /**
     * Güncelleme kontrolü ve indirme akışı
     */
    fun checkAndUpdate(updateUrl: String, callback: UpdateCallback) {
        scope.launch {
            try {
                val updateInfo = checkForUpdate(updateUrl)
                
                if (updateInfo != null) {
                    withContext(Dispatchers.Main) {
                        callback.onUpdateAvailable(
                            updateInfo.versionName,
                            updateInfo.versionCode,
                            updateInfo.downloadUrl
                        )
                    }
                    
                    // Otomatik indir
                    downloadApk(updateInfo.downloadUrl, object : UpdateCallback {
                        override fun onUpdateAvailable(
                            versionName: String,
                            versionCode: Int,
                            downloadUrl: String
                        ) {
                            callback.onUpdateAvailable(versionName, versionCode, downloadUrl)
                        }
                        
                        override fun onUpdateDownloading(progress: Int) {
                            callback.onUpdateDownloading(progress)
                        }
                        
                        override fun onUpdateDownloaded(apkFile: File) {
                            callback.onUpdateDownloaded(apkFile)
                            // Otomatik yükle
                            installApk(apkFile)
                        }
                        
                        override fun onUpdateInstalled() {
                            callback.onUpdateInstalled()
                        }
                        
                        override fun onError(error: String) {
                            callback.onError(error)
                        }
                    })
                } else {
                    Log.d(TAG, "Güncelleme yok")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Güncelleme kontrolü hatası", e)
                withContext(Dispatchers.Main) {
                    callback.onError("Güncelleme kontrolü başarısız: ${e.message}")
                }
            }
        }
    }
    
    /**
     * Kaynakları serbest bırak
     */
    fun release() {
        scope.cancel()
    }
    
    data class UpdateInfo(
        val versionCode: Int,
        val versionName: String,
        val downloadUrl: String,
        val minVersionCode: Int = 0,
        val releaseNotes: String = "",
        val forceUpdate: Boolean = false
    )
    
    companion object {
        private const val TAG = "UpdateManager"
    }
}

