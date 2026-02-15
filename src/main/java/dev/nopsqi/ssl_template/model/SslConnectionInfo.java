package dev.nopsqi.ssl_template.model;

import lombok.Builder;
import lombok.Data;

/**
 * Data Transfer Object (DTO) for SSL/TLS connection information.
 *
 * <p><b>WHAT:</b> Contains runtime information about an active SSL/TLS connection.
 * Unlike {@link CertificateInfo} which describes the certificate itself,
 * this class describes what actually happened during the TLS handshake.
 *
 * <p><b>WHY:</b> The TLS handshake negotiates:
 * <ul>
 *   <li>Which TLS protocol version to use (1.2, 1.3)</li>
 *   <li>Which cipher suite to use for encryption</li>
 *   <li>Whether client certificate authentication occurred</li>
 * </ul>
 *
 * <p><b>WHEN TO USE:</b>
 * <ul>
 *   <li>Debugging SSL/TLS connection issues</li>
 *   <li>Verifying security configuration is working</li>
 *   <li>Ensuring weak protocols/ciphers are not being used</li>
 *   <li>Monitoring mutual TLS (client certificate) usage</li>
 * </ul>
 *
 * <p><b>HOW TO OBTAIN:</b>
 * In a Servlet container (Tomcat), this information is available via
 * request attributes during an HTTPS request:
 * <pre>
 * String protocol = (String) request.getAttribute("javax.servlet.request.ssl_session_protocol");
 * String cipher = (String) request.getAttribute("javax.servlet.request.cipher_suite");
 * </pre>
 */
@Data
@Builder
public class SslConnectionInfo {

    /**
     * TLS protocol version used for this connection.
     *
     * <p><b>POSSIBLE VALUES:</b>
     * <ul>
     *   <li>TLSv1.3 - Latest, most secure version</li>
     *   <li>TLSv1.2 - Current industry standard</li>
     *   <li>TLSv1.1 - Deprecated (should not appear)</li>
     *   <li>TLSv1.0 - Deprecated (should not appear)</li>
     *   <li>SSLv3 - Insecure (should never appear)</li>
     * </ul>
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Older protocols have known security vulnerabilities</li>
     *   <li>TLS 1.0 and 1.1 are deprecated by IETF (RFC 8996)</li>
     *   <li>Major browsers disabled TLS 1.0/1.1 in 2020</li>
     *   <li>PCI DSS requires TLS 1.2+ for payment card data</li>
     * </ul>
     *
     * <p><b>WHAT TO DO:</b>
     * <ul>
     *   <li>If you see TLSv1.0 or TLSv1.1, update your server configuration</li>
     *   <li>If you see SSLv3, this is a critical security issue</li>
     *   <li>TLSv1.2 is acceptable, TLSv1.3 is preferred</li>
     * </ul>
     */
    private String protocol;

    /**
     * Cipher suite negotiated for this connection.
     *
     * <p><b>WHAT IS A CIPHER SUITE:</b>
     * A cipher suite is a combination of:
     * <ul>
     *   <li>Key exchange algorithm (how to securely share keys)</li>
     *   <li>Authentication algorithm (how to verify identity)</li>
     *   <li>Encryption algorithm (how to encrypt data)</li>
     *   <li>MAC algorithm (how to verify message integrity)</li>
     * </ul>
     *
     * <p><b>EXAMPLE:</b> TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256
     * <ul>
     *   <li>TLS: Protocol</li>
     *   <li>ECDHE: Elliptic Curve Diffie-Hellman Ephemeral (key exchange with forward secrecy)</li>
     *   <li>RSA: Certificate authentication using RSA</li>
     *   <li>AES_128_GCM: AES encryption with 128-bit key in GCM mode (authenticated encryption)</li>
     *   <li>SHA256: SHA-256 hash function</li>
     * </ul>
     *
     * <p><b>STRONG VS WEAK CIPHERS:</b>
     * <ul>
     *   <li><b>Strong:</b> ECDHE (forward secrecy), AES-GCM (authenticated), SHA256+</li>
     *   <li><b>Weak:</b> RC4 (broken), DES/3DES (too short), MD5/SHA1 (collision attacks)</li>
     *   <li><b>No forward secrecy:</b> RSA key exchange (static keys)</li>
     * </ul>
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Weak ciphers can be broken by attackers</li>
     *   <li>Forward secrecy (ECDHE) protects past traffic if private key compromised</li>
     *   <li>Authenticated encryption (GCM) prevents tampering</li>
     * </ul>
     *
     * <p><b>WHAT TO DO:</b>
     * <ul>
     *   <li>Verify you're using ciphers with ECDHE (forward secrecy)</li>
     *   <li>Prefer GCM mode over CBC (better security)</li>
     *   <li>Avoid RC4, DES, 3DES cipher suites</li>
     *   <li>Use tools like SSL Labs to audit your cipher configuration</li>
     * </ul>
     */
    private String cipherSuite;

