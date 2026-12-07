#!/usr/bin/env bash
set -euo pipefail

if [ ! -f debug.keystore ] && [ -f debug.keystore.base64 ]; then
  base64 -d debug.keystore.base64 > debug.keystore
fi

if [ -x ./gradlew ]; then
  ./gradlew :app:assembleDebug "$@"
elif command -v gradle >/dev/null 2>&1; then
  gradle :app:assembleDebug "$@"
else
  echo "Erro: nem ./gradlew nem gradle foram encontrados no PATH."
  exit 1
fi
