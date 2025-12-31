package com.jarvis.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * GitHub Releases kullanarak OTA güncelleme yöneticisi
 * GitHub API ile en son release'i kontrol eder ve APK indirir
 */
class GitHubUpdateManager(
    private val context: Context,
    private val owner: String,  // GitHub kullanıcı adı veya organizasyon
    private val repo: String    // Repository adı
) {
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val githubApiBase = "https://api.github.com"
    
    interface UpdateCallback {
        fun onUpdateAvailable(versionName: String, versionCode: Int, downloadUrl: String, releaseNotes: String)
        fun onUpdateDownloading(progress: Int)
        fun onUpdateDownloaded(apkFile: File)
        fun onUpdateInstalled()
        fun onError(error: String)
    }
    
    /**
     * GitHub'dan en son release'i kontrol et
     */
    suspend fun checkForUpdate(): GitHubRelease? = withContext(Dispatchers.IO) {
        try {
            val url = URL("$githubApiBase/repos/$owner/$repo/releases/latest")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/vnd.github.v3+json")
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            
            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.e(TAG, "GitHub API hatası: HTTP $responseCode")
                return@withContext null
            }
            
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            
            val tagName = json.getString("tag_name")
            val name = json.optString("name", tagName)
            val body = json.optString("body", "")
            val publishedAt = json.getString("published_at")
            
            // Assets'ten APK'yı bul
            val assets = json.getJSONArray("assets")
            var apkUrl: String? = null
            var apkSize: Long = 0
            
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val assetName = asset.getString("name")
                val contentType = asset.optString("content_type", "")
                
                if (assetName.endsWith(".apk") || contentType.contains("application/vnd.android.package-archive")) {
                    apkUrl = asset.getString("browser_download_url")
                    apkSize = asset.getLong("size")
                    break
                }
            }
            
            if (apkUrl == null) {
                Log.e(TAG, "APK dosyası bulunamadı")
                return@withContext null
            }
            
            // Tag name'den version code çıkar (örn: v1.1 -> 1.1 -> 11)
            val versionCode = extractVersionCode(tagName)
            
            // Mevcut versiyon ile karşılaştır
            val currentVersionCode = context.packageManager
                .getPackageInfo(context.packageName, 0).longVersionCode.toInt()
            
            if (versionCode > currentVersionCode) {
                Log.d(TAG, "Yeni versiyon bulundu: $name (code: $versionCode)")
                return@withContext GitHubRelease(
                    tagName = tagName,
                    name = name,
                    versionCode = versionCode,
                    versionName = extractVersionName(tagName),
                    downloadUrl = apkUrl,
                    releaseNotes = body,
                    publishedAt = publishedAt,
                    apkSize = apkSize
                )
            } else {
                Log.d(TAG, "Güncel versiyon: $currentVersionCode")
                return@withContext null
            }
        } catch (e: Exception) {
            Log.e(TAG, "GitHub release kontrolü hatası", e)
            return@withContext null
        }
    }
    
    /**
     * Tag name'den version code çıkar
     * Örnek: "v1.2.3" -> 123, "1.0" -> 10
     */
    private fun extractVersionCode(tagName: String): Int {
        // "v" prefix'ini kaldır
        val version = tagName.removePrefix("v").removePrefix("V")
        
        // Noktaları kaldır ve sayıya çevir
        val parts = version.split(".")
        var code = 0
        
        for (i in parts.indices) {
            val part = parts[i].toIntOrNull() ?: 0
            code = code * 100 + part // Her bölüm için 2 basamak
        }
        
        return code
    }
    
    /**
     * Tag name'den version name çıkar
     */
    private fun extractVersionName(tagName: String): String {
        return tagName.removePrefix("v").removePrefix("V")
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
                    context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS),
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
    fun checkAndUpdate(callback: UpdateCallback) {
        scope.launch {
            try {
                val release = checkForUpdate()
                
                if (release != null) {
                    withContext(Dispatchers.Main) {
                        callback.onUpdateAvailable(
                            release.versionName,
                            release.versionCode,
                            release.downloadUrl,
                            release.releaseNotes
                        )
                    }
                    
                    // Otomatik indir
                    downloadApk(release.downloadUrl, object : UpdateCallback {
                        override fun onUpdateAvailable(
                            versionName: String,
                            versionCode: Int,
                            downloadUrl: String,
                            releaseNotes: String
                        ) {
                            callback.onUpdateAvailable(versionName, versionCode, downloadUrl, releaseNotes)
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
    
    data class GitHubRelease(
        val tagName: String,
        val name: String,
        val versionCode: Int,
        val versionName: String,
        val downloadUrl: String,
        val releaseNotes: String,
        val publishedAt: String,
        val apkSize: Long
    )
    
    companion object {
        private const val TAG = "GitHubUpdateManager"
    }
}

