package com.example.workmanagerdemo

import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.workmanagerdemo.databinding.ActivityMainBinding
import java.util.Date
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val workManager by lazy { WorkManager.getInstance(this) }

    private val needsInternet = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.buttonOneTime.setOnClickListener { startOneTime(WEATHER_URL) }
        binding.buttonChain.setOnClickListener { startChain() }
        binding.buttonError.setOnClickListener { startOneTime(BROKEN_URL) }
        binding.buttonPeriodic.setOnClickListener { startPeriodic() }
        binding.buttonCancel.setOnClickListener { workManager.cancelAllWork() }

        // Stanje je shranjeno v bazi WorkManagerja, zato se prikaže tudi po ponovnem zagonu aplikacije.
        workManager.getWorkInfosForUniqueWorkLiveData(WORK_ONE_TIME).observe(this) { works ->
            binding.textOneTimeState.text = describe(works)
        }
        workManager.getWorkInfosForUniqueWorkLiveData(WORK_PERIODIC).observe(this) { works ->
            binding.textPeriodicState.text = describe(works)
        }
    }

    /** 1. Enkratno opravilo, ki počaka na internet. Napačen naslov prikaže izjemo in ponovni poskus. */
    private fun startOneTime(url: String) {
        workManager.enqueueUniqueWork(WORK_ONE_TIME, ExistingWorkPolicy.REPLACE, weatherRequest(url))
    }

    /** 2. Veriga: drugo opravilo se začne po uspehu prvega in dobi njegov rezultat. */
    private fun startChain() {
        workManager
            .beginUniqueWork(WORK_ONE_TIME, ExistingWorkPolicy.REPLACE, weatherRequest(WEATHER_URL))
            .then(OneTimeWorkRequestBuilder<AdviceWorker>().build())
            .enqueue()
    }

    /** 4. Periodično opravilo; 15 minut je najkrajši dovoljeni interval. */
    private fun startPeriodic() {
        val request = PeriodicWorkRequestBuilder<WeatherWorker>(15, TimeUnit.MINUTES)
            .setConstraints(needsInternet)
            .setInputData(workDataOf(WeatherWorker.KEY_URL to WEATHER_URL))
            .build()
        workManager.enqueueUniquePeriodicWork(WORK_PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun weatherRequest(url: String): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<WeatherWorker>()
            .setConstraints(needsInternet)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
            .setInputData(workDataOf(WeatherWorker.KEY_URL to url))
            .build()

    private fun describe(works: List<WorkInfo>): String =
        if (works.isEmpty()) {
            getString(R.string.state_none)
        } else {
            works.sortedByDescending { isWeather(it) }.joinToString("\n\n") { describe(it) }
        }

    private fun describe(work: WorkInfo): String {
        val name = getString(if (isWeather(work)) R.string.work_weather else R.string.work_advice)
        val detail = work.outputData.getString(WeatherWorker.KEY_MESSAGE) ?: when (work.state) {
            WorkInfo.State.ENQUEUED -> when {
                work.runAttemptCount > 0 -> getString(R.string.detail_retry, work.runAttemptCount)
                work.nextScheduleTimeMillis > System.currentTimeMillis() -> getString(
                    R.string.detail_next_run,
                    DateFormat.getTimeFormat(this).format(Date(work.nextScheduleTimeMillis))
                )
                else -> getString(R.string.detail_waiting)
            }
            WorkInfo.State.BLOCKED -> getString(R.string.detail_blocked)
            else -> null
        }
        return listOfNotNull("$name: ${work.state}", detail).joinToString("\n")
    }

    private fun isWeather(work: WorkInfo): Boolean = WeatherWorker::class.java.name in work.tags

    private companion object {
        const val WORK_ONE_TIME = "oneTime"
        const val WORK_PERIODIC = "periodic"
        const val WEATHER_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=46.55&longitude=15.65&current=temperature_2m"
        const val BROKEN_URL = "https://napaka.invalid"
    }
}
