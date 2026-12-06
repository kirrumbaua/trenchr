package sh.kakarot.trenchr.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import sh.kakarot.trenchr.R

/**
 * Short-lived foreground keep-alive used strictly during active Mobile Wallet Adapter
 * handshakes so OEM background freezers (e.g. XOS Usf_Hiber, MIUI, ColorOS) cannot
 * suspend Trenchr's localhost WebSocket client while a wallet cold-starts or awaits approval.
 */
class MwaKeepAliveService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        ensureChannel()
        val notification = buildNotification()
        runCatching {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        }.onFailure {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopForegroundCompat()
        stopSelf()
    }

    private fun stopForegroundCompat() {
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Wallet session",
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = "Keeps Solana Mobile Wallet Adapter active during approval."
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_SECRET
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Trenchr")
            .setContentText("Waiting for Solana wallet approval")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "trenchr_wallet_session"
        private const val NOTIFICATION_ID = 4109
        private const val ACTION_START = "sh.kakarot.trenchr.action.MWA_KEEPALIVE_START"
        private const val ACTION_STOP = "sh.kakarot.trenchr.action.MWA_KEEPALIVE_STOP"

        fun start(context: Context) {
            runCatching {
                val appCtx = context.applicationContext
                val intent = Intent(appCtx, MwaKeepAliveService::class.java).setAction(ACTION_START)
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                val appCtx = context.applicationContext
                appCtx.stopService(Intent(appCtx, MwaKeepAliveService::class.java))
            }
        }
    }
}
