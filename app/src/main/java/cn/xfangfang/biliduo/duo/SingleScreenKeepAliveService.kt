package cn.xfangfang.biliduo.duo

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import cn.xfangfang.biliduo.R

/**
 * Keeps the process out of the cached-app freezer while bottom-single mode is
 * active. The Activity is deliberately parked behind the launcher/game, but its
 * Presentation owns the visible bottom UI; without a foreground service the
 * system freezes the process and the next touch ANRs.
 */
class SingleScreenKeepAliveService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "下屏单屏",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "下屏界面保持运行，上屏可用于游戏"
                    setShowBadge(false)
                }
            )
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_biliduo)
            .setContentTitle("Bili-Duo 下屏单屏")
            .setContentText("下屏界面保持运行，上屏可用于游戏")
            .setOngoing(true)
            .setSilent(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int =
        START_NOT_STICKY

    private companion object {
        const val CHANNEL_ID = "single_screen_keepalive"
        const val NOTIFICATION_ID = 0x0B11
    }
}
