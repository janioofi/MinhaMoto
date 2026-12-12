package com.janioofi.minhamoto

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.janioofi.minhamoto.data.MinhaMotoDatabase
import com.janioofi.minhamoto.data.ReminderEntity
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class ReminderNotifications(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val dao = MinhaMotoDatabase.get(applicationContext).dao()
        val vehicles = dao.allVehicles().associateBy { it.id }
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Lembretes do veículo", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        dao.allReminders().filter { it.status != "DONE" }.forEach { reminder ->
            val vehicle = vehicles[reminder.vehicleId] ?: return@forEach
            val message = reminderMessage(reminder, vehicle.currentOdometerKm) ?: return@forEach
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(com.janioofi.minhamoto.R.mipmap.ic_launcher)
                .setContentTitle(reminder.title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(applicationContext).notify(reminder.id.hashCode(), notification)
        }
        return Result.success()
    }

    private fun reminderMessage(reminder: ReminderEntity, currentKm: Int?): String? {
        val today = LocalDate.now()
        val dueDate = reminder.dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val dateTriggered = dueDate != null && !today.isBefore(dueDate.minusDays(reminder.leadDays.toLong()))
        val kmTriggered = currentKm != null && reminder.dueOdometerKm != null &&
            currentKm >= reminder.dueOdometerKm - reminder.leadKm
        if (!dateTriggered && !kmTriggered) return null
        val dateMessage = if (dateTriggered) {
            if (today >= dueDate) "data vencida em $dueDate" else "data prevista para $dueDate se aproximando"
        } else null
        val kmMessage = if (kmTriggered) {
            val dueKm = reminder.dueOdometerKm!!
            if (currentKm!! >= dueKm) "quilometragem atingiu $dueKm km" else "faltam ${dueKm - currentKm} km para $dueKm km"
        } else null
        return listOfNotNull(dateMessage, kmMessage).joinToString(" e ").replaceFirstChar { it.uppercase() } + "."
    }

    companion object {
        private const val CHANNEL_ID = "vehicle_reminders"
        private const val WORK_NAME = "daily_vehicle_reminders"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderNotifications>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
            WorkManager.getInstance(context).enqueueUniqueWork(
                "$WORK_NAME-initial",
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<ReminderNotifications>().build()
            )
        }
    }
}
