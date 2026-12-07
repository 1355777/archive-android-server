package dz.archive.inventory

import android.app.Activity
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : Activity() {
    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        startService(Intent(this, ArchiveServerService::class.java))

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val info = TextView(this).apply {
            textSize = 14f
            setPadding(14, 10, 14, 10)
            text = "جاري تشغيل خادم الأرشيف...\nبعد تشغيل نقطة اتصال الهاتف، افتح هذا العنوان على الحواسيب: http://192.168.43.1:8080"
        }
        root.addView(info, LinearLayout.LayoutParams(-1, -2))
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = true
        web.settings.allowContentAccess = true
        web.settings.javaScriptCanOpenWindowsAutomatically = true
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                info.text = "خادم المزامنة يعمل.\nعنوان الهاتف المحتمل للحواسيب:\n" + localAddresses().joinToString("\n") { "http://$it:8080" } +
                    "\nإذا لم يعمل العنوان، تأكد أن الحاسوب متصل بنقطة اتصال هذا الهاتف."
            }
        }
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        Handler(Looper.getMainLooper()).postDelayed({ web.loadUrl("http://127.0.0.1:8080/") }, 900)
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
                    val a = addresses.nextElement()
                    if (a is Inet4Address && !a.isLoopbackAddress && !a.isLinkLocalAddress) result.add(a.hostAddress ?: "")
                }
            }
        } catch (_: Exception) {}
        result.remove("")
        if (result.isEmpty()) result.add("192.168.43.1")
        return result.toList()
    }

    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }
}
