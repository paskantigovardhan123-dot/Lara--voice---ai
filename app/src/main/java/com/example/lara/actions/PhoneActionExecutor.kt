package com.example.lara.actions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.lara.data.LaraAction
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

private const val TAG = "PhoneActionExecutor"
private val ALLOWED_SCHEMES = setOf("https", "http", "tel", "sms", "mailto", "geo")

data class ActionExecutionResult(
    val success: Boolean,
    val summary: String,
)

class PhoneActionExecutor(private val context: Context) {

    fun executeExternal(action: LaraAction): ActionExecutionResult {
        val params = action.params()
        return when (action.action) {
            "open_app" -> openApp(action.target)
            "open_url" -> openSafeUrl(action.target)
            "search_web" -> {
                val query = params.optString("query", action.target).trim()
                if (query.isEmpty()) ActionExecutionResult(false, "Missing search query")
                else openSafeUrl("https://www.google.com/search?q=${encode(query)}")
            }
            "search_youtube" -> {
                val query = params.optString("query", action.target).trim()
                if (query.isEmpty()) openApp("youtube")
                else openSafeUrl("https://www.youtube.com/results?search_query=${encode(query)}")
            }
            "call" -> dialPhone(action.target)
            "sms" -> sendSms(action.target, params.optString("message", ""))
            "whatsapp_message" -> openWhatsAppMessage(action.target, params.optString("message", ""))
            else -> ActionExecutionResult(false, "Unsupported action: ${action.action}")
        }
    }

    private fun openApp(rawTarget: String): ActionExecutionResult {
        val key = rawTarget.trim().lowercase(Locale.ROOT)
        val (pkg, fallbackUrl, label) = when {
            key.contains("youtube") -> Triple("com.google.android.youtube", "https://www.youtube.com/", "YouTube")
            key.contains("whatsapp") -> Triple("com.whatsapp", "https://wa.me/", "WhatsApp")
            key.contains("instagram") -> Triple("com.instagram.android", "https://www.instagram.com/", "Instagram")
            key.contains("map") -> Triple("com.google.android.apps.maps", "https://maps.google.com/", "Maps")
            key.contains("spotify") -> Triple("com.spotify.music", "https://open.spotify.com/", "Spotify")
            key.contains("gmail") || key.contains("mail") -> Triple("com.google.android.gm", "https://mail.google.com/", "Gmail")
            else -> return openSafeUrl("https://www.google.com/search?q=${encode(rawTarget)}")
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (launchIntent != null) {
            return startSafeIntent(launchIntent, "Opened $label")
        }
        return openSafeUrl(fallbackUrl, "Opened $label")
    }

    private fun dialPhone(rawNumber: String): ActionExecutionResult {
        val cleaned = rawNumber.filter { it.isDigit() || it == '+' }
        if (cleaned.isEmpty()) return ActionExecutionResult(false, "No phone number provided")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
        return startSafeIntent(intent, "Opened dialer for $cleaned")
    }

    private fun sendSms(rawNumber: String, message: String): ActionExecutionResult {
        val cleaned = rawNumber.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("sms:$cleaned")).apply {
            if (message.isNotBlank()) {
                putExtra("sms_body", message)
            }
        }
        return startSafeIntent(intent, "Opened SMS draft")
    }

    private fun openWhatsAppMessage(rawNumber: String, message: String): ActionExecutionResult {
        val digits = rawNumber.filter { it.isDigit() }
        val base = if (digits.isNotEmpty()) "https://wa.me/$digits" else "https://wa.me/"
        val url = if (message.isNotBlank()) "$base?text=${encode(message)}" else base
        return openSafeUrl(url, "Opened WhatsApp message")
    }

    private fun openSafeUrl(rawUrl: String, labelOverride: String? = null): ActionExecutionResult {
        val normalized = if (rawUrl.contains("://") || rawUrl.startsWith("mailto:") || rawUrl.startsWith("tel:") || rawUrl.startsWith("sms:") || rawUrl.startsWith("geo:")) {
            rawUrl.trim()
        } else {
            "https://${rawUrl.trim()}"
        }
        val uri = runCatching { Uri.parse(normalized) }.getOrNull()
            ?: return ActionExecutionResult(false, "Invalid link")
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        if (scheme !in ALLOWED_SCHEMES) {
            return ActionExecutionResult(false, "Blocked unsupported link scheme")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        return startSafeIntent(intent, labelOverride ?: "Opened ${uri.host ?: normalized}")
    }

    private fun startSafeIntent(intent: Intent, successMessage: String): ActionExecutionResult {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(true, successMessage)
        }.getOrElse { e ->
            Log.e(TAG, "Failed to launch intent for $successMessage", e)
            ActionExecutionResult(false, "No app available for $successMessage")
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.toString())
}
