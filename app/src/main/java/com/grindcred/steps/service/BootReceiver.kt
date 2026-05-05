package com.grindcred.steps.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.grindcred.steps.data.local.LocalCacheManager
import com.grindcred.steps.service.overlay.OverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.i("BootReceiver", "Device rebooted, checking Watchdog state.")
            val cacheManager = LocalCacheManager(context)
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val state = cacheManager.stateFlow.first()
                    if (state.isWatchdogEnabled) {
                        Log.i("BootReceiver", "Watchdog was ON. Restarting OverlayService.")
                        val serviceIntent = Intent(context, OverlayService::class.java)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent)
                        } else {
                            context.startService(serviceIntent)
                        }
                    } else {
                        Log.i("BootReceiver", "Watchdog was OFF. Staying dormant.")
                    }
                } catch (e: Exception) {
                    Log.e("BootReceiver", "Failed to restart watchdog", e)
                }
            }
        }
    }
}
