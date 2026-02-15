package dev.nopsqi.ssl_template.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.InputStream;
import java.security.KeyStore;

/**
 * SSL/TLS configuration for programmatic SSL context creation.
 *
 * <p><b>WHAT:</b> This configuration creates an {@link SSLContext} bean that
 * can be used for custom SSL/TLS needs beyond the embedded Tomcat server.
 *
 * <p><b>WHY:</b> Spring Boot auto-configures SSL for the embedded server
 * (Tomcat, Jetty, etc.) based on application.yaml properties. However, you
 * may need programmatic SSL configuration for:
 * <ul>
 *   <li>WebClient/RestTemplate with custom SSL settings</li>
 *   <li>Database connections over SSL (JDBC SSL)</li>
 *   <li>Custom socket connections with SSL</li>
 *   <li>Kafka producers/consumers with SSL</li>
 *   <li>LDAP connections over SSL</li>
 * </ul>
 *
 * <p><b>TEACHING VALUE:</b> This class demonstrates the Java security APIs
 * that Spring Boot abstracts away:
 * <ul>
 *   <li>KeyStore: Stores private keys and certificates</li>
 *   <li>KeyManager: Presents your certificate to remote parties</li>
 *   <li>TrustManager: Validates certificates from remote parties</li>
 *   <li>SSLContext: The core SSL/TLS configuration object</li>
 * </ul>
 *
 * <p><b>WHEN TO USE:</b>
 * <ul>
 *   <li>You need SSL for outgoing connections (client-side SSL)</li>
 *   <li>You need different SSL settings for different connections</li>
 *   <li>You're integrating with services that require mutual TLS</li>
 * </ul>
 */
@Slf4j
@Configuration
public class SslConfig {

    /**
     * Keystore resource path from configuration.
     *
     * <p><b>WHY Resource?</b> Spring's Resource abstraction supports:
     * <ul>
     *   <li>classpath: resources (bundled in JAR)</li>
     *   <li>file: filesystem paths</li>
     *   <li>http/https: remote resources</li>
     * </ul>
     */
    @Value("${server.ssl.key-store}")
    private Resource keyStoreResource;

    /**
     * Keystore password from configuration.
     *
     * <p><b>SECURITY:</b> In production, this should come from
     * environment variables, not hardcoded values.
     */
    @Value("${server.ssl.key-store-password}")
    private String keyStorePassword;

    /**
     * Keystore type (PKCS12, JKS, etc.).
     *
     * <p><b>DEFAULT:</b> PKCS12 is the modern standard.
     * JKS is deprecated as of Java 9.
     */
    @Value("${server.ssl.key-store-type:PKCS12}")
    private String keyStoreType;

