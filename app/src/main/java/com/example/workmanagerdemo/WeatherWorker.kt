package com.example.workmanagerdemo

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.URL

/** Prenese trenutno temperaturo. Ob napaki omrežja poskusi še enkrat, nato javi neuspeh. */
class WeatherWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val url = inputData.getString(KEY_URL) ?: return Result.failure()
        delay(DEMO_DELAY_MILLIS) // Samo za demo, da je stanje RUNNING vidno.

        return try {
            val temperature = fetchTemperature(url)
            Result.success(
                workDataOf(
                    KEY_TEMPERATURE to temperature,
                    KEY_MESSAGE to applicationContext.getString(R.string.result_weather, temperature)
                )
            )
        } catch (e: IOException) {
            if (runAttemptCount + 1 < MAX_ATTEMPTS) {
                Result.retry()
            } else {
                Result.failure(workDataOf(KEY_MESSAGE to "${e.javaClass.simpleName}: ${e.message}"))
            }
        }
    }

    private suspend fun fetchTemperature(url: String): Double = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection().apply {
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
        }
        val json = connection.getInputStream().bufferedReader().use { it.readText() }
        JSONObject(json).getJSONObject("current").getDouble("temperature_2m")
    }

    companion object {
        const val KEY_URL = "url"
        const val KEY_TEMPERATURE = "temperature"
        const val KEY_MESSAGE = "message"

        private const val MAX_ATTEMPTS = 2
        private const val DEMO_DELAY_MILLIS = 2_000L
        private const val TIMEOUT_MILLIS = 10_000
    }
}
