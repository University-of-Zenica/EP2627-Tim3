
#!/usr/bin/env bash
set -euo pipefail

ROOT="${1:-$HOME/OpenAS2}"

cd "$ROOT/PartnerB/bin"

echo "Pokretanje Partnera B - port 10081"

exec java -Xms32m -Xmx384m \
    -DOPENAS2_LOG_DIR=../logs \
    -cp ".:../lib/*:../config" \
    org.openas2.app.OpenAS2Server \
    "../config/config.xml"
