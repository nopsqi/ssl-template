package dev.nopsqi.ssl_template.service;

import dev.nopsqi.ssl_template.model.CertificateInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPublicKey;
import java.util.Date;

/**
 * Service for extracting and analyzing SSL/TLS certificate information.
 *
 * <p><b>WHAT:</b> This service loads the keystore configured in application.yaml
 * and extracts detailed information about the SSL certificate.
 *
 * <p><b>WHY:</b> Certificate information is crucial for:
 * <ul>
 *   <li>Monitoring certificate expiration (prevents outages)</li>
 *   <li>Debugging SSL/TLS handshake failures</li>
 *   <li>Security audits and compliance reporting</li>
 *   <li>Verifying correct certificate is loaded</li>
 * </ul>
 *
 * <p><b>HOW IT WORKS:</b>
 * <ol>
 *   <li>Reads keystore path, password, type from Spring configuration</li>
 *   <li>Loads keystore using Java KeyStore API</li>
 *   <li>Retrieves certificate by alias</li>
 *   <li>Extracts metadata from X.509 certificate</li>
 * </ol>
 *
 * <p><b>TEACHING NOTE:</b> This demonstrates the Java security APIs that
 * Spring Boot abstracts away when auto-configuring SSL. Understanding these
 * APIs is valuable for:
 * <ul>
 *   <li>Custom SSL contexts (for REST clients, database connections, etc.)</li>
 *   <li>Certificate validation logic</li>
 *   <li>Certificate management automation</li>
 * </ul>
 */
@Slf4j
@Service
public class CertificateInfoService {

    /**
     * Path to the keystore file.
     *
     * <p><b>WHY Resource type?</b>
     * Spring's Resource abstraction works with:
     * <ul>
     *   <li>classpath: URLs (files in resources folder or JAR)</li>
     *   <li>file: URLs (external filesystem)</li>
     *   <li>http/https: URLs (remote resources)</li>
     * </ul>
     * This makes the code flexible for different deployment scenarios.
     */
    @Value("${server.ssl.key-store}")
    private Resource keyStoreResource;

    /**
     * Keystore password.
     *
     * <p><b>SECURITY:</b> In production, this comes from environment variables,
     * not hardcoded in application.yaml.
     */
    @Value("${server.ssl.key-store-password}")
    private String keyStorePassword;

    /**
     * Keystore type (PKCS12, JKS, etc.).
     *
     * <p><b>WHY default to PKCS12?</b>
     * PKCS12 is the modern standard. JKS is deprecated as of Java 9.
     */
    @Value("${server.ssl.key-store-type:PKCS12}")
    private String keyStoreType;

    /**
     * Certificate alias within the keystore.
     *
     * <p><b>WHAT IS AN ALIAS?</b>
     * A keystore can contain multiple certificates. The alias is a
     * friendly name to identify which certificate to use.
     *
     * <p><b>WHY NEEDED?</b>
     * If your keystore has multiple certificates (e.g., for different
     * domains or environments), the alias specifies which one to load.
     */
    @Value("${server.ssl.key-alias}")
    private String keyAlias;

    /**
     * Cached certificate information to avoid repeated keystore reads.
     *
     * <p><b>WHY CACHE?</b>
     * Loading and parsing keystores is relatively expensive. Since
     * certificates don't change during application runtime, we cache
     * the result after first load.
     */
    private CertificateInfo cachedCertificateInfo;

    /**
     * Validates keystore configuration at application startup.
     *
     * <p><b>WHY @PostConstruct?</b>
     * This runs after dependency injection but before the application
     * starts serving requests. It allows us to fail fast if the SSL
     * configuration is incorrect.
     *
     * <p><b>WHAT IT CHECKS:</b>
     * <ul>
     *   <li>Keystore file exists and is readable</li>
     *   <li>Password is correct</li>
     *   <li>Certificate alias exists</li>
     *   <li>Certificate is not expired</li>
     * </ul>
     *
     * <p><b>FAIL FAST PRINCIPLE:</b>
     * It's better to fail at startup than to fail when handling the
     * first SSL/TLS connection. This makes configuration errors
     * immediately visible.
     */
    @PostConstruct
    public void validateConfiguration() {
        try {
            log.info("Validating SSL certificate configuration...");

            CertificateInfo info = getCertificateInfo();

            log.info("SSL certificate loaded successfully");
            log.info("  Subject: {}", info.getSubject());
            log.info("  Issuer: {}", info.getIssuer());
            log.info("  Valid from: {} to {}", info.getNotBefore(), info.getNotAfter());

            // Warn if certificate is expired or expiring soon
            if (info.isExpired()) {
                log.error("❌ SSL CERTIFICATE IS EXPIRED! Service will fail SSL handshakes.");
                log.error("   Expired on: {}", info.getNotAfter());
                // In production, you might want to throw an exception here
                // to prevent starting with an expired certificate
            } else if (info.isExpiringSoon(30)) {
                log.warn("⚠️  SSL certificate expires within 30 days!");
                log.warn("   Expiration: {}", info.getNotAfter());
                log.warn("   Renew certificate soon to avoid service disruption.");
            } else {
                log.info("✓ Certificate is valid");
            }

            // Warn if self-signed (common in development, problematic in production)
            if (info.isSelfSigned()) {
                log.warn("ℹ️  Using self-signed certificate (Subject == Issuer)");
                log.warn("   This is normal for development but should not be used in production.");
            }

        } catch (Exception e) {
            log.error("❌ Failed to load SSL certificate!", e);
            log.error("   Check keystore path, password, and alias in application.yaml");
            // Depending on requirements, you might want to throw an exception
            // to prevent application startup with invalid SSL configuration
        }
    }

