#!/bin/bash

################################################################################
# View Certificate Information
################################################################################
#
# WHAT: Displays detailed information about a certificate in a keystore
# WHY:  To verify certificate properties, check expiration, debug SSL issues
# WHEN: After generating a certificate or when troubleshooting SSL problems
#
################################################################################

# Configuration (can be overridden via command-line arguments)
KEYSTORE_PATH="${1:-../src/main/resources/keystore/ssl-template.p12}"
KEYSTORE_PASS="${2:-changeit}"

echo "=================================================="
echo "Certificate Information"
echo "=================================================="
echo ""
echo "Keystore: $KEYSTORE_PATH"
echo ""

# Check if keystore exists
if [ ! -f "$KEYSTORE_PATH" ]; then
    echo "❌ Error: Keystore not found: $KEYSTORE_PATH"
    echo ""
    echo "Usage: $0 [keystore-path] [keystore-password]"
    echo ""
    echo "Example:"
    echo "  $0"
    echo "  $0 ../src/main/resources/keystore/ssl-template.p12 changeit"
    exit 1
fi

# Display certificate details
# WHY each flag:
#   -list:      Lists entries in the keystore
#   -v:         Verbose mode - shows detailed certificate information
#   -keystore:  Path to the keystore file
#   -storepass: Password to unlock the keystore

keytool -list -v \
  -keystore "$KEYSTORE_PATH" \
  -storepass "$KEYSTORE_PASS"

# WHAT information is displayed:
#   - Keystore type (JKS, PKCS12, etc.)
#   - Keystore provider
#   - Number of entries
#   - For each entry:
#     * Alias name
#     * Creation date
#     * Entry type (PrivateKeyEntry, trustedCertEntry, etc.)
#     * Certificate chain length
#     * Certificate fingerprints (SHA1, SHA256)
#     * Owner (Subject DN) - who the certificate is issued to
#     * Issuer DN - who signed the certificate
#     * Serial number
#     * Valid from/until dates (check for expiration!)
#     * Certificate fingerprints
#     * Signature algorithm
#     * Subject/Issuer public key algorithm
#     * Extensions (SAN, Key Usage, etc.)

# WHY this information matters:
#   - Expiration date: Prevents service outages from expired certificates
#   - Subject DN: Verifies certificate is issued to correct hostname
#   - Issuer DN: Shows who signed it (self-signed vs CA-signed)
#   - SAN extension: Required by modern browsers for localhost
#   - Key size: Ensures adequate security (2048-bit minimum)
#   - Signature algorithm: Should be strong (SHA256withRSA, not SHA1)

echo ""
echo "=================================================="
echo "Quick Certificate Check"
echo "=================================================="
echo ""

# Extract and display key information
# This makes it easier to quickly verify important details
CERT_INFO=$(keytool -list -v -keystore "$KEYSTORE_PATH" -storepass "$KEYSTORE_PASS" 2>/dev/null)

# Extract validity dates
VALID_FROM=$(echo "$CERT_INFO" | grep "Valid from:" | head -1 | sed 's/.*Valid from: //')
echo "Validity: $VALID_FROM"

# Extract Subject (who the certificate is for)
OWNER=$(echo "$CERT_INFO" | grep "Owner:" | head -1 | sed 's/Owner: //')
echo "Subject:  $OWNER"

# Check for SAN extension (required for modern browsers)
if echo "$CERT_INFO" | grep -q "SubjectAlternativeName"; then
    echo "✓ SAN extension present (required for browsers)"
else
    echo "⚠️  Warning: No SAN extension (may cause browser errors)"
fi

echo ""
echo "💡 Tips:"
echo "   - Check the 'Valid from/until' dates to ensure cert hasn't expired"
echo "   - For localhost, Subject should include 'CN=localhost'"
echo "   - For production, Issuer should be a trusted CA, not self-signed"
echo "   - Key size should be at least 2048 bits"
echo ""
