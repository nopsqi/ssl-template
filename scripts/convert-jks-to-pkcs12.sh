#!/bin/bash

################################################################################
# Convert JKS Keystore to PKCS12 Format
################################################################################
#
# WHAT: Converts an existing JKS keystore to modern PKCS12 format
# WHY:  To migrate from deprecated JKS format to industry-standard PKCS12
# WHEN: When you have an existing JKS keystore that needs to be modernized
#
################################################################################

set -e

# Configuration
KEYSTORE_DIR="../src/main/resources/keystore"
SOURCE_JKS="$KEYSTORE_DIR/ssl-template.jks"
TARGET_P12="$KEYSTORE_DIR/ssl-template.p12"
PASSWORD="changeit"

echo "=================================================="
echo "Converting JKS to PKCS12"
echo "=================================================="
echo ""
echo "Source: $SOURCE_JKS"
echo "Target: $TARGET_P12"
echo ""

# Check if source exists
if [ ! -f "$SOURCE_JKS" ]; then
    echo "❌ Error: Source JKS file not found: $SOURCE_JKS"
    echo ""
    echo "Generate a JKS keystore first with:"
    echo "  ./generate-jks.sh"
    exit 1
fi

# Convert using keytool
# WHY this works:
#   - keytool -importkeystore copies keys/certificates between keystores
#   - It can convert between different formats (JKS, PKCS12, etc.)
#   - The source and destination passwords can be different

keytool -importkeystore \
  -srckeystore "$SOURCE_JKS" \
  -destkeystore "$TARGET_P12" \
  -srcstoretype JKS \
  -deststoretype PKCS12 \
  -srcstorepass "$PASSWORD" \
  -deststorepass "$PASSWORD"

# WHAT happens during conversion:
#   1. Reads all entries (keys + certificates) from source JKS
#   2. Converts each entry to PKCS12 format
#   3. Writes to new PKCS12 keystore
#   4. All aliases are preserved
#   5. Private keys are re-encrypted with PKCS12's stronger encryption

echo ""
echo "=================================================="
echo "Conversion Complete!"
echo "=================================================="
echo ""
echo "Next steps:"
echo "  1. Update application.yaml:"
echo "     server.ssl.key-store: classpath:keystore/ssl-template.p12"
echo "     server.ssl.key-store-type: PKCS12"
echo ""
echo "  2. Test the application to ensure SSL still works"
echo ""
echo "  3. Once verified, you can delete the old JKS file:"
echo "     rm $SOURCE_JKS"
echo ""
echo "Benefits of PKCS12:"
echo "  ✓ Industry standard (not Java-specific)"
echo "  ✓ Stronger encryption algorithms"
echo "  ✓ Compatible with OpenSSL and other tools"
echo "  ✓ Officially recommended by Oracle"
echo ""
