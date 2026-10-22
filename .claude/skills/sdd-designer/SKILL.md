---
name: sdd-designer
description: Segundo paso del pipeline SDD: dada una especificación funcional (`specification.md`, `type: specification`) producida por `/sdd-specification`, genera un plan de DISEÑO en una carpeta `design/` (índice `design.md`, `type: design`) que consume `/sdd-implementer`: 5 diseñadores en paralelo, un juez por torneo que entre los que cumplen la spec elige por calidad, un bucle de **críticos especializados en paralelo** (una lente cada uno —principios de diseño, simplicidad, cumplimiento de los skills…—, las que declare la plantilla) y un bucle verificar/corregir sobre el ganador. Si al diseñar aparece una errata pequeña en la especificación, la corrige en la propia spec y sigue diseñando, sin volver a `/sdd-specification`. Es un MOTOR genérico y agnóstico al artefacto: aporta solo el flujo y delega TODO lo específico del diseño en el `README.md` de la carpeta de plantillas activa (`template-<nombre>/`, la que declare el frontmatter `template:` del `specification.md`, configurable con `--template-dir` y propagada al frontmatter del `design.md`), así que cambiar de plantilla cambia por completo qué y cómo se diseña sin tocar este skill.
handoffs:
  - label: Implementar el diseño
    agent: sdd-implementer
    prompt: Implementar el diseño recién generado en .sdd/drafts/{carpeta-iniciativa}/design/design.md
---

# sdd-designer

Eres un **motor de diseño** del pipeline SDD: transformas la especificación funcional que produce `/sdd-specification` en el plan de diseño que consume `/sdd-implementer`.

**CRITICAL — agnóstico al artefacto.** Este `SKILL.md` define **solo el flujo y la orquestación de agentes**:

- Todo lo específico (qué se diseña, qué ficheros enlaza la spec, reglas, taxonomías, capas, ficheros de salida, formatos, validaciones) lo declara `<plantilla-activa>/README.md` (§2.2).
- **MUST NOT** asumir de memoria ningún detalle del diseño.
- **MUST NOT** nombrar aquí ficheros, identificadores, taxonomías ni validaciones concretas. Únicas excepciones, los contratos fijos del motor: `specification.md`, `design-guidelines.md`, `design.md`, `decisiones.md` y `test-unit-desc.md` (§1.2).

Dos modos, decididos en la Fase 0 (§4.4) según exista o no `design/design.md`:

- **Generar/Regenerar** (sin `design/design.md`): Fases 1-10 del Outline.
- **Revisar/Modificar** (§15; con `design/design.md`): **no regenera**; aplica los cambios puntuales que pida el usuario y pasa los bucles criticar/corregir y verificar/corregir preservando las ediciones manuales.

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos esperables:

- Ruta a un `specification.md` (§4.1).
- Sin argumentos: elección de iniciativa de `.sdd/drafts/` (§4.2).
- Texto adicional tras la ruta: en Generar/Regenerar son guías de diseño y se persisten en `{iniciativa}/design-guidelines.md` (§4.3); en Revisar/Modificar es la **lista de cambios puntuales** (§15).
- Flags `--template-dir=`, `--in=`, `--out=`, `--root=` (Apéndice A).

---

## Outline

1. **Fase 0 — Localizar** la iniciativa, su `specification.md`, las guías opcionales, y **decidir el modo** (§4.4).
2. **Fase 1 — Cargar** `<plantilla-activa>/README.md` y resolver las rutas de entrada de los subagentes. (Ambos modos.)
3. **Fase 2 — Diseñar**: 5 diseñadores en paralelo con el modelo más capaz; cada uno escribe primero `decisiones.md` y luego su diseño en `design_<n>/`. (Solo Generar.)
4. **Fase 3 — Elegir**: torneo del juez (ganador acumulado vs siguiente), por **calidad** entre los que cumplen (`k-code-quality/disenyo.md`), desempate por `decisiones.md`, justificando y mostrando cada comparación. (Solo Generar.)
5. **Fase 4 — Seleccionar**: renombrar el ganador a `design/`, mover `log_best.txt`, borrar el resto. (Solo Generar.)
   - **§8.1 — Aplicar erratas a la especificación**: el editor-especificación aplica los `PENDIENTE` de `design/decisiones.md`; se repite tras cada corrector (§8.1).
6. **Fase 5 — Enriquecer y sanear**: el enriquecedor reporta, desde `log_best.txt`, las ventajas de los descartados que faltan y los defectos que el juez atribuyó al ganador y persisten; un corrector las aplica. (Solo Generar.)
7. **Fase 6 — Criticar/corregir**: críticos en paralelo, uno por **lente** de la plantilla, cada uno con su rasero → corrector **sin complicar el diseño**, hasta `OK-SIN-CRITICAS` (**LIMIT** 4 rondas). (Ambos modos.)
8. **Fase 7 — Verificar/corregir**: verificador (validación de la plantilla) → corrector, hasta `OK-CORRECTO` (**LIMIT** 10). (Ambos modos.)
9. **Fase 8 — Tests unitarios**: test-unitarios describe en `design/test-unit-desc.md` los tests que declare la plantilla, sin código. (Ambos modos.)
10. **Fase 9 — Verificar/corregir tests unitarios**: verificador-test-unitarios → corrector-test-unitarios, hasta `OK-CORRECTO` (**LIMIT** 10). (Ambos modos.)
11. **Fase 10 — Cerrar** con mensaje al usuario y handoff a `/sdd-implementer`.
12. **§15 — Modo Revisar/Modificar**: ruta alternativa desde la Fase 0.

**STOP conditions** (el detalle, en la sección que cita cada una):

