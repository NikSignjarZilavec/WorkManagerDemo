package com.example.workmanagerdemo

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.workmanagerdemo.databinding.ActivityMainBinding
import com.example.workmanagerdemo.workers.ChainedWorker
import com.example.workmanagerdemo.workers.DataProcessingWorker
import com.example.workmanagerdemo.workers.PeriodicCleanupWorker
import java.util.UUID
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var workManager: WorkManager
    private var currentWorkId: UUID? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        workManager = WorkManager.getInstance(applicationContext)

        setupClickListeners()
    }

    private fun buildConstraints(): Constraints {
        val builder = Constraints.Builder()
        if (binding.cbRequireNetwork.isChecked) {
            builder.setRequiredNetworkType(NetworkType.CONNECTED)
        }
        if (binding.cbRequireCharging.isChecked) {
            builder.setRequiresCharging(true)
        }
        return builder.build()
    }

    private fun setupClickListeners() {
        binding.btnStartOneTimeWork.setOnClickListener {
            startOneTimeWork("Standardni Podatki (Enkratno opravilo)")
        }

        binding.btnStartChainedWork.setOnClickListener {
            startChainedWork()
        }

        binding.btnSimulateFailure.setOnClickListener {
            // "FAIL" povzroči Result.failure() v DataProcessingWorker
            startOneTimeWork("FAIL")
        }

        binding.btnSimulateRetry.setOnClickListener {
            // "RETRY" povzroči Result.retry() v DataProcessingWorker (poskus 1 retry, nato uspeh)
            startOneTimeWorkWithRetry("RETRY")
        }

        binding.btnStartPeriodicWork.setOnClickListener {
            startPeriodicWork()
        }

        binding.btnCancelAllWork.setOnClickListener {
            cancelAllWork()
        }
    }

    private fun startOneTimeWork(inputText: String) {
        val inputData = workDataOf(DataProcessingWorker.KEY_INPUT_TEXT to inputText)

        val workRequest = OneTimeWorkRequestBuilder<DataProcessingWorker>()
            .setConstraints(buildConstraints())
            .setInputData(inputData)
            .build()

        currentWorkId = workRequest.id
        appendLog("\n➔ Poslano OneTimeWorkRequest (ID: ${workRequest.id.toString().take(8)}...)")
        appendLog("   Vhodni podatek: '$inputText'")

        workManager.enqueue(workRequest)
        observeWork(workRequest.id)
    }

    private fun startOneTimeWorkWithRetry(inputText: String) {
        val inputData = workDataOf(DataProcessingWorker.KEY_INPUT_TEXT to inputText)

        val workRequest = OneTimeWorkRequestBuilder<DataProcessingWorker>()
            .setConstraints(buildConstraints())
            .setInputData(inputData)
            .setBackoffCriteria(
                BackoffPolicy.LINEAR,
                10,
                TimeUnit.SECONDS
            )
            .build()

        currentWorkId = workRequest.id
        appendLog("\n➔ Poslano OneTimeWork z Retry politiko (Linear 10s)")
        appendLog("   Vhodni podatek: '$inputText'")

        workManager.enqueue(workRequest)
        observeWork(workRequest.id)
    }

    private fun startChainedWork() {
        val step1Data = workDataOf(DataProcessingWorker.KEY_INPUT_TEXT to "Korak 1 Verige")

        val step1Request = OneTimeWorkRequestBuilder<DataProcessingWorker>()
            .setConstraints(buildConstraints())
            .setInputData(step1Data)
            .build()

        val step2Request = OneTimeWorkRequestBuilder<ChainedWorker>()
            .build()

        currentWorkId = step2Request.id
        appendLog("\n➔ Poslana veriga opravil: Korak 1 ➔ Korak 2")

        workManager.beginWith(step1Request)
            .then(step2Request)
            .enqueue()

        observeWork(step1Request.id, "Korak 1")
        observeWork(step2Request.id, "Korak 2")
    }

    private fun startPeriodicWork() {
        val periodicRequest = PeriodicWorkRequestBuilder<PeriodicCleanupWorker>(
            15, TimeUnit.MINUTES
        ).setConstraints(buildConstraints())
            .build()

        appendLog("\n➔ Registrirano Periodično Opravilo (vsakih 15 minut)")
        workManager.enqueueUniquePeriodicWork(
            "PeriodicCleanupWork",
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest
        )

        Toast.makeText(this, "Periodično opravilo (15 min) registrirano!", Toast.LENGTH_SHORT).show()
    }

    private fun cancelAllWork() {
        workManager.cancelAllWork()
        binding.progressBar.progress = 0
        binding.tvWorkState.text = "Stanje: PREKLICANO (CANCELLED)"
        appendLog("\n✖ Vsa opravila so bila preklicana!")
        Toast.makeText(this, "Vsa opravila preklicana", Toast.LENGTH_SHORT).show()
    }

    private fun observeWork(id: UUID, label: String = "Opravilo") {
        workManager.getWorkInfoByIdLiveData(id).observe(this) { workInfo ->
            if (workInfo == null) return@observe

            val state = workInfo.state
            binding.tvWorkState.text = "Stanje [$label]: $state"

            // Napredek (Progress)
            val progress = workInfo.progress.getInt(DataProcessingWorker.KEY_PROGRESS, 0)
            binding.progressBar.progress = progress

            when (state) {
                WorkInfo.State.ENQUEUED -> {
                    appendLog("   [$label] Stanje: ENQUEUED (V čakalni vrsti)")
                }
                WorkInfo.State.RUNNING -> {
                    appendLog("   [$label] Stanje: RUNNING (Napredek: $progress%)")
                }
                WorkInfo.State.SUCCEEDED -> {
                    val resultMsg = workInfo.outputData.getString(DataProcessingWorker.KEY_RESULT_MSG)
                        ?: "Brez sporočila"
                    appendLog("   ✔ [$label] SUCCEEDED: $resultMsg")
                }
                WorkInfo.State.FAILED -> {
                    val errorMsg = workInfo.outputData.getString(DataProcessingWorker.KEY_RESULT_MSG)
                        ?: "Neznana napaka"
                    appendLog("   ✖ [$label] FAILED: $errorMsg")
                }
                WorkInfo.State.BLOCKED -> {
                    appendLog("   [$label] Stanje: BLOCKED (Čakanje na verigo ali pogoje)")
                }
                WorkInfo.State.CANCELLED -> {
                    appendLog("   [$label] Stanje: CANCELLED")
                }
            }
        }
    }

    private fun appendLog(message: String) {
        val currentText = binding.tvLogOutput.text.toString()
        val newText = "$currentText\n$message"
        binding.tvLogOutput.text = newText
    }
}
