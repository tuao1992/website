package com.weldrite.app.data

import com.weldrite.app.data.remote.NetworkModule
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import javax.net.ssl.SSLPeerUnverifiedException

/** Proves the pinning switch in Config works when turned on (it ships off; see Config.kt). */
class CertificatePinningTest {

    private val serverCertificate = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
    private val server = MockWebServer()
    private val trust = HandshakeCertificates.Builder().addTrustedCertificate(serverCertificate.certificate).build()

    @Before
    fun setUp() {
        server.useHttps(HandshakeCertificates.Builder().heldCertificate(serverCertificate).build().sslSocketFactory())
        server.start()
    }

    @After
    fun tearDown() = server.close()

    private fun call(pinner: CertificatePinner) = OkHttpClient.Builder()
        .sslSocketFactory(trust.sslSocketFactory(), trust.trustManager)
        .certificatePinner(pinner)
        .build()
        .newCall(Request.Builder().url(server.url("/")).build())

    @Test
    fun `no pinner while pinning is off or has no pins`() {
        assertNull(NetworkModule.certificatePinner(enabled = false, host = "weldrite.in", pins = listOf("sha256/x")))
        assertNull(NetworkModule.certificatePinner(enabled = true, host = "weldrite.in", pins = emptyList()))
    }

    @Test
    fun `connects when the server key matches a pin`() {
        server.enqueue(MockResponse.Builder().body("ok").build())
        val pinner = NetworkModule.certificatePinner(true, server.hostName, listOf(CertificatePinner.pin(serverCertificate.certificate)))!!
        call(pinner).execute().use { assertEquals(200, it.code) }
    }

    @Test
    fun `refuses a server whose key is not pinned`() {
        server.enqueue(MockResponse.Builder().body("ok").build())
        val pinner = NetworkModule.certificatePinner(true, server.hostName, listOf("sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="))!!
        assertThrows(SSLPeerUnverifiedException::class.java) { call(pinner).execute() }
    }
}
