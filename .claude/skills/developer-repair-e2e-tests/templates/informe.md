# Plantilla del informe (Fase 5)

```markdown
DONE: <resumen de `$E resumen`>

## Reparación de la suite E2E

Estado: `repair-e2e-test.md` — <resumen de `$E resumen`>

| Test | Causa | Acción |
|---|---|---|
| `<fichero>` › <título; si se renombró, el nuevo y `(antes «<título antiguo>»)`> | test desactualizado / bug de app / pasa en solitario / sin determinar / no reparado / manual | <qué se cambió, `borrado`, o por qué no se tocó> |

**Tests borrados porque lo que comprobaban ya no existe**:
- `<fichero>` › <título>: <motivo del borrador> | ninguno

**Sin tocar porque no se pudo decidir**:
- `<fichero>` › <título>: <síntoma> | ninguno

**Omitidos por el propio test (skip)**:
- `<fichero>` › <título> | ninguno

**No conseguidos: tests manuales (necesitan a una persona)** — lánzalos a mano con `E2E_MANUAL=1 npx playwright test --grep @manual --headed`:
- `<fichero>` › <título> | ninguno

**Ficheros modificados** (sin commit):
- `<ruta>`
```

- ✅ CORRECTO: `DONE: TOTAL 42 · PASAN 40 · PENDIENTES 1 · MANUALES 1`
- ❌ INCORRECTO: `DONE: suite reparada` (no es la salida literal de `$E resumen`)
