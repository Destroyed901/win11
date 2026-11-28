package com.novadesk.browser

import android.annotation.SuppressLint
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.novadesk.coremodel.BookmarkItem
import com.novadesk.coreui.LocalNovaTokens
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "https://en.wikipedia.org"
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NovaBrowserApp(
    initialUrl: String? = null,
    bookmarks: List<BookmarkItem>,
    onSaveBookmarks: (List<BookmarkItem>) -> Unit,
    onPinWebAppToDesktop: (title: String, url: String) -> Unit,
    onQueueDownload: (url: String, filename: String) -> Unit
) {
    val tokens = LocalNovaTokens.current
    val startUrl = initialUrl?.takeIf { it.startsWith("http") } ?: "https://en.wikipedia.org"
    val tabs = remember { mutableStateListOf(BrowserTab(title = "Home", url = startUrl)) }
    var activeTabId by remember { mutableStateOf(tabs.first().id) }
    val activeTab = tabs.find { it.id == activeTabId } ?: tabs.first()

    var addressInput by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var historyList by remember { mutableStateOf<List<String>>(listOf(startUrl)) }
    var showBookmarksBar by remember { mutableStateOf(true) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun navigate(raw: String) {
        val cleaned = raw.trim()
        val targetUrl = when {
            cleaned.startsWith("http://") || cleaned.startsWith("https://") -> cleaned
            cleaned.contains(".") && !cleaned.contains(" ") -> "https://$cleaned"
            else -> "https://duckduckgo.com/?q=${java.net.URLEncoder.encode(cleaned, "UTF-8")}"
        }
        addressInput = targetUrl
        val idx = tabs.indexOfFirst { it.id == activeTab.id }
        if (idx != -1) {
            tabs[idx] = tabs[idx].copy(url = targetUrl, title = targetUrl.removePrefix("https://").take(22))
        }
        historyList = (listOf(targetUrl) + historyList).distinct().take(30)
        webViewRef?.loadUrl(targetUrl)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.titleBarSurface.copy(alpha = 0.7f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val selected = tab.id == activeTab.id
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) tokens.accent.copy(alpha = 0.28f) else tokens.textPrimary.copy(alpha = 0.06f))
                            .clickable {
                                activeTabId = tab.id
                                addressInput = tab.url
                                webViewRef?.loadUrl(tab.url)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tab.title, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary, maxLines = 1)
                        if (tabs.size > 1) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close Tab",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(14.dp).clickable {
                                    tabs.remove(tab)
                                    if (activeTabId == tab.id) {
                                        activeTabId = tabs.first().id
                                        webViewRef?.loadUrl(tabs.first().url)
                                    }
                                }
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = {
                    val created = BrowserTab(title = "New Tab", url = "https://duckduckgo.com")
                    tabs.add(created)
                    activeTabId = created.id
                    addressInput = created.url
                    webViewRef?.loadUrl(created.url)
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Tab", tint = tokens.textPrimary)
            }
        }

        // Navigation & Omnibox Bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { webViewRef?.goBack() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.ArrowBack, null, tint = tokens.textPrimary)
            }
            IconButton(onClick = { webViewRef?.goForward() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.ArrowForward, null, tint = tokens.textPrimary)
            }
            IconButton(onClick = { webViewRef?.reload() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Refresh, null, tint = tokens.textPrimary)
            }

            OutlinedTextField(
                value = addressInput,
                onValueChange = { addressInput = it },
                singleLine = true,
                placeholder = { Text("Enter URL or search...") },
                modifier = Modifier.weight(1f).height(48.dp)
            )

            Button(onClick = { navigate(addressInput) }) { Text("Go") }

            IconButton(onClick = {
                val exists = bookmarks.any { it.url == activeTab.url }
                if (!exists) {
                    onSaveBookmarks(bookmarks + BookmarkItem(UUID.randomUUID().toString(), activeTab.title, activeTab.url))
                }
            }) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Bookmark", tint = tokens.accent)
            }

            IconButton(onClick = {
                onPinWebAppToDesktop(activeTab.title, activeTab.url)
            }) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = "Pin Web App to Desktop", tint = tokens.textPrimary)
            }

            IconButton(onClick = { showHistoryDialog = true }) {
                Icon(Icons.Rounded.History, contentDescription = "History", tint = tokens.textPrimary)
            }
        }

        // Bookmarks Strip
        if (showBookmarksBar && bookmarks.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(bookmarks, key = { it.id }) { bm ->
                    AssistChip(
                        onClick = { navigate(bm.url) },
                        label = { Text(bm.title, style = MaterialTheme.typography.bodySmall) }
                    )
                }
            }
        }

        // Secure Android WebView
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.safeBrowsingEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.userAgentString = settings.userAgentString + " NOVADESK/1.0"

                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (url != null) {
                                    addressInput = url
                                    val idx = tabs.indexOfFirst { it.id == activeTabId }
                                    if (idx != -1) {
                                        val pageTitle = view?.title?.takeIf { it.isNotBlank() } ?: url
                                        tabs[idx] = tabs[idx].copy(url = url, title = pageTitle.take(24))
                                    }
                                }
                            }
                        }
                        webChromeClient = WebChromeClient()
                        setDownloadListener(DownloadListener { url, _, contentDisposition, _, _ ->
                            val fileName = contentDisposition?.substringAfter("filename=", "")?.trim('"')
                                ?.takeIf { it.isNotBlank() } ?: "download_${System.currentTimeMillis()}"
                            onQueueDownload(url, fileName)
                        })
                        loadUrl(activeTab.url)
                        webViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Browsing History") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    historyList.take(10).forEach { url ->
                        Text(
                            text = url,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.accent,
                            modifier = Modifier.clickable {
                                navigate(url)
                                showHistoryDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = { Button(onClick = { showHistoryDialog = false }) { Text("Close") } }
        )
    }
}
