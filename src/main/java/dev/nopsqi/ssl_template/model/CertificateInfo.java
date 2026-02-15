package dev.nopsqi.ssl_template.model;

import lombok.Builder;
import lombok.Data;

import java.util.Date;

/**
 * Data Transfer Object (DTO) for X.509 certificate information.
 *
 * <p><b>WHAT:</b> Contains metadata extracted from an SSL/TLS certificate.
 *
 * <p><b>WHY:</b> X.509 certificates contain important information for security
 * and debugging:
 * <ul>
 *   <li>Subject: Who the certificate is issued to (identifies the server)</li>
 *   <li>Issuer: Who signed the certificate (identifies the CA)</li>
 *   <li>Validity dates: When the certificate is valid (prevents expired certs)</li>
 *   <li>Serial number: Unique identifier for certificate tracking</li>
 *   <li>Algorithms: What cryptographic algorithms are used</li>
 * </ul>
 *
 * <p><b>WHEN TO USE:</b>
 * <ul>
 *   <li>Displaying certificate details to administrators</li>
 *   <li>Monitoring certificate expiration</li>
 *   <li>Debugging SSL/TLS handshake issues</li>
 *   <li>Security audits and compliance reporting</li>
 * </ul>
 *
 * <p><b>SECURITY NOTE:</b> This DTO contains public information only.
 * It does NOT contain private keys (which must never be exposed).
 */
@Data
@Builder
public class CertificateInfo {

    /**
     * Certificate subject (who the certificate identifies).
     *
     * <p><b>FORMAT:</b> Distinguished Name (DN) string
     * <br>Example: "CN=localhost, OU=Development, O=NopSqi, L=Jakarta, ST=Jakarta, C=ID"
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>CN (Common Name): Should match server hostname</li>
     *   <li>Browsers verify CN matches the domain being accessed</li>
     *   <li>Mismatch causes "certificate name mismatch" errors</li>
     * </ul>
     */
    private String subject;

    /**
     * Certificate issuer (who signed the certificate).
     *
     * <p><b>SELF-SIGNED:</b> Issuer == Subject (certificate signed by itself)
     * <br>Example: Self-signed development certificate
     *
     * <p><b>CA-SIGNED:</b> Issuer is a Certificate Authority
     * <br>Example: "CN=Let's Encrypt Authority X3, O=Let's Encrypt, C=US"
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Browsers trust certificates from known CAs</li>
     *   <li>Self-signed certificates trigger browser warnings</li>
     *   <li>Issuer chain must lead to a trusted root CA</li>
     * </ul>
     */
    private String issuer;

    /**
     * Certificate serial number (unique identifier).
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Used for certificate revocation (CRL, OCSP)</li>
     *   <li>Helps track and identify specific certificates</li>
     *   <li>Required to be unique per CA</li>
     * </ul>
     */
    private String serialNumber;

    /**
     * Certificate valid from date (start of validity period).
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Certificate is invalid before this date</li>
     *   <li>Prevents pre-dating attacks</li>
     *   <li>Usually set to certificate creation time</li>
     * </ul>
     */
    private Date notBefore;

    /**
     * Certificate valid until date (end of validity period).
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Certificate is invalid after this date</li>
     *   <li>CRITICAL: Expired certificates cause service outages</li>
     *   <li>Must monitor and renew before expiration</li>
     *   <li>Typical lifetimes: 90 days (Let's Encrypt), 1 year (commercial)</li>
     * </ul>
     */
    private Date notAfter;

    /**
     * Signature algorithm used to sign the certificate.
     *
     * <p><b>EXAMPLES:</b>
     * <ul>
     *   <li>SHA256withRSA (recommended)</li>
     *   <li>SHA384withRSA (more secure)</li>
     *   <li>SHA1withRSA (deprecated, insecure)</li>
     * </ul>
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Weak algorithms (MD5, SHA1) are vulnerable to collision attacks</li>
     *   <li>Modern certificates should use SHA256 or stronger</li>
     *   <li>Browsers may reject certificates with weak signatures</li>
     * </ul>
     */
    private String signatureAlgorithm;

