package dev.nopsqi.ssl_template.controller;

import dev.nopsqi.ssl_template.model.CertificateInfo;
import dev.nopsqi.ssl_template.model.SslConnectionInfo;
import dev.nopsqi.ssl_template.service.CertificateInfoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.security.cert.X509Certificate;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller for displaying SSL/TLS configuration and certificate information.
 *
 * <p><b>WHAT:</b> Provides REST endpoints to inspect SSL/TLS configuration
 * and view certificate details at runtime.
 *
 * <p><b>WHY:</b>
 * <ul>
 *   <li>Debugging: Verify SSL configuration without command-line tools</li>
 *   <li>Monitoring: Check certificate expiration</li>
 *   <li>Troubleshooting: See actual TLS version and cipher negotiated</li>
 *   <li>Learning: Understand SSL/TLS in action</li>
 * </ul>
 *
 * <p><b>SECURITY:</b>
 * This controller is {@code @ConditionalOnProperty} - it's only active when
 * {@code ssl.info.enabled=true} in application.yaml. By default, it should be:
 * <ul>
 *   <li><b>Enabled in dev:</b> Helpful for debugging</li>
 *   <li><b>Disabled in prod:</b> Prevents information disclosure</li>
 * </ul>
 *
 * <p><b>WHY DISABLE IN PRODUCTION?</b>
 * Certificate information could help attackers:
 * <ul>
 *   <li>Expiration dates reveal certificate lifecycle</li>
 *   <li>Subject/issuer info reveals infrastructure details</li>
 *   <li>Serial numbers could be used for targeted attacks</li>
 * </ul>
 *
 * <p><b>ALTERNATIVE FOR PRODUCTION:</b>
 * <ul>
 *   <li>Use external certificate monitoring tools</li>
 *   <li>Export metrics to monitoring system (Prometheus, etc.)</li>
 *   <li>Create authenticated admin endpoints</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/api/ssl")
@RequiredArgsConstructor
@ConditionalOnProperty(
    name = "ssl.info.enabled",
    havingValue = "true",
    matchIfMissing = false  // Disabled by default if property not set
)
public class SslInfoController {

    private final CertificateInfoService certificateInfoService;

    /**
     * Enabled TLS protocols from configuration.
     *
     * <p><b>WHY @Value?</b>
     * These are configured in application.yaml but we want to display
     * them in the API response to verify configuration is correct.
     */
    @Value("${server.ssl.enabled-protocols:TLSv1.2,TLSv1.3}")
    private String[] enabledProtocols;

    /**
     * Configured cipher suites.
     *
     * <p><b>NOTE:</b> This shows configured ciphers, not actual negotiated cipher.
     * See /connection endpoint for actual cipher used.
     */
    @Value("${server.ssl.ciphers:}")
    private String[] ciphers;

    /**
     * Client authentication mode.
     *
     * <p><b>VALUES:</b>
     * <ul>
     *   <li>none: No client certificate required</li>
     *   <li>want: Request but don't require client certificate</li>
     *   <li>need: Require valid client certificate</li>
     * </ul>
     */
    @Value("${server.ssl.client-auth:none}")
    private String clientAuth;

    /**
     * Returns information about the server's SSL certificate.
     *
     * <p><b>WHAT YOU GET:</b>
     * <ul>
     *   <li>Subject: Who the certificate identifies</li>
     *   <li>Issuer: Who signed the certificate</li>
     *   <li>Validity dates: When certificate is valid</li>
     *   <li>Signature algorithm: How it's signed</li>
     *   <li>Key information: Algorithm and size</li>
     * </ul>
     *
     * <p><b>USE CASES:</b>
     * <ul>
     *   <li>Verify correct certificate is loaded</li>
     *   <li>Check certificate expiration</li>
     *   <li>Confirm certificate details without filesystem access</li>
     * </ul>
     *
     * <p><b>EXAMPLE:</b>
     * <pre>
     * curl -k https://localhost:8443/api/ssl/info
     * </pre>
     *
     * @return certificate metadata
     */
    @GetMapping("/info")
    public CertificateInfo getCertificateInfo() {
        log.debug("SSL certificate info requested");
        return certificateInfoService.getCertificateInfo();
    }

