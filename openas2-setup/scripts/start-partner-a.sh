
#!/usr/bin/env bash
set -euo pipefail

ROOT="${1:-$HOME/OpenAS2}"

cd "$ROOT/PartnerA/bin"

echo "Pokretanje Partnera A - port 10080"

exec java -Xms32m -Xmx384m \
    -DOPENAS2_LOG_DIR=../logs \
    -cp ".:../lib/*:../config" \
    org.openas2.app.OpenAS2Server \
    "../config/config.xml"
