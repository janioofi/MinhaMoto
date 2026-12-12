package com.janioofi.minhamoto

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.tasks.Tasks
import com.janioofi.minhamoto.data.MinhaMotoDatabase
import java.io.IOException
import java.util.concurrent.TimeUnit

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val preferences = applicationContext.getSharedPreferences("cloud", Context.MODE_PRIVATE)
            val scriptUrl = preferences.getString("apps_script_url", "").orEmpty()
            val scriptToken = preferences.getString("apps_script_token", "").orEmpty()
            val spreadsheetId = preferences.getString("sheet_id", "").orEmpty()
            if (scriptUrl.isNotBlank()) {
                AppsScriptSync(MinhaMotoDatabase.get(applicationContext))
                    .sync(scriptUrl, scriptToken, spreadsheetId)
                setStatus("Publicado na planilha em segundo plano")
                return Result.success()
            }

            val auth = Tasks.await(
                Identity.getAuthorizationClient(applicationContext).authorize(googleAuthorizationRequest()),
                45,
                TimeUnit.SECONDS
            )
            if (auth.hasResolution() || auth.accessToken.isNullOrBlank()) {
                return fail("Abra o app e autorize novamente a conta Google para sincronizar.")
            }
            GoogleSheetsSync(applicationContext, MinhaMotoDatabase.get(applicationContext))
                .sync(auth.accessToken!!, spreadsheetId)
            setStatus("Sincronizado em segundo plano")
            Result.success()
        } catch (error: IOException) {
            if (runAttemptCount < MAX_RETRIES) Result.retry()
            else fail("Falha de rede após $MAX_RETRIES tentativas: ${error.message}")
        } catch (error: Exception) {
            fail(error.message ?: "Falha inesperada na sincronização.")
        }
    }

    private fun fail(message: String): Result {
        setStatus("Sincronização pendente: $message")
        return Result.failure(workDataOf("error" to message))
    }

    private fun setStatus(message: String) {
        applicationContext.getSharedPreferences("cloud", Context.MODE_PRIVATE)
            .edit().putString("sync_status", message).apply()
    }

    companion object {
        private const val WORK_NAME = "minha_moto_sheets_sync"
        private const val PERIODIC_WORK_NAME = "minha_moto_periodic_sheets_sync"
        private const val MAX_RETRIES = 5

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val oneTime = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                oneTime
            )
        }

        fun schedulePeriodic(context: Context) {
            val periodic = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, periodic)
        }
    }
}