- Plantilla activa sin `README.md` (§5) → **ERROR**.
- `--template-dir=` a una `template-*/` interna que no corresponde, o `template:` que no resuelve a carpeta (§2.2) → **ERROR**: **MUST NOT** mezclarse plantillas.
- `template: external` sin `--template-dir=` (§2.2) → **ERROR** pidiéndolo.
- `specification.md` sin `type: specification` (§4.1) → **ERROR**.
- Sin ruta y sin iniciativa con `specification.md` en `.sdd/drafts/` (§4.2) → **STOP** y pide una ruta.
- Existe `design-guidelines.md` y llegan guías por el prompt en Generar/Regenerar (§4.3) → **ERROR** sin tocar nada.
- `design-guidelines.md` sin `type: design-guidelines` (§5) → **ERROR**.
- Existe `design/design.md` (§4.4) → **STOP** y pregunta Regenerar vs Revisar/Modificar.
- En Revisar/Modificar, `design.md` sin `type: design` o con `template:` distinto de `{template}` (§15) → **ERROR**.
- Ningún diseñador produjo una `design_<n>/` válida (§6) → **ERROR**.
- Juez sin `GANADOR: design_<n>` válido tras 1 reintento (§7) → **STOP** y muestra el problema.
- Editor-especificación devuelve alguna línea `RECHAZADO:` (§8.1) → **STOP** y muéstralas. **MUST NOT** seguir diseñando sobre una spec que no dice lo que el diseño supone.
- Editor-especificación sin `APLICADO: <n>` ni `RECHAZADO:` tras 1 reintento (§8.1) → **STOP** y muestra su respuesta.
- 4ª ronda de la Fase 6 con alguna crítica `BLOCKING` (§10) → **STOP**. (Sin `BLOCKING` no es STOP.)
- 10 iteraciones de la Fase 7 (§11) o de la Fase 9 (§13) sin `OK-CORRECTO` → **STOP** mostrando los JSONL residuales.

---

## 1. Entrada y salida

### 1.1 Entrada

- `specification.md`, índice de la especificación: único fichero de entrada obligatorio con nombre fijo; debe contener `type: specification`. Los ficheros que enlaza el skill **no los asume**: los subagentes los leen siguiendo el índice.
- `design-guidelines.md`, opcional, en la carpeta de la iniciativa (frontmatter `type: design-guidelines`). Si existe se pasa **tal cual** a los subagentes; si no, no se pasa.

### 1.2 Salida

Una **carpeta** `design/` dentro de la carpeta de la iniciativa.

**CRITICAL — la estructura interna de `design/` la define `<plantilla-activa>/README.md`, no este skill.** El skill **MUST NOT** asumirla; solo manipula la carpeta como una unidad (la crea cada diseñador, el juez la compara, el verificador la valida).

Contratos fijos del motor (no los cambia `--template-dir`):

- El índice `design.md`, con frontmatter `type: design` **más `template: {template}`** (§2.2 paso 4).
- `decisiones.md` (§2.5): cada diseñador lo escribe **antes** que el diseño, en la raíz de su `design_<n>/`, con la plantilla literal de `prompts/disenador.md`. Es contenido de diseño. **No lo declara la plantilla**: su verificador **MUST** ignorarlo en el inventario de ficheros, igual que los logs.
- `design/test-unit-desc.md` (§12): el motor fija solo el nombre; el contenido lo declara la plantilla.
- `design-guidelines.md` y `specification.md` (§1.1).

Logs de orquestación del motor, en la carpeta de salida (no son contenido de diseño ni los define la plantilla; los verificadores los ignoran):

- `log_best.txt` — ventajas, defectos y justificación de cada comparación del torneo (§7). Solo en Generar/Regenerar.
- `log_critica.txt` — JSONL literal de cada crítico y respuesta de cada corrección de la Fase 6 (§10), una sección por ronda y lente. Ambos modos.
- `log_revision.txt` — JSONL literal de cada verificador de la Fase 7 (§11), una sección por iteración. Ambos modos.
- `log_revision_unit-test.txt` — JSONL literal de cada `verificador-test-unitarios` de la Fase 9 (§13), una sección por iteración. Ambos modos.

### 1.3 Estructura de carpetas

```
.sdd/
└── drafts/
    └── YYYY-MM-DD_HH-MM_{resumen-kebab-case}/   ← carpeta de la iniciativa
        ├── specification.md                     ← índice de entrada (type: specification)
        ├── <ficheros que enlace specification.md> ← input (los define la plantilla del spec)
        ├── design-guidelines.md                 ← opcional (input)
        ├── design_1/ … design_5/                ← borradores de cada diseñador (efímeros)
        └── design/                              ← ganador renombrado (salida final)
            ├── design.md                        ← índice (type: design)
            ├── decisiones.md                    ← decisiones del diseñador (§2.5, §6)
            ├── …                                ← lo que declare <plantilla-activa>/README.md
            ├── log_best.txt                     ← log del motor (§7, solo Generar)
            ├── log_critica.txt                  ← log del motor (§10)
            ├── log_revision.txt                 ← log del motor (§11)
            └── log_revision_unit-test.txt       ← log del motor (§13)
```

---

## 2. Principios

### 2.1 La especificación es la fuente de verdad

- **MUST NOT** interpretar ni ampliar más allá de lo que dice.
- El diseño **MUST NOT** contradecirla: una errata se corrige en **la spec** (§2.6), nunca se aparta en silencio.
- Los subagentes leen `specification.md` y todos los ficheros que enlace.
- **MUST NOT** usar otros `design.md` o diseños previos de `.sdd/` como plantilla — **salvo lectura** de las iniciativas archivadas que `design-guidelines.md` cite explícitamente (para respetar sus decisiones, nunca como plantilla de estructura).

### 2.2 El README es el contrato único

**Carpeta de plantillas activa.** El skill trae una carpeta `template-<nombre>/` por tipo de artefacto y **no conoce sus nombres** (tipo nuevo = carpeta nueva, sin tocar este skill). Las plantillas **MUST NOT** mezclarse. Resolución, **antes** de cargar el contrato (Fase 1):

1. `--template-dir=<ruta>` explícito → esa carpeta. **ERROR** si apunta a otra `template-*/` interna **distinta** de la que declara la iniciativa, o a **cualquier** interna cuando declara `template: external`. `{template}` con el flag: `<nombre>` si la ruta es una `template-<nombre>/` interna; si es externa, el `template:` de la spec cuando lo declara y `external` cuando no.
2. Sin flag → clave `template:` del frontmatter de `specification.md` → `template-<valor>/`. Si la clave falta → `AskUserQuestion` con una opción por carpeta `template-*/` del skill. El valor (de la spec o el elegido) es **`{template}`**: el motor lo pasa a los subagentes y lo hereda `design.md` (paso 4). Si `template-<valor>/` no existe → **ERROR** indicando las disponibles o que se pase `--template-dir=`.
3. **`template: external`**: la plantilla activa **solo** viene de `--template-dir=`, apuntando a la carpeta externa que corresponda a **este** skill. Sin flag → **ERROR** pidiéndolo; **MUST NOT** preguntar la plantilla, **MUST NOT** caer a una interna y **MUST NOT** buscar `template-external/`.
4. **Herencia hacia abajo**: `design.md` lleva `template: {template}` copiado verbatim (incluido `external`). **MUST NOT** sustituirse por la ruta del `--template-dir`: no designa nada en los skills posteriores.

