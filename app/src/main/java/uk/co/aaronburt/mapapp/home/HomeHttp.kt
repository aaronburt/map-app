package uk.co.aaronburt.mapapp.home

import android.content.Context
import android.security.KeyChain
import android.security.KeyChainException
import java.io.IOException
import java.net.Socket
import java.security.KeyStore
import java.security.Principal
import java.security.PrivateKey
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedKeyManager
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
            val trust = systemTrust()
            val ssl = SSLContext.getInstance("TLS").apply {
                init(arrayOf(keyManager(context, certificate)), arrayOf(trust), null)
            }
            builder.sslSocketFactory(ssl.socketFactory, trust)
        }
        return builder.build()
    }

    private fun systemTrust(): X509TrustManager =
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            .apply { init(null as KeyStore?) }
            .trustManagers.filterIsInstance<X509TrustManager>().first()

    private fun keyManager(context: Context, certificate: String): X509ExtendedKeyManager = try {
        val key = KeyChain.getPrivateKey(context, certificate) ?: throw CertificateUnavailable()
        val chain = KeyChain.getCertificateChain(context, certificate) ?: throw CertificateUnavailable()
        PhoneCertificate(certificate, key, chain)
    } catch (error: KeyChainException) {
        throw CertificateUnavailable(error)
    }
}

private class PhoneCertificate(
    private val alias: String,
    private val key: PrivateKey,
    private val chain: Array<X509Certificate>,
) : X509ExtendedKeyManager() {
    override fun chooseClientAlias(keyTypes: Array<out String>?, issuers: Array<out Principal>?, socket: Socket?) = alias
    override fun chooseEngineClientAlias(keyTypes: Array<out String>?, issuers: Array<out Principal>?, engine: SSLEngine?) = alias
    override fun getClientAliases(keyType: String?, issuers: Array<out Principal>?) = arrayOf(alias)
    override fun getCertificateChain(alias: String?) = chain
    override fun getPrivateKey(alias: String?) = key
    override fun chooseServerAlias(keyType: String?, issuers: Array<out Principal>?, socket: Socket?): String? = null
    override fun getServerAliases(keyType: String?, issuers: Array<out Principal>?): Array<String>? = null
}
