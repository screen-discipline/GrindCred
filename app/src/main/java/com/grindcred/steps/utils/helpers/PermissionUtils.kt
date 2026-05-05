package com.grindcred.steps.utils.helpers

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat

object PermissionUtils {
    private const val TAG = "PermissionUtils"

    /**
     * Checks if the app has PACKAGE_USAGE_STATS permission.
     */
    fun hasUsageStatsPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            if (appOps == null) {
                Log.e(TAG, "AppOpsManager is null")
                return false
            }

            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while checking usage stats permission", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected exception while checking usage stats permission", e)
            false
        }
    }

    /**
     * Checks if the app has SYSTEM_ALERT_WINDOW (overlay) permission.
     */
    fun hasOverlayPermission(context: Context): Boolean {
        return try {
            Settings.canDrawOverlays(context)
        } catch (e: NoSuchMethodError) {
            Log.e(TAG, "Method canDrawOverlays not found", e)
            true // Fallback for extremely old or customized Androids if the api is missing
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected exception while checking overlay permission", e)
            false
        }
    }

    /**
     * Checks if the app has notification permission.
     * Required for Android 13+ (API 33).
     */
    fun hasNotificationsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // Android 12 and below don't have the runtime permission requirement
            true
        }
    }
}