    /**
     * Returns information about the current SSL/TLS connection.
     *
     * <p><b>WHAT YOU GET:</b>
     * <ul>
     *   <li>Actual TLS protocol version negotiated for this request</li>
     *   <li>Actual cipher suite used for this request</li>
     *   <li>Whether client certificate was presented (mutual TLS)</li>
     * </ul>
     *
     * <p><b>WHY THIS MATTERS:</b>
     * The TLS handshake negotiates protocol version and cipher suite.
     * This shows what was ACTUALLY used, not just what's configured.
     *
     * <p><b>EXAMPLE USE:</b>
     * <ul>
     *   <li>Verify TLS 1.2 or higher is being used</li>
     *   <li>Ensure weak ciphers are not accepted</li>
     *   <li>Confirm mutual TLS is working</li>
     * </ul>
     *
     * <p><b>SERVLET ATTRIBUTES:</b>
     * Tomcat exposes SSL session info via request attributes:
     * <ul>
     *   <li>{@code javax.servlet.request.ssl_session_protocol}</li>
     *   <li>{@code javax.servlet.request.cipher_suite}</li>
     *   <li>{@code javax.servlet.request.X509Certificate}</li>
     * </ul>
     *
     * <p><b>EXAMPLE:</b>
     * <pre>
     * curl -k https://localhost:8443/api/ssl/connection
     * </pre>
     *
     * @param request HTTP request to extract SSL info from
     * @return connection metadata
     */
    @GetMapping("/connection")
    public SslConnectionInfo getConnectionInfo(HttpServletRequest request) {
        log.debug("SSL connection info requested");

        // Extract SSL session information from request attributes
        // These attributes are set by the servlet container during HTTPS requests

        // TLS protocol version (TLSv1.2, TLSv1.3, etc.)
        String protocol = (String) request.getAttribute(
            "javax.servlet.request.ssl_session_protocol"
        );

        // Cipher suite negotiated for this connection
        String cipherSuite = (String) request.getAttribute(
            "javax.servlet.request.cipher_suite"
        );

        // Client certificates (for mutual TLS)
        // WHY array? Certificate chains may contain multiple certificates
        X509Certificate[] clientCerts = (X509Certificate[]) request.getAttribute(
            "javax.servlet.request.X509Certificate"
        );

        // Extract client certificate subject if present
        String clientCertSubject = null;
        if (clientCerts != null && clientCerts.length > 0) {
            // First certificate in chain is the client's certificate
            // Remaining certificates (if any) are the certificate chain
            clientCertSubject = clientCerts[0].getSubjectDN().toString();
        }

        return SslConnectionInfo.builder()
            .protocol(protocol)
            .cipherSuite(cipherSuite)
            .hasClientCertificate(clientCerts != null && clientCerts.length > 0)
            .clientCertificateSubject(clientCertSubject)
            .build();
    }

    /**
     * Returns the SSL configuration from application.yaml.
     *
     * <p><b>WHAT YOU GET:</b>
     * <ul>
     *   <li>Configured TLS protocol versions</li>
     *   <li>Configured cipher suites (if specified)</li>
     *   <li>Client authentication mode</li>
     *   <li>Certificate expiration warning</li>
     * </ul>
     *
     * <p><b>WHY USEFUL:</b>
     * Verifies that application.yaml properties are correctly loaded.
     * Compare with /connection to see configuration vs actual negotiation.
     *
     * <p><b>EXAMPLE:</b>
     * <pre>
     * curl -k https://localhost:8443/api/ssl/config
     * </pre>
     *
     * @return configuration map
     */
    @GetMapping("/config")
    public Map<String, Object> getConfig() {
        log.debug("SSL configuration requested");

        Map<String, Object> config = new HashMap<>();

        // Configured protocol versions
        config.put("enabledProtocols", enabledProtocols);

        // Configured cipher suites (may be empty if using defaults)
        config.put("ciphers", ciphers);

        // Client certificate mode
        config.put("clientAuth", clientAuth);

        // Certificate expiration warning
        // WHY 30 days? Common threshold for cert renewal alerts
        boolean expiringSoon = certificateInfoService.isCertificateExpiringSoon(30);
        config.put("certificateExpiringSoon", expiringSoon);

        if (expiringSoon) {
            config.put("warning", "Certificate expires within 30 days - renewal required");
        }

        return config;
    }

    /**
     * Quick health check that confirms SSL is enabled and working.
     *
     * <p><b>WHAT:</b> Simple endpoint to verify HTTPS is operational.
     *
     * <p><b>WHY SEPARATE FROM /api/health?</b>
     * <ul>
     *   <li>/api/health is always available (production-safe)</li>
     *   <li>/api/ssl/health is conditional (dev/debug only)</li>
     *   <li>This endpoint explicitly confirms SSL info controller is active</li>
     * </ul>
     *
     * <p><b>EXAMPLE:</b>
     * <pre>
     * curl -k https://localhost:8443/api/ssl/health
     * </pre>
     *
     * @return health status map
     */
    @GetMapping("/health")
    public Map<String, String> health() {
        log.debug("SSL health check requested");

        Map<String, String> health = new HashMap<>();
        health.put("status", "UP");
        health.put("ssl", "enabled");
        health.put("message", "SSL info controller is active");

        return health;
    }
}
