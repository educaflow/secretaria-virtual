# Barridos de completitud (subagentes)

Esta tabla **declara** los barridos de esta plantilla; cómo los lanza el motor (etapas en orden, paralelo dentro de cada una, contrato por la columna «Contrato de salida») → `../SKILL.md` §6.4; el prompt de cada subagente → `../prompts/barrido-completitud.md`.

- **Etapa A — cobertura**: primero, porque una HU o un ESC aceptados dan material nuevo al resto.
- **Etapa B — calidad y reglas**: sobre la spec ya completada con lo aceptado en A.

| Etapa | Barrido | Una instancia por cada… | Sobre qué piensa (iteración interna del subagente) | Catálogo | Contrato de salida |
|---|---|---|---|---|---|
| A | **historias-escenarios** | toda la spec (**instancia única**) | Cruza Actores, Pantallas, acciones y estados de los `entity-*.md`, Seguridad y `VAL-`/`RUI-` contra las HU/ESC existentes: qué declarado no lo ejercita ningún escenario. Propone la HU o el ESC que falta **con sus pasos redactados** conforme a «Historias de usuario» del `README.md`. | `catalogos/catalogo-historias-escenarios.md` | historias-escenarios |
| B | **pasos-escenarios** | historia de usuario (`HU-NNN`) del índice | ESC a ESC y paso a paso: (1) **granularidad**; (2) **pasos que faltan** (inicio de sesión, preparación, valores concretos, pulsación, respuesta literal); (3) **autosuficiencia** (nada presupone estado fuera de «Recursos y datos iniciales» y los datos de demo). Propone los pasos que sustituyen o se insertan. | `catalogos/catalogo-pasos-escenario.md` | pasos-escenarios |
| B | **validaciones-restricciones** | fichero `entity-*.md` | **Primero** la obligatoriedad campo a campo de cada `AllowProperties` (→ catálogo); **después**, campo a campo × acción a acción, las cuatro tablas del catálogo. Clasifica: siempre → `RES-`; anclada a una acción → `VAL-`. Propone `condición`/`mensaje`/`actor` cuando apliquen. | `catalogos/catalogo-validaciones.md` | reglas |
| B | **reglas-negocio** | fichero `entity-*.md` | Acción a acción y transición a transición (→ `README.md` «Reglas de negocio»). Propone la `fase` y, si aplican, `estado`/`condición`. | `catalogos/catalogo-reglas-negocio.md` | reglas |
| B | **campos-calculados** | fichero `entity-*.md` | Campo a campo (→ `README.md` «Campos calculados»): un campo que nadie envía en `Input AllowProperties` pero aparece en pantallas/escenarios es candidato. Propone `momento`/`sobreescribible`/`cálculo`. | `catalogos/catalogo-campos-calculados.md` | reglas |
| B | **reglas-ui** | fichero `screen-*.md` | Vista a vista del árbol y, dentro, sus campos, paneles y botones, considerando roles y estados (→ `README.md` «Reglas de UI»). Propone el `disparador` y, si aplican, `condición`/`actor`. | `catalogos/catalogo-reglas-ui.md` | reglas |

Reglas propias de esta plantilla:

- **CRITICAL** — lo obvio cuenta igual que lo complejo → `README.md` «Lo obvio pesa tanto como lo complicado».
- Los pasos de escenario propuestos cumplen `README.md` «Historias de usuario», incluidos los usuarios y centros de demo.
- **historias-escenarios** propone HU/ESC nuevos solo para **cubrir lo ya declarado** (una pantalla sin escenario, un actor con acceso sin historia, una validación sin escenario de error…).
- Frontera entre familias → `README.md` «Reglas de UI» (mnemotecnia); ante la duda, una sola vez, en la familia de su **efecto real**.
- **Iniciativas que modifican** (línea `**Modifica:**`): sobre un fichero `**Modelo existente:** sí` / `**Pantalla existente:** sí`, candidatas **solo del delta declarado**; **MUST NOT** re-especificar comportamiento preexistente.
  Excepción: **historias-escenarios** SÍ **MUST** proponer al menos un `ESC-` de **no-regresión** por cada pantalla/flujo existente que el delta roce (p. ej. «el flujo principal de la pantalla modificada sigue funcionando con el campo nuevo vacío»).
