package dev.narcionv.juniornews

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import dev.narcionv.juniornews.UrlPolicy.Route

/**
 * 주니어 오늘 신문(https://narcionv-dev.github.io/junior-news-web/)을 감싸는 초경량 WebView 화면.
 *
 * 메모리 누수 방지 원칙:
 * - Activity·View·Context 를 companion object / object / static 어디에도 보관하지 않는다.
 * - 화면이 파괴되면(onDestroy) WebView 를 완전히 정리하고 모든 프로퍼티를 null 로 끊는다.
 */
class MainActivity : ComponentActivity() {

    private var rootView: View? = null
    private var webView: WebView? = null
    private var swipeRefresh: SwipeRefreshLayout? = null
    private var progressBar: ProgressBar? = null
    private var errorView: LinearLayout? = null
    private var errorMessageView: TextView? = null
    private var backCallback: OnBackPressedCallback? = null
    private var isDestroyedFlag = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val root = findViewById<View>(R.id.root)
        rootView = root
        val swipe = findViewById<SwipeRefreshLayout>(R.id.swipeRefresh)
        swipeRefresh = swipe
        val web = findViewById<WebView>(R.id.webView)
        webView = web
        val progress = findViewById<ProgressBar>(R.id.progressBar)
        progressBar = progress
        val error = findViewById<LinearLayout>(R.id.errorView)
        errorView = error
        val errorMessage = findViewById<TextView>(R.id.errorMessage)
        errorMessageView = errorMessage
        val retryButton = findViewById<Button>(R.id.retryButton)

        applySystemBarInsets(root)

        configureWebView(web)

        swipe.setColorSchemeResources(R.color.accent)
        swipe.setOnRefreshListener {
            val wv = webView
            if (wv != null && !isDestroyedFlag) {
                hideError()
                wv.reload()
            } else {
                swipeRefresh?.isRefreshing = false
            }
        }

        retryButton.setOnClickListener {
            if (isDestroyedFlag) return@setOnClickListener
            hideError()
            webView?.loadUrl(UrlPolicy.HOME_URL)
        }

        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val wv = webView
                if (wv != null && wv.canGoBack()) {
                    wv.goBack()
                } else {
                    finish()
                }
            }
        }
        backCallback = callback
        onBackPressedDispatcher.addCallback(this, callback)

        val restored = savedInstanceState != null && web.restoreState(savedInstanceState) != null
        if (!restored) {
            web.loadUrl(UrlPolicy.HOME_URL)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val wv = webView
        if (wv != null) {
            try {
                wv.saveState(outState)
            } catch (_: Throwable) {
                // 상태 저장 실패는 치명적이지 않다. 다음 실행에서 홈으로 다시 연다.
            }
        }
    }

    private fun applySystemBarInsets(root: View) {
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(web: WebView) {
        val settings = web.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.setSupportMultipleWindows(false)
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setGeolocationEnabled(false)
        settings.setSupportZoom(false)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.loadsImagesAutomatically = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        @Suppress("DEPRECATION")
        settings.allowFileAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        settings.allowUniversalAccessFromFileURLs = false

        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)

        web.webViewClient = createWebViewClient()
        web.webChromeClient = createWebChromeClient()
        web.setBackgroundColor(getColor(R.color.page_background))
        web.isVerticalScrollBarEnabled = true
    }

    private fun createWebViewClient(): WebViewClient = object : WebViewClient() {

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val url = request?.url?.toString()
            return when (UrlPolicy.classify(url)) {
                Route.INTERNAL -> false
                Route.EXTERNAL -> {
                    openExternally(url)
                    true
                }
                Route.BLOCK -> true
            }
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            if (isDestroyedFlag) return
            hideError()
            progressBar?.visibility = View.VISIBLE
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            if (isDestroyedFlag) return
            progressBar?.visibility = View.GONE
            swipeRefresh?.isRefreshing = false
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            if (isDestroyedFlag) return
            if (request?.isForMainFrame == true) {
                showError(getString(R.string.error_load_failed))
            }
        }
    }

    private fun createWebChromeClient(): WebChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            if (isDestroyedFlag) return
            val bar = progressBar ?: return
            bar.progress = newProgress
            if (newProgress >= 100) {
                bar.visibility = View.GONE
            } else {
                bar.visibility = View.VISIBLE
            }
        }
    }

    private fun openExternally(url: String?) {
        if (url.isNullOrBlank()) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.addCategory(Intent.CATEGORY_BROWSABLE)
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // 외부 브라우저가 없는 기기에서는 아무것도 열지 않는다.
        } catch (_: SecurityException) {
            // 잘못된 주소는 무시한다.
        }
    }

    private fun showError(message: String) {
        progressBar?.visibility = View.GONE
        swipeRefresh?.isRefreshing = false
        errorMessageView?.text = message
        errorView?.visibility = View.VISIBLE
    }

    private fun hideError() {
        errorView?.visibility = View.GONE
    }

    override fun onDestroy() {
        isDestroyedFlag = true

        val callback = backCallback
        backCallback = null
        if (callback != null) {
            callback.isEnabled = false
            callback.remove()
        }

        val swipe = swipeRefresh
        swipeRefresh = null
        swipe?.setOnRefreshListener(null)

        progressBar = null
        val error = errorView
        errorView = null
        error?.findViewById<Button>(R.id.retryButton)?.setOnClickListener(null)
        errorMessageView = null

        val root = rootView
        rootView = null

        val wv = webView
        webView = null
        if (wv != null) {
            wv.stopLoading()
            wv.loadUrl("about:blank")
            wv.clearHistory()
            wv.removeAllViews()
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.webChromeClient = null
            wv.webViewClient = WebViewClient()
            wv.destroy()
        }

        if (swipe != null && swipe.parent is ViewGroup) {
            (swipe.parent as ViewGroup).removeView(swipe)
        }
        if (root is ViewGroup) {
            root.removeAllViews()
        }

        super.onDestroy()
    }
}
