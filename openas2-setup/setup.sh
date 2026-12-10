#!/usr/bin/env bash
set -euo pipefail
partner=${1:?Usage: setup.sh A|B /path/to/OpenAS2}
home=${2:?Usage: setup.sh A|B /path/to/OpenAS2}
[[ "$partner" == A || "$partner" == B ]] || { echo 'Partner must be A or B' >&2; exit 2; }
root=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
home=$(cd "$home" && pwd)
[[ -d "$home/bin" && -d "$home/lib" ]] || { echo 'OpenAS2 folder must contain bin/ and lib/' >&2; exit 2; }
command -v keytool >/dev/null || { echo 'Install a JDK (keytool missing).' >&2; exit 2; }
id="Partner$partner"
alias=partner${partner,,}
other=partner$([[ "$partner" == A ]] && echo b || echo a)
peer=$([[ "$partner" == A ]] && echo B || echo A)
cfg="$root/partner-${partner,,}"
mkdir -p "$home/config" "$home/data" "$root/certs"
read -rsp 'Local test keystore password (min 6 chars): ' password; echo
[[ ${#password} -ge 6 ]] || { echo 'Password must have at least 6 characters.' >&2; exit 2; }
store="$root/certs/Partner$partner.p12"
peerstore="$root/certs/Partner$peer.p12"
peercert="$root/certs/Partner$peer.cer"
if [[ ! -f "$store" ]]; then
  keytool -genkeypair -alias "$alias" -keyalg RSA -keysize 3072 -validity 365 \
    -dname "CN=$id, OU=AS2 Test, O=Sigurna Razmjena" -storetype PKCS12 \
    -keystore "$store" -storepass "$password" -keypass "$password"
fi
if [[ ! -f "$peercert" && -f "$peerstore" ]]; then
  keytool -exportcert -alias "$other" -keystore "$peerstore" -storetype PKCS12 \
    -storepass "$password" -rfc -file "$peercert"
fi
if [[ -f "$peercert" ]] && ! keytool -list -keystore "$store" -storetype PKCS12 \
    -storepass "$password" -alias "$other" >/dev/null 2>&1; then
  keytool -importcert -noprompt -alias "$other" -file "$peercert" \
    -keystore "$store" -storetype PKCS12 -storepass "$password"
fi
install -m 600 "$store" "$home/config/as2_certs.p12"
escaped_password=${password//\\/\\\\}
escaped_password=${escaped_password//&/\\&}
escaped_password=${escaped_password//\//\\/}
sed -e "s/REPLACE_WITH_LOCAL_KEYSTORE_PASSWORD/$escaped_password/g" \
    -e "s/LOCAL_DB_PASSWORD/$escaped_password/g" \
    -e "s/LOCAL_TCP_PASSWORD/$escaped_password/g" \
    "$cfg/config.xml.example" > "$home/config/config.xml"
chmod 600 "$home/config/config.xml"
cp "$cfg/partnerships.xml.example" "$home/config/partnerships.xml"
echo "Installed Partner $partner config at $home/config. Run setup for Partner $peer and then repeat this command to import its public certificate."
