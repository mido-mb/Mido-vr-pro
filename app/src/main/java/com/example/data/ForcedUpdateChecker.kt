package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object ForcedUpdateChecker {
    private const val TAG = "ForcedUpdateChecker"
    private const val LATEST_RELEASE_URL = "https://api.github.com/repos/mido-mb/Mido-vr-pro/releases/latest"
    private const val RELEASES_PAGE_URL = "https://github.com/mido-mb/Mido-vr-pro/releases/latest"

    suspend fun fetchForcedUpdateConfig(): AppVersionConfig? = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MidoVRPro-Android")
            }
            if (connection.responseCode !in 200..299) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val latestVersionName = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
            if (latestVersionName.isBlank() || !isNewerVersion(latestVersionName, BuildConfig.VERSION_NAME)) return@withContext null
            val releaseUrl = json.optString("html_url").ifBlank { RELEASES_PAGE_URL }
            var apkUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url")
                        break
                    }
                }
            }
            val forcedCode = BuildConfig.VERSION_CODE.toLong() + 1L
            AppVersionConfig(latestVersionCode = forcedCode, minRequiredVersionCode = forcedCode, latestVersionName = latestVersionName, changelog = json.optString("body").take(4000), updateUrl = apkUrl.ifBlank { releaseUrl }, mandatory = true)
        } catch (e: Exception) {
            Log.w(TAG, "GitHub update check failed", e)
            null
        }
    }

    internal fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = parseVersion(latest)
        val currentParts = parseVersion(current)
        for (i in 0 until maxOf(latestParts.size, currentParts.size)) {
            val latestPart = latestParts.getOrElse(i) { 0 }
            val currentPart = currentParts.getOrElse(i) { 0 }
            if (latestPart != currentPart) return latestPart > currentPart
        }
        return false
    }

    private fun parseVersion(version: String): List<Int> = version.split(".").map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
}
