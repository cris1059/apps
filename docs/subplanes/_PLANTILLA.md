# SP-XX · <App> · <Objetivo corto>

**Objetivo:** qué tendrá la persona usuaria al terminar (en sus palabras, no en las del código).
**Criterio de terminado:** cómo se comprueba, en Android **y** en iOS (contra `control-falso.js` o el backend real).
**Estado:** ⏳ (el estado oficial va en `docs/ESTADO.md`)

## Lo que dice el backend
Fuentes: `../../web/avantcode-<app>/backend/routes/…` · Web: `frontend/src/…`

| Endpoint | Respuesta | Notas (códigos de error, límites) |
|---|---|---|

Si falta o cambia un endpoint, se escribe primero en `backend-changes/<app>.md`.

## Decisiones
| Decisión | Por qué |
|---|---|

Las que sigan vigentes al cerrar el subplan se pasan a `docs/ARQUITECTURA.md`.

## Checklist
### Compartido
- [ ] Modelos y API
- [ ] ViewModel
- [ ] Pruebas en `commonTest`
### Android
- [ ] Pantallas
- [ ] Verificado con mobile-mcp
### iOS
- [ ] Pantallas
- [ ] Compila con el MCP de xcode
- [ ] Verificado con mobile-mcp
- [ ] XCUITest

## Pendientes (bloqueados)
| Qué | Espera (P#, B#, C#) |
|---|---|

## Hallazgos
Errores encontrados y cómo se resolvieron. Si es una trampa que se puede repetir, va también al `CLAUDE.md` correspondiente.

## Registro
- **AAAA-MM-DD** · …
