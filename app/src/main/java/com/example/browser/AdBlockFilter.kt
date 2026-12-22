package com.example.browser

import android.net.Uri

object AdBlockFilter {
    private val adHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "adnxs.com",
        "adsrvr.org",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "moatads.com",
        "amazon-adsystem.com",
        "scorecardresearch.com",
        "popads.net",
        "propellerads.com",
        "exoclick.com",
        "mgid.com",
        "zedo.com",
        "media.net",
        "revcontent.com",
    )

    private val trackerHosts = setOf(
        "google-analytics.com",
        "googletagmanager.com",
        "analytics.google.com",
        "hotjar.com",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "amplitude.com",
        "fullstory.com",
        "clarity.ms",
        "facebook.net",
        "connect.facebook.net",
        "pixel.wp.com",
        "bat.bing.com",
        "ads-twitter.com",
        "analytics.tiktok.com",
        "newrelic.com",
        "nr-data.net",
        "quantserve.com",
        "branch.io",
    )

    private val trackingParams = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
        "fbclid", "gclid", "mc_cid", "mc_eid", "igshid", "msclkid",
    )

    fun isAd(url: String): Boolean = matchesHostSet(url, adHosts)

    fun isTracker(url: String): Boolean = matchesHostSet(url, trackerHosts)

    private fun matchesHostSet(url: String, targets: Set<String>): Boolean {
        val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull() ?: return false
        return targets.any { domain -> host == domain || host.endsWith(".$domain") }
    }

    fun stripTrackingParams(url: String): String {
        return try {
            val uri = Uri.parse(url)
            if (uri.scheme != "http" && uri.scheme != "https") return url
            val names = uri.queryParameterNames
            if (names.isEmpty() || names.none { it.lowercase() in trackingParams }) return url
            val builder = uri.buildUpon().clearQuery()
            names.forEach { name ->
                if (name.lowercase() !in trackingParams) {
                    uri.getQueryParameters(name).forEach { value ->
                        builder.appendQueryParameter(name, value)
                    }
                }
            }
            builder.build().toString()
        } catch (_: Exception) {
            url
        }
    }

    fun isMediaUrl(url: String): Boolean {
        val lower = url.lowercase().substringBefore("?").substringBefore("#")
        return lower.endsWith(".m3u8") || lower.endsWith(".mp4") ||
            lower.endsWith(".webm") || lower.endsWith(".mpd")
    }

    fun isDownloadableUrl(url: String): Boolean {
        val lower = url.lowercase().substringBefore("?").substringBefore("#")
        return listOf(".apk", ".zip", ".pdf", ".mp4", ".m3u8", ".tar", ".gz", ".7z", ".doc", ".docx", ".xls")
            .any { lower.endsWith(it) }
    }
}
