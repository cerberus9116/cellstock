@echo off
setlocal enabledelayedexpansion

if not exist debug.keystore (
  if exist debug.keystore.base64 (
    powershell -NoProfile -Command "[IO.File]::WriteAllBytes('debug.keystore', [Convert]::FromBase64String((Get-Content 'debug.keystore.base64' -Raw)))"
  )
)

if exist gradlew.bat (
  call gradlew.bat :app:assembleDebug %*
) else (
  gradle :app:assembleDebug %*
)