    /**
     * Creates an SSLContext bean for custom SSL/TLS needs.
     *
     * <p><b>WHAT IS SSLContext:</b>
     * SSLContext is the Java class that:
     * <ul>
     *   <li>Configures SSL/TLS protocol version</li>
     *   <li>Manages key material (private keys, certificates)</li>
     *   <li>Manages trust material (CA certificates)</li>
     *   <li>Creates SSL sockets and SSL engines</li>
     * </ul>
     *
     * <p><b>WHY CREATE THIS BEAN:</b>
     * By creating an SSLContext bean, other Spring components can inject it
     * and use the same SSL configuration. This promotes consistency and
     * avoids duplicating keystore loading code.
     *
     * <p><b>USAGE EXAMPLE:</b>
     * <pre>
     * {@literal @}Autowired
     * private SSLContext sslContext;
     *
     * // Use with WebClient
     * SslContextBuilder sslContextBuilder = SslContextBuilder
     *     .forClient()
     *     .sslProvider(SslProvider.JDK)
     *     .trustManager(TrustManagerFactory.getInstance(...));
     *
     * WebClient client = WebClient.builder()
     *     .clientConnector(new ReactorClientHttpConnector(
     *         HttpClient.create().secure(spec -> spec.sslContext(sslContext))
     *     ))
     *     .build();
     * </pre>
     *
     * <p><b>COMPONENTS OF SSL:</b>
     * <ol>
     *   <li><b>KeyStore:</b> File containing your private key and certificate</li>
     *   <li><b>KeyManager:</b> Presents your certificate during SSL handshake</li>
     *   <li><b>TrustManager:</b> Validates remote party's certificate</li>
     *   <li><b>SSLContext:</b> Coordinates all of the above</li>
     * </ol>
     *
     * @return configured SSLContext
     * @throws Exception if SSL configuration fails
     */
    @Bean
    public SSLContext sslContext() throws Exception {
        log.debug("Creating SSLContext bean from keystore: {}", keyStoreResource);

        // STEP 1: Load the KeyStore
        // WHY? The keystore contains your private key and certificate
        KeyStore keyStore = loadKeyStore();

        // STEP 2: Initialize KeyManagerFactory
        // WHAT IS KeyManager?
        //   KeyManager is responsible for presenting YOUR certificate to
        //   remote parties during the SSL/TLS handshake.
        // WHY getDefaultAlgorithm()?
        //   Returns the algorithm name from java.security properties
        //   (typically "SunX509" or "NewSunX509" for Oracle JDK)
        KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(
            KeyManagerFactory.getDefaultAlgorithm()
        );

        // Initialize with our keystore and password
        // WHY password needed again?
        //   The keystore password unlocks the file
        //   The key password protects individual private keys
        //   Often they're the same, but can be different
        keyManagerFactory.init(keyStore, keyStorePassword.toCharArray());

        // STEP 3: Initialize TrustManagerFactory
        // WHAT IS TrustManager?
        //   TrustManager validates certificates from remote parties.
        //   It checks if the remote certificate is signed by a trusted CA.
        // WHY use the same keystore?
        //   For simplicity, we're using the same keystore for both identity
        //   (KeyManager) and trust (TrustManager). In production, you might
        //   have a separate truststore with CA certificates.
        TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(
            TrustManagerFactory.getDefaultAlgorithm()
        );
        trustManagerFactory.init(keyStore);

        // STEP 4: Create and initialize SSLContext
        // WHY "TLS"?
        //   "TLS" is a protocol name that represents the TLS/SSL protocols
        //   Java will use the highest available version (TLS 1.3, 1.2, etc.)
        // ALTERNATIVES:
        //   - "TLSv1.2": Forces TLS 1.2 specifically
        //   - "TLSv1.3": Forces TLS 1.3 specifically
        //   - "SSL": Legacy, not recommended
        SSLContext sslContext = SSLContext.getInstance("TLS");

        // Initialize SSLContext with our managers
        // PARAMETERS:
        //   1. KeyManager[]: For presenting OUR certificate
        //   2. TrustManager[]: For validating THEIR certificate
        //   3. SecureRandom: Random number generator (null = use default)
        sslContext.init(
            keyManagerFactory.getKeyManagers(),      // Our identity
            trustManagerFactory.getTrustManagers(),  // Who we trust
            null                                     // Use default SecureRandom
        );

        // WHY SecureRandom?
        //   SSL/TLS uses random numbers for:
        //   - Session keys generation
        //   - Initialization vectors
        //   - Nonces in the handshake
        //   Java's default SecureRandom is usually sufficient

        log.info("SSLContext bean created successfully");
        return sslContext;
    }

    /**
     * Loads the keystore from the configured resource.
     *
     * <p><b>WHAT THIS DOES:</b>
     * <ol>
     *   <li>Creates a KeyStore instance for the specified type</li>
     *   <li>Opens an InputStream to the keystore file</li>
     *   <li>Loads and decrypts the keystore using the password</li>
     *   <li>Returns the loaded KeyStore object</li>
     * </ol>
     *
     * <p><b>KEYSTORE FORMATS:</b>
     * <ul>
     *   <li><b>PKCS12:</b> Industry standard, recommended (RFC 7292)</li>
     *   <li><b>JKS:</b> Java KeyStore, deprecated in Java 9</li>
     *   <li><b>JCEKS:</b> Java Cryptography Extension KeyStore</li>
     *   <li><b>PKCS11:</b> Hardware security module (HSM) interface</li>
     * </ul>
     *
     * <p><b>SECURITY:</b>
     * The keystore password is needed to decrypt the file. Without it,
     * the private keys cannot be accessed. This protects your keys if
     * the keystore file is stolen.
     *
     * @return loaded KeyStore
     * @throws Exception if keystore cannot be loaded
     */
    private KeyStore loadKeyStore() throws Exception {
        // Create KeyStore instance
        // WHY getInstance()?
        //   Java has different keystore implementations for different formats
        //   getInstance() returns the appropriate implementation
        // WHAT IF TYPE IS WRONG?
        //   Throws NoSuchAlgorithmException or KeyStoreException
        KeyStore keyStore = KeyStore.getInstance(keyStoreType);

        // Load keystore from resource
        // WHY try-with-resources?
        //   Ensures InputStream is closed even if exception occurs
        //   Prevents resource leaks (file handles, memory, etc.)
        try (InputStream inputStream = keyStoreResource.getInputStream()) {

            // Load and decrypt keystore
            // PARAMETERS:
            //   1. InputStream: Keystore file data
            //   2. char[]: Password to decrypt the keystore
            // WHAT HAPPENS:
            //   - Reads keystore file format
            //   - Decrypts protected entries
            //   - Parses certificates and private keys
            //   - Validates keystore integrity (checksum)
            keyStore.load(inputStream, keyStorePassword.toCharArray());

            // WHY char[] instead of String?
            //   Security best practice: char[] can be cleared from memory
            //   String is immutable and remains in memory until GC
            //   For passwords, you want to minimize exposure time
        }

        return keyStore;
    }
}
