package dev.nopsqi.ssl_template;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main application class for SSL/TLS template.
 *
 * <p><b>WHAT:</b> Entry point for the Spring Boot application that demonstrates
 * SSL/TLS configuration, HTTPS endpoints, and certificate management.
 *
 * <p><b>WHY THIS TEMPLATE:</b>
 * <ul>
 *   <li>Learn how to configure HTTPS in Spring Boot</li>
 *   <li>Understand SSL/TLS certificates and keystores</li>
 *   <li>See how to generate self-signed certificates for development</li>
 *   <li>Learn security best practices for production SSL</li>
 * </ul>
 *
 * <p><b>KEY FEATURES:</b>
 * <ul>
 *   <li>HTTPS enabled on port 8443</li>
 *   <li>PKCS12 keystore format (modern standard)</li>
 *   <li>TLS 1.2 and 1.3 only (secure protocols)</li>
 *   <li>Strong cipher suite configuration</li>
 *   <li>Certificate information endpoints</li>
 *   <li>Automatic expiration monitoring</li>
 * </ul>
 *
 * <p><b>QUICK START:</b>
 * <pre>
 * 1. Generate certificate:
 *    cd scripts/
 *    ./generate-self-signed.sh
 *
 * 2. Run application:
 *    JAVA_HOME=~/.jdks/semeru-1.8.0_472 ./mvnw spring-boot:run
 *
 * 3. Test HTTPS:
 *    curl -k https://localhost:8443/api/health
 * </pre>
 *
 * <p><b>SSL AUTO-CONFIGURATION:</b>
 * Spring Boot automatically configures SSL for the embedded Tomcat server
 * based on properties in application.yaml:
 * <ul>
 *   <li>server.ssl.enabled=true</li>
 *   <li>server.ssl.key-store=classpath:keystore/ssl-template.p12</li>
 *   <li>server.ssl.key-store-password=changeit</li>
 *   <li>server.ssl.key-store-type=PKCS12</li>
 * </ul>
 *
 * <p><b>WHAT HAPPENS AT STARTUP:</b>
 * <ol>
 *   <li>Spring Boot reads SSL configuration from application.yaml</li>
 *   <li>Loads keystore file and decrypts with password</li>
 *   <li>Retrieves certificate by alias</li>
 *   <li>Configures Tomcat with SSL/TLS settings</li>
 *   <li>DemoRunner displays certificate information</li>
 *   <li>Server starts accepting HTTPS connections on port 8443</li>
 * </ol>
 *
 * @see dev.nopsqi.ssl_template.config.SslConfig
 * @see dev.nopsqi.ssl_template.service.CertificateInfoService
 * @see dev.nopsqi.ssl_template.controller.SslInfoController
 */
@SpringBootApplication
public class SslTemplateApplication {

    /**
     * Application entry point.
     *
     * <p><b>WHAT HAPPENS HERE:</b>
     * SpringApplication.run() bootstraps the entire Spring Boot application:
     * <ol>
     *   <li>Creates ApplicationContext</li>
     *   <li>Scans for @Component, @Service, @Controller, etc.</li>
     *   <li>Initializes beans and dependency injection</li>
     *   <li>Auto-configures embedded Tomcat with SSL</li>
     *   <li>Runs CommandLineRunners (DemoRunner)</li>
     *   <li>Starts accepting HTTP(S) requests</li>
     * </ol>
     *
     * <p><b>SSL IS TRANSPARENT:</b>
     * Notice we don't do anything special for SSL in this main method.
     * Everything is configured via application.yaml and Spring Boot
     * auto-configuration handles the rest.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(SslTemplateApplication.class, args);
    }
}