`<plantilla-activa>/README.md` denota el `README.md` de la carpeta así resuelta.

- Todo lo específico lo define ese README y los ficheros que referencie; los subagentes los **leen de disco**. El skill solo pasa a cada subagente **las rutas** de entrada y su rol; **MUST NOT** asumir, restatar ni hardcodear su contenido.
- **CRITICAL — `README.md` es el ÚNICO fichero de la plantilla que el motor conoce por nombre.** **MUST NOT** nombrar, leer, resolver ni **ejecutar** ningún otro (ni los que el README referencie ni scripts de validación).
  - Una validación por **comando o script** la ejecuta **el subagente verificador**, **NUNCA el motor**.
  - **MUST NOT** añadir pasos de `Bash` de validación en este skill. `Bash`/`Write` solo para orquestación **agnóstica**: listar `.sdd/drafts/`, `mv`/`rm` de `design_<n>/`, y escribir los logs de §1.2.
  - El skill no carga skills técnicos ni explora el código: eso lo hace cada subagente leyendo el README.

**REQUIRED — el README lo leen los 9 roles.** Todo `README.md` de plantilla (interna o externa) **MUST** delimitar, por rol, qué tarea hace y qué ficheros de la plantilla le aplican: los nueve reciben las mismas rutas y leen el mismo README. Un README que solo contemple al diseñador es **incompleto**. Roles (orquestación en §2.3):

- **diseñador** — crea el diseño — §6
- **juez** — elige entre dos diseños — §7
- **enriquecedor** — detecta qué ventajas de los descartados incorporar y qué defectos del ganador sanear — §9
- **crítico** — critica con **una sola lente** (una instancia por lente) — §10
- **corrector** — corrige/incorpora en el diseño — §9, §10, §11
- **verificador** — busca problemas de cumplimiento — §11
- **test-unitarios** — describe los tests unitarios — §12
- **verificador-test-unitarios** — comprueba su coherencia con el diseño — §13
- **corrector-test-unitarios** — los corrige — §13

El **editor-especificación** (§8.1) es un rol del motor que **no** lee el README. Los README **MUST NOT** delimitarlo.

**REQUIRED — la tabla de lentes.** El README **MUST** declarar los críticos en una tabla markdown cuya **primera columna se titula exactamente `Lente`**, una fila por crítico, nombre en kebab-case entre backticks; las demás columnas dicen qué rasero carga (skills, ficheros, código real) y qué busca.

- El motor extrae de la tabla **solo los nombres** (`{lentes}`, §5 paso 3); el resto de la fila lo lee el propio crítico.
- **MUST NOT** enumerarse lentes en este skill.
- ✅ CORRECTO: `| Lente | Rasero que carga | Qué busca |` + fila ``| `mi-lente` | … | … |``
- ❌ INCORRECTO: describir los críticos en prosa o en una tabla sin columna `Lente` (el motor no puede extraer los nombres y salta la Fase 6)

### 2.3 Orquestación de subagentes

- **Diseñadores** en paralelo (§6); **MUST NOT** usar `AskUserQuestion`. No devuelven `=== DUDAS ===` (desviación deliberada de k-skill §6.8): las suposiciones quedan en `decisiones.md`, que el humano ya lee en la salida.
- **Críticos** de una misma ronda en paralelo (§10); tampoco `AskUserQuestion` ni `=== DUDAS ===`: una duda se reporta como crítica.
- **Juez**, **enriquecedor**, **verificador**, **corrector**, **editor-especificación**, **test-unitarios**, **verificador-test-unitarios** y **corrector-test-unitarios**: de uno en uno.
- Sin modo subagente propio (desviación deliberada de k-skill §6.10.4): bajo `/sdd`, su ejecutor convierte `AskUserQuestion` y `STOP` en `DECISION-REQUERIDA`.
- **MUST NOT** usar `run_in_background`.
- Cada rol responde con un **token literal** (definido en su fase) que el skill compara por literal exacto. Los correctores (§9, §10, §11, §13) cierran con `CORREGIDO`: el motor **no ramifica** sobre él, solo comprueba que llegó y continúa.
- **REQUIRED — modelo de diseñadores, juez y críticos.** Lanza los **5 diseñadores**, **cada comparación del juez** y **cada crítico** con `model` fijado al modelo más capaz disponible (el del orquestador o superior). **MUST NOT** dejar que caigan en un modelo rápido o pequeño (ni por omisión ni por un default de subagentes más bajo). El resto de roles puede heredar el default.

### 2.4 Confinamiento de escritura — nunca fuera de la carpeta de la iniciativa

- **CRITICAL — el motor y los 9 roles MUST NOT escribir, crear, editar, mover ni borrar NINGÚN fichero fuera de la carpeta de la iniciativa** (`{iniciativa}/design_<n>/` o `{iniciativa}/design/` según la fase; con `--out=`, la carpeta indicada): ni `src/**`, ni configuración, ni datos iniciales, ni ningún otro artefacto.
- **REQUIRED — todo cambio fuera de la carpeta se DOCUMENTA, no se aplica**: **MUST** quedar descrito dentro del diseño, en el fichero que prescriba la plantilla, para `/sdd-implementer`.
- **Única excepción — la spec.** Solo el **editor-especificación** (§8.1) edita `specification.md` y sus enlazados, y solo para las erratas `PENDIENTE` de `decisiones.md` (§2.6). El resto de roles **MUST NOT** tocarla: proponen, no editan.
- Escrituras del motor fuera del contenido de diseño: sus logs (§1.2), `mv`/`rm` de `design_<n>/`, `design/` y `log_best.txt` (§6, §8), crear `design-guidelines.md` desde el prompt (§4.3) y añadir `template:` a `design.md` cuando falta (§15). Nada más.