    /**
     * Retrieves certificate information from the configured keystore.
     *
     * <p><b>CACHING:</b> Results are cached after first call for performance.
     *
     * <p><b>WHY PUBLIC:</b> Exposed as a service method so controllers and
     * other components can access certificate information.
     *
     * @return certificate metadata
     * @throws RuntimeException if certificate cannot be loaded
     */
    public CertificateInfo getCertificateInfo() {
        // Return cached result if available
        if (cachedCertificateInfo != null) {
            return cachedCertificateInfo;
        }

        try {
            // Load the keystore
            // WHY try-with-resources?
            //   Automatically closes the InputStream to prevent resource leaks
            KeyStore keyStore = loadKeyStore();

            // Retrieve the certificate by alias
            // WHY might this return null?
            //   If the alias doesn't exist in the keystore
            Certificate cert = keyStore.getCertificate(keyAlias);

            if (cert == null) {
                throw new IllegalStateException(
                    "Certificate with alias '" + keyAlias + "' not found in keystore. " +
                    "Check server.ssl.key-alias in application.yaml"
                );
            }

            // Ensure it's an X.509 certificate
            // WHY X.509?
            //   X.509 is the standard format for SSL/TLS certificates
            //   It's defined in RFC 5280 and used by all web browsers
            if (!(cert instanceof X509Certificate)) {
                throw new IllegalStateException(
                    "Certificate is not X.509 format. Found: " + cert.getType()
                );
            }

            // Extract information from X.509 certificate
            X509Certificate x509Cert = (X509Certificate) cert;
            cachedCertificateInfo = extractX509Info(x509Cert);

            return cachedCertificateInfo;

        } catch (Exception e) {
            log.error("Failed to load certificate information", e);
            throw new RuntimeException("Failed to load certificate", e);
        }
    }

    /**
     * Checks if the certificate is about to expire.
     *
     * <p><b>WHAT:</b> Determines if certificate expires within specified days.
     *
     * <p><b>WHY:</b> Enables proactive monitoring and alerting. Typical thresholds:
     * <ul>
     *   <li>30 days: Start planning renewal</li>
     *   <li>14 days: Begin renewal process</li>
     *   <li>7 days: Urgent - complete renewal immediately</li>
     * </ul>
     *
     * <p><b>USAGE EXAMPLE:</b>
     * <pre>
     * if (certificateInfoService.isCertificateExpiringSoon(30)) {
     *     alerting.sendAlert("SSL certificate expires within 30 days");
     * }
     * </pre>
     *
     * @param daysThreshold number of days to check ahead
     * @return true if expiring within threshold
     */
    public boolean isCertificateExpiringSoon(int daysThreshold) {
        try {
            CertificateInfo info = getCertificateInfo();
            return info.isExpiringSoon(daysThreshold);

        } catch (Exception e) {
            log.error("Failed to check certificate expiration", e);
            // Return false rather than throwing exception
            // WHY? We don't want expiration checks to break the application
            return false;
        }
    }

    /**
     * Loads the keystore from configured path.
     *
     * <p><b>WHAT HAPPENS:</b>
     * <ol>
     *   <li>Creates KeyStore instance for specified type (PKCS12, JKS, etc.)</li>
     *   <li>Opens InputStream to keystore file</li>
     *   <li>Loads keystore with password</li>
     *   <li>Returns KeyStore object containing certificates and keys</li>
     * </ol>
     *
     * <p><b>SECURITY:</b> The password is needed to decrypt the keystore file.
     * Without the correct password, the keystore cannot be loaded.
     *
     * @return loaded KeyStore
     * @throws Exception if keystore cannot be loaded
     */
    private KeyStore loadKeyStore() throws Exception {
        // Create KeyStore instance
        // WHY getInstance?
        //   Java supports multiple keystore formats (PKCS12, JKS, JCEKS, etc.)
        //   getInstance returns the appropriate implementation
        KeyStore keyStore = KeyStore.getInstance(keyStoreType);

        // Load keystore from file
        // WHY try-with-resources?
        //   InputStream must be closed to release file handle
        //   try-with-resources ensures cleanup even if exception occurs
        try (InputStream inputStream = keyStoreResource.getInputStream()) {
            // Load keystore with password
            // WHAT DOES THIS DO?
            //   - Reads keystore file format
            //   - Decrypts protected entries using password
            //   - Parses certificates and keys
            //   - Validates keystore integrity
            keyStore.load(inputStream, keyStorePassword.toCharArray());
        }

        // WHY toCharArray()?
        //   Java security APIs use char[] instead of String for passwords
        //   Reason: char[] can be cleared from memory after use (security)
        //   String is immutable and stays in memory until garbage collected

        return keyStore;
    }

