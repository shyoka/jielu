package com.jielu.timetable.wear.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** GitHub 最新 Release 的信息。 */
data class UpdateInfo(val version: String, val url: String, val body: String = "")

/** 检查 GitHub Release 是否有比当前更新的版本；支持 1.12.0-beta1 这种预发布号。 */
object UpdateChecker {
    private const val LATEST = "https://api.github.com/repos/shyoka/jielu/releases/latest"
    private const val TIMEOUT_MS = 4500

    fun isNewer(latest: String, current: String): Boolean = compareVersions(latest, current) > 0

    suspend fun fetchLatest(): UpdateInfo? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(LATEST).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "jielu-android")
            }
            if (conn.responseCode !in 200..299) return@withContext null
            val responseBody = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(responseBody)
            val tag = json.optString("tag_name").trim().removePrefix("v").trim()
            val url = json.optString("html_url").trim()
            val releaseBody = json.optString("body")
            if (tag.isEmpty() || url.isEmpty()) null else UpdateInfo(tag, url, releaseBody)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun compareVersions(a: String, b: String): Int {
        fun split(v: String): Pair<List<Int>, String?> {
            val clean = v.trim().removePrefix("v").removePrefix("V")
            val main = clean.substringBefore('-')
            val pre = clean.substringAfter('-', "").ifEmpty { null }
            return main.split('.').map { it.toIntOrNull() ?: 0 } to pre
        }
        val (pa, preA) = split(a)
        val (pb, preB) = split(b)
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        // 同一基础版本号：正式版比 beta 新；beta1 < beta2
        if (preA == null && preB != null) return 1
        if (preA != null && preB == null) return -1
        if (preA != null && preB != null) {
            val ta = preA.lowercase()
            val tb = preB.lowercase()
            if (ta == tb) return 0
            val ma = Regex("^(\\D+)(\\d+)$").find(ta)
            val mb = Regex("^(\\D+)(\\d+)$").find(tb)
            if (ma != null && mb != null) {
                val na = ma.groupValues[1]
                val nb = mb.groupValues[1]
                if (na != nb) return na.compareTo(nb)
                return (ma.groupValues[2].toIntOrNull() ?: 0)
                    .compareTo(mb.groupValues[2].toIntOrNull() ?: 0)
            }
            return ta.compareTo(tb)
        }
        return 0
    }
}
