//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.ui

import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.theme.Colors

/**
 * The web page at [url], loaded in a web view filling the available space. Dragging on the page only
 * scrolls the page, never a sheet or list it is shown in.
 */
data class WebPageLayout(
    val url: String,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val backgroundColor = Colors.background.toArgb()

        AndroidView(
            modifier = modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    setBackgroundColor(backgroundColor)
                    setOnTouchListener { view, event ->
                        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                            view.parent.requestDisallowInterceptTouchEvent(true)
                        }
                        false
                    }
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    loadUrl(this@WebPageLayout.url)
                }
            },
            update = { webView ->
                if (webView.url != this@WebPageLayout.url) {
                    webView.loadUrl(this@WebPageLayout.url)
                }
            },
        )
    }
}
