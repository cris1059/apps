#!/usr/bin/env bash
# Verifica que la Mac tenga todo lo necesario para AvantCode Native (SP-00).
# Uso: ./scripts/verificar-entorno.sh
set -u
ok=0; falta=0
check() { # nombre, comando
  if out=$(eval "$2" 2>/dev/null) && [ -n "$out" ]; then
    printf "  ✅ %-26s %s\n" "$1" "$(echo "$out" | head -1)"; ok=$((ok+1))
  else
    printf "  ❌ %-26s %s\n" "$1" "${3:-no encontrado}"; falta=$((falta+1))
  fi
}
echo "== Sistema"
check "macOS"            "sw_vers -productVersion"
check "Arquitectura"     "uname -m"
echo "== Java / Android"
check "JAVA_HOME"        "[ -d \"\${JAVA_HOME:-}\" ] && echo \$JAVA_HOME" "define JAVA_HOME (ver ~/.zshrc)"
check "JDK"              "java -version 2>&1 | head -1"
check "ANDROID_HOME"     "[ -d \"\${ANDROID_HOME:-}\" ] && echo \$ANDROID_HOME"
check "sdkmanager"       "sdkmanager --version"
check "adb"              "adb --version | head -1"
check "emulator"         "emulator -version 2>/dev/null | head -1"
check "Platform API 37"  "ls \$ANDROID_HOME/platforms | grep 37"
check "Build-tools"      "ls \$ANDROID_HOME/build-tools | tail -1"
check "AVD"              "emulator -list-avds | head -1" "crear con avdmanager (ver SP-00)"
check "Android Studio"   "[ -d '/Applications/Android Studio.app' ] && defaults read '/Applications/Android Studio.app/Contents/Info' CFBundleShortVersionString"
echo "== Apple"
check "Xcode"            "xcodebuild -version | head -1" "instalar Xcode (requiere macOS actualizado)"
check "xcode-select"     "xcode-select -p | grep Xcode.app" "sudo xcode-select -s /Applications/Xcode.app"
check "Simulador iOS"    "xcrun simctl list runtimes | grep -m1 iOS"
check "xcodes"           "xcodes version"
echo "== Herramientas"
check "git"              "git --version"
check "gh (GitHub CLI)"  "gh --version | head -1"
check "gh autenticado"   "gh auth status 2>&1 | grep -m1 'Logged in'" "gh auth login"
check "kdoctor"          "kdoctor --version"
echo
echo "Resultado: $ok listos, $falta pendientes."
echo "Para el diagnóstico completo de KMP: kdoctor"
