package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.TooltipIconButton

private const val ALLOWED_ASSET_PREFIX = "file:///android_asset/web/"
private const val SITE_URL = "file:///android_asset/web/index.html#site"
private const val WEB_APP_URL = "file:///android_asset/web/index.html#home"

private enum class WebPreviewMode {
    WEBSITE,
    WEB_APP,
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPreviewScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf(WebPreviewMode.WEBSITE) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TooltipIconButton(
                tooltip = "Back",
                onClick = onBack,
                modifier = Modifier.testTag("web_preview_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                )
            }

            Text(
                text = "RoomCraft Web",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )

            FilterChip(
                selected = mode == WebPreviewMode.WEBSITE,
                onClick = {
                    mode = WebPreviewMode.WEBSITE
                    webViewRef?.loadUrl(SITE_URL)
                },
                label = { Text("Website") },
                modifier = Modifier.testTag("web_mode_site_chip"),
            )

            Spacer(modifier = Modifier.width(2.dp))

            FilterChip(
                selected = mode == WebPreviewMode.WEB_APP,
                onClick = {
                    mode = WebPreviewMode.WEB_APP
                    webViewRef?.loadUrl(WEB_APP_URL)
                },
                label = { Text("Web App") },
                modifier = Modifier.testTag("web_mode_app_chip"),
            )

            TooltipIconButton(
                tooltip = "Reload preview",
                onClick = { webViewRef?.reload() },
                modifier = Modifier.testTag("web_preview_reload_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reload preview",
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("web_preview_webview"),
                factory = { context ->
                    WebView(context).apply {
                        webViewRef = this
                        settings.apply {
                            // Local bundled web app requires JS + localStorage for draft autosave.
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            // Harden filesystem, content, cross-origin file access, and mixed content.
                            allowFileAccess = false
                            allowContentAccess = false
                            @Suppress("DEPRECATION")
                            allowFileAccessFromFileURLs = false
                            @Suppress("DEPRECATION")
                            allowUniversalAccessFromFileURLs = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            setSupportMultipleWindows(false)
                            javaScriptCanOpenWindowsAutomatically = false
                            builtInZoomControls = false
                            displayZoomControls = false
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val target = request?.url?.toString().orEmpty()
                                return !target.startsWith(ALLOWED_ASSET_PREFIX)
                            }
                        }
                        loadUrl(SITE_URL)
                    }
                },
            )
        }
    }
}
