package com.example.workmanagerdemo

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf

/** Drugi korak verige: iz temperature, ki jo vrne [WeatherWorker], pripravi nasvet. */
class AdviceWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val temperature = inputData.getDouble(WeatherWorker.KEY_TEMPERATURE, Double.NaN)
        val adviceRes = when {
            temperature.isNaN() -> return Result.failure()
            temperature < COLD_LIMIT -> R.string.advice_cold
            temperature < WARM_LIMIT -> R.string.advice_mild
            else -> R.string.advice_warm
        }
        return Result.success(workDataOf(WeatherWorker.KEY_MESSAGE to applicationContext.getString(adviceRes)))
    }

    private companion object {
        const val COLD_LIMIT = 10
        const val WARM_LIMIT = 20
    }
}
