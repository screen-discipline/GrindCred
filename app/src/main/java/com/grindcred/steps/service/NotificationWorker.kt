package com.grindcred.steps.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.grindcred.steps.data.local.LocalCacheManager
import com.grindcred.steps.utils.helpers.NotificationHelper
import com.grindcred.steps.utils.helpers.PermissionUtils
import kotlinx.coroutines.flow.first

class NotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        // If they did not grant push notifications, just finish successfully without spam
        if (!PermissionUtils.hasNotificationsPermission(context)) {
            return Result.success()
        }

        try {
            val cacheManager = LocalCacheManager(context)
            val currentState = cacheManager.stateFlow.first()

            val title = "GrindCred"
            val message = if (currentState.isWatchdogEnabled) {
                "Take a quick walk and earn your screen time 🚶‍♂️"
            } else {
                "Your focus journey is waiting—start now with GrindCred"
            }

            NotificationHelper.sendNotification(
                context = context,
                id = NotificationHelper.NOTIFICATION_ID_REMINDER,
                title = title,
                message = message
            )

            return Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.retry()
        }
    }
}
