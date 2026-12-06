#!/bin/bash
# Entorno de pruebas con el backend REAL de Control y una empresa ficticia. MySQL en Docker (puerto 3307).
#   arriba  → MySQL + backend (:5200) + panel web (:1063)
#   abajo   → detiene todo (los datos se conservan)
#   borrar  → detiene todo y borra la base (la siguiente vez se siembra de cero)
#   sembrar → crea «Empresa Demo» (sembrar-empresa.js)
set -e
AQUI="$(cd "$(dirname "$0")" && pwd)"
WEB="$HOME/Projects/Avantcode/Apps/web/avantcode-control"
LOGS="${TMPDIR:-/tmp}/avantcode-pruebas"; mkdir -p "$LOGS"
case "$1" in
  arriba)
    docker compose -f "$AQUI/docker-compose.yml" up -d --wait
    (cd "$WEB/backend" && nohup node server.js > "$LOGS/backend.log" 2>&1 < /dev/null & disown)
    (cd "$WEB/frontend" && nohup npx vite --port 1063 > "$LOGS/frontend.log" 2>&1 < /dev/null & disown)
    sleep 5; curl -sf localhost:5200/api/salud >/dev/null && echo "Backend :5200 ✓ · Panel http://localhost:1063 ✓ · Logs en $LOGS" ;;
  abajo)
    pkill -f "avantcode-control/backend.*server.js" 2>/dev/null || pkill -f "node server.js" 2>/dev/null || true
    pkill -f "vite --port 1063" 2>/dev/null || true
    docker compose -f "$AQUI/docker-compose.yml" stop ;;
  borrar)
    "$0" abajo || true
    docker compose -f "$AQUI/docker-compose.yml" down -v
    rm -f "$AQUI/.secretos-2fa.json" "$AQUI/.llave-kiosco" ;;
  sembrar)
    node "$AQUI/sembrar-empresa.js" ;;
  *) echo "Uso: $0 arriba | abajo | borrar | sembrar"; exit 1 ;;
esac
