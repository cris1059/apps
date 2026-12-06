#!/usr/bin/env python3
"""Hook PreToolUse: impide instalar, lanzar o probar la app de PRODUCCIÓN de Control.

Se bloquea (exit 2) cuando el comando instala, lanza o prueba algo y apunta a:
  - el id exacto de prod `mx.avantcode.control` (no `.local`, `.uitests`, ni paquetes de código);
  - la tarea Gradle `:apps:control:androidApp:installProd…`;
  - el esquema de Xcode «Control» (no «Control Local»).
Leer, buscar o compilar no se bloquea.
"""
import json, re, sys

datos = json.load(sys.stdin)
herramienta = datos.get("tool_name", "")
texto = json.dumps(datos.get("tool_input", {}), ensure_ascii=False)
if herramienta == "Bash":
    texto = datos.get("tool_input", {}).get("command", "")

ID_PROD = re.compile(r"mx\.avantcode\.control(?![\w.])")
ACCION = re.compile(r"\bam start\b|\bmonkey\b|adb (-s \S+ )?install|simctl (launch|install)|launch_app|install_app|open_url")
GRADLE_PROD = re.compile(r":apps:control:androidApp:installProd")
ESQUEMA_PROD = re.compile(r"""-scheme\s+(["']?)Control\1(?=\s|$)""")
XCODE_ACCION = re.compile(r"\b(test|build-for-testing|test-without-building)\b")

motivo = None
if GRADLE_PROD.search(texto):
    motivo = "instala la variante prod de Control; usa :apps:control:androidApp:installLocalDebug"
elif ID_PROD.search(texto) and (herramienta.startswith("mcp__mobile-mcp__") or ACCION.search(texto)):
    motivo = "lanza o instala mx.avantcode.control (prod); usa mx.avantcode.control.local"
elif ESQUEMA_PROD.search(texto) and XCODE_ACCION.search(texto):
    motivo = "corre pruebas con el esquema «Control» (prod); usa -scheme \"Control Local\""

if motivo:
    print(f"Bloqueado por la regla «nunca producción» (CLAUDE.md): {motivo}.", file=sys.stderr)
    sys.exit(2)
sys.exit(0)
