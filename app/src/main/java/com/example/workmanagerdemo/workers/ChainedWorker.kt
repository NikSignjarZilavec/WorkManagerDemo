package com.example.workmanagerdemo.workers

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

class ChainedWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val TAG = "ChainedWorker"
    }

    override suspend fun doWork(): Result {
        val prevResult = inputData.getString(DataProcessingWorker.KEY_RESULT_MSG)
            ?: "Predhodno opravilo nima izhoda"

        Log.d(TAG, "Drugi korak verige prejel: $prevResult")

        for (i in 1..3) {
            setProgress(workDataOf(DataProcessingWorker.KEY_PROGRESS to (i * 33)))
            delay(500)
        }

        val finalMsg = "$prevResult ➔ [Drugi korak verige zaključen!]"
        return Result.success(workDataOf(DataProcessingWorker.KEY_RESULT_MSG to finalMsg))
    }
}