    /**
     * X.509 certificate version.
     *
     * <p><b>VERSIONS:</b>
     * <ul>
     *   <li>Version 1: Basic certificate (rarely used)</li>
     *   <li>Version 2: Added issuer/subject unique IDs (rarely used)</li>
     *   <li>Version 3: Added extensions (modern standard)</li>
     * </ul>
     *
     * <p><b>WHY VERSION 3:</b>
     * Version 3 supports extensions like:
     * <ul>
     *   <li>Subject Alternative Names (SAN) - required by modern browsers</li>
     *   <li>Key Usage - specifies what the key can be used for</li>
     *   <li>Extended Key Usage - specific purposes (server auth, etc.)</li>
     * </ul>
     */
    private int version;

    /**
     * Public key algorithm.
     *
     * <p><b>COMMON ALGORITHMS:</b>
     * <ul>
     *   <li>RSA: Most widely used, good compatibility</li>
     *   <li>EC (Elliptic Curve): Smaller keys, faster, same security level</li>
     *   <li>DSA: Legacy, not recommended</li>
     * </ul>
     *
     * <p><b>WHY IT MATTERS:</b>
     * Different algorithms have different performance and security characteristics.
     */
    private String keyAlgorithm;

    /**
     * Public key size in bits.
     *
     * <p><b>RECOMMENDED KEY SIZES:</b>
     * <ul>
     *   <li>RSA: 2048 bits minimum, 4096 bits for high security</li>
     *   <li>EC: 256 bits (equivalent to RSA 3072 bits)</li>
     *   <li>⚠ RSA 1024 bits: INSECURE (no longer accepted)</li>
     * </ul>
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Larger keys = stronger security but slower performance</li>
     *   <li>2048-bit RSA is current industry standard</li>
     *   <li>Browsers and CAs enforce minimum key sizes</li>
     * </ul>
     */
    private int keySize;

    /**
     * Checks if this certificate is self-signed.
     *
     * <p><b>SELF-SIGNED:</b> Certificate where issuer equals subject.
     * The certificate is signed by its own private key rather than by a CA.
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Self-signed certificates are NOT trusted by browsers by default</li>
     *   <li>Useful for development and internal systems</li>
     *   <li>Production systems should use CA-signed certificates</li>
     * </ul>
     *
     * @return true if the certificate is self-signed
     */
    public boolean isSelfSigned() {
        return subject != null && subject.equals(issuer);
    }

    /**
     * Checks if the certificate has expired.
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Expired certificates cause SSL/TLS handshake failures</li>
     *   <li>Results in service outages if not renewed in time</li>
     *   <li>Should be monitored with alerting</li>
     * </ul>
     *
     * @return true if the certificate has expired
     */
    public boolean isExpired() {
        return notAfter != null && notAfter.before(new Date());
    }

    /**
     * Checks if the certificate will expire within the specified number of days.
     *
     * <p><b>WHY IT MATTERS:</b>
     * Proactive monitoring prevents service outages. Typical warning thresholds:
     * <ul>
     *   <li>30 days: Time to plan renewal</li>
     *   <li>14 days: Start renewal process</li>
     *   <li>7 days: Urgent - complete renewal immediately</li>
     * </ul>
     *
     * @param days number of days to check ahead
     * @return true if expiring within the specified days
     */
    public boolean isExpiringSoon(int days) {
        if (notAfter == null) {
            return false;
        }
        long millisecondsUntilExpiry = notAfter.getTime() - System.currentTimeMillis();
        long daysUntilExpiry = millisecondsUntilExpiry / (1000 * 60 * 60 * 24);
        return daysUntilExpiry <= days;
    }
}
