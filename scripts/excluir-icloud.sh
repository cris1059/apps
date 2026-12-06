#!/bin/zsh
# El Escritorio está sincronizado con iCloud Drive. iCloud sube y DUPLICA ("archivo 2.xml") los miles de
# archivos que genera Gradle, lo que rompe la compilación y la hace lentísima.
# Este script crea las carpetas generadas y les pone el atributo que hace que iCloud las ignore.
# Correr después de clonar o de un `./gradlew clean`.
set -e
cd "$(dirname "$0")/.."
dirs=(.gradle .kotlin build build-logic/.gradle build-logic/.kotlin build-logic/convention/build)
for m in core/* apps/*/shared apps/*/androidApp; do [[ -f $m/build.gradle.kts ]] && dirs+=($m/build); done
for m in apps/*/iosApp; do dirs+=($m/build); done
for d in $dirs; do
  mkdir -p "$d"
  xattr -w 'com.apple.fileprovider.ignore#P' 1 "$d"
done
# Borra duplicados que iCloud ya haya creado en carpetas generadas
find . \( -path '*/build/*' -o -path './.gradle/*' -o -path '*/.kotlin/*' \) -name '* [0-9]*' -delete 2>/dev/null || true
echo "iCloud ignorará ${#dirs} carpetas generadas."
