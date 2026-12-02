package com.example.hackerz24.vpn

import com.example.hackerz24.data.KeystoreCrypto
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.ExtendedKeyUsage
import org.bouncycastle.asn1.x509.GeneralName
import org.bouncycastle.asn1.x509.GeneralNames
import org.bouncycastle.asn1.x509.KeyPurposeId
import org.bouncycastle.asn1.x509.KeyUsage
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509ExtensionUtils
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.openssl.jcajce.JcaPEMWriter
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.io.StringWriter
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Security
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext

/**
 * Local certificate authority used only by this app's local proxy.
 *
 * The CA private key never leaves the app's private folder and is encrypted with
 * AES-GCM + Android Keystore. The public certificate is what the user installs
 * as a "user CA" in Android settings (Chrome trusts user CAs).
 */
class LocalCa(
    private val dir: File,
    private val crypto: KeystoreCrypto = KeystoreCrypto("hackerz24_ca_key")
) {

    data class Issued(val keys: KeyPair, val cert: X509Certificate)

    data class CaInfo(
        val subject: String,
        val sha256: String,
        val notAfter: String,
        val pem: String,
        val der: ByteArray
    )

    private val random = SecureRandom()
    private val bc = BouncyCastleProvider()
    private val leaves = ConcurrentHashMap<String, Issued>()
    private val contexts = ConcurrentHashMap<String, SSLContext>()

    @Volatile
    private var loaded: Issued? = null

    fun ensureCa(): Issued {
        loaded?.let { return it }
        synchronized(GLOBAL_LOCK) {
            loaded?.let { return it }
            val created = loadOrCreate()
            loaded = created
            return created
        }
    }

    fun info(): CaInfo {
        val ca = ensureCa()
        val digest = MessageDigest.getInstance("SHA-256").digest(ca.cert.encoded)
        return CaInfo(
            subject = ca.cert.subjectX500Principal.name,
            sha256 = digest.joinToString(":") { "%02X".format(it) },
            notAfter = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(ca.cert.notAfter),
            pem = pem(ca.cert),
            der = ca.cert.encoded
        )
    }

    fun caPem(): String = pem(ensureCa().cert)

    @Synchronized
    fun issueLeaf(host: String): Issued = leaves.getOrPut(host) {
        val ca = ensureCa()
        val keyPair = newKeyPair()
        val now = System.currentTimeMillis()
        val builder = JcaX509v3CertificateBuilder(
            X500Name(ca.cert.subjectX500Principal.name),
            serial(),
            Date(now - DAY_MILLIS),
            // Chrome rejects leaf certificates valid for more than 398 days.
            Date(now + 365L * DAY_MILLIS),
            X500Name("CN=$host"),
            keyPair.public
        )
        builder.addExtension(Extension.basicConstraints, true, BasicConstraints(false))
        builder.addExtension(
            Extension.keyUsage,
            true,
            KeyUsage(KeyUsage.digitalSignature or KeyUsage.keyEncipherment)
        )
        builder.addExtension(
            Extension.extendedKeyUsage,
            false,
            ExtendedKeyUsage(KeyPurposeId.id_kp_serverAuth)
        )
        builder.addExtension(
            Extension.subjectAlternativeName,
            false,
            GeneralNames(GeneralName(GeneralName.dNSName, host))
        )
        val extensions = JcaX509ExtensionUtils()
        builder.addExtension(
            Extension.subjectKeyIdentifier,
            false,
            extensions.createSubjectKeyIdentifier(keyPair.public)
        )
        builder.addExtension(
            Extension.authorityKeyIdentifier,
            false,
            extensions.createAuthorityKeyIdentifier(ca.cert)
        )
        val signer = JcaContentSignerBuilder("SHA256withRSA")
            .setProvider(bc)
            .build(ca.keys.private)
        val cert = JcaX509CertificateConverter()
            .setProvider(bc)
            .getCertificate(builder.build(signer))
        Issued(keyPair, cert)
    }

    /** SSLContext that presents a leaf certificate for [host], signed by this CA. */
    fun serverContext(host: String): SSLContext = contexts.getOrPut(host) {
        val ca = ensureCa()
        val leaf = issueLeaf(host)
        val keyStore = java.security.KeyStore.getInstance("PKCS12")
        keyStore.load(null, PASSWORD)
        keyStore.setKeyEntry(
            "leaf",
            leaf.keys.private,
            PASSWORD,
            arrayOf(leaf.cert, ca.cert)
        )
        val factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
        factory.init(keyStore, PASSWORD)
        SSLContext.getInstance("TLS").apply {
            init(factory.keyManagers, null, random)
        }
    }

    private fun loadOrCreate(): Issued {
        dir.mkdirs()
        val certFile = File(dir, "ca.crt")
        val keyFile = File(dir, "ca.key.enc")
        if (certFile.exists() && keyFile.exists()) {
            runCatching {
                val cert = CertificateFactory.getInstance("X.509")
                    .generateCertificate(certFile.inputStream()) as X509Certificate
                val privateKey = KeyFactory.getInstance("RSA")
                    .generatePrivate(PKCS8EncodedKeySpec(crypto.decrypt(keyFile.readBytes())))
                return Issued(KeyPair(cert.publicKey, privateKey), cert)
            }
        }

        // Missing or unreadable: create a fresh CA. The user may need to reinstall it.
        val keyPair = newKeyPair()
        val cert = createCaCertificate(keyPair)
        certFile.writeText(pem(cert))
        keyFile.writeBytes(crypto.encrypt(keyPair.private.encoded))
        return Issued(keyPair, cert)
    }

    private fun createCaCertificate(keyPair: KeyPair): X509Certificate {
        val now = System.currentTimeMillis()
        val name = X500Name("CN=Hacker Z24 Local CA, O=Hacker Z24, C=EG")
        val builder = JcaX509v3CertificateBuilder(
            name,
            serial(),
            Date(now - DAY_MILLIS),
            Date(now + 3650L * DAY_MILLIS),
            name,
            keyPair.public
        )
        builder.addExtension(Extension.basicConstraints, true, BasicConstraints(true))
        builder.addExtension(
            Extension.keyUsage,
            true,
            KeyUsage(KeyUsage.keyCertSign or KeyUsage.cRLSign)
        )
        builder.addExtension(
            Extension.subjectKeyIdentifier,
            false,
            JcaX509ExtensionUtils().createSubjectKeyIdentifier(keyPair.public)
        )
        val signer = JcaContentSignerBuilder("SHA256withRSA")
            .setProvider(bc)
            .build(keyPair.private)
        return JcaX509CertificateConverter()
            .setProvider(bc)
            .getCertificate(builder.build(signer))
    }

    private fun newKeyPair(): KeyPair =
        KeyPairGenerator.getInstance("RSA").apply { initialize(2048, random) }.generateKeyPair()

    private fun serial(): BigInteger =
        BigInteger(64, random).abs().add(BigInteger.ONE)

    companion object {
        private const val DAY_MILLIS = 86_400_000L
        private val PASSWORD = charArrayOf('h', 'z', '2', '4', 'l', 'o', 'c', 'a', 'l')
        private val GLOBAL_LOCK = Any()

        fun pem(cert: X509Certificate): String = StringWriter().also { writer ->
            JcaPEMWriter(writer).use { it.writeObject(cert) }
        }.toString()

        @Volatile
        private var providerRegistered = false

        /** Idempotent; uses the platform provider when one is already present. */
        fun registerProvider() {
            if (providerRegistered) return
            synchronized(GLOBAL_LOCK) {
                if (providerRegistered) return
                if (Security.getProvider("BC") == null) {
                    runCatching { Security.addProvider(BouncyCastleProvider()) }
                }
                providerRegistered = true
            }
        }
    }
}
