#!/usr/bin/env bash
# Generates a PKCS12 keystore for Lyndex release signing.
# The keystore and keystore.properties are gitignored. For a real production
# release, generate your own key and keep it offline.
set -euo pipefail
cd "$(dirname "$0")/.."

OUT="${1:-lyndex-release.jks}"
ALIAS="${LYNDEX_KEY_ALIAS:-lyndex}"
PASS="${LYNDEX_KEY_PASSWORD:-$(openssl rand -base64 24 | tr -d '/+=' | cut -c1-24)}"

if ! command -v openssl >/dev/null 2>&1; then
  echo "openssl is required" >&2
  exit 1
fi
if [ -e "$OUT" ]; then
  echo "$OUT already exists; refusing to overwrite" >&2
  exit 1
fi

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

openssl req -x509 -newkey rsa:4096 -sha256 -days 10950 -nodes \
  -keyout "$tmp/key.pem" -out "$tmp/cert.pem" \
  -subj "/CN=Lyndex/O=Exelyn Research/C=ID" >/dev/null 2>&1
openssl pkcs12 -export -inkey "$tmp/key.pem" -in "$tmp/cert.pem" \
  -name "$ALIAS" -out "$OUT" -passout "pass:$PASS"

umask 077
cat > keystore.properties <<EOF
storeFile=$OUT
storePassword=$PASS
keyAlias=$ALIAS
keyPassword=$PASS
EOF
chmod 600 "$OUT" keystore.properties
echo "Generated $OUT and keystore.properties (both gitignored)."
