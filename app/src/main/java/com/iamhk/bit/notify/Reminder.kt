package com.iamhk.bit.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.iamhk.bit.MainActivity
import com.iamhk.bit.R
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.data.TxType
import com.iamhk.bit.util.Fmt
import com.iamhk.bit.util.Tm
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object Reminder {
    private const val NAME = "bit_daily_reminder"

    fun schedule(ctx: Context) {
        if (!Prefs.reminderOn) {
            cancel(ctx)
            return
        }
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(Prefs.reminderHour, Prefs.reminderMinute)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Tm.ms(next) - Tm.now()
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay.coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(NAME)
    }
}

class ReminderWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        if (!Prefs.reminderOn) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel("bit_reminders", "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val d = Repo.data.value
        val endOfToday = Tm.dayStart(Tm.now()) + 24L * 3600_000L
        val due = d.planned.count { it.nextDue < endOfToday }
        val startToday = Tm.dayStart(Tm.now())
        val spent = d.txns.filter { it.type == TxType.EXPENSE && it.date >= startToday }.sumOf { it.amount }
        val text = buildString {
            if (spent > 0) append("Spent today: " + Fmt.money(spent) + ". ") else append("No expenses logged today. ")
            if (due > 0) append("$due planned payment" + (if (due > 1) "s" else "") + " due.")
        }.trim()
        val pi = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, "bit_reminders")
            .setSmallIcon(R.drawable.ic_stat_bit)
            .setContentTitle("Log your day in Bit")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(4107, n)
        return Result.success()
    }
}
