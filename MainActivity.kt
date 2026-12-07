
package dz.archive.inventory

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import java.net.HttpURLConnection
import java.net.URL
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var info: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var activityClosed = false
    private var pageLoaded = false

    private val checkRunnable = object : Runnable {
        override fun run() {
            checkServer()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }

        info = TextView(this).apply {
            textSize = 15f
            setPadding(16, 16, 16, 16)
            setTextColor(Color.BLACK)
            text = "جاري تشغيل خادم الأرشيف...\nيرجى الانتظار."
        }

        root.addView(
            info,
            LinearLayout.LayoutParams(-1, -2)
        )

        web = WebView(this).apply {
            setBackgroundColor(Color.WHITE)

            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.javaScriptCanOpenWindowsAutomatically = true

            webChromeClient = WebChromeClient()

            webViewClient = object : WebViewClient() {

                override fun onPageFinished(
                    view: WebView?,
                    url: String?
                ) {
                    super.onPageFinished(view, url)

                    if (!activityClosed) {
                        pageLoaded = true

                        info.text =
                            "خادم الأرشيف يعمل بنجاح.\n" +
                            "عنوان الاتصال بالحواسيب:\n" +
                            localAddresses().joinToString("\n") {
                                "http://$it:8080"
                            } +
                            "\n\nتأكد من اتصال الحواسيب بنقطة اتصال الهاتف."
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)

                    if (request?.isForMainFrame == true && !activityClosed) {
                        info.text =
                            "تعذر فتح صفحة الأرشيف.\n" +
                            "جارٍ إعادة المحاولة..."
                        handler.postDelayed(checkRunnable, 2000)
                    }
                }
            }
        }

        root.addView(
            web,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(root)

        try {
            val serviceIntent =
                Intent(this, ArchiveServerService::class.java)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }

            info.text = "جاري تشغيل خادم الأرشيف...\nيرجى الانتظار."

            handler.postDelayed(checkRunnable, 500)

        } catch (e: Exception) {
            info.text =
                "تعذر تشغيل خادم الأرشيف.\n" +
                (e.message ?: "خطأ غير معروف")
        }
    }

    private fun checkServer() {

        if (activityClosed || pageLoaded) return

        Thread {
            var ready = false

            try {
                val connection =
                    URL("http://127.0.0.1:8080/api/status")
                        .openConnection() as HttpURLConnection

                connection.requestMethod = "GET"
                connection.connectTimeout = 2500
                connection.readTimeout = 2500
                connection.connect()

                ready = connection.responseCode == 200
                connection.disconnect()

            } catch (_: Exception) {
                ready = false
            }

            handler.post {

                if (activityClosed || pageLoaded) return@post

                if (ready) {
                    info.text = "تم تشغيل الخادم. جاري فتح الأرشيف..."
                    web.loadUrl("http://127.0.0.1:8080/")
                } else {
                    info.text =
                        "جاري انتظار خادم الأرشيف...\n" +
                        "يرجى الانتظار، لا تغلق التطبيق."

                    handler.postDelayed(checkRunnable, 1500)
                }
            }

        }.start()
    }

    private fun localAddresses(): List<String> {

        val result = linkedSetOf<String>()

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()

            while (interfaces.hasMoreElements()) {
                val ni = interfaces.nextElement()

                if (!ni.isUp || ni.isLoopback) continue

                val addresses = ni.inetAddresses

                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()

                    if (
                        address is Inet4Address &&
                        !address.isLoopbackAddress &&
                        !address.isLinkLocalAddress
                    ) {
                        result.add(address.hostAddress ?: "")
                    }
                }
            }
        } catch (_: Exception) {
        }

        result.remove("")

        if (result.isEmpty()) {
            result.add("192.168.43.1")
        }

        return result.toList()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) {
            web.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        activityClosed = true
        handler.removeCallbacksAndMessages(null)

        if (::web.isInitialized) {
            web.stopLoading()
            web.destroy()
        }

        super.onDestroy()
    }
}
