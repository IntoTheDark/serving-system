#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
python3 -B tools/sync_models.py --fetch
bash checks/trays.sh
bash gradlew build
