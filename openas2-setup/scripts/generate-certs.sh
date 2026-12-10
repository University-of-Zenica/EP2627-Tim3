#!/usr/bin/env bash
set -euo pipefail

ROOT="${1:-$HOME/OpenAS2}"
ROOT=$(cd "$ROOT" && pwd)
SETUP_ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
A="$ROOT/PartnerA"
B="$ROOT/PartnerB"
for instance in "$A" "$B"; do
    [[ -d "$instance/bin" && -d "$instance/lib" ]] || {
        echo "OpenAS2 instance must contain bin/ and lib/: $instance" >&2
        exit 2
    }
done
command -v keytool >/dev/null || { echo 'JDK keytool is required.' >&2; exit 2; }
mkdir -p "$A/config" "$B/config"

read -rsp 'Unesi lozinku za testne certifikate (ista za A i B): ' AS2_STOREPASS
echo
[[ "$AS2_STOREPASS" =~ ^[A-Za-z0-9._-]{6,64}$ ]] || {
    echo 'Lozinka mora imati 6–64 slova, brojeva, tačaka, crtica ili donjih crta.' >&2
    exit 2
}
export AS2_STOREPASS
trap 'unset AS2_STOREPASS' EXIT

targets=(
    "$A/config/as2_certs.p12" "$A/config/config.xml" "$A/config/partnerships.xml"
    "$A/config/partnera.cer" "$A/config/partnerb.cer"
    "$B/config/as2_certs.p12" "$B/config/config.xml" "$B/config/partnerships.xml"
    "$B/config/partnera.cer" "$B/config/partnerb.cer"
)
existing=()
for target in "${targets[@]}"; do [[ ! -f "$target" ]] || existing+=("$target"); done
if (( ${#existing[@]} > 0 )); then
    backup="$ROOT/backup-before-cert-setup-$(date +%Y%m%d%H%M%S)"
    for target in "${existing[@]}"; do
        relative=${target#"$ROOT"/}
        mkdir -p "$backup/$(dirname "$relative")"
        cp -p "$target" "$backup/$relative"
    done
    echo "Existing config/certificates backed up to: $backup"
fi

rm -f "$A/config/as2_certs.p12" "$B/config/as2_certs.p12"
keytool -genkeypair -alias partnera -keyalg RSA -keysize 3072 \
    -sigalg SHA256withRSA -validity 365 -dname 'CN=PartnerA,O=EP2627-Tim3,C=BA' \
    -storetype PKCS12 -keystore "$A/config/as2_certs.p12" -storepass:env AS2_STOREPASS
keytool -genkeypair -alias partnerb -keyalg RSA -keysize 3072 \
    -sigalg SHA256withRSA -validity 365 -dname 'CN=PartnerB,O=EP2627-Tim3,C=BA' \
    -storetype PKCS12 -keystore "$B/config/as2_certs.p12" -storepass:env AS2_STOREPASS

keytool -exportcert -rfc -alias partnera -keystore "$A/config/as2_certs.p12" \
    -storepass:env AS2_STOREPASS -file "$A/config/partnera.cer"
keytool -exportcert -rfc -alias partnerb -keystore "$B/config/as2_certs.p12" \
    -storepass:env AS2_STOREPASS -file "$B/config/partnerb.cer"
keytool -importcert -noprompt -alias partnerb -file "$B/config/partnerb.cer" \
    -keystore "$A/config/as2_certs.p12" -storepass:env AS2_STOREPASS
keytool -importcert -noprompt -alias partnera -file "$A/config/partnera.cer" \
    -keystore "$B/config/as2_certs.p12" -storepass:env AS2_STOREPASS

for partner in a b; do
    destination="$ROOT/Partner${partner^^}/config"
    source="$SETUP_ROOT/partner-$partner"
    sed -e "s/REPLACE_WITH_LOCAL_KEYSTORE_PASSWORD/$AS2_STOREPASS/g" \
        -e "s/LOCAL_DB_PASSWORD/$AS2_STOREPASS/g" \
        -e "s/LOCAL_TCP_PASSWORD/$AS2_STOREPASS/g" \
        "$source/config.xml.example" > "$destination/config.xml"
    chmod 600 "$destination/config.xml" "$destination/as2_certs.p12"
    cp "$source/partnerships.xml.example" "$destination/partnerships.xml"
done

echo 'Certifikati i lokalne konfiguracije A/B su pripremljeni.'
echo 'Pokreni start-partner-a.sh i start-partner-b.sh u odvojenim terminalima.'
