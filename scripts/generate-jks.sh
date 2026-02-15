#!/bin/bash

################################################################################
# Generate Self-Signed Certificate in JKS Format
################################################################################
#
# WHAT: Creates a self-signed SSL certificate in JKS (Java KeyStore) format
# WHY:  Some legacy systems still use JKS format
# WHEN: Only use this if you have a specific requirement for JKS
#       Otherwise, prefer PKCS12 format (use generate-self-signed.sh instead)
#
# DEPRECATION WARNING:
#   JKS is deprecated as of Java 9. Oracle recommends migrating to PKCS12.
#   This script is provided for legacy compatibility only.
#
################################################################################

set -e

# Configuration
KEYSTORE_DIR="../src/main/resources/keystore"
KEYSTORE_PATH="$KEYSTORE_DIR/ssl-template.jks"
KEYSTORE_PASS="changeit"
ALIAS="ssl-template"
VALIDITY_DAYS=365
DNAME="CN=localhost, OU=Development, O=NopSqi, L=Jakarta, ST=Jakarta, C=ID"

echo "=================================================="
echo "Generating JKS Keystore (Legacy Format)"
echo "=================================================="
echo ""
echo "⚠️  WARNING: JKS format is deprecated!"
echo "   - JKS is deprecated as of Java 9"
echo "   - Use PKCS12 format instead (generate-self-signed.sh)"
echo "   - This script is for legacy compatibility only"
echo ""
echo "Configuration:"
echo "  Keystore: $KEYSTORE_PATH"
echo "  Format:   JKS (legacy)"
echo "  Alias:    $ALIAS"
echo "  Validity: $VALIDITY_DAYS days"
echo ""

mkdir -p "$KEYSTORE_DIR"

# Generate JKS keystore
# WHY JKS is deprecated:
#   - Proprietary Java format (not an industry standard)
#   - Weaker encryption than PKCS12
#   - Not compatible with non-Java tools
#   - Oracle officially deprecated it in Java 9

keytool -genkeypair \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -storetype JKS \
  -keystore "$KEYSTORE_PATH" \
  -storepass "$KEYSTORE_PASS" \
  -validity "$VALIDITY_DAYS" \
  -dname "$DNAME"

# Note: JKS doesn't support SAN extension as easily as PKCS12
# This may cause issues with modern browsers

echo ""
echo "=================================================="
echo "JKS Keystore Generated"
echo "=================================================="
echo ""
echo "To use this keystore, update application.yaml:"
echo "  server.ssl.key-store: classpath:keystore/ssl-template.jks"
echo "  server.ssl.key-store-type: JKS"
echo ""
echo "⚠️  Recommendation: Migrate to PKCS12 format"
echo "   Run: ./convert-jks-to-pkcs12.sh"
echo ""
