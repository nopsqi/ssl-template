#!/bin/bash

################################################################################
# Generate Self-Signed Certificate for Development
################################################################################
#
# WHAT: Creates a self-signed SSL certificate in PKCS12 keystore format
# WHY:  For development environments where you need HTTPS but don't want to
#       pay for a commercial certificate or deal with certificate authorities
# WHEN: Use this for local development only. For production, get a real
#       certificate from a trusted CA (Let's Encrypt, DigiCert, etc.)
#
################################################################################

set -e  # Exit on any error

# Configuration
KEYSTORE_DIR="../src/main/resources/keystore"
KEYSTORE_PATH="$KEYSTORE_DIR/ssl-template.p12"
KEYSTORE_PASS="changeit"
ALIAS="ssl-template"
VALIDITY_DAYS=365

# Certificate details (customize these for your needs)
# CN (Common Name): Should match your server hostname
# For development, use "localhost" so the certificate works locally
DNAME="CN=localhost, OU=Development, O=NopSqi, L=Jakarta, ST=Jakarta, C=ID"

echo "=================================================="
echo "Generating Self-Signed Certificate"
echo "=================================================="
echo ""
echo "Configuration:"
echo "  Keystore: $KEYSTORE_PATH"
echo "  Format:   PKCS12 (modern standard)"
echo "  Alias:    $ALIAS"
echo "  Validity: $VALIDITY_DAYS days"
echo "  Subject:  $DNAME"
echo ""

# Create keystore directory if it doesn't exist
mkdir -p "$KEYSTORE_DIR"

# Generate the certificate
# WHY each parameter:
#   -genkeypair:    Generate a key pair (private key + public certificate)
#   -alias:         Friendly name to identify this key in the keystore
#   -keyalg RSA:    Use RSA algorithm (industry standard, widely supported)
#   -keysize 2048:  2048-bit key (minimum recommended size for security)
#   -storetype:     PKCS12 is the modern format (JKS is deprecated in Java 9+)
#   -keystore:      Output file path
#   -storepass:     Password to protect the keystore
#   -validity:      How many days until the certificate expires
#   -dname:         Distinguished Name - who the certificate is issued to
#   -ext SAN:       Subject Alternative Name - modern browsers REQUIRE this
#                   SAN allows the cert to be valid for multiple names/IPs

keytool -genkeypair \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -storetype PKCS12 \
  -keystore "$KEYSTORE_PATH" \
  -storepass "$KEYSTORE_PASS" \
  -validity "$VALIDITY_DAYS" \
  -dname "$DNAME" \
  -ext "SAN=dns:localhost,ip:127.0.0.1"

# WHY 2048-bit RSA?
#   - 1024-bit is no longer considered secure
#   - 2048-bit is the current industry standard
#   - 4096-bit is more secure but slower (overkill for most use cases)

# WHY PKCS12 instead of JKS?
#   - JKS is Java-specific and deprecated as of Java 9
#   - PKCS12 is an industry standard (RFC 7292)
#   - PKCS12 works with other tools (OpenSSL, browsers, etc.)
#   - PKCS12 supports stronger encryption algorithms

# WHY include SAN (Subject Alternative Name)?
#   - Modern browsers (Chrome, Firefox) REQUIRE SAN extension
#   - Without SAN, browsers will reject the certificate
#   - SAN allows one certificate to be valid for multiple domains/IPs
#   - For localhost: we include both dns:localhost and ip:127.0.0.1

echo ""
echo "=================================================="
echo "Certificate Generated Successfully!"
echo "=================================================="
echo ""
echo "Next steps:"
echo "  1. Update application.yaml if needed (keystore path/password)"
echo "  2. Run the application with HTTPS enabled"
echo "  3. Test with: curl -k https://localhost:8443/api/health"
echo ""
echo "⚠️  Important notes:"
echo "  - This is a SELF-SIGNED certificate for development only"
echo "  - Browsers will show security warnings (this is expected)"
echo "  - The -k flag in curl means 'ignore certificate validation'"
echo "  - For production, get a certificate from a trusted CA"
echo "  - Password is '$KEYSTORE_PASS' - change this in production!"
echo ""
echo "To view certificate details, run:"
echo "  ./view-certificate.sh"
echo ""