- ✅ CORRECTO: el diseño necesita `correos.reintentos.max=3` → se documenta como propiedad a añadir en el fichero de diseño que la plantilla destine a configuración.
- ❌ INCORRECTO: un subagente edita `src/main/resources/axelor-config.properties` (es trabajo de `/sdd-implementer`)

### 2.5 Calidad del diseño — pensar antes de escribir y elegir por calidad

1. **El diseñador piensa antes de escribir**: `decisiones.md` con las decisiones difíciles, **al menos dos alternativas** por decisión con su coste, la elegida y por qué, y qué tendrá que recordar el siguiente desarrollador.
2. **El juez mide calidad, no solo cumplimiento**: entre los que cubren la spec gana el que mejor pasa la **prueba del segundo desarrollador** (`k-code-quality/disenyo.md`, más sus reglas de clases —SOLID— y de métodos): menos piezas, cada decisión con un solo dueño, ninguna regla que se calle confiando en otra, ramas que cubren todos los casos, patrones nuevos declarados. La completitud es condición de entrada; la calidad decide; desempata comparar los `decisiones.md` (§7).
3. **El enriquecedor no hereda complejidad**: descarta las ventajas de los descartados que añadan un olor de `disenyo.md` (§9).
4. **Los críticos atacan la calidad**, una lente cada uno, cargan **solo su rasero** y van en paralelo (§10); una lente mira **el todo** (el diseño frente al resto del proyecto). El **verificador** (§11) queda solo para el **cumplimiento**: **MUST NOT** buscar olores.
5. **Corregir no complica**: una crítica **MUST** decir qué quitar, fundir, mover o sustituir; los correctores **MUST NOT** resolver añadiendo piezas si se resuelve modificando las existentes.

Rasero común: `k-code-quality` (`disenyo.md` para todos; sus reglas de clases y de métodos para el juez y la lente que la plantilla dedique a ello).

### 2.6 Erratas de la especificación — se corrigen en la spec, sin volver atrás

Una **errata pequeña** de la spec la corrige el designer en la propia spec y sigue diseñando; **MUST NOT** detener el pipeline ni mandar al usuario a `/sdd-specification`.

- **Errata pequeña**: un detalle que contradice otra parte de la spec, que no se puede hacer con el stack o el framework, que choca con el código real que la spec da por existente, o un dato equivocado (tipo, mensaje, condición, caso que falta en una regla existente).
- **No es errata**: añadir o quitar funcionalidad, escenarios, actores o pantallas; cambiar el alcance o la historia de usuario; lo que el usuario deba decidir. Se sigue la spec tal cual y la duda va a `decisiones.md`.
- **Quién la propone**: el diseñador (§6) y los correctores (§9, §10, §11, §15), como una decisión `D<k>` con `**Cambio en la especificación:** PENDIENTE — …` (plantilla en `prompts/disenador.md`), diseñando **como si la spec ya estuviera corregida**.
- **Quién la aplica**: solo el **editor-especificación** (§8.1), sobre el `design/` ganador y tras cada corrector; la pasa a `APLICADO`. Los 5 diseñadores **MUST NOT** editar la spec.
- **Quién la juzga**: el juez (§7) cuenta la errata bien justificada como cumplimiento y cambiar la spec por comodidad o más allá de una errata como **incumplimiento**.

- ✅ CORRECTO: una regla exige formato DNI en un campo que otra parte de la spec admite para extranjeros → decisión `D3` con `**Cambio en la especificación:** PENDIENTE — <fichero-de-la-spec> § <id-regla-del-spec>: dice «formato DNI»; debe decir «formato DNI solo si el tipo de documento es DNI». Motivo: contradice <id-del-spec-que-admite-extranjeros>.`
- ❌ INCORRECTO: el diseñador edita `specification.md` desde su `design_<n>/` (los 5 corren en paralelo y se pisan; se aplicaría la errata de un diseño que puede perder)
- ❌ INCORRECTO: `PENDIENTE — añadir un escenario de baja masiva` (funcionalidad nueva, no errata)

## 3. Flujo general

→ Outline (pasos 1-12); el detalle, en cada fase.

---

## 4. Fase 0 — Localizar la iniciativa y decidir modo

`{iniciativa}` denota en todo el skill (prompts y comandos) la ruta de la carpeta que contiene `specification.md`, ya resuelta: bajo `.sdd/drafts/` por defecto o bajo `--root=` (Apéndice A). Se fija en §4.1 paso 3.

### 4.1 Caso 1 — Ruta explícita

1. Leer el fichero.
2. Validar que el frontmatter contiene `type: specification`. Si falla, detente y muestra:
   > Error: el fichero `{ruta}` no es una especificación válida. Su frontmatter debe incluir `type: specification`.
   > Para crear o mejorar una especificación, usa `/sdd-specification`.
3. `{iniciativa}` = la carpeta que contiene el `specification.md`.

### 4.2 Caso 2 — Sin ruta (elección de iniciativa)

1. Listar las subcarpetas de `.sdd/drafts/` cuyo nombre cumple `^[0-9]{4}-[0-9]{2}-[0-9]{2}_[0-9]{2}-[0-9]{2}_`:
   ```bash
   ls -d .sdd/drafts/[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]_[0-9][0-9]-[0-9][0-9]_*/ 2>/dev/null
   ```
2. Quedarte con las que contienen `specification.md`, en orden alfabético; la **última** es la recomendada.
3. Si no hay ninguna → indica que no hay especificaciones disponibles y pide una ruta. Detente.
4. `AskUserQuestion` (opciones cerradas): **Usar la última** `{nombre}` (recomendado) o **Elegir otra** (muestra el resto y deja seleccionar).
5. Leer `specification.md` de la elegida y aplicar §4.1.

### 4.3 Guías de diseño opcionales desde el prompt

El guard §4.4 se evalúa **antes** que este apartado, que **solo** aplica en Generar/Regenerar. Tras confirmar el modo, si en los argumentos queda texto adicional:

1. `{ruta}` = `{iniciativa}/design-guidelines.md`.
2. Si **no existe**: créalo con el contenido literal del prompt precedido de:
   ```
   ---
   type: design-guidelines
   ---

   {texto del prompt tal cual}
   ```
   Indica `Guías de diseño guardadas en {ruta}` y sigue con la Fase 1.
