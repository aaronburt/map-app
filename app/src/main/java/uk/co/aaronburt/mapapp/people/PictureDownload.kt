package uk.co.aaronburt.mapapp.people

import java.io.IOException
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

private const val LARGEST = 8L * 1024 * 1024

fun downloadPicture(http: OkHttpClient, url: HttpUrl): ByteArray? =
    http.newCall(Request.Builder().url(url).build()).execute().use { response ->
        if (!response.isSuccessful) return null
        val source = response.body?.source() ?: throw IOException("Empty picture")
        if (source.request(LARGEST + 1)) null else source.readByteArray()
    }
