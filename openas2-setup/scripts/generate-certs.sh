

set -euo pipefail

ROOT="${1:-$HOME/OpenAS2}"

A="$ROOT/PartnerA/config"
B="$ROOT/PartnerB/config"

mkdir -p "$A" "$B"

if [[ -e "$A/as2_certs.p12" || -e "$B/as2_certs.p12" ]]; then
    echo "Certifikati vec postoje. Koristi cistu instalaciju."
    exit 1
fi

read -rsp "Unesi lozinku za testne certifikate: " AS2_STOREPASS
echo
export AS2_STOREPASS
trap 'unset AS2_STOREPASS' EXIT

keytool -genkeypair \
    -alias partnera \
    -keyalg RSA -keysize 3072 \
    -sigalg SHA256withRSA \
    -validity 365 \
    -dname "CN=PartnerA,O=EP2627-Tim3,C=BA" \
    -storetype PKCS12 \
    -keystore "$A/as2_certs.p12" \
    -storepass:env AS2_STOREPASS

keytool -genkeypair \
    -alias partnerb \
    -keyalg RSA -keysize 3072 \
    -sigalg SHA256withRSA \
    -validity 365 \
    -dname "CN=PartnerB,O=EP2627-Tim3,C=BA" \
    -storetype PKCS12 \
    -keystore "$B/as2_certs.p12" \
    -storepass:env AS2_STOREPASS

keytool -exportcert -rfc \
    -alias partnera \
    -keystore "$A/as2_certs.p12" \
    -storepass:env AS2_STOREPASS \
    -file "$A/partnera.cer"

keytool -exportcert -rfc \
    -alias partnerb \
    -keystore "$B/as2_certs.p12" \
    -storepass:env AS2_STOREPASS \
    -file "$B/partnerb.cer"

keytool -importcert -noprompt \
    -alias partnerb \
    -file "$B/partnerb.cer" \
    -keystore "$A/as2_certs.p12" \
    -storepass:env AS2_STOREPASS

keytool -importcert -noprompt \
    -alias partnera \
    -file "$A/partnera.cer" \
    -keystore "$B/as2_certs.p12" \
    -storepass:env AS2_STOREPASS

echo "Certifikati uspjesno generisani i razmijenjeni."