3. Si **ya existe**: detente sin tocar nada:
   > Error: ya existe `{ruta}`. No se puede pasar guías por el prompt cuando el fichero ya existe — edita el fichero directamente. Razón: una única fuente de verdad y evitar pérdidas.
4. Sin texto adicional: sigue con la Fase 1.

### 4.4 Guard: ¿ya existe `design/design.md`? — elección de modo

Comprueba si existe `design/design.md` en la iniciativa (una `design/` sin `design.md` cuenta como inexistente).

- No existe → modo **Generar/Regenerar**: §4.3 y luego Fases 1-10.
- Existe → detente y pregunta con `AskUserQuestion`:
  1. **Revisar / modificar el diseño existente** (recomendado si se editó a mano o solo quieres cambios puntuales) → §15.
  2. **Regenerar desde la especificación** → §4.3 y la Fase 1; el `design/` actual y los borradores residuales los borra la limpieza previa de la Fase 2 (§6).

Mensaje exacto al usuario:

> Ya existe `design/design.md` en `{iniciativa}`. ¿Qué quieres hacer?
> - **Revisar / modificar el diseño existente**: preserva tus ediciones, aplica los cambios que indiques y pasa los críticos y el verificador. No regenera.
> - **Regenerar desde la especificación**: descarta el diseño actual y vuelve a generarlo desde cero a partir del spec.

---

## 5. Fase 1 — Cargar el contrato y resolver rutas de entrada

1. **REQUIRED — lee con `Read`** `<plantilla-activa>/README.md` (§2.2): si no existe → **ERROR**. Entiende a alto nivel qué pide a cada rol; **no** memorices su contenido.
2. Resuelve las **rutas** de entrada que se pasarán a los subagentes (no su contenido): el README, `specification.md` y `design-guidelines.md` **solo si existe**.
3. Extrae `{lentes}` de la tabla de lentes del README (§2.2): los nombres de la columna `Lente`, sin backticks, en el orden de la tabla. **LIMIT**: entre 1 y 4; si hay más, usa las 4 primeras y avísalo. Sin tabla → `{lentes}` vacío y la Fase 6 se salta (§10).
4. Si existe `design-guidelines.md`, valida su frontmatter `type: design-guidelines`; si falta → **ERROR**:
   > Error: el fichero `{ruta}` no es un fichero de guías de diseño válido. Debe empezar con `---` / `type: design-guidelines` / `---`.

---

## 6. Fase 2 — Diseñar (5 subagentes en paralelo)

**REQUIRED — limpieza previa.** Antes de lanzar nada, y siempre antes del `mv` del ganador (§8), borra los restos de ejecuciones anteriores o abortadas (con `--out=`, en lugar de `design` borra la carpeta indicada):
```bash
rm -rf {iniciativa}/design {iniciativa}/design_[0-9]* {iniciativa}/log_best.txt
```

**CRITICAL**: lanza **exactamente 5 subagentes diseñadores** en una **única respuesta** con 5 invocaciones a `Agent` simultáneas, con `model` según §2.3. **MUST NOT** lanzarlos secuencialmente. Numéralos `n = 1..5`; el diseñador `n` escribe en `design_<n>/` de la iniciativa.

**Prompt de cada subagente diseñador `n`** (igual para los 5 salvo la carpeta), con la plantilla literal de `decisiones.md` y las reglas de su campo «Cambio en la especificación» → `prompts/disenador.md` (cárgalo cuando lances los 5 diseñadores: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe), `{iniciativa}` y `<n>` y `{template}`).

Tras los 5, valida las carpetas:

- Una `design_<n>/` es **válida** si existe, tiene contenido **y contiene `decisiones.md`**.
- Descarta las no válidas: el torneo opera solo sobre las válidas.
- Si **ninguna** es válida → **ERROR**.

- ✅ CORRECTO (respuesta del diseñador): `ESCRITO: design_3`
- ❌ INCORRECTO: `He guardado el diseño 3` (token no parseable), pegar el `design.md` completo en la respuesta (ya está en disco)

---

## 7. Fase 3 — Elegir el mejor diseño (torneo del juez)

Torneo acumulativo con un subagente **juez** que compara **dos diseños cada vez**. Sea `D` la lista ordenada de carpetas válidas:

1. `ganador = D[0]`.
2. Para cada `design_i` siguiente: lanza el juez con (`ganador`, `design_i`), con `model` según §2.3; su veredicto pasa a ser el nuevo `ganador`.
3. Al agotar la lista, `ganador` es el elegido.

Cada invocación es **secuencial**. Con **una** sola carpeta válida no hay torneo: esa es el ganador.

**Prompt del subagente juez** (en cada comparación) → `prompts/juez.md` (cárgalo cuando lances cada comparación del torneo: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe), `{iniciativa}` y `{ganador}` y `design_<i>`).

Parseo: si falta el token `GANADOR: design_<n>`, no es una de las dos carpetas comparadas, o falta alguno de los cinco bloques `=== … ===` (las dos `VENTAJAS`, los dos `DEFECTOS` y la `JUSTIFICACIÓN`) → **reintenta esa comparación 1 vez**; si vuelve a fallar → **STOP**.

**REQUIRED — mostrar y registrar.** Tras cada comparación válida, antes de seguir el torneo, el skill **MUST**:

1. **Mostrar al usuario** el veredicto con este formato:
   ```
   Comparación {k}/{total}: {carpeta-A} vs {carpeta-B} → gana design_<n>
   {bloques === VENTAJAS … ===, === DEFECTOS … === y === JUSTIFICACIÓN === literales del juez}
   ```
   **MUST NOT** ocultar ni resumir las ventajas/defectos/justificación hasta perder el detalle.
2. **Append** a `{iniciativa}/log_best.txt` una sección: cabecera `### Comparación {k}: {carpeta-A} vs {carpeta-B} → gana design_<n>` y debajo, **en este orden**, (a) los cuatro bloques `=== VENTAJAS … ===` y `=== DEFECTOS … ===` **literales** del juez y (b) **al final** un bloque `=== JUSTIFICACION {carpeta-A} vs {carpeta-B} ===` con el **contenido literal** del bloque `=== JUSTIFICACIÓN ===`. Una sección por comparación.

