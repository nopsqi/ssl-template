# Spring Boot SSL/TLS Template

A comprehensive Spring Boot template demonstrating SSL/TLS configuration, HTTPS endpoints, certificate management, and secure communication best practices.

## Table of Contents

- [Introduction](#introduction)
- [Features](#features)
- [Quick Start](#quick-start)
- [Certificate Generation](#certificate-generation)
- [Configuration Guide](#configuration-guide)
- [Testing HTTPS](#testing-https)
- [Mutual TLS (mTLS)](#mutual-tls-mtls)
- [Production Deployment](#production-deployment)
- [Troubleshooting](#troubleshooting)
- [Security Considerations](#security-considerations)
- [Integration Examples](#integration-examples)
- [Project Structure](#project-structure)

---

## Introduction

### What is SSL/TLS?

**SSL (Secure Sockets Layer)** and **TLS (Transport Layer Security)** are cryptographic protocols that provide secure communication over a network. TLS is the successor to SSL, though the term "SSL" is still commonly used.

**Why HTTPS matters:**
- **Encryption**: Prevents eavesdropping on sensitive data
- **Authentication**: Verifies server identity (prevents man-in-the-middle attacks)
- **Integrity**: Detects tampering with data in transit
- **Trust**: Browsers show security indicators for HTTPS sites
- **Compliance**: Required by PCI DSS, HIPAA, and other standards

### What This Template Demonstrates

This template shows how to:
1. Configure HTTPS in Spring Boot with embedded Tomcat
2. Generate self-signed certificates for development
3. Load keystores and extract certificate information
4. Monitor certificate expiration
5. Configure TLS protocols and cipher suites
6. Set up mutual TLS (client certificate authentication)
7. Follow SSL/TLS security best practices

---

## Features

- ✅ **HTTPS enabled** on port 8443
- ✅ **PKCS12 keystore** (modern standard, JKS deprecated)
- ✅ **TLS 1.2 and 1.3** only (secure protocols)
- ✅ **Strong cipher suites** (forward secrecy, authenticated encryption)
- ✅ **Certificate generation scripts** (self-signed for development)
- ✅ **Certificate information API** (view cert details at runtime)
- ✅ **Automatic expiration monitoring** (warns at startup)
- ✅ **Profile-based configuration** (dev, production)
- ✅ **Comprehensive documentation** (teaching mode)

---

## Quick Start

### 1. Generate a Self-Signed Certificate

```bash
cd scripts/
./generate-self-signed.sh
```

This creates `src/main/resources/keystore/ssl-template.p12` with a self-signed certificate valid for 365 days.

**What happens:**
- Creates a 2048-bit RSA key pair
- Generates a self-signed X.509 certificate
- Stores in PKCS12 keystore format
- Includes Subject Alternative Names (SAN) for localhost

### 2. Run the Application

```bash
# Using Maven wrapper
JAVA_HOME=~/.jdks/semeru-1.8.0_472 ./mvnw spring-boot:run

# Or build and run JAR
JAVA_HOME=~/.jdks/semeru-1.8.0_472 ./mvnw clean package
java -jar target/ssl-template-0.0.1-SNAPSHOT.jar
```

**Expected output:**
```
================================================================================
SSL/TLS Certificate Information
================================================================================

Certificate Details:
  Subject:     CN=localhost, OU=Development, O=NopSqi, L=Jakarta, ST=Jakarta, C=ID
  Issuer:      CN=localhost, OU=Development, O=NopSqi, L=Jakarta, ST=Jakarta, C=ID
  ...
✓ Certificate is valid and not expiring soon

HTTPS Server Started Successfully
================================================================================
```

### 3. Test HTTPS Endpoints

```bash
# Health check
curl -k https://localhost:8443/api/health

# Certificate information
curl -k https://localhost:8443/api/ssl/info

# Connection details (TLS version, cipher suite)
curl -k https://localhost:8443/api/ssl/connection
```

**Note:** The `-k` flag tells curl to accept self-signed certificates. In production with a real certificate, this flag is not needed.

### 4. Open in Browser

Navigate to: https://localhost:8443/api/health

**Expected:** Browser will show a security warning because the certificate is self-signed. This is normal for development. Click "Advanced" → "Proceed to localhost" (or equivalent in your browser).

---

## Certificate Generation

### Self-Signed Certificate (Development)

**When to use:** Local development, testing SSL configuration

**Pros:**
- Free (no cost)
- Instant generation
- No external dependencies
- Same configuration as production

**Cons:**
- Browsers show security warnings
- Not trusted by default
- Not suitable for production

**Generate:**
```bash
cd scripts/
./generate-self-signed.sh
```

**What it creates:**
- File: `src/main/resources/keystore/ssl-template.p12`
- Format: PKCS12 (modern standard)
- Algorithm: RSA 2048-bit
- Validity: 365 days
- Subject: CN=localhost, OU=Development, O=NopSqi
- SAN: dns:localhost, ip:127.0.0.1

### JKS Format (Legacy)

**When to use:** Only if you need JKS for legacy system compatibility

**Generate:**
```bash
cd scripts/
./generate-jks.sh
```

**Note:** JKS is deprecated as of Java 9. Use PKCS12 instead.

### Format Conversion

**Convert JKS to PKCS12:**
```bash
cd scripts/
./convert-jks-to-pkcs12.sh
```

**Why convert:**
- Migrate legacy keystores to modern format
- PKCS12 has stronger encryption
- PKCS12 is industry standard (not Java-specific)

### View Certificate Details

```bash
cd scripts/
./view-certificate.sh

# Or specify path
./view-certificate.sh ../src/main/resources/keystore/ssl-template.p12 changeit
```

**What you see:**
- Certificate owner (Subject DN)
- Certificate issuer
- Validity dates (when it expires!)
- Signature algorithm
- Public key algorithm and size
- Certificate fingerprints
- Extensions (SAN, Key Usage, etc.)

---

## Configuration Guide

### Basic SSL Configuration

**File:** `src/main/resources/application.yaml`

```yaml
server:
  port: 8443  # HTTPS port (443 requires root, 8443 is standard for dev)

  ssl:
    enabled: true  # Enable HTTPS

    # Keystore location and credentials
    key-store: classpath:keystore/ssl-template.p12
    key-store-password: changeit
    key-store-type: PKCS12  # Modern format (JKS is deprecated)
    key-alias: ssl-template  # Certificate alias in keystore

    # Security settings
    enabled-protocols: TLSv1.2,TLSv1.3  # Only secure protocols
    ciphers: TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256,...  # Strong ciphers
    client-auth: none  # Options: none, want, need
```

### Configuration Properties Explained

#### server.port
- **Default:** 8443
- **Why:** Standard HTTPS port is 443, but requires elevated privileges. 8443 is conventional for development.
- **Production:** Use 443 behind a reverse proxy, or 8443 with port forwarding.

#### server.ssl.key-store
- **Format:** `classpath:` for bundled resources, `file:` for external files
- **Development:** `classpath:keystore/ssl-template.p12` (bundled in JAR)
- **Production:** `file:/etc/ssl/certs/myapp.p12` (external file)

#### server.ssl.key-store-password
- **Development:** Hardcoded in application.yaml
- **Production:** **MUST** use environment variable: `${SSL_KEYSTORE_PASSWORD}`
- **Why:** Passwords should never be committed to version control

#### server.ssl.key-store-type
- **PKCS12:** Recommended (modern standard)
- **JKS:** Deprecated as of Java 9
- **Why PKCS12:** Stronger encryption, industry standard, tool compatibility

#### server.ssl.enabled-protocols
- **Recommended:** `TLSv1.2,TLSv1.3`
- **Never use:** TLS 1.0, TLS 1.1, SSLv3 (all have vulnerabilities)
- **Why:** Older protocols are deprecated by IETF and disabled by major browsers

#### server.ssl.ciphers
- **Strong ciphers include:**
  - `TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256` (forward secrecy, authenticated encryption)
  - `TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384` (stronger key, forward secrecy)
- **Avoid:** RC4, DES, 3DES, MD5, SHA1-based ciphers
- **Why:** Strong ciphers prevent cryptographic attacks

#### server.ssl.client-auth
- **none:** Server authentication only (typical for web apps)
- **want:** Request client cert but don't require it
- **need:** Require valid client certificate (mutual TLS)
- **When to use "need":** Service-to-service auth, high-security environments

### Profile-Based Configuration

#### Development Profile

**File:** `application-dev.yaml`

```yaml
server:
  ssl:
    enabled: true
    key-store: classpath:keystore/ssl-template.p12
    key-store-password: changeit

# More verbose logging for debugging
logging:
  level:
    dev.nopsqi: DEBUG
    org.apache.tomcat.util.net: DEBUG
```

**Activate:** `--spring.profiles.active=dev`

#### Production Profile

**File:** `application-prod.yaml`

```yaml
server:
  port: ${SERVER_PORT:8443}
  ssl:
    enabled: true
    # Use environment variables for all sensitive data
    key-store: ${SSL_KEYSTORE_PATH}
    key-store-password: ${SSL_KEYSTORE_PASSWORD}
    key-store-type: ${SSL_KEYSTORE_TYPE:PKCS12}
    key-alias: ${SSL_KEY_ALIAS}

    # Optional: Truststore for mutual TLS
    trust-store: ${SSL_TRUSTSTORE_PATH:#{null}}
    trust-store-password: ${SSL_TRUSTSTORE_PASSWORD:#{null}}

    client-auth: ${SSL_CLIENT_AUTH:none}

# Less verbose logging
logging:
  level:
    dev.nopsqi: INFO
    org.apache.tomcat.util.net: WARN
```

**Activate:** `--spring.profiles.active=prod`

**Environment variables:**
```bash
export SSL_KEYSTORE_PATH=/etc/ssl/certs/myapp.p12
export SSL_KEYSTORE_PASSWORD=SecureRandomPassword123!
export SSL_KEY_ALIAS=myapp-prod
export SSL_CLIENT_AUTH=none
```

---

## Testing HTTPS

### Using curl

**Basic health check:**
```bash
curl -k https://localhost:8443/api/health
```

**Certificate information:**
```bash
curl -k https://localhost:8443/api/ssl/info
```

**Connection details:**
```bash
curl -k https://localhost:8443/api/ssl/connection
```

**Pretty print JSON:**
```bash
curl -k https://localhost:8443/api/ssl/info | jq .
```

**Flags explained:**
- `-k` or `--insecure`: Accept self-signed certificates
- `-v`: Verbose (shows SSL handshake details)
- `--cacert <file>`: Use specific CA certificate

### Using OpenSSL

**View certificate and connection info:**
```bash
openssl s_client -connect localhost:8443 -showcerts
```

**Test specific TLS version:**
```bash
# Test TLS 1.2 (should work)
openssl s_client -connect localhost:8443 -tls1_2

# Test TLS 1.0 (should fail if configured correctly)
openssl s_client -connect localhost:8443 -tls1
```

**Check cipher suites:**
```bash
openssl s_client -connect localhost:8443 -cipher 'ECDHE-RSA-AES128-GCM-SHA256'
```

**Extract certificate:**
```bash
openssl s_client -connect localhost:8443 -showcerts < /dev/null 2>/dev/null | \
  openssl x509 -outform PEM > server-cert.pem
```

### Using Browser

1. Open https://localhost:8443/api/health
2. Accept security warning (self-signed certificate)
3. View certificate details:
   - Chrome: Click padlock → Certificate
   - Firefox: Click padlock → Connection secure → More information → View Certificate

### Using HTTPie

```bash
# Install
pip install httpie

# Test
https --verify=no localhost:8443/api/health
```

### Using Postman/Insomnia

1. Create new request: `https://localhost:8443/api/health`
2. Settings → Disable SSL certificate verification
3. Send request

**Note:** Remember to re-enable SSL verification when testing with real certificates!

---

## Mutual TLS (mTLS)

### What is Mutual TLS?

**Regular HTTPS (server-side SSL):**
- Server presents certificate to prove identity
- Client verifies server certificate
- Client authenticates with username/password

**Mutual TLS:**
- Server presents certificate
- Client presents certificate
- Both parties verify each other's certificates
- Strong two-way authentication

**When to use mTLS:**
- Service-to-service communication (microservices)
- API authentication (instead of API keys)
- High-security environments (banking, government)
- IoT device authentication
- Zero-trust networks

### Enabling Mutual TLS

**1. Update application.yaml:**

```yaml
server:
  ssl:
    client-auth: need  # Require client certificate

    # Truststore containing trusted client certificates
    trust-store: classpath:keystore/truststore.p12
    trust-store-password: changeit
    trust-store-type: PKCS12
```

**Options for client-auth:**
- `none`: No client certificate required (default)
- `want`: Request client cert but don't require it (optional mTLS)
- `need`: Require valid client certificate (mandatory mTLS)

**2. Create truststore with trusted CA:**

```bash
# Create truststore
keytool -import \
  -alias client-ca \
  -file client-ca.crt \
  -keystore src/main/resources/keystore/truststore.p12 \
  -storetype PKCS12 \
  -storepass changeit
```

**3. Generate client certificate:**

```bash
# Generate client keypair
keytool -genkeypair \
  -alias client-cert \
  -keyalg RSA \
  -keysize 2048 \
  -storetype PKCS12 \
  -keystore client-keystore.p12 \
  -storepass clientpass \
  -dname "CN=client-app, OU=Clients, O=NopSqi, C=ID"

# Export client certificate
keytool -exportcert \
  -alias client-cert \
  -keystore client-keystore.p12 \
  -file client-cert.crt \
  -storepass clientpass

# Import into server's truststore
keytool -importcert \
  -alias client-app \
  -file client-cert.crt \
  -keystore src/main/resources/keystore/truststore.p12 \
  -storepass changeit \
  -noprompt
```

**4. Test with curl:**

```bash
# Extract certificate and key from PKCS12
openssl pkcs12 -in client-keystore.p12 -out client-cert.pem -nokeys -passin pass:clientpass
openssl pkcs12 -in client-keystore.p12 -out client-key.pem -nocerts -nodes -passin pass:clientpass

# Make request with client certificate
curl -k \
  --cert client-cert.pem \
  --key client-key.pem \
  https://localhost:8443/api/health
```

### Extracting Client Identity

**In controller:**

```java
@GetMapping("/whoami")
public String getClientIdentity(HttpServletRequest request) {
    X509Certificate[] certs = (X509Certificate[]) request.getAttribute(
        "javax.servlet.request.X509Certificate"
    );

    if (certs != null && certs.length > 0) {
        String subject = certs[0].getSubjectDN().toString();
        return "Authenticated as: " + subject;
    }

    return "No client certificate";
}
```

---

## Production Deployment

### Getting a Real Certificate

#### Option 1: Let's Encrypt (Free, Automated)

**What is Let's Encrypt:**
- Free, automated Certificate Authority
- Trusted by all major browsers
- Certificates valid for 90 days (auto-renewal)
- Perfect for most web applications

**Using Certbot:**

```bash
# Install certbot
sudo apt-get install certbot

# Generate certificate
sudo certbot certonly --standalone -d yourdomain.com

# Certificates are placed in:
# /etc/letsencrypt/live/yourdomain.com/
#   fullchain.pem   - Certificate + chain
#   privkey.pem     - Private key
```

**Convert to PKCS12:**

```bash
sudo openssl pkcs12 -export \
  -in /etc/letsencrypt/live/yourdomain.com/fullchain.pem \
  -inkey /etc/letsencrypt/live/yourdomain.com/privkey.pem \
  -out /etc/ssl/certs/yourdomain.p12 \
  -name yourdomain \
  -passout pass:YourSecurePassword
```

**Configure Spring Boot:**

```yaml
server:
  port: 443
  ssl:
    enabled: true
    key-store: file:/etc/ssl/certs/yourdomain.p12
    key-store-password: ${SSL_KEYSTORE_PASSWORD}
    key-store-type: PKCS12
    key-alias: yourdomain
```

**Automated renewal:**

```bash
# Test renewal
sudo certbot renew --dry-run

# Add to crontab for automatic renewal
0 0 * * * certbot renew --quiet && /path/to/convert-script.sh && systemctl restart myapp
```

#### Option 2: Commercial Certificate Authority

**Popular CAs:**
- DigiCert
- GlobalSign
- Comodo/Sectigo
- GoDaddy

**Process:**
1. Generate Certificate Signing Request (CSR)
2. Submit CSR to CA
3. Complete domain validation
4. Receive signed certificate
5. Import into keystore

**Generate CSR:**

```bash
keytool -certreq \
  -alias ssl-template \
  -keystore ssl-template.p12 \
  -file ssl-template.csr \
  -storepass changeit
```

### Production Checklist

#### Security

- [ ] Real certificate from trusted CA (not self-signed)
- [ ] Certificate chain is complete
- [ ] Private key has strong password
- [ ] Passwords are in environment variables (not hardcoded)
- [ ] Keystore file has restrictive permissions (600 or 400)
- [ ] Only TLS 1.2 and 1.3 enabled
- [ ] Strong cipher suites only
- [ ] HTTP to HTTPS redirect enabled
- [ ] HSTS headers configured
- [ ] Certificate pinning for mobile apps

#### Operations

- [ ] Certificate expiration monitoring (30 day warning)
- [ ] Automated certificate renewal
- [ ] Backup of keystores (encrypted)
- [ ] Certificate revocation plan
- [ ] Tested restoration procedure
- [ ] SSL Labs scan (A+ rating)
- [ ] Load testing with HTTPS

#### Infrastructure

- [ ] Use reverse proxy for SSL termination (nginx, Apache)
- [ ] Configure proper logging (not DEBUG in production)
- [ ] Set up health check endpoints
- [ ] Configure firewall (port 443/8443)
- [ ] Enable OS-level security features

### Deployment Patterns

#### Pattern 1: SSL in Application

**Pros:**
- Simple deployment
- No additional components
- Direct HTTPS support

**Cons:**
- Requires elevated privileges for port 443
- Application manages certificates
- Less flexible

**Configuration:**
```yaml
server:
  port: 443
  ssl:
    enabled: true
    key-store: file:/etc/ssl/certs/app.p12
```

#### Pattern 2: Reverse Proxy (Recommended)

**Pros:**
- Centralized SSL management
- Better performance (offload SSL)
- No elevated privileges needed
- Flexible routing

**Cons:**
- Additional component
- More complex setup

**Nginx configuration:**

```nginx
server {
    listen 443 ssl http2;
    server_name yourdomain.com;

    ssl_certificate /etc/letsencrypt/live/yourdomain.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/yourdomain.com/privkey.pem;

    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers 'ECDHE-RSA-AES128-GCM-SHA256:ECDHE-RSA-AES256-GCM-SHA384';
    ssl_prefer_server_ciphers on;

    location / {
        proxy_pass http://localhost:8080;  # Spring Boot without SSL
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto https;
    }
}
```

**Spring Boot configuration (behind proxy):**

```yaml
server:
  port: 8080  # HTTP only, nginx handles HTTPS
  forward-headers-strategy: native  # Trust X-Forwarded-* headers
```

---

## Troubleshooting

### Certificate Not Found

**Error:**
```
java.io.FileNotFoundException: class path resource [keystore/ssl-template.p12] cannot be opened
```

**Causes:**
1. Keystore file doesn't exist
2. Wrong path in configuration
3. Typo in filename

**Solutions:**
```bash
# Generate certificate
cd scripts/
./generate-self-signed.sh

# Verify file exists
ls -la src/main/resources/keystore/

# Check configuration
grep key-store src/main/resources/application.yaml
```

### Wrong Password

**Error:**
```
java.security.UnrecoverableKeyException: failed to decrypt safe contents entry
java.io.IOException: keystore password was incorrect
```

**Causes:**
1. Incorrect keystore password
2. Password mismatch between keystore and configuration

**Solutions:**
```bash
# Verify password with keytool
keytool -list -keystore src/main/resources/keystore/ssl-template.p12

# Check configuration
grep key-store-password src/main/resources/application.yaml

# Regenerate keystore with known password
cd scripts/
./generate-self-signed.sh
```

### Certificate Alias Not Found

**Error:**
```
java.lang.IllegalStateException: Certificate with alias 'ssl-template' not found in keystore
```

**Causes:**
1. Alias in configuration doesn't match keystore
2. Keystore is empty or corrupted

**Solutions:**
```bash
# List aliases in keystore
keytool -list -keystore src/main/resources/keystore/ssl-template.p12

# Check configuration
grep key-alias src/main/resources/application.yaml

# Regenerate with correct alias
cd scripts/
./generate-self-signed.sh
```

### Expired Certificate

**Error:**
```
javax.net.ssl.SSLHandshakeException: PKIX path validation failed: validity check failed
```

**Causes:**
1. Certificate has expired
2. Certificate not yet valid (clock skew)

**Solutions:**
```bash
# Check certificate dates
./scripts/view-certificate.sh

# Check system time
date

# Regenerate certificate
cd scripts/
./generate-self-signed.sh
```

### SSL Handshake Failure

**Error:**
```
javax.net.ssl.SSLHandshakeException: Received fatal alert: handshake_failure
```

**Causes:**
1. Protocol version mismatch
2. No common cipher suites
3. Client doesn't trust server certificate

**Solutions:**
```bash
# Test with OpenSSL
openssl s_client -connect localhost:8443 -tls1_2

# Check enabled protocols
curl -k -v https://localhost:8443/api/health 2>&1 | grep "SSL connection"

# Test cipher suites
nmap --script ssl-enum-ciphers -p 8443 localhost
```

### Port Already in Use

**Error:**
```
java.net.BindException: Address already in use
```

**Causes:**
1. Another process using port 8443
2. Previous instance didn't shut down

**Solutions:**
```bash
# Find process using port
lsof -i :8443
netstat -tulpn | grep 8443

# Kill process
kill -9 <PID>

# Or use different port
./mvnw spring-boot:run -Dserver.port=8444
```

---

## Security Considerations

### Why TLS 1.0 and 1.1 Are Disabled

**Vulnerabilities:**
- BEAST attack (TLS 1.0)
- POODLE attack (SSLv3, affects TLS 1.0)
- Weak cipher suites
- Outdated cryptographic algorithms

**Industry standards:**
- RFC 8996 (March 2021): Deprecates TLS 1.0 and 1.1
- PCI DSS: Requires TLS 1.2+ since June 2018
- Major browsers: Disabled TLS 1.0/1.1 in 2020

**Configuration:**
```yaml
server:
  ssl:
    enabled-protocols: TLSv1.2,TLSv1.3  # Only secure versions
```

### Cipher Suite Selection

**Strong cipher suites have:**
- **Forward Secrecy (ECDHE, DHE):** Past traffic stays encrypted if private key compromised
- **Authenticated Encryption (GCM):** Prevents tampering
- **Strong Algorithms:** AES-128/256, SHA-256/384

**Recommended:**
```yaml
ciphers: >
  TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256,
  TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384,
  TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA256
```

**Avoid:**
- RC4 (broken)
- DES, 3DES (too short)
- MD5, SHA1 (collision attacks)
- Static RSA key exchange (no forward secrecy)

### Key Size Recommendations

**RSA:**
- Minimum: 2048 bits
- Recommended: 2048 bits
- High security: 4096 bits (slower)
- Never: 1024 bits (broken)

**Elliptic Curve:**
- Minimum: 256 bits
- Recommended: 256 bits (equivalent to RSA 3072)
- High security: 384 bits

**Why larger keys:**
- Harder to break with brute force
- Future-proof against quantum computers (to some extent)
- Industry and compliance requirements

**Trade-offs:**
- Larger keys = slower handshakes
- 2048-bit RSA is the sweet spot for most applications
- 4096-bit is overkill for most use cases

### Certificate Pinning

**What is it:**
Pin (hardcode) specific certificates or public keys in your application.

**Why:**
- Prevents man-in-the-middle attacks with rogue CAs
- Extra security layer beyond standard certificate validation

**When to use:**
- Mobile applications
- High-security APIs
- Connections to specific known servers

**Example (Java):**
```java
TrustManager[] trustManagers = {
    new X509TrustManager() {
        public void checkServerTrusted(X509Certificate[] chain, String authType)
            throws CertificateException {
            // Verify certificate fingerprint
            String expectedFingerprint = "AA:BB:CC:DD...";
            String actualFingerprint = getFingerprint(chain[0]);
            if (!expectedFingerprint.equals(actualFingerprint)) {
                throw new CertificateException("Certificate pinning failed");
            }
        }
    }
};
```

**Risks:**
- Must update app when certificate rotates
- Can break app if not managed carefully
- Balance security vs. operational flexibility

### HSTS (HTTP Strict Transport Security)

**What is it:**
HTTP header that tells browsers to only use HTTPS.

**Why:**
- Prevents SSL stripping attacks
- Ensures all subdomains use HTTPS
- Included in HTTPS-only mode

**Configuration:**
```java
@Configuration
public class SecurityConfig extends WebSecurityConfigurerAdapter {
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.headers()
            .httpStrictTransportSecurity()
            .includeSubDomains(true)
            .maxAgeSeconds(31536000);  // 1 year
    }
}
```

**Header:**
```
Strict-Transport-Security: max-age=31536000; includeSubDomains
```

---

## Integration Examples

### WebClient with SSL

```java
@Configuration
public class WebClientConfig {

    @Autowired
    private SSLContext sslContext;

    @Bean
    public WebClient secureWebClient() {
        SslContext sslContext = new JdkSslContext(
            this.sslContext,
            true,  // isClient
            ClientAuth.NONE
        );

        HttpClient httpClient = HttpClient.create()
            .secure(spec -> spec.sslContext(sslContext));

        return WebClient.builder()
            .clientConnector(new ReactorClientHttpConnector(httpClient))
            .build();
    }
}
```

### RestTemplate with SSL

```java
@Configuration
public class RestTemplateConfig {

    @Autowired
    private SSLContext sslContext;

    @Bean
    public RestTemplate secureRestTemplate() throws Exception {
        SSLConnectionSocketFactory socketFactory =
            new SSLConnectionSocketFactory(sslContext);

        HttpClient httpClient = HttpClients.custom()
            .setSSLSocketFactory(socketFactory)
            .build();

        HttpComponentsClientHttpRequestFactory factory =
            new HttpComponentsClientHttpRequestFactory(httpClient);

        return new RestTemplate(factory);
    }
}
```

### Database Connection with SSL

**MySQL:**
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/mydb?useSSL=true&requireSSL=true&verifyServerCertificate=true
```

**PostgreSQL:**
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/mydb?ssl=true&sslmode=require
```

---

## Project Structure

```
ssl-template/
├── src/
│   ├── main/
│   │   ├── java/dev/nopsqi/ssl_template/
│   │   │   ├── SslTemplateApplication.java      # Main application class
│   │   │   ├── bootstrap/
│   │   │   │   └── DemoRunner.java              # Startup certificate info display
│   │   │   ├── config/
│   │   │   │   └── SslConfig.java               # SSLContext bean configuration
│   │   │   ├── controller/
│   │   │   │   ├── HealthController.java        # Basic health check endpoints
│   │   │   │   └── SslInfoController.java       # SSL info endpoints (dev only)
│   │   │   ├── service/
│   │   │   │   └── CertificateInfoService.java  # Certificate inspection service
│   │   │   └── model/
│   │   │       ├── CertificateInfo.java         # Certificate metadata DTO
│   │   │       └── SslConnectionInfo.java       # Connection metadata DTO
│   │   └── resources/
│   │       ├── application.yaml                 # Base SSL configuration
│   │       ├── application-dev.yaml             # Development profile
│   │       ├── application-prod.yaml            # Production profile
│   │       └── keystore/
│   │           ├── .gitignore                   # Exclude keystores from git
│   │           └── README.md                    # Keystore directory instructions
│   └── test/
│       └── java/dev/nopsqi/ssl_template/
├── scripts/
│   ├── generate-self-signed.sh                  # Create PKCS12 self-signed cert
│   ├── generate-jks.sh                          # Create JKS (legacy)
│   ├── convert-jks-to-pkcs12.sh                 # Format conversion
│   └── view-certificate.sh                      # Display cert details
├── pom.xml                                       # Maven configuration
├── README.md                                     # This file
└── CLAUDE.md                                     # Project-specific instructions
```

---

## Additional Resources

**Official Documentation:**
- [Spring Boot SSL Configuration](https://docs.spring.io/spring-boot/docs/current/reference/html/howto.html#howto.webserver.configure-ssl)
- [Java Secure Socket Extension (JSSE)](https://docs.oracle.com/javase/8/docs/technotes/guides/security/jsse/JSSERefGuide.html)

**Security Testing:**
- [SSL Labs Server Test](https://www.ssllabs.com/ssltest/)
- [Mozilla SSL Configuration Generator](https://ssl-config.mozilla.org/)

**Certificate Authorities:**
- [Let's Encrypt](https://letsencrypt.org/)
- [DigiCert](https://www.digicert.com/)
- [GlobalSign](https://www.globalsign.com/)

**Standards:**
- [RFC 8446: TLS 1.3](https://tools.ietf.org/html/rfc8446)
- [RFC 5280: X.509 Certificates](https://tools.ietf.org/html/rfc5280)
- [RFC 7292: PKCS #12](https://tools.ietf.org/html/rfc7292)
- [RFC 8996: Deprecating TLS 1.0 and 1.1](https://tools.ietf.org/html/rfc8996)

---

## Contributing

This is a template project for learning purposes. Feel free to:
- Report issues
- Suggest improvements
- Share your use cases
- Submit pull requests

---

## License

This template is provided as-is for educational purposes.

---

**Questions?** Check the troubleshooting section or review the inline code comments - every piece of code explains WHY it exists and how it works!
