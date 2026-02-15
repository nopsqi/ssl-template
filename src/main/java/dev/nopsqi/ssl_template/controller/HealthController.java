package dev.nopsqi.ssl_template.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Simple health check controller for testing HTTPS endpoints.
 *
 * <p><b>WHAT:</b> Provides basic health check endpoints over HTTPS.
 *
 * <p><b>WHY:</b>
 * <ul>
 *   <li>Verify HTTPS is working correctly</li>
 *   <li>Simple endpoint for testing SSL/TLS configuration</li>
 *   <li>Can be used by monitoring tools and load balancers</li>
 *   <li>Doesn't expose sensitive information (unlike SslInfoController)</li>
 * </ul>
 *
 * <p><b>USAGE:</b>
 * <pre>
 * # Test with curl (self-signed certificate)
 * curl -k https://localhost:8443/api/health
 *
 * # Test with OpenSSL
 * openssl s_client -connect localhost:8443 -showcerts
 *
 * # In browser
 * https://localhost:8443/api/health
 * (Accept security warning for self-signed certificate)
 * </pre>
 *
 * <p><b>PRODUCTION USAGE:</b>
 * This endpoint is safe for production as it doesn't expose any
 * sensitive configuration or certificate details.
 */
@Slf4j
@RestController
@RequestMapping("/api")
public class HealthController {

    /**
     * Simple health check endpoint.
     *
     * <p><b>WHY THIS ENDPOINT:</b>
     * <ul>
     *   <li>Confirms application is running</li>
     *   <li>Confirms HTTPS is working</li>
     *   <li>No authentication required (public health check)</li>
     *   <li>Returns minimal information</li>
     * </ul>
     *
     * <p><b>RESPONSE:</b>
     * <pre>
     * {
     *   "status": "UP",
     *   "message": "SSL template is running",
     *   "timestamp": 1234567890
     * }
     * </pre>
     *
     * @return health status map
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        log.debug("Health check requested");

        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("message", "SSL template is running");
        response.put("timestamp", System.currentTimeMillis());

        return response;
    }

    /**
     * Secure endpoint demonstration.
     *
     * <p><b>WHY THIS ENDPOINT:</b>
     * Demonstrates a simple API endpoint that's automatically secured by HTTPS.
     * All data transmitted is encrypted due to SSL/TLS configuration.
     *
     * <p><b>TEACHING POINT:</b>
     * Once SSL is configured in application.yaml, ALL endpoints automatically
     * use HTTPS. You don't need to do anything special in your controllers.
     *
     * <p><b>RESPONSE:</b>
     * <pre>
     * {
     *   "message": "This data is transmitted over HTTPS",
     *   "encrypted": true
     * }
     * </pre>
     *
     * @return secure data map
     */
    @GetMapping("/secure-data")
    public Map<String, Object> secureData() {
        log.debug("Secure data requested");

        Map<String, Object> response = new HashMap<>();
        response.put("message", "This data is transmitted over HTTPS");
        response.put("encrypted", true);
        response.put("info", "All communication with this API is encrypted using TLS");

        return response;
    }
}
