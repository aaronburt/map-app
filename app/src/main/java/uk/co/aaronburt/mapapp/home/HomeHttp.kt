package uk.co.aaronburt.mapapp.home

import android.content.Context
import android.security.KeyChain
import android.security.KeyChainException
import java.io.IOException
import java.security.KeyStore
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import okhttp3.OkHttpClient
import uk.co.aaronburt.mapapp.USER_AGENT

class CertificateUnavailable(cause: Throwable? = null) : IOException("Certificate unavailable", cause)

object HomeHttp {
    fun client(context: Context, certificate: String?): OkHttpClient {
        val builder = OkHttpClient.Builder().followRedirects(false).addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
        }
        if (certificate != null) {
            try {
                val key = KeyChain.getPrivateKey(context, certificate) ?: throw CertificateUnavailable()
                val chain = KeyChain.getCertificateChain(context, certificate) ?: throw CertificateUnavailable()
                builder.clientCertificate(certificate, key, chain, systemTrust())
            } catch (error: KeyChainException) {
                throw CertificateUnavailable(error)
            }
        }
        return builder.build()
    }

    private fun systemTrust(): X509TrustManager =
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            .apply { init(null as KeyStore?) }
            .trustManagers.filterIsInstance<X509TrustManager>().first()
}