    /**
     * Whether a client certificate was presented during the handshake.
     *
     * <p><b>WHAT IS MUTUAL TLS (mTLS):</b>
     * Normally in HTTPS, only the server presents a certificate to prove its identity.
     * With mutual TLS, the client ALSO presents a certificate to prove its identity.
     *
     * <p><b>CONFIGURATION:</b>
     * Controlled by server.ssl.client-auth in application.yaml:
     * <ul>
     *   <li>none: No client certificate (typical for web apps)</li>
     *   <li>want: Request client cert but don't require it</li>
     *   <li>need: Require valid client certificate</li>
     * </ul>
     *
     * <p><b>WHEN TO USE MUTUAL TLS:</b>
     * <ul>
     *   <li>Service-to-service authentication (microservices)</li>
     *   <li>High-security environments (banking, government)</li>
     *   <li>Device authentication (IoT devices)</li>
     *   <li>Zero-trust networks</li>
     * </ul>
     *
     * <p><b>WHY NOT USE IT EVERYWHERE:</b>
     * <ul>
     *   <li>Complexity: Users must have certificates installed</li>
     *   <li>User experience: Certificate management is difficult for end users</li>
     *   <li>Most web apps use username/password authentication instead</li>
     * </ul>
     */
    private boolean hasClientCertificate;

    /**
     * Subject (identity) from the client certificate, if present.
     *
     * <p><b>WHAT:</b> The Distinguished Name (DN) identifying who the client is.
     *
     * <p><b>EXAMPLE:</b> "CN=service-a, OU=Platform, O=NopSqi, C=ID"
     *
     * <p><b>WHY IT MATTERS:</b>
     * <ul>
     *   <li>Application can extract identity from the certificate</li>
     *   <li>Can be used for authorization (role-based access control)</li>
     *   <li>Stronger than passwords (certificate + private key required)</li>
     *   <li>Non-repudiation: Client identity is cryptographically verified</li>
     * </ul>
     *
     * <p><b>USAGE EXAMPLE:</b>
     * <pre>
     * if (connectionInfo.isHasClientCertificate()) {
     *     String clientId = extractCN(connectionInfo.getClientCertificateSubject());
     *     // Use clientId for authorization decisions
     * }
     * </pre>
     *
     * <p>Will be null if hasClientCertificate is false.
     */
    private String clientCertificateSubject;

    /**
     * Checks if the connection is using a secure protocol version.
     *
     * <p><b>SECURE:</b> TLSv1.2 or TLSv1.3
     * <br><b>INSECURE:</b> TLSv1.1, TLSv1.0, SSLv3, SSLv2
     *
     * <p><b>WHY:</b>
     * Helps quickly identify if insecure protocols are being used.
     *
     * @return true if using TLS 1.2 or higher
     */
    public boolean isSecureProtocol() {
        if (protocol == null) {
            return false;
        }
        return protocol.equals("TLSv1.3") || protocol.equals("TLSv1.2");
    }

    /**
     * Checks if the cipher suite provides forward secrecy.
     *
     * <p><b>FORWARD SECRECY:</b>
     * If your private key is compromised in the future, past traffic
     * remains encrypted. This is achieved by using ephemeral (temporary)
     * key exchange algorithms.
     *
     * <p><b>ALGORITHMS WITH FORWARD SECRECY:</b>
     * <ul>
     *   <li>ECDHE (Elliptic Curve Diffie-Hellman Ephemeral) - preferred</li>
     *   <li>DHE (Diffie-Hellman Ephemeral) - older, slower</li>
     * </ul>
     *
     * <p><b>WITHOUT FORWARD SECRECY:</b>
     * RSA key exchange reuses the server's private key. If compromised,
     * all past recorded traffic can be decrypted.
     *
     * <p><b>WHY IT MATTERS:</b>
     * Organizations with compliance requirements (PCI DSS, HIPAA) may
     * require forward secrecy.
     *
     * @return true if the cipher suite provides forward secrecy
     */
    public boolean hasForwardSecrecy() {
        if (cipherSuite == null) {
            return false;
        }
        return cipherSuite.contains("ECDHE") || cipherSuite.contains("DHE");
    }
}