Si solo hay **una** carpeta válida, escribe en `{iniciativa}/log_best.txt` una única línea: `Un único diseño válido (sin torneo ni comparación de ventajas ni defectos).`

- ✅ CORRECTO (respuesta del juez): `GANADOR: design_2` + `=== VENTAJAS design_2 ===` + `=== DEFECTOS design_2 ===` + `=== VENTAJAS design_3 ===` + `=== DEFECTOS design_3 ===` + `=== JUSTIFICACIÓN ===`, cada bloque con sus bullets/líneas
- ❌ INCORRECTO: `Me quedo con el segundo` (sin token), `GANADOR: design_9` (carpeta que no estaba en la comparación), `GANADOR: design_2` sin los bloques (nada que registrar)
- ❌ INCORRECTO: ventaja tipo `design_2 está más completo` o defecto tipo `design_3 es peor` (genéricos)

---

## 8. Fase 4 — Seleccionar el ganador

1. **Renombrar** la carpeta ganadora a `design/`:
   ```bash
   mv {iniciativa}/{ganador} {iniciativa}/design
   ```
2. **Borrar** el resto de borradores:
   ```bash
   rm -rf {iniciativa}/design_[0-9]*
   ```
3. **Mover** el log del torneo (§7) a la carpeta de salida:
   ```bash
   mv {iniciativa}/log_best.txt {iniciativa}/design/log_best.txt
   ```
   (Con `--out=`, el destino es `{--out=}/log_best.txt`.)
4. Ejecuta **§8.1**.

### 8.1 Aplicar erratas a la especificación (paso común)

Lleva a la spec las erratas `PENDIENTE` (§2.6). Se ejecuta:

- al terminar la Fase 4;
- tras **cada** corrector de las Fases 5, 6 y 7 y del paso 3 de §15.

Pasos:

1. Comprueba si hay erratas pendientes:
   ```bash
   grep -c '^\*\*Cambio en la especificación:\*\* PENDIENTE' {iniciativa}/design/decisiones.md
   ```
   (Con `--out=`, el `decisiones.md` de esa carpeta.) Si da `0`, sigue con la fase que tocara.
2. **Lanza el subagente editor-especificación** (uno solo).
3. Si la respuesta no empieza por `APLICADO:` y no tiene ninguna línea `RECHAZADO:` → **reintenta 1 vez**; si vuelve a fallar → **STOP** y muestra la respuesta.
4. **Muestra al usuario** su respuesta (aplicadas y, si las hay, rechazadas).
5. Si alguna línea empieza por `RECHAZADO:` → **STOP** mostrando esas líneas y diciendo que ese cambio se decide con `/sdd-specification`. Si no, sigue con la fase que tocara.

**Prompt del subagente editor-especificación** → `prompts/editor-especificacion.md` (cárgalo cuando el paso 1 encuentre erratas `PENDIENTE`: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de specification.md}` y `{iniciativa}`).

- ✅ CORRECTO: `APLICADO: 1` + `D3 — <fichero-de-la-spec> § <id-regla-del-spec>: el formato DNI solo se exige si el tipo de documento es DNI`
- ✅ CORRECTO (con un rechazo): `APLICADO: 0` + `RECHAZADO: D5 — añade un escenario nuevo de baja masiva: es funcionalidad, no una errata`
- ❌ INCORRECTO: `He corregido la spec` (token no exacto)
- ❌ INCORRECTO: renumerar las reglas de la spec tras quitar una (rompe la trazabilidad del diseño)

---

## 9. Fase 5 — Enriquecer el ganador con las ventajas de los descartados y sanear sus defectos

**Solo en Generar/Regenerar.** En una sola pasada sobre `design/log_best.txt`:

- **(a) Enriquecer**: incorporar las ventajas de los descartados que el ganador no tenga y tengan sentido (la fuente es `log_best.txt`).
- **(b) Sanear**: corregir los defectos que el juez atribuyó al **propio ganador** y **sigan presentes**.

1. **Lanza el subagente enriquecedor** (uno solo): **reporta** las mejoras, no las implementa.
2. **Muestra al usuario** su respuesta.
3. Si respondió **exactamente** `OK-SIN-MEJORAS` → Fase 6.
4. Si respondió líneas **JSONL**: **lanza el subagente corrector** pasándole esas mismas líneas para aplicarlas en sitio sobre `design/`; luego §8.1 y Fase 6.
5. Si no es ni `OK-SIN-MEJORAS` ni JSONL parseable → **reintenta 1 vez**; si vuelve a fallar, trata el enriquecimiento como vacío, avísalo y sigue con la Fase 6. **MUST NOT** bloquear el diseño por esto.

**Prompt del subagente enriquecedor** → `prompts/enriquecedor.md` (cárgalo cuando lances el enriquecedor: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe) y `{iniciativa}`).

**Prompt del subagente corrector** (para aplicar las mejoras del enriquecedor) → `prompts/corrector-mejoras.md` (cárgalo cuando el enriquecedor devuelva JSONL: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe), `{iniciativa}` y `{líneas JSONL literales del enriquecedor}`).

- ✅ CORRECTO (enriquecedor sin mejoras): `OK-SIN-MEJORAS`
- ✅ CORRECTO (enriquecedor con mejoras, una línea JSONL por mejora, sin texto alrededor): `{"id":"M-001","tipo":"VENTAJA","origen":"…","fichero":"…","ubicacion":"…","mejora":"…","justificacion":"…","correccion":"…"}` o `{"id":"M-002","tipo":"DEFECTO-GANADOR",…}`
- ✅ CORRECTO (corrector): `CORREGIDO` + 1-3 líneas de resumen
- ❌ INCORRECTO: `No hace falta nada ✅` o `He aplicado las mejoras` (tokens no exactos), o las mejoras como prosa/array en vez de una línea JSONL por mejora
- ❌ INCORRECTO: reportar ventajas que el ganador **ya tiene**, defectos **ya resueltos** o de diseños **descartados** (solo importan las que faltan y los que persisten en el ganador)

---

## 10. Fase 6 — Criticar y corregir (críticos en paralelo, LIMIT 4 rondas)

**Común a ambos modos.** El verificador (Fase 7) comprueba que el diseño **cumple**; los **críticos**, que sea **bueno** (§2.5).

- **Guard**: si `{lentes}` está vacío (§5 paso 3) → avísalo al usuario, **salta esta fase** y ve a la Fase 7.

Sobre `design/`, repite este bucle **LIMIT** 4 rondas (como mucho 3 correcciones), con contador `{k}` desde 1:

1. **CRITICAL — lanza un crítico por cada lente de `{lentes}`, todos en una única respuesta** con tantas invocaciones a `Agent` simultáneas como lentes, con `model` según §2.3. **MUST NOT** lanzarlos secuencialmente.
2. **Append** a `design/log_critica.txt` la respuesta **literal** de cada crítico (JSONL u `OK-SIN-CRITICAS`) bajo la cabecera `# Crítica — ronda {k} — lente {lente}`.
3. Si **todos** respondieron **exactamente** `OK-SIN-CRITICAS` → sal del bucle y ve a la Fase 7.
4. Si alguno respondió JSONL: **MUST** mostrarlas al usuario tal cual (bloque ` ```jsonl `, agrupadas por lente).
   - Si `{k}` = 4 **no se corrige más**: si alguna línea es `BLOCKING` → **STOP** mostrando esas líneas; **MUST NOT** dar el diseño por bueno. Si no → avisa de que quedan críticas sin aplicar, refléjalo en el cierre (§14) y ve a la Fase 7; **MUST NOT** bloquear el diseño por críticas no `BLOCKING`.
   - Si `{k}` < 4: **lanza el subagente corrector** (uno solo) pasándole **juntas** las líneas JSONL de todos los críticos de la ronda, y añade su respuesta **literal** a `design/log_critica.txt` bajo `# Corrección — ronda {k}`. Luego §8.1.
5. Incrementa `{k}` y vuelve al paso 1.

Si la respuesta de un crítico no es ni `OK-SIN-CRITICAS` ni JSONL parseable → **reintenta ese crítico 1 vez**; si vuelve a fallar, trátalo como `OK-SIN-CRITICAS` en esa ronda y avísalo.

**Prompt de cada subagente crítico** (igual para todos salvo `{lente}`) → `prompts/critico.md` (cárgalo cuando lances los críticos de cada ronda: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe), `{iniciativa}` y `{lente}`, la ronda `{k}` y, solo en Revisar/Modificar con cambios pedidos, `{líneas JSONL U-NNN}`).

