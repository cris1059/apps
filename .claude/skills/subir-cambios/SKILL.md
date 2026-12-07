---
name: subir-cambios
description: Sube los cambios al repo con el flujo acordado. Crea una rama por subplan o tarea, hace el commit, el push y el pull request hacia `nativa`. Solo se usa cuando el usuario escribe /subir-cambios.
disable-model-invocation: true
argument-hint: "[nombre-de-rama] [sin-pr]"
---

# /subir-cambios

Solo corre cuando el usuario la invoca. Nunca hagas commit, push ni pull request por iniciativa propia: `CLAUDE.md` lo prohíbe.

**Repo:** `github.com/cris1059/apps`.
- Se trabaja sobre la rama base `nativa`.
- `main` es la versión Capacitor archivada. **No se toca:** no es base de nada ni recibe push.

## 1. Revisar antes de subir
1. Revisa `git status --short` y `git diff --stat`. Si no hay cambios, dilo y detente.
2. **Secretos:** si aparece `.env`, `.llave-kiosco`, `.secretos-2fa.json`, `*.jks`, `*.keystore`, `*.p8` o `*.p12`, detente y avisa. Nunca se incluyen.
3. **Datos:** que no haya datos reales en docs ni en pruebas. Solo valen `@ejemplo.mx` y «Empresa Demo».
4. **Pruebas:** si en esta sesión no se corrieron las que tocan al cambio, sugiere `/cerrar-tarea` primero. Si el usuario quiere seguir de todos modos, anótalo en el pull request.

## 2. Rama
- **Si ya estás en una rama de trabajo** (no `nativa`), úsala.
- **Si estás en `nativa`**, crea una rama nueva desde ahí:
  - Si el usuario pasó un nombre como argumento, usa ese nombre.
  - Si no, usa `sp-XX/<tema>` con el subplan activo de `docs/ESTADO.md` (por ejemplo `sp-05/diseno`).
  - Si el cambio no es de un subplan, usa un prefijo de tipo: `docs/…`, `ci/…` o `entorno/…`.
  - Muestra el nombre propuesto en tu mensaje. Si no está claro qué subplan o tema es, pregunta.
- Los cambios sin commit se llevan a la rama nueva (`git switch -c <rama>`).

## 3. Commit
- Agrega los archivos **por nombre**, no con `git add -A`. Así no se cuela nada inesperado.
- Mensaje en español:
  - Primera línea en imperativo, hasta 72 caracteres.
  - Cuerpo breve con qué cambió y por qué.
  - Al final, la línea de atribución que indique la sesión.
- Si conviene, haz un commit por tema, por ejemplo código por un lado y docs por otro.

## 4. Push y pull request
1. `git push -u origin <rama>`.
2. Abre el PR **solo si no se pasó `sin-pr`**:
   `gh pr create --base nativa --head <rama>`.
   - **Título:** el mismo del commit principal.
   - **Cuerpo**, en español:
     - **Resumen:** 3 a 5 viñetas.
     - **Verificación:** comandos y resultados reales.
     - **Pendientes:** con su número P# o B#.
     - Al final, la línea de atribución de PR que indique la sesión.
3. **Revisa el CI sin bloquear al agente principal.** Lanza un subagente en segundo plano con **Haiku** (`model: haiku`, `run_in_background: true`) que:
   - Solo lea: `gh pr checks <número>` cada ~60 s, con un límite de 40 min.
   - Si un check falla, saque el extracto del error con `gh run view <run> --log-failed`.
   - No haga cambios ni re-runs.
   Mientras tanto, el agente principal sigue con lo siguiente. Cuando el subagente avise, informa el resultado. Si el CI falla, corrige solo si el usuario lo pide.
4. **Nunca hagas merge.** El merge a `nativa` lo hace el usuario.

## 5. Informe al usuario
En 3 líneas:
- Rama y commits.
- Liga del pull request.
- Estado del CI: «en revisión por el subagente» si todavía no termina.

Si el pull request queda abierto, anótalo en `HANDOFF.md` en la línea **Git:** sin reescribir el resto.
