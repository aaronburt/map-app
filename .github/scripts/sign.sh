#!/usr/bin/env bash
set -euo pipefail

unsigned=$1
signed=$2
key=$(mktemp)
trap 'rm -f "$key"' EXIT
printf '%s' "$SIGNING_KEYSTORE_BASE64" | base64 --decode > "$key"

tools=${BUILD_TOOLS:-$(find "$ANDROID_HOME/build-tools" -name apksigner | sort -V | tail -1 | xargs dirname)}

"$tools/apksigner" sign --ks "$key" --ks-type PKCS12 --ks-key-alias mapapp \
  --ks-pass env:SIGNING_PASSWORD --key-pass env:SIGNING_PASSWORD \
  --min-sdk-version 29 --out "$signed" "$unsigned"

actual=$("$tools/apksigner" verify --min-sdk-version 29 --print-certs "$signed" | grep -m1 'certificate SHA-256 digest' | awk '{print $NF}')
expected=$(keytool -exportcert -keystore "$key" -storepass:env SIGNING_PASSWORD -alias mapapp | sha256sum | cut -d' ' -f1)
test -n "$actual"
test "$actual" = "$expected"
"$tools/zipalign" -c 4 "$signed"

echo "$actual"