**Prompt del subagente corrector** (para aplicar las críticas) → `prompts/corrector-criticas.md` (cárgalo cuando una ronda con `{k}` < 4 traiga JSONL de algún crítico: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe), `{iniciativa}` y `{líneas JSONL literales de todos los críticos de la ronda}`).

- ✅ CORRECTO (crítico sin críticas): `OK-SIN-CRITICAS`
- ✅ CORRECTO (crítico con críticas, una línea JSONL por crítica, sin texto alrededor): `{"id":"C-mi-lente-001","severidad":"IMPORTANT","fichero":"…","ubicacion":"…","origen":"…","problema":"…","correccion":"…","efecto":"FUNDE"}`
- ✅ CORRECTO (corrector): `CORREGIDO` + 1-3 líneas + (si procede) `=== DESCARTADAS ===` + `C-mi-lente-003 — contradice a C-otra-lente-001, que deja una pieza menos`
- ❌ INCORRECTO: `El diseño me parece bien` (token no exacto), `"id":"C-001"` (sin la lente: colisiona con los otros críticos), `origen` `null` o genérico (no cita la regla del rasero)
- ❌ INCORRECTO: una `correccion` que añade una clase con `efecto` `SUSTITUYE` (esconde que complica), o un crítico que reporta fallos de cobertura de la spec (es trabajo del verificador)

---

## 11. Fase 7 — Verificar y corregir (bucle, LIMIT 10)

Sobre `design/`, repite este bucle **LIMIT** 10 iteraciones, con contador `{k}` desde 1:

