package dev.nopsqi.ssl_template.bootstrap;

import dev.nopsqi.ssl_template.model.CertificateInfo;
import dev.nopsqi.ssl_template.service.CertificateInfoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;

/**
 * Displays SSL/TLS certificate information at application startup.
 *
 * <p><b>WHAT:</b> A {@link CommandLineRunner} that executes after Spring Boot
 * has fully started up. It loads and displays SSL certificate information.
 *
 * <p><b>WHY:</b>
 * <ul>
 *   <li>Immediate feedback about SSL configuration on startup</li>
 *   <li>Early warning if certificate is expired or expiring soon</li>
 *   <li>Helps catch SSL configuration errors before first request</li>
 *   <li>Educational: Shows certificate details in logs</li>
 * </ul>
 *
 * <p><b>WHEN IT RUNS:</b>
 * After all beans are initialized and before the application starts
 * accepting connections. This is the perfect time to validate SSL setup.
 *
 * <p><b>FAIL FAST PRINCIPLE:</b>
 * If there's a problem with SSL configuration (missing keystore, wrong
 * password, expired certificate), it's better to know immediately at
 * startup rather than when handling the first HTTPS request.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DemoRunner implements CommandLineRunner {

    private final CertificateInfoService certificateInfoService;

    /**
     * Runs after application startup to display certificate information.
     *
     * <p><b>WHY CommandLineRunner?</b>
     * <ul>
     *   <li>Guaranteed to run after all Spring beans are ready</li>
     *   <li>Access to fully initialized ApplicationContext</li>
     *   <li>Perfect for startup validation and initialization</li>
     * </ul>
     *
     * <p><b>WHAT IT DISPLAYS:</b>
     * <ul>
     *   <li>Certificate subject and issuer</li>
     *   <li>Validity period (from/to dates)</li>
     *   <li>Signature algorithm and key information</li>
     *   <li>Expiration warnings</li>
     *   <li>Self-signed certificate notice</li>
     *   <li>Test command for verification</li>
     * </ul>
     *
     * @param args command-line arguments (unused)
     */
    @Override
    public void run(String... args) {
        log.info("================================================================================");
        log.info("SSL/TLS Certificate Information");
        log.info("================================================================================");

        try {
            // Load certificate information
            CertificateInfo info = certificateInfoService.getCertificateInfo();

            // Date formatter for readable output
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            // Display certificate details
            log.info("");
            log.info("Certificate Details:");
            log.info("  Subject:     {}", info.getSubject());
            log.info("  Issuer:      {}", info.getIssuer());
            log.info("  Serial:      {}", info.getSerialNumber());
            log.info("");
            log.info("Validity Period:");
            log.info("  Valid From:  {}", dateFormat.format(info.getNotBefore()));
            log.info("  Valid Until: {}", dateFormat.format(info.getNotAfter()));
            log.info("");
            log.info("Cryptographic Information:");
            log.info("  Signature Algorithm: {}", info.getSignatureAlgorithm());
            log.info("  Public Key:          {} {}-bit", info.getKeyAlgorithm(), info.getKeySize());
            log.info("  X.509 Version:       {}", info.getVersion());
            log.info("");

            // Check for potential issues
            boolean hasIssues = false;

            // 1. Check if certificate is expired
            if (info.isExpired()) {
                log.error("❌ CRITICAL: Certificate has EXPIRED!");
                log.error("   Expired on: {}", dateFormat.format(info.getNotAfter()));
                log.error("   SSL/TLS handshakes will FAIL!");
                log.error("   IMMEDIATE ACTION REQUIRED: Renew certificate!");
                hasIssues = true;
            }
            // 2. Check if certificate is expiring soon
            else if (info.isExpiringSoon(30)) {
                log.warn("⚠️  WARNING: Certificate expires within 30 days!");
                log.warn("   Expiration: {}", dateFormat.format(info.getNotAfter()));
                log.warn("   Action required: Renew certificate before expiration");
                log.warn("   Service will become unavailable after expiration");
                hasIssues = true;
            } else {
                log.info("✓ Certificate is valid and not expiring soon");
            }

            // 3. Check if self-signed
            if (info.isSelfSigned()) {
                log.info("");
                log.info("ℹ️  Self-Signed Certificate Detected");
                log.info("   Subject equals Issuer - certificate signed by itself");
                log.info("   This is NORMAL for development environments");
                log.info("   For production, use a certificate from a trusted CA:");
                log.info("     - Let's Encrypt (free, automated)");
                log.info("     - DigiCert, GlobalSign, etc. (commercial)");
            }

            // 4. Check key size
            if ("RSA".equals(info.getKeyAlgorithm()) && info.getKeySize() < 2048) {
                log.warn("⚠️  WARNING: RSA key size is less than 2048 bits!");
                log.warn("   Current: {} bits", info.getKeySize());
                log.warn("   Minimum recommended: 2048 bits");
                log.warn("   Keys smaller than 2048 bits are considered weak");
                hasIssues = true;
            }

            // 5. Check signature algorithm
            String sigAlg = info.getSignatureAlgorithm().toUpperCase();
            if (sigAlg.contains("MD5") || sigAlg.contains("SHA1")) {
                log.warn("⚠️  WARNING: Using weak signature algorithm!");
                log.warn("   Current: {}", info.getSignatureAlgorithm());
                log.warn("   MD5 and SHA1 are vulnerable to collision attacks");
                log.warn("   Recommended: SHA256withRSA or stronger");
                hasIssues = true;
            }

            log.info("");
            log.info("================================================================================");

            if (!hasIssues) {
                log.info("✓ SSL Configuration Validation: PASSED");
            } else {
                log.warn("⚠️  SSL Configuration Validation: Issues detected (see above)");
            }

            log.info("");
            log.info("HTTPS Server Started Successfully");
            log.info("================================================================================");
            log.info("");
            log.info("Test your HTTPS endpoint:");
            log.info("  curl -k https://localhost:8443/api/health");
            log.info("");
            log.info("View certificate details:");
            log.info("  curl -k https://localhost:8443/api/ssl/info");
            log.info("");
            log.info("Verify with OpenSSL:");
            log.info("  openssl s_client -connect localhost:8443 -showcerts");
            log.info("");
            log.info("Note: The -k flag means 'ignore certificate validation'");
            log.info("      This is necessary for self-signed certificates in development");
            log.info("");
            log.info("================================================================================");

        } catch (Exception e) {
            log.error("================================================================================");
            log.error("❌ FAILED TO LOAD SSL CERTIFICATE!");
            log.error("================================================================================");
            log.error("", e);
            log.error("");
            log.error("Possible causes:");
            log.error("  1. Keystore file not found");
            log.error("     Check: server.ssl.key-store in application.yaml");
            log.error("  2. Incorrect keystore password");
            log.error("     Check: server.ssl.key-store-password in application.yaml");
            log.error("  3. Invalid keystore format");
            log.error("     Check: server.ssl.key-store-type in application.yaml");
            log.error("  4. Certificate alias not found");
            log.error("     Check: server.ssl.key-alias in application.yaml");
            log.error("");
            log.error("To generate a self-signed certificate for development:");
            log.error("  cd scripts/");
            log.error("  ./generate-self-signed.sh");
            log.error("");
            log.error("================================================================================");

            // In production, you might want to throw an exception here
            // to prevent starting with invalid SSL configuration:
            // throw new RuntimeException("SSL configuration invalid", e);
        }
    }
}