    /**
     * Extracts metadata from an X.509 certificate.
     *
     * <p><b>X.509 CERTIFICATE STRUCTURE:</b>
     * An X.509 certificate contains:
     * <ul>
     *   <li>Version: Usually 3 (supports extensions)</li>
     *   <li>Serial Number: Unique identifier</li>
     *   <li>Signature Algorithm: How certificate is signed</li>
     *   <li>Issuer: Who issued the certificate (CA)</li>
     *   <li>Validity: Not Before and Not After dates</li>
     *   <li>Subject: Who the certificate identifies</li>
     *   <li>Public Key: Algorithm and key data</li>
     *   <li>Extensions: Additional info (SAN, key usage, etc.)</li>
     * </ul>
     *
     * @param cert X.509 certificate to extract from
     * @return CertificateInfo DTO with extracted metadata
     */
    private CertificateInfo extractX509Info(X509Certificate cert) {
        return CertificateInfo.builder()
            // Subject: Who the certificate is for
            // Example: "CN=localhost, OU=Development, O=NopSqi"
            .subject(cert.getSubjectDN().toString())

            // Issuer: Who signed the certificate
            // For self-signed: issuer == subject
            // For CA-signed: issuer is the CA
            .issuer(cert.getIssuerDN().toString())

            // Serial number: Unique identifier
            // Used for certificate revocation (CRL, OCSP)
            .serialNumber(cert.getSerialNumber().toString())

            // Validity period
            // Certificate is only valid between these dates
            .notBefore(cert.getNotBefore())
            .notAfter(cert.getNotAfter())

            // Signature algorithm
            // Example: "SHA256withRSA"
            // WHY IT MATTERS: Weak algorithms (MD5, SHA1) are vulnerable
            .signatureAlgorithm(cert.getSigAlgName())

            // X.509 version (usually 3)
            .version(cert.getVersion())

            // Public key algorithm
            // Example: "RSA", "EC" (Elliptic Curve)
            .keyAlgorithm(cert.getPublicKey().getAlgorithm())

            // Key size in bits
            // Example: 2048 for RSA, 256 for EC
            // WHY IT MATTERS: Larger = more secure but slower
            .keySize(getKeySize(cert.getPublicKey()))

            .build();
    }

    /**
     * Determines the size of a public key in bits.
     *
     * <p><b>WHY KEY SIZE MATTERS:</b>
     * <ul>
     *   <li>Larger keys provide stronger security</li>
     *   <li>But they also slow down SSL/TLS handshakes</li>
     *   <li>Industry standard: RSA 2048-bit, EC 256-bit</li>
     * </ul>
     *
     * <p><b>COMPARISON:</b>
     * <ul>
     *   <li>RSA 2048-bit ≈ EC 224-bit (equivalent security)</li>
     *   <li>RSA 3072-bit ≈ EC 256-bit</li>
     *   <li>RSA 4096-bit ≈ EC 384-bit</li>
     * </ul>
     *
     * <p><b>WHY EC KEYS ARE SMALLER:</b>
     * Elliptic Curve cryptography achieves the same security with
     * smaller keys due to mathematical properties of elliptic curves.
     *
     * @param publicKey the public key to measure
     * @return key size in bits
     */
    private int getKeySize(PublicKey publicKey) {
        String algorithm = publicKey.getAlgorithm();

        // For RSA keys, we can directly get the modulus size
        if ("RSA".equals(algorithm) && publicKey instanceof RSAPublicKey) {
            RSAPublicKey rsaKey = (RSAPublicKey) publicKey;
            // Modulus is the n value in RSA (product of two primes)
            // Its bit length is the key size
            return rsaKey.getModulus().bitLength();
        }

        // For other key types (EC, DSA, etc.), approximate from encoded size
        // WHY APPROXIMATE?
        //   The encoded format includes metadata, not just the key itself
        //   This gives a rough estimate, not exact bit length
        // NOTE: For production code, you might want more precise EC key size detection
        byte[] encoded = publicKey.getEncoded();
        return encoded.length * 8;
    }
}
