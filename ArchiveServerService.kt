package dz.archive.inventory

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder

class ArchiveServerService : Service() {
    private var server: ArchiveHttpServer? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(41, makeNotification())
        try {
            if (server == null) {
                val store = ArchiveStore(applicationContext)
                server = ArchiveHttpServer(applicationContext, store).also { it.start(10_000, false) }
            }
        } catch (_: Exception) { stopSelf() }
    }

    private fun makeNotification(): Notification {
        val channelId = "archive_server"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "خادم جرد الأرشيف", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(this, channelId) else Notification.Builder(this)
        return builder.setContentTitle("جرد الأرشيف")
            .setContentText("خادم المزامنة المحلي يعمل على المنفذ 8080")
            .setSmallIcon(android.R.drawable.ic_menu_save)
            .setOngoing(true)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        try { server?.stop() } catch (_: Exception) {}
        server = null
        super.onDestroy()
    }
}
