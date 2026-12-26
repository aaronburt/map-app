package uk.co.aaronburt.mapapp.people

import okhttp3.HttpUrl

fun pictureUrl(server: HttpUrl, picture: String): HttpUrl? =
    server.resolve(picture)?.takeIf {
        picture.isNotBlank() && it.scheme == server.scheme && it.host == server.host && it.port == server.port
    }
