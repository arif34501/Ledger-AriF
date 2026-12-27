#!/bin/sh
# Run ONCE, on your own computer or in Termux (pkg install openjdk-17). Never commit the output.
set -e
keytool -genkeypair -keystore ledger-arif.jks -storetype PKCS12 -alias ledgerarif \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Ledger AriF"
base64 ledger-arif.jks | tr -d '\n' > keystore.base64.txt
echo "Done. Back up ledger-arif.jks and its password in two safe places."
echo "GitHub secret KEYSTORE_BASE64 = contents of keystore.base64.txt"
