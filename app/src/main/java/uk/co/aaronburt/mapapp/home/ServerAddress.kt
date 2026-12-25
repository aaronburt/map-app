package uk.co.aaronburt.mapapp.home

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object ServerAddress {
    fun parse(input: String): HttpUrl? {
        val url = input.trim().toHttpUrlOrNull() ?: return null
        return HttpUrl.Builder()
            .scheme(url.scheme)
            .host(url.host)
            .port(url.port)
            .build()
    }
}
