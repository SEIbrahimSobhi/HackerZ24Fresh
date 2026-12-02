package com.example.hackerz24.vpn

import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.*
import org.bouncycastle.cert.X509v3CertificateBuilder
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.openssl.jcajce.JcaPEMWriter
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.io.StringWriter
import java.math.BigInteger
import java.security.*
import java.security.cert.X509Certificate
import java.util.*

/** Local MITM CA (BouncyCastle jdk15to18). Android has no X.509-creation API. UNVERIFIED. */
class LocalCa(private val dir: File) {
    data class Issued(val keys: KeyPair, val cert: X509Certificate)
    private val rng = SecureRandom(); private var ca: Issued? = null; private val leaves = java.util.concurrent.ConcurrentHashMap<String, Issued>()

    fun ensureCa(): Issued = ca ?: makeCa().also { ca = it }
    fun caPem(): String = pem(ensureCa().cert)
    fun exportCaPem(out: File): File { out.parentFile?.mkdirs(); out.writeText(caPem()); return out }

    fun issueLeaf(host: String): Issued = leaves.getOrPut(host) {
        val c = ensureCa(); val kp = keyPair(); val now = System.currentTimeMillis()
        val b: X509v3CertificateBuilder = JcaX509v3CertificateBuilder(X500Name(c.cert.subjectX500Principal.name), serial(), Date(now - 86400000), Date(now + 825L * 86400000), X500Name("CN=$host"), kp.public)
        b.addExtension(Extension.basicConstraints, true, BasicConstraints(false)); b.addExtension(Extension.keyUsage, true, KeyUsage(KeyUsage.digitalSignature or KeyUsage.keyEncipherment))
        b.addExtension(Extension.extendedKeyUsage, false, ExtendedKeyUsage(KeyPurposeId.id_kp_serverAuth)); b.addExtension(Extension.subjectAlternativeName, false, GeneralNames(GeneralName(GeneralName.dNSName, host)))
        Issued(kp, JcaX509CertificateConverter().setProvider(BC).getCertificate(b.build(JcaContentSignerBuilder("SHA256withRSA").setProvider(BC).build(c.keys.private))))
    }

    private fun makeCa(): Issued {
        val kp = keyPair(); val name = X500Name("CN=Hacker Z24 Local CA"); val now = System.currentTimeMillis()
        val b: X509v3CertificateBuilder = JcaX509v3CertificateBuilder(name, serial(), Date(now - 86400000), Date(now + 3650L * 86400000), name, kp.public)
        b.addExtension(Extension.basicConstraints, true, BasicConstraints(true)); b.addExtension(Extension.keyUsage, true, KeyUsage(KeyUsage.keyCertSign or KeyUsage.cRLSign))
        return Issued(kp, JcaX509CertificateConverter().setProvider(BC).getCertificate(b.build(JcaContentSignerBuilder("SHA256withRSA").setProvider(BC).build(kp.private))))
    }

    private fun keyPair() = KeyPairGenerator.getInstance("RSA", BC).apply { initialize(2048, rng) }.generateKeyPair()
    private fun serial() = BigInteger(128, rng).abs().add(BigInteger.ONE)
    companion object { private const val BC = BouncyCastleProvider.PROVIDER_NAME
        fun registerProvider() { if (Security.getProvider(BC) == null) Security.insertProviderAt(BouncyCastleProvider(), 1) }
        fun pem(c: X509Certificate) = StringWriter().also { sw -> JcaPEMWriter(sw).use { it.writeObject(c) } }.toString() }
}
