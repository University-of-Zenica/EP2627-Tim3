#!/usr/bin/env bash
set -euo pipefail
home=${1:?Usage: start.sh /path/to/OpenAS2}
home=$(cd "$home" && pwd)
[[ -f "$home/config/config.xml" ]] || { echo 'Run setup.sh first.' >&2; exit 2; }
cd "$home/bin"
exec java -Xms32m -Xmx384m -DOPENAS2_LOG_DIR=../logs \
  -cp '../lib/*:../config' org.openas2.app.OpenAS2Server ../config/config.xml
