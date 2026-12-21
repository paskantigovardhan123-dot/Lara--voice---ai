package com.example.lara.sandbox

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import kotlin.coroutines.resume

data class SandboxResult(
    val success: Boolean,
    val output: String,
    val error: String = "",
)

/**
 * Isolated zero-bridge JavaScript execution sandbox for user-developed skills.
 * Disables file access, DOM storage, network loads, and Android JS bridges.
 */
class SkillSandbox(private val context: Context) {

    private val forbiddenTokens = listOf(
        "fetch(",
        "XMLHttpRequest",
        "WebSocket",
        "EventSource",
        "localStorage",
        "sessionStorage",
        "indexedDB",
        "document.",
        "window.location",
        "window.open",
        "eval(",
        "new Function",
        "Function(",
        "import(",
        "require(",
        "setTimeout",
        "setInterval",
        "cookie",
        "navigator.",
    )

    fun validateStaticSafety(jsBody: String): String? {
        if (jsBody.isBlank()) return "Skill code is empty."
        if (jsBody.length > 8_000) return "Skill code exceeds maximum safe size."
        val hit = forbiddenTokens.firstOrNull { token ->
            jsBody.contains(token, ignoreCase = true)
        }
        return if (hit != null) {
            "Blocked unsafe API usage ($hit) inside skill sandbox."
        } else {
            null
        }
    }

    suspend fun evaluate(jsBody: String, input: String, timeoutMs: Long = 3_000L): SandboxResult {
        val staticError = validateStaticSafety(jsBody)
        if (staticError != null) {
            return SandboxResult(success = false, output = "", error = staticError)
        }

        val timedResult = withTimeoutOrNull(timeoutMs) {
            withContext(Dispatchers.Main) {
                executeInIsolatedWebView(jsBody, input)
            }
        }
        return timedResult ?: SandboxResult(
            success = false,
            output = "",
            error = "Skill execution timed out after ${timeoutMs}ms.",
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun executeInIsolatedWebView(jsBody: String, input: String): SandboxResult =
        suspendCancellableCoroutine { cont ->
            val handler = Handler(Looper.getMainLooper())
            val webView = WebView(context.applicationContext)
            var finished = false

            fun finish(result: SandboxResult) {
                if (finished) return
                finished = true
                handler.post {
                    runCatching {
                        webView.stopLoading()
                        webView.destroy()
                    }
                }
                if (cont.isActive) cont.resume(result)
            }

            cont.invokeOnCancellation {
                handler.post {
                    runCatching {
                        webView.stopLoading()
                        webView.destroy()
                    }
                }
            }

            webView.settings.apply {
                javaScriptEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                databaseEnabled = false
                domStorageEnabled = false
                blockNetworkLoads = true
                blockNetworkImage = true
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
            }

            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean = true

                override fun onPageFinished(view: WebView?, url: String?) {
                    val safeInputLiteral = JSONObject.quote(input)
                    val script = """
                        (function() {
                            try {
                                const fn = function(input) {
                                    "use strict";
                                    $jsBody
                                };
                                const out = fn($safeInputLiteral);
                                return JSON.stringify({ ok: true, value: out === undefined || out === null ? "" : String(out) });
                            } catch (err) {
                                return JSON.stringify({ ok: false, error: err && err.message ? String(err.message) : String(err) });
                            }
                        })();
                    """.trimIndent()

                    webView.evaluateJavascript(script) { raw ->
                        if (raw == null || raw == "null") {
                            finish(SandboxResult(false, "", "Sandbox returned no result."))
                            return@evaluateJavascript
                        }
                        val parsed = runCatching {
                            val decodedOuter = org.json.JSONTokener(raw).nextValue().toString()
                            val obj = JSONObject(decodedOuter)
                            if (obj.optBoolean("ok", false)) {
                                SandboxResult(true, obj.optString("value", ""))
                            } else {
                                SandboxResult(false, "", obj.optString("error", "Runtime error in skill."))
                            }
                        }.getOrElse { e ->
                            SandboxResult(false, "", e.message ?: "Failed to parse sandbox output.")
                        }
                        finish(parsed)
                    }
                }
            }

            webView.loadDataWithBaseURL(null, "<!doctype html><html><body></body></html>", "text/html", "utf-8", null)
        }
}
