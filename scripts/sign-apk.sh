#!/usr/bin/env bash
set -euo pipefail
umask 077
version="$1"
unsigned="$2"
output="$3"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
tools="$ANDROID_HOME/build-tools/35.0.0"
bootstrap=false
if [ -n "${PARTISPLIT_SIGNING_BUNDLE:-}" ]; then
  printf '%s' "$PARTISPLIT_SIGNING_BUNDLE" | base64 --decode > "$tmp/bundle.zip"
  unzip -q "$tmp/bundle.zip" -d "$tmp"
  test -s "$tmp/signing.p12"
  test -s "$tmp/password.txt"
elif [ "$version" = "0.3.0" ] && [ -f signing/bootstrap-backup-certificate.pem ] && [ ! -f signing/certificate.sha256 ]; then
  bootstrap=true
  KEY_PASSWORD=$(openssl rand -hex 32)
  export KEY_PASSWORD
  echo "::add-mask::$KEY_PASSWORD"
  printf '%s\n' "$KEY_PASSWORD" > "$tmp/password.txt"
  keytool -genkeypair -storetype PKCS12 -keystore "$tmp/signing.p12" \
    -storepass:env KEY_PASSWORD -keypass:env KEY_PASSWORD -alias partisplit \
    -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=PartiSplit, O=Manuel Pollhammer"
  unset KEY_PASSWORD
else
  echo "Missing PARTISPLIT_SIGNING_BUNDLE; refusing to create a different signing key." >&2
  exit 1
fi
"$tools/zipalign" -f -p 4 "$unsigned" "$tmp/aligned.apk"
cp "$tmp/password.txt" "$tmp/key-password.txt"
"$tools/apksigner" sign --ks "$tmp/signing.p12" --ks-key-alias partisplit \
  --ks-pass "file:$tmp/password.txt" --key-pass "file:$tmp/key-password.txt" \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$output" "$tmp/aligned.apk"
"$tools/apksigner" verify --verbose --print-certs "$output" | tee "$tmp/verify.txt"
fingerprint=$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' "$tmp/verify.txt" | head -n 1)
test -n "$fingerprint"
if [ "$bootstrap" = true ]; then
  (cd "$tmp" && zip -q bundle.zip signing.p12 password.txt)
  openssl cms -encrypt -binary -aes-256-cbc -in "$tmp/bundle.zip" \
    -outform DER -out "$RUNNER_TEMP/partisplit-signing-backup.cms" \
    -recip signing/bootstrap-backup-certificate.pem \
    -keyopt rsa_padding_mode:oaep -keyopt rsa_oaep_md:sha256
  printf '%s\n' "$fingerprint" > "$RUNNER_TEMP/partisplit-certificate.sha256"
else
  test -f signing/certificate.sha256
  expected=$(tr -d '[:space:]' < signing/certificate.sha256)
  test "$fingerprint" = "$expected" || { echo "Signing certificate mismatch; refusing to release." >&2; exit 1; }
fi
"$tools/aapt" dump permissions "$output" | tee "$tmp/permissions.txt"
if grep -F 'android.permission.INTERNET' "$tmp/permissions.txt"; then exit 1; fi
"$tools/aapt" dump badging "$output" > "$tmp/badging.txt"
grep -F "package: name='org.pollhammer.partisplit'" "$tmp/badging.txt"
grep -F "versionName='$version'" "$tmp/badging.txt"
grep -F "application-label:'PartiSplit'" "$tmp/badging.txt"
printf '%s\n' "$fingerprint"
printf 'bootstrap=%s\n' "$bootstrap" >> "$GITHUB_OUTPUT"
