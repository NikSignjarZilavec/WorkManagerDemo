package com.example.workmanagerdemo.workers

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf

class PeriodicCleanupWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    companion object {
        const val TAG = "PeriodicCleanupWorker"
    }

    override fun doWork(): Result {
        val now = System.currentTimeMillis()
        Log.d(TAG, "Periodično čiščenje izvedeno ob timestamp: $now")

        val prefs = applicationContext.getSharedPreferences("wm_demo_prefs", Context.MODE_PRIVATE)
        prefs.edit().putLong("last_cleanup_time", now).apply()

        return Result.success(workDataOf("KEY_RESULT_MSG" to "Periodično čiščenje izvedeno ob $now"))
    }
}
