package com.callshield.app

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object UpdateChecker {
    private const val API = "https://api.github.com/repos/tarunElevation/CallShield/releases/latest"

    data class Result(
        val newer: Boolean = false,
        val tag: String = "",
        val url: String? = null,
        val error: String? = null
    )

    @Suppress("DEPRECATION")
    fun currentCode(ctx: Context): Long {
        val p = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) p.longVersionCode else p.versionCode.toLong()
    }

    fun currentName(ctx: Context): String =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"

    fun check(ctx: Context): Result {
        return try {
            val c = (URL(API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            if (c.responseCode != 200) return Result(error = "HTTP ${c.responseCode}")
            val json = JSONObject(c.inputStream.bufferedReader().readText())
            val tag = json.getString("tag_name")
            val latest = tag.removePrefix("v").toLongOrNull() ?: return Result(error = "bad tag $tag")
            val assets = json.optJSONArray("assets")
            val url = if (assets != null && assets.length() > 0)
                assets.getJSONObject(0).getString("browser_download_url")
            else json.getString("html_url")
            Result(newer = latest > currentCode(ctx), tag = tag, url = url)
        } catch (e: Exception) {
            Result(error = e.message ?: "network error")
        }
    }
}
