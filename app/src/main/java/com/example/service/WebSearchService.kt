package com.example.service

import android.util.Log
import com.example.data.WebSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class WebSearchService {
    private val TAG = "WebSearchService"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String, maxResults: Int = 5): List<WebSource> =
        withContext(Dispatchers.IO) {
            val cleanQuery = query.trim()
            if (cleanQuery.isEmpty()) return@withContext emptyList()

            val results = mutableListOf<WebSource>()
            val hasBengali = cleanQuery.any { it in '\u0980'..'\u09FF' }

            // 1. Query DuckDuckGo Instant Answer API
            runCatching {
                results.addAll(searchDuckDuckGo(cleanQuery))
            }.onFailure {
                Log.w(TAG, "DuckDuckGo search failed: ${it.message}")
            }

            // 2. Query Bengali Wikipedia if query is in Bengali
            if (hasBengali) {
                runCatching {
                    results.addAll(searchWikipedia(cleanQuery, lang = "bn", limit = 4))
                }.onFailure {
                    Log.w(TAG, "BN Wikipedia search failed: ${it.message}")
                }
            }

            // 3. Query English Wikipedia for broad knowledge coverage
            if (results.size < maxResults) {
                runCatching {
                    results.addAll(searchWikipedia(cleanQuery, lang = "en", limit = 4))
                }.onFailure {
                    Log.w(TAG, "EN Wikipedia search failed: ${it.message}")
                }
            }

            // Deduplicate by URL and cap
            results
                .distinctBy { it.url }
                .take(maxResults)
        }

    private fun searchDuckDuckGo(query: String): List<WebSource> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NOVA-Assistant-Android/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val json = JSONObject(body)
            val list = mutableListOf<WebSource>()

            val abstractText = json.optString("AbstractText")
            val abstractUrl = json.optString("AbstractURL")
            val heading = json.optString("Heading").ifBlank { query }
            if (abstractText.isNotBlank() && abstractUrl.isNotBlank()) {
                list.add(
                    WebSource(
                        title = heading,
                        url = abstractUrl,
                        snippet = abstractText.take(280),
                    ),
                )
            }

            val related = json.optJSONArray("RelatedTopics")
            if (related != null) {
                for (i in 0 until minOf(related.length(), 4)) {
                    val item = related.optJSONObject(i) ?: continue
                    val text = item.optString("Text")
                    val firstUrl = item.optString("FirstURL")
                    if (text.isNotBlank() && firstUrl.isNotBlank()) {
                        val title = text.substringBefore(" - ").take(64)
                        list.add(
                            WebSource(
                                title = title,
                                url = firstUrl,
                                snippet = text.take(220),
                            ),
                        )
                    }
                }
            }
            return list
        }
    }

    private fun searchWikipedia(query: String, lang: String, limit: Int): List<WebSource> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&format=json&utf8=1&srlimit=$limit"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NOVA-Assistant-Android/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val json = JSONObject(body)
            val searchArray = json.optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
            val list = mutableListOf<WebSource>()
            for (i in 0 until searchArray.length()) {
                val obj = searchArray.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                val rawSnippet = obj.optString("snippet")
                val cleanSnippet = rawSnippet
                    .replace(Regex("<[^>]*>"), "")
                    .replace("&quot;", "\"")
                    .replace("&amp;", "&")
                    .replace("&#039;", "'")
                    .trim()
                if (title.isNotBlank()) {
                    val slug = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
                    list.add(
                        WebSource(
                            title = "$title (${lang.uppercase()} Wikipedia)",
                            url = "https://$lang.wikipedia.org/wiki/$slug",
                            snippet = cleanSnippet.take(260),
                        ),
                    )
                }
            }
            return list
        }
    }
}
