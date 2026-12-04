package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.model.NewsArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class NearbyNewsResult(
    val isInternetConnected: Boolean,
    val areaName: String,
    val articles: List<NewsArticle>,
)

class CycloneNewsRepository(private val context: Context) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun isInternetAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
    }

    fun observeConnectivity(): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(false)
            awaitClose {}
            return@callbackFlow
        }
        trySend(isInternetAvailable())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(isInternetAvailable())
            }

            override fun onLost(network: Network) {
                trySend(isInternetAvailable())
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(isInternetAvailable())
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(callback) }
        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }.distinctUntilChanged()

    suspend fun fetchNearbyCycloneNews(
        lat: Double,
        lon: Double,
        placeNameOverride: String? = null,
        stateNameOverride: String? = null,
    ): NearbyNewsResult =
        withContext(Dispatchers.IO) {
            val nearestHub = IndiaOfflineGazetteer.nearestHub(lat, lon)
            val resolvedCity = placeNameOverride?.substringBefore(",")?.trim()?.takeIf { it.isNotBlank() }
                ?: nearestHub.name
            val resolvedState = stateNameOverride?.trim()?.takeIf { it.isNotBlank() }
                ?: placeNameOverride?.substringAfter(",", "")?.trim()?.takeIf { it.isNotBlank() }
                ?: nearestHub.state
            val areaLabel = "$resolvedCity, $resolvedState"

            // Strictly show cyclone news ONLY when connected to internet
            if (!isInternetAvailable()) {
                return@withContext NearbyNewsResult(
                    isInternetConnected = false,
                    areaName = areaLabel,
                    articles = emptyList(),
                )
            }

            val encodedPlace = URLEncoder.encode("$resolvedCity $resolvedState", "UTF-8")
            val encodedState = URLEncoder.encode(resolvedState, "UTF-8")

            val feedUrls = listOf(
                "https://news.google.com/rss/search?q=cyclone+OR+storm+OR+weather+alert+$encodedPlace+India&hl=en-IN&gl=IN&ceid=IN:en",
                "https://news.google.com/rss/search?q=cyclone+OR+IMD+warning+$encodedState+India&hl=en-IN&gl=IN&ceid=IN:en",
            )

            for (url in feedUrls) {
                val parsed = runCatching { fetchAndParseRss(url) }.getOrDefault(emptyList())
                if (parsed.isNotEmpty()) {
                    return@withContext NearbyNewsResult(
                        isInternetConnected = true,
                        areaName = areaLabel,
                        articles = parsed.take(12),
                    )
                }
            }

            NearbyNewsResult(
                isInternetConnected = true,
                areaName = areaLabel,
                articles = emptyList(),
            )
        }

    private fun fetchAndParseRss(url: String): List<NewsArticle> {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 SagarRaksha/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val xml = response.body?.string() ?: return emptyList()
            return parseRssXml(xml)
        }
    }

    fun parseRssXml(xml: String): List<NewsArticle> {
        val articles = mutableListOf<NewsArticle>()
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var insideItem = false
        var title = ""
        var link = ""
        var description = ""
        var pubDate = ""
        var source = "Cyclone RSS"
        var index = 0

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name.lowercase()) {
                        "item" -> {
                            insideItem = true
                            title = ""
                            link = ""
                            description = ""
                            pubDate = ""
                            source = "Cyclone RSS"
                        }
                        "title" -> if (insideItem) title = readTextSafe(parser)
                        "link" -> if (insideItem) link = readTextSafe(parser)
                        "description" -> if (insideItem) description = readTextSafe(parser)
                        "pubdate" -> if (insideItem) pubDate = readTextSafe(parser)
                        "source" -> if (insideItem) source = readTextSafe(parser)
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name.equals("item", ignoreCase = true) && insideItem) {
                        insideItem = false
                        val cleanTitle = stripHtml(title).trim()
                        if (cleanTitle.isNotBlank()) {
                            val cleanSummary = stripHtml(description).trim()
                                .ifBlank { "Tap to read latest local storm and cyclone update." }
                            val tag = inferSeverityTag(cleanTitle)
                            articles.add(
                                NewsArticle(
                                    id = "rss_${index++}",
                                    title = cleanTitle,
                                    summary = cleanSummary,
                                    source = source.ifBlank { "Local Cyclone RSS" },
                                    publishedAt = pubDate.take(22).ifBlank { "Recent RSS" },
                                    link = link,
                                    severityTag = tag,
                                    isFallback = false,
                                )
                            )
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return articles
    }

    private fun readTextSafe(parser: XmlPullParser): String {
        var result = ""
        if (parser.next() == XmlPullParser.TEXT) {
            result = parser.text ?: ""
            parser.nextTag()
        }
        return result
    }

    private fun stripHtml(raw: String): String =
        raw.replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")

    private fun inferSeverityTag(title: String): String {
        val lower = title.lowercase()
        return when {
            "red" in lower || "severe" in lower || "landfall" in lower -> "SEVERE ALERT"
            "evacuat" in lower || "rescue" in lower || "shelter" in lower -> "EVACUATION"
            "rain" in lower || "storm" in lower || "wind" in lower -> "WEATHER ALERT"
            else -> "CYCLONE UPDATE"
        }
    }
}
