package com.example.workmanagerdemo.workers

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

class DataProcessingWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_INPUT_TEXT = "KEY_INPUT_TEXT"
        const val KEY_RESULT_MSG = "KEY_RESULT_MSG"
        const val KEY_PROGRESS = "KEY_PROGRESS"
        const val TAG = "DataProcessingWorker"
    }

    override suspend fun doWork(): Result {
        val inputText = inputData.getString(KEY_INPUT_TEXT) ?: "Standardno opravilo"
        Log.d(TAG, "Začetek dela za: $inputText (Poskus št: $runAttemptCount)")

        // Prikaz obravnave izjem in nepravilnih vhodov (Failure handling)
        if (inputText.equals("FAIL", ignoreCase = true)) {
            Log.e(TAG, "Napaka: Vsiljena napaka s strani uporabnika.")
            val errorData = workDataOf(KEY_RESULT_MSG to "Napaka: Vsiljena neuspešna obdelava (Result.failure)!")
            return Result.failure(errorData)
        }

        // Prikaz ponovnega poskusa (Retry handling)
        if (inputText.equals("RETRY", ignoreCase = true) && runAttemptCount < 2) {
            Log.w(TAG, "Opozorilo: Zahtevan ponovni poskus. (Poskus $runAttemptCount)")
            return Result.retry()
        }

        return try {
            // Simulacija dolgotrajne obdelave v ozadju s spremljanjem napredka (Progress updates)
            for (progress in 1..5) {
                val percentage = progress * 20
                setProgress(workDataOf(KEY_PROGRESS to percentage))
                delay(600)
            }

            val outputMessage = "Uspešno obdelano: '$inputText' (Poskus $runAttemptCount)"
            val outputData = workDataOf(
                KEY_RESULT_MSG to outputMessage,
                KEY_PROGRESS to 100
            )
            Log.d(TAG, "Konec dela: $outputMessage")
            Result.success(outputData)
        } catch (e: Exception) {
            Log.e(TAG, "Ujeta izjema med izvajanjem: ${e.localizedMessage}", e)
            Result.failure(workDataOf(KEY_RESULT_MSG to "Izjema: ${e.localizedMessage}"))
        }
    }
}
