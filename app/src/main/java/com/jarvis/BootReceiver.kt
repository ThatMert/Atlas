package com.jarvis

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * BOOT_COMPLETED broadcast receiver
 * Sistem açılışında JarvisService'i foreground service olarak başlatır
 */
class BootReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "Boot completed, JarvisService başlatılıyor")
            
            val serviceIntent = Intent(context, JarvisService::class.java)
            ContextCompat.startForegroundService(context, serviceIntent)
        }
    }
    
    companion object {
        private const val TAG = "BootReceiver"
    }
}

