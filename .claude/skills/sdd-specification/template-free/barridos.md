# Barridos de completitud (subagentes)

Barridos que el skill lanza tras (re)generar el borrador, cada uno con su catálogo, buscando **candidatas que falten**; la mecánica (etapas en orden, paralelo dentro de cada etapa, el contrato lo dice la columna «Contrato de salida», solo entran las aceptadas) → `../SKILL.md` §6.4.

- **Etapa A — cobertura**: primero, porque una HU o un ESC aceptados dan material nuevo al resto.
- **Etapa B — calidad y requisitos**: sobre la spec ya completada con lo aceptado en A.

| Etapa | Barrido | Una instancia por cada… | Sobre qué piensa (iteración interna del subagente) | Catálogo | Contrato de salida |
|---|---|---|---|---|---|
| A | **historias-escenarios** | toda la spec (**instancia única**) | - Cruza Actores, «Contexto y alcance» (cada parte afectada), Requisitos y Seguridad contra las HU/ESC existentes: qué declarado no lo ejercita ningún escenario.<br>- **MUST** proponer al menos un `ESC-` de **no-regresión** por cada parte existente que la feature roce.<br>- Propone la HU o el ESC que falta **con sus pasos redactados** (numerados, concretos, autosuficientes, con usuarios/centros de demo). | `catalogos/catalogo-historias-escenarios.md` | historias-escenarios |
| B | **pasos-escenarios** | historia de usuario (`HU-NNN`) del índice | ESC a ESC de su historia y, dentro de cada uno, paso a paso:<br>1. **granularidad**;<br>2. **pasos que faltan** (inicio de sesión, preparación, valores concretos, pulsación, respuesta literal);<br>3. **autosuficiencia**.<br>Propone los pasos concretos que sustituyen o se insertan. | `catalogos/catalogo-pasos-escenario.md` | pasos-escenarios |
| B | **requisitos** | toda la spec (**instancia única**) | - Recorre el catálogo apartado a apartado (seguridad y alcance por centro, datos existentes, fallo y degradación, textos e idiomas, resto de pantallas no tocadas, administración de la feature, límites).<br>- Lo cruza con «Contexto y alcance» y las HU/ESC: qué condición necesaria para que la feature funcione no está escrita. | `catalogos/catalogo-requisitos.md` | reglas |

Reglas de los barridos:

- Leer toda la spec, no duplicar, catálogo no exhaustivo (`(fuera de catálogo)`), lenguaje de negocio y no inventar funcionalidad → `../prompts/barrido-completitud.md`.
- Proponer también las candidatas obvias → `README.md` «Lo obvio pesa tanto como lo complicado».
- **Barrido `requisitos` y el contrato `reglas`:** el campo `tipo` del JSONL (`RES`/`VAL`/`RN`/`CC`/`RUI`) es **solo orientativo** sobre el efecto de la candidata (bloquea / actúa / calcula / muestra); al incorporarla, el requisito toma un ID `REQ-NNN` y, si ayuda, el efecto se recoge en su `etiqueta`. **MUST NOT** aparecer en la spec ningún ID con esos prefijos.
