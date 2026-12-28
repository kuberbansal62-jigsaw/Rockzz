package com.rockzz.music.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val YT_MUSIC_LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&uilel=3&passive=true&continue=https%3A%2F%2Fmusic.youtube.com%2F"

private const val CLEAN_CHROME_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Mobile Safari/537.36"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeSignInScreen(
    onClose: () -> Unit,
    onSignedIn: (cookie: String, pageId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var progress by remember { mutableIntStateOf(0) }
    var isOnMusicWithCookie by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun confirmSelection() {
        val wv = webViewRef ?: return
        val cookieManager = CookieManager.getInstance()
        cookieManager.flush()
        val cookie = cookieManager.getCookie("https://music.youtube.com")
            ?: cookieManager.getCookie("https://www.youtube.com")
            ?: return

        wv.evaluateJavascript(
            "(function(){try{return (window.ytcfg && window.ytcfg.get) ? (window.ytcfg.get('DELEGATED_SESSION_ID') || '') : '';}catch(e){return '';}})()"
        ) { raw ->
            val pageId = raw?.trim()?.trim('"')?.takeUnless { it == "null" } ?: ""
            onSignedIn(cookie, pageId)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Sign in to YouTube Music",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Pick your YT Music profile, then tap Confirm",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close sign-in")
                    }
                }
            )
        },
        bottomBar = {
            if (isOnMusicWithCookie) {
                Surface(
                    tonalElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Signed in! Switch profile above if needed, then tap Confirm.",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Button(onClick = ::confirmSelection) {
                            Icon(Icons.Rounded.Check, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Confirm")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 2.dp),
                factory = { context ->
                    WebView(context).apply {
                        @SuppressLint("SetJavaScriptEnabled")
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.userAgentString = CLEAN_CHROME_USER_AGENT

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (url != null && url.startsWith("https://music.youtube.com")) {
                                    cookieManager.flush()
                                    val cookie = cookieManager.getCookie("https://music.youtube.com")
                                        ?: cookieManager.getCookie("https://www.youtube.com")
                                    if (!cookie.isNullOrBlank() &&
                                        (cookie.contains("SAPISID=") || cookie.contains("__Secure-3PAPISID="))
                                    ) {
                                        isOnMusicWithCookie = true
                                    }
                                }
                            }
                        }

                        webViewRef = this
                        loadUrl(YT_MUSIC_LOGIN_URL)
                    }
                }
            )
        }
    }
}

fun clearWebViewCookies() {
    runCatching {
        CookieManager.getInstance().apply {
            removeAllCookies(null)
            flush()
        }
    }
}
