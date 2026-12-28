package com.acikarttirma.oyun

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File

/**
 * Oyunun tamamı assets/index.html içinde (AcikArttirma/telefon/index.html'in kopyası).
 * Bu ekran onu tam ekran bir WebView'da açar ve oyuna küçük bir köprü verir:
 * panoya kopyalama, titreşim, sonuç kartını ve oyun davetini paylaşma, geri tuşu.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Koyu arka plan üzerinde açık renkli durum çubuğu simgeleri
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        // Telefon masada dururken ekran kararmasın
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        webView = findViewById(R.id.webview)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true          // oyunun kaydı (localStorage)
            allowFileAccess = true            // assets klasöründeki index.html
            mediaPlaybackRequiresUserGesture = false
            setSupportZoom(false)
        }
        webView.addJavascriptInterface(Bridge(this), "AndroidBridge")
        webView.webViewClient = object : WebViewClient() {
            // Oyunun dışındaki linkler (ör. claude.ai) telefonun tarayıcısında ya da uygulamasında açılsın
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (url.scheme == "http" || url.scheme == "https") {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, url)) }
                    return true
                }
                return false
            }
        }

        if (savedInstanceState != null) webView.restoreState(savedInstanceState)
        else webView.loadUrl("file:///android_asset/index.html?native=1")

        // Geri tuşu: önce oyuna sor (menüyü açar/kapatır), oyun "hayır" derse uygulamadan çık
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                webView.evaluateJavascript("(window.onAndroidBack && window.onAndroidBack()) ? 'evet' : 'hayir'") { result ->
                    if (result?.contains("evet") != true) finish()
                }
            }
        })
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    /** Oyunun JavaScript tarafından çağrılan küçük köprü: window.AndroidBridge */
    private class Bridge(private val context: Context) {

        @JavascriptInterface
        fun copy(text: String) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Hakem sorusu", text))
        }

        /** Uzaktan oyun daveti: telefonun paylaşım menüsünü yazıyla açar. */
        @JavascriptInterface
        fun shareText(text: String) {
            val activity = context as? Activity ?: return
            activity.runOnUiThread {
                runCatching {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    activity.startActivity(Intent.createChooser(send, "Daveti gönder"))
                }
            }
        }

        /** Sonuç kartı: oyun PNG'yi base64 olarak verir, telefonun paylaşım menüsü açılır (WebView kendisi paylaşamaz). */
        @JavascriptInterface
        fun shareImage(base64Png: String, text: String) {
            val activity = context as? Activity ?: return
            activity.runOnUiThread {
                runCatching {
                    val dir = File(activity.cacheDir, "share").apply { mkdirs() }
                    val file = File(dir, "acik-arttirma-sonuc.png")
                    file.writeBytes(Base64.decode(base64Png, Base64.DEFAULT))
                    val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, text)
                        clipData = ClipData.newRawUri("Sonuç kartı", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    activity.startActivity(Intent.createChooser(send, "Sonucu paylaş"))
                }
            }
        }

        @JavascriptInterface
        fun vibrate(ms: Int) {
            val duration = ms.coerceIn(1, 200).toLong()
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(duration)
            }
        }
    }
}
