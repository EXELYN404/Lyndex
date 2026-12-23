package com.exelyn.lyndex.domain.service.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class DirectMessageNotificationWorkManager(private val context: Context) {

    fun ensureBaseline() {
        val prefs = context.getSharedPreferences(
            DirectMessageNotificationTask.PREFS,
            Context.MODE_PRIVATE
        )
        if (!prefs.contains(DirectMessageNotificationTask.BASELINE_KEY)) {
            prefs.edit()
                .putLong(DirectMessageNotificationTask.BASELINE_KEY, System.currentTimeMillis())
                .apply()
        }
    }

    fun ensurePeriodic() {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<DirectMessageNotificationTask>(15, TimeUnit.MINUTES)
                .setConstraints(networkConstraints())
                .build()
        )
    }

    fun checkNow() {
        val request: OneTimeWorkRequest = OneTimeWorkRequestBuilder<DirectMessageNotificationTask>()
            .setConstraints(networkConstraints())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            CHECK_NOW_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun networkConstraints() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    private companion object {
        const val PERIODIC_WORK = "lyndex_dm_notifications"
        const val CHECK_NOW_WORK = "lyndex_dm_notifications_now"
    }
}
