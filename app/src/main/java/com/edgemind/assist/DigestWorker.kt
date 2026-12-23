package com.edgemind.assist

import android.content.Context
import androidx.work.*
import com.edgemind.AppGraph
import com.edgemind.llm.GenParams
import com.edgemind.llm.RoutePolicy
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.withTimeout
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Builds the daily summary (LLM, with a rule-based fallback) and posts it as a notification. */
class DigestWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val settings = AppGraph.store(ctx)
        val now = System.currentTimeMillis()
        val items = NotifStore.get(ctx).since(now - DAY)
        val events = CalendarSource.upcoming(ctx, now, now + DAY)

        // Privacy: notification content stays on-device unless the user opted in to cloud digests.
        val policy = if (settings.digestAllowCloud) settings.routePolicy else RoutePolicy.LOCAL_ONLY
        val overview = if (items.isEmpty()) null else runCatching {
            withTimeout(3 * 60_000) {
                AppGraph.router(ctx)
                    .chat(Digest.messages(items, events, now), policy, GenParams(temperature = 0.2, maxTokens = 120))
                    .fold("") { acc, s -> acc + s }
                    .trim()
            }
        }.getOrNull()
        val text = Digest.compose(overview, items, events)

        settings.lastDigest = text
        settings.lastDigestTime = now
        Alerts.digest(ctx, text)
        return Result.success()
    }

    companion object {
        private const val DAY = 24 * 60 * 60_000L
        private const val UNIQUE = "daily-digest"

        /** (Re)schedules the digest for [hour]:00 every day; hour < 0 disables it. */
        fun schedule(context: Context, hour: Int) {
            val wm = WorkManager.getInstance(context)
            if (hour < 0) { wm.cancelUniqueWork(UNIQUE); return }
            val req = PeriodicWorkRequestBuilder<DigestWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delayUntil(hour, System.currentTimeMillis()), TimeUnit.MILLISECONDS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
            wm.enqueueUniquePeriodicWork(UNIQUE, ExistingPeriodicWorkPolicy.UPDATE, req)
        }

        fun runNow(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "digest-now", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<DigestWorker>().build(),
            )
        }

        internal fun delayUntil(hour: Int, now: Long): Long {
            val c = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
            }
            return c.timeInMillis - now
        }
    }
}
