
package dz.archive.inventory

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log

class ArchiveServerService : Service() {

    private var server: ArchiveHttpServer? = null

    companion object {
        private const val TAG = "ArchiveServerService"
        private const val PORT = 8080
        private const val NOTIFICATION_ID = 41
        private const val CHANNEL_ID = "archive_server"
    }

    override fun onCreate() {
        super.onCreate()

        try {
            startForeground(
                NOTIFICATION_ID,
                makeNotification()
            )

            val store = ArchiveStore(applicationContext)

            server = ArchiveHttpServer(
                applicationContext,
                store
            ).also {
                it.start(PORT, false)
            }

            Log.i(TAG, "Archive server started on port $PORT")

        } catch (e: Exception) {

            Log.e(TAG, "Failed to start archive server", e)

            stopSelf()
        }
    }

    private fun makeNotification(): Notification {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "خادم جرد الأرشيف",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }

        val builder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                Notification.Builder(this)
            }

        return builder
            .setContentTitle("جرد الأرشيف")
            .setContentText(
                "خادم المزامنة يعمل على المنفذ $PORT"
            )
            .setSmallIcon(android.R.drawable.ic_menu_save)
            .setOngoing(true)
            .build()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {

        try {
            server?.stop()
            Log.i(TAG, "Archive server stopped")

        } catch (e: Exception) {
            Log.e(TAG, "Error stopping archive server", e)
        }

        server = null

        super.onDestroy()
    }
}