1. **Lanza el subagente verificador** (uno solo).
2. **Append** a `design/log_revision.txt` su respuesta **literal** (JSONL u `OK-CORRECTO`) bajo la cabecera `# Verificación — iteración {k}`.
3. Si respondió **exactamente** `OK-CORRECTO` → sal del bucle y ve a la Fase 8.
4. Si respondió cualquier otra cosa (JSONL de problemas): **MUST** mostrarlas al usuario tal cual (bloque ` ```jsonl `). Si `{k}` = 10, no lances el corrector: **STOP** con estas líneas; **MUST NOT** dar el diseño por bueno. Si no, **lanza el subagente corrector** pasándole esas mismas líneas para corregir en sitio sobre `design/`, y ejecuta §8.1.
5. Incrementa `{k}` y vuelve al paso 1.

**Prompt del subagente verificador** → `prompts/verificador.md` (cárgalo cuando lances el verificador: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe) y `{iniciativa}`).

**Prompt del subagente corrector** → `prompts/corrector-verificacion.md` (cárgalo cuando el verificador devuelva JSONL o §15 traiga cambios pedidos: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe), `{iniciativa}` y `{líneas JSONL literales del verificador}`).

- ✅ CORRECTO (verificador sin problemas): `OK-CORRECTO`
- ✅ CORRECTO (verificador con problemas, una línea JSONL por problema, sin texto alrededor): `{"id":"P-001","severidad":"BLOCKING","fichero":"design/design.md","ubicacion":"…","origen":"<id-regla-del-spec>","problema":"…","correccion":"…"}`
- ✅ CORRECTO (corrector): `CORREGIDO` + 1-3 líneas de resumen
- ❌ INCORRECTO: `Todo correcto ✅` o `Ya está arreglado` (tokens no exactos), o los problemas como prosa/array JSON en vez de una línea JSONL por problema

---

## 12. Fase 8 — Tests unitarios (describirlos)

**Común a ambos modos.** Tras `OK-CORRECTO`, un subagente **test-unitarios** escribe `design/test-unit-desc.md` con lo que el **contrato de tests unitarios** de la plantilla declare. **Solo descripción, sin código**; qué cubrir y qué se hace después con el fichero lo declara la plantilla.

1. **Lanza el subagente test-unitarios** (uno solo). Ante una `test-unit-desc.md` previa, la **regenera** para reflejar el diseño actual.
2. Si responde **exactamente** `ESCRITO: test-unit-desc.md` → Fase 9.
3. Si no devuelve el token o no produce el fichero → **reintenta 1 vez**. Si vuelve a fallar, avísalo al usuario (**MUST NOT** bloquear el flujo) y:
   - si `test-unit-desc.md` **existe** → Fase 9;
   - si **no existe** → **salta la Fase 9** y ve a la Fase 10, reflejándolo en el cierre (§14).

**Prompt del subagente test-unitarios** → `prompts/test-unitarios.md` (cárgalo cuando lances el test-unitarios: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe) y `{iniciativa}`).

- ✅ CORRECTO: `ESCRITO: test-unit-desc.md`
- ❌ INCORRECTO: `He creado los tests` (token no parseable), pegar `test-unit-desc.md` en la respuesta (ya está en disco)
- ❌ INCORRECTO: incluir código de tests en `test-unit-desc.md` (la fase solo describe)

---

## 13. Fase 9 — Verificar y corregir los tests unitarios (bucle, LIMIT 10)

**Común a ambos modos**, solo si `test-unit-desc.md` existe (§12 paso 3). Comprueba que es **coherente con el diseño** con las comprobaciones que declare la plantilla activa; el motor **MUST NOT** enumerarlas aquí.

Sobre `design/`, repite este bucle **LIMIT** 10 iteraciones, con contador `{k}` desde 1:

1. **Lanza el subagente verificador-test-unitarios** (uno solo).
2. **Append** a `design/log_revision_unit-test.txt` su respuesta **literal** (JSONL u `OK-CORRECTO`) bajo la cabecera `# Verificación tests unitarios — iteración {k}`.
3. Si respondió **exactamente** `OK-CORRECTO` → sal del bucle y ve a la Fase 10.
4. Si respondió cualquier otra cosa (JSONL de problemas): **MUST** mostrarlas al usuario tal cual (bloque ` ```jsonl `). Si `{k}` = 10, no lances el corrector: **STOP** con estas líneas; **MUST NOT** dar `test-unit-desc.md` por bueno. Si no, **lanza el subagente corrector-test-unitarios** pasándole esas mismas líneas para corregir en sitio `design/test-unit-desc.md`.
5. Incrementa `{k}` y vuelve al paso 1.

**Prompt del subagente verificador-test-unitarios** → `prompts/verificador-test-unitarios.md` (cárgalo cuando lances el verificador-test-unitarios: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe) y `{iniciativa}`).

**Prompt del subagente corrector-test-unitarios** → `prompts/corrector-test-unitarios.md` (cárgalo cuando el verificador-test-unitarios devuelva JSONL: se lo pasas por ruta, tú no lo lees, junto con los valores de `{ruta de <plantilla-activa>/README.md}`, `{ruta de specification.md}`, `{ruta de design-guidelines.md}` (solo si existe), `{iniciativa}` y `{líneas JSONL literales del verificador}`).

- ✅ CORRECTO (verificador-test-unitarios sin problemas): `OK-CORRECTO`
- ✅ CORRECTO (verificador-test-unitarios con problemas, una línea JSONL por problema, sin texto alrededor): `{"id":"P-001","severidad":"BLOCKING","fichero":"design/test-unit-desc.md","ubicacion":"…","origen":"…","problema":"…","correccion":"…"}`
- ✅ CORRECTO (corrector-test-unitarios): `CORREGIDO` + 1-3 líneas de resumen
- ❌ INCORRECTO: `Todo correcto ✅` o `Corregido todo 👍` (tokens no exactos), o los problemas como prosa/array JSON en vez de una línea JSONL por problema

---

## 14. Fase 10 — Mensaje de cierre al usuario

→ `plantillas/cierre.md` (cárgalo cuando escribas el cierre de esta fase o el del paso 8 de §15): plantilla literal del mensaje y sus ajustes.
- **MUST NOT** lanzar `/sdd-implementer` tú mismo: el usuario decide cuándo.

---

## 15. Modo Revisar/Modificar (`design/design.md` existente)

→ `modos/revisar-modificar.md` (cárgalo cuando el usuario elija «Revisar / modificar» en §4.4): ruta alternativa que no regenera; aplica los cambios pedidos y pasa las Fases 6-9.

---

## Quick Guidelines

- **Agnosticismo** (§2.2): motor de flujo; lo específico, `<plantilla-activa>/README.md`; contratos fijos en §1.2.
- **Dos modos** (§4.4): Generar o, con `design/design.md`, preguntar Regenerar vs Revisar/Modificar (§15).
- **Calidad** (§2.5): `decisiones.md` antes del diseño; juez por la prueba del segundo desarrollador; críticos = calidad, verificador = cumplimiento; corregir no complica.
- **Fases 2-5** (§6-§9): exactamente 5 diseñadores en una única respuesta; torneo secuencial mostrado y acumulado en `log_best.txt`; ganador a `design/`; enriquecedor → corrector.
- **Bucles** (§10-§13): críticos por lente (**LIMIT** 4, **STOP** solo con `BLOCKING`); verificador (**LIMIT** 10); `test-unit-desc.md` y su bucle (**LIMIT** 10).
- **Confinamiento** (§2.4) y **erratas** (§2.6, §8.1): nada fuera de la iniciativa; `PENDIENTE` → editor-especificación; **STOP** ante `RECHAZADO:`.
- **Tokens** (§2.3): `ESCRITO: design_<n>`, `GANADOR: design_<n>`, `OK-SIN-MEJORAS`, `OK-SIN-CRITICAS`, `OK-CORRECTO`, `ESCRITO: test-unit-desc.md`, `APLICADO: <n>`/`RECHAZADO:`, `CORREGIDO`. Sin `/sdd-implementer` (§14).

---

## Apéndice A — Override de rutas (para testing y versatilidad)

- `--template-dir=<ruta>` — carpeta de plantillas: §2.2.
- `--in=<ruta>` — `specification.md` explícito. **Desactiva la elección de iniciativa** (§4.2). La carpeta de la iniciativa es la que lo contiene.
- `--out=<ruta>` — **carpeta** del diseño final (sustituye a `{iniciativa}/design/` en las Fases 4-9). Los borradores `design_<n>/` se crean junto a `specification.md`; el ganador se mueve a `--out=`.
- `--root=<ruta>` — raíz alternativa a `.sdd/drafts/`; las rutas relativas se resuelven contra ella.

En uso normal no se especifican.
