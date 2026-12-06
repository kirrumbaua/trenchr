package sh.kakarot.trenchr.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import sh.kakarot.trenchr.data.AlertStore
import sh.kakarot.trenchr.data.TrenchrApiClient
import sh.kakarot.trenchr.domain.AlertEvaluator
import sh.kakarot.trenchr.domain.WidgetWatchSnapshot
import sh.kakarot.trenchr.widget.TrenchrWatchWidget

class AlertCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = AlertStore(applicationContext)
        val alerts = store.loadAlerts()
        val widgetSnap = store.loadWidgetSnapshot()

        val mints = buildSet {
            alerts.filter { it.enabled && it.triggeredAt == null }.forEach { add(it.mint) }
            widgetSnap?.mint?.let { add(it) }
        }.toList()

        if (mints.isEmpty()) return Result.success()

        return runCatching {
            val api = TrenchrApiClient()
            val snapshots = api.checkAlertSnapshots(mints)

            // Update pinned Glance home-screen widget snapshot
            if (widgetSnap != null) {
                val fresh = snapshots[widgetSnap.mint]
                if (fresh != null && fresh.priceUsd > 0.0) {
                    store.saveWidgetSnapshot(
                        WidgetWatchSnapshot(
                            mint = fresh.mint,
                            symbol = fresh.symbol.ifBlank { widgetSnap.symbol },
                            name = fresh.name.ifBlank { widgetSnap.name },
                            priceUsd = fresh.priceUsd,
                            priceChange24h = fresh.priceChange24h ?: widgetSnap.priceChange24h,
                            updatedAtMs = System.currentTimeMillis(),
                        )
                    )
                    TrenchrWatchWidget().updateAll(applicationContext)
                }
            }

            // Evaluate active alerts & send Android push notifications
            val triggered = AlertEvaluator.evaluate(alerts, snapshots)
            if (triggered.isNotEmpty()) {
                val triggeredIds = triggered.map { it.alert.id }.toSet()
                val now = System.currentTimeMillis()
                val updated = alerts.map { a ->
                    if (a.id in triggeredIds) a.copy(triggeredAt = now) else a
                }
                store.saveAlerts(updated)
                for (event in triggered) {
                    NotificationHelper.showAlertNotification(
                        context = applicationContext,
                        notificationId = event.alert.id.hashCode(),
                        mint = event.alert.mint,
                        title = event.title,
                        body = event.body,
                    )
                }
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_PERIODIC_NAME = "trenchr_alert_monitor"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<AlertCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req,
            )
        }

        fun runImmediateCheck(context: Context) {
            val req = OneTimeWorkRequestBuilder<AlertCheckWorker>().build()
            WorkManager.getInstance(context.applicationContext).enqueue(req)
        }
    }
}
