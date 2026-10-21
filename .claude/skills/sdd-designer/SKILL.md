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

- Todo lo específico (qué se diseña, qué ficheros enlaza la spec, reglas, taxonomías, capas, ficheros de salida, formatos, validaciones) lo declara `<plantilla-activa>/README.md`, que los subagentes leen como contrato.
- **MUST NOT** asumir de memoria ningún detalle del diseño.
- **MUST NOT** nombrar aquí ficheros, identificadores, taxonomías ni validaciones concretas. Únicas excepciones, los contratos fijos del motor: `specification.md`, `design-guidelines.md`, `design.md`, `decisiones.md` y `test-unit-desc.md` (§1.2).

Dos modos, decididos en la Fase 0 (§4.4) según exista o no `design/design.md`:

- **Generar/Regenerar** (Fases 1-10; modo por defecto sin `design/design.md`): 5 diseñadores en paralelo → torneo del juez → renombrar ganador → enriquecer → criticar/corregir → verificar/corregir → describir tests unitarios → verificar/corregir tests unitarios.
- **Revisar/Modificar** (§15; con `design/design.md`): **no regenera**; aplica los cambios puntuales que pida el usuario y pasa los bucles criticar/corregir y verificar/corregir preservando las ediciones manuales.

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos esperables:

- Ruta a un `specification.md`: se valida su frontmatter `type: specification`.
- Sin argumentos: `AskUserQuestion` sobre qué iniciativa de `.sdd/drafts/` usar — la última (recomendada) u otra (§4.2).
- Texto adicional tras la ruta: en Generar/Regenerar son guías de diseño y se persisten en `{iniciativa}/design-guidelines.md` (§4.3); en Revisar/Modificar es la **lista de cambios puntuales** (§15).
- Flags `--template-dir=`, `--in=`, `--out=`, `--root=` (Apéndice A).

---

## Outline

1. **Fase 0 — Localizar** la iniciativa, su `specification.md`, las guías opcionales, y **decidir el modo** (§4.4).
2. **Fase 1 — Cargar** `<plantilla-activa>/README.md` y resolver las rutas de entrada de los subagentes. (Ambos modos.)
3. **Fase 2 — Diseñar**: 5 diseñadores en paralelo con el modelo más capaz; cada uno escribe primero `decisiones.md` y luego su diseño en `design_<n>/`. (Solo Generar.)
4. **Fase 3 — Elegir**: torneo del juez (ganador acumulado vs siguiente), por **calidad** entre los que cumplen (`k-code-quality/disenyo.md`), desempate por `decisiones.md`, justificando y mostrando cada comparación. (Solo Generar.)
5. **Fase 4 — Seleccionar**: renombrar el ganador a `design/`, mover `log_best.txt`, borrar el resto. (Solo Generar.)
   - **§8.1 — Aplicar erratas a la especificación**: el editor-especificación aplica los `PENDIENTE` de `design/decisiones.md`; se repite tras cada corrector de las Fases 5-7 y de §15 (§2.6).
6. **Fase 5 — Enriquecer y sanear**: el enriquecedor reporta, desde `log_best.txt`, las ventajas de los descartados que faltan y los defectos que el juez atribuyó al ganador y persisten; un corrector las aplica. (Solo Generar.)
7. **Fase 6 — Criticar/corregir**: críticos en paralelo, uno por **lente** de la plantilla, cada uno con su rasero → corrector **sin complicar el diseño**, hasta `OK-SIN-CRITICAS`. (Ambos modos.)
8. **Fase 7 — Verificar/corregir**: verificador (validación de la plantilla) → corrector, hasta `OK-CORRECTO`. (Ambos modos.)
9. **Fase 8 — Tests unitarios**: test-unitarios describe en `design/test-unit-desc.md` los tests que declare la plantilla, sin código. (Ambos modos.)
10. **Fase 9 — Verificar/corregir tests unitarios**: verificador-test-unitarios → corrector-test-unitarios, hasta `OK-CORRECTO`. (Ambos modos.)
11. **Fase 10 — Cerrar** con mensaje al usuario y handoff a `/sdd-implementer`.
12. **§15 — Modo Revisar/Modificar**: ruta alternativa desde la Fase 0.

**STOP conditions** (el detalle, en la sección que cita cada una):

- Plantilla activa (§2.2, venga de `template:` o de `--template-dir=`) sin `README.md` → **ERROR** y detente.
- `--template-dir=` apunta a otra `template-*/` de este skill **distinta** de la del frontmatter `template:` de la spec (o a cualquier interna cuando la spec declara `template: external`), o `template:` no resuelve a ninguna carpeta (§2.2) → **ERROR**: **MUST NOT** mezclarse plantillas.
- `template: external` sin `--template-dir=` (§2.2) → **ERROR** pidiéndolo; **MUST NOT** preguntar la plantilla ni caer a una interna.
- `specification.md` sin `type: specification` → **ERROR**.
- Sin ruta y sin iniciativa con `specification.md` en `.sdd/drafts/` (§4.2) → **STOP** y pide una ruta.
- Existe `design-guidelines.md` y llegan guías por el prompt en Generar/Regenerar (§4.3) → **ERROR** sin tocar nada.
- `design-guidelines.md` sin `type: design-guidelines` (§5) → **ERROR**.
- Existe `design/design.md` (§4.4) → **STOP** y pregunta Regenerar vs Revisar/Modificar.
- En Revisar/Modificar, `design.md` sin `type: design` (§15) → **ERROR**.
- En Revisar/Modificar, `template:` de `design.md` distinto de `{template}` resuelto en §2.2 (§15) → **ERROR**: **MUST NOT** mezclarse plantillas.
- Ningún diseñador produjo una `design_<n>/` válida (con contenido y `decisiones.md`, §6) → **ERROR**.
- Juez sin `GANADOR: design_<n>` válido tras 1 reintento (§7) → **STOP** y muestra el problema.
- Editor-especificación devuelve alguna línea `RECHAZADO:` (§8.1) → **STOP** y muéstralas: ese cambio lo decide el usuario con `/sdd-specification`. **MUST NOT** seguir diseñando sobre una spec que no dice lo que el diseño supone.
- Editor-especificación sin `APLICADO: <n>` ni `RECHAZADO:` tras 1 reintento (§8.1) → **STOP** y muestra su respuesta.
- 4ª ronda de la Fase 6 con alguna crítica `BLOCKING` (§10) → **STOP** mostrando esas líneas JSONL. **MUST NOT** dar el diseño por bueno. (Sin `BLOCKING` no es STOP.)
- 10 iteraciones de la Fase 7 sin `OK-CORRECTO` (§11) → **STOP** mostrando los JSONL residuales. **MUST NOT** dar el diseño por bueno.
- 10 iteraciones de la Fase 9 sin `OK-CORRECTO` (§13) → **STOP** mostrando los JSONL residuales. **MUST NOT** dar `test-unit-desc.md` por bueno.

---

## 1. Entrada y salida

### 1.1 Entrada

- `specification.md`, índice de la especificación: único fichero de entrada obligatorio con nombre fijo; debe contener `type: specification`. Enlaza otros ficheros de su carpeta que el skill **no asume** (los define la plantilla de `/sdd-specification`): los subagentes los leen siguiendo el índice.
- `design-guidelines.md`, opcional, en la carpeta de la iniciativa (frontmatter `type: design-guidelines`): guías técnicas. Si existe se pasa **tal cual** a los subagentes; si no, no se pasa.

### 1.2 Salida

Una **carpeta** `design/` dentro de la carpeta de la iniciativa.

**CRITICAL — la estructura interna de `design/` la define `<plantilla-activa>/README.md`, no este skill**: qué ficheros la componen, qué contiene cada uno y cómo se valida. El skill **MUST NOT** asumirlo de memoria; solo manipula la carpeta como una unidad (la crea cada diseñador, el juez la compara, el verificador la valida).

Contratos fijos del motor (no los cambia `--template-dir`):

- El índice `design.md`, con frontmatter `type: design` **más `template: {template}`** (resuelto en §2.2 pasos 1-2 y heredado según su paso 4). Con él el skill localiza y valida un diseño existente (§4.4, §15) y `/sdd-implementer` resuelve su propia carpeta de plantillas.
- `decisiones.md` (§2.5): cada diseñador lo escribe **antes** que el diseño, en la raíz de su `design_<n>/`, con la plantilla literal de §6. Es contenido de diseño (lo leen el juez, `/sdd-implementer` y el humano). **No lo declara la plantilla**: su verificador **MUST** ignorarlo en el inventario de ficheros, igual que los logs.
- `design/test-unit-desc.md`: la descripción de tests unitarios que escribe la Fase 8 (§12). El motor fija solo el nombre; el contenido lo declara la plantilla.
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
- El diseño **MUST NOT** contradecirla: una errata se corrige en **la spec** (§2.6) y el diseño la sigue corregida, nunca se aparta en silencio.
- Los subagentes leen `specification.md` y todos los ficheros que enlace.
- **MUST NOT** usar otros `design.md` o diseños previos de `.sdd/` como plantilla — **salvo lectura** de las iniciativas archivadas que `design-guidelines.md` cite explícitamente (para respetar sus decisiones, nunca como plantilla de estructura).

### 2.2 El README es el contrato único

**Carpeta de plantillas activa (por frontmatter `template:`).** El skill trae una carpeta `template-<nombre>/` por tipo de artefacto; **no conoce sus nombres** (tipo nuevo = carpeta nueva, sin tocar este skill). Cada plantilla es una arquitectura distinta y **MUST NOT** mezclarse. Resolución, **antes** de cargar el contrato (Fase 1):

1. `--template-dir=<ruta>` explícito → esa carpeta (válvula de testing). **ERROR** si apunta a otra `template-*/` interna **distinta** de la que declara la iniciativa, o a **cualquier** interna cuando declara `template: external`. `{template}` con el flag: `<nombre>` si la ruta es una `template-<nombre>/` interna; si es externa, el `template:` de la spec cuando lo declara y `external` cuando no.
2. Sin flag → clave `template:` del frontmatter de `specification.md` → `template-<valor>/`. Si la clave falta → `AskUserQuestion` con una opción por carpeta `template-*/` del skill. El valor (de la spec o el elegido) es **`{template}`**: el motor lo pasa a los subagentes (§6) y lo hereda `design.md` (paso 4). Si `template-<valor>/` no existe → **ERROR** indicando las disponibles o que se pase `--template-dir=`.
3. **`template: external`** (la iniciativa se especificó con un `--template-dir` externo): la plantilla activa **solo** viene de `--template-dir=`, apuntando a la carpeta externa que corresponda a **este** skill. Sin flag → **ERROR** pidiéndolo; **MUST NOT** preguntar la plantilla, **MUST NOT** caer a una interna y **MUST NOT** buscar `template-external/`: la ruta externa de un skill no designa nada en otro.
4. **Herencia hacia abajo**: `design.md` lleva `template: {template}` copiado verbatim (incluido `external`), para que los skills posteriores resuelvan sin volver a la spec. **MUST NOT** sustituirse por la ruta del `--template-dir`: es la carpeta de plantillas **del designer** y no designa nada en `/sdd-implementer` ni en los skills de tests.

En el resto del skill, `<plantilla-activa>/README.md` denota el `README.md` de la carpeta así resuelta.

- Todo lo específico (qué se produce, cómo se convierte la spec, qué contexto cargar, cómo se valida) lo define ese README y los ficheros que referencie; los subagentes los **leen de disco**. El skill solo pasa a cada subagente **las rutas** de entrada y su rol; **MUST NOT** asumir, restatar ni hardcodear su contenido.
- **CRITICAL — `README.md` es el ÚNICO fichero de la plantilla que el motor conoce por nombre.** **MUST NOT** nombrar, leer, resolver ni **ejecutar** ningún otro (ni los que el README referencie ni scripts de validación): los descubren y usan los subagentes.
  - Una validación por **comando o script** la ejecuta **el subagente verificador**, **NUNCA el motor**.
  - **MUST NOT** añadir pasos de `Bash` de validación en este skill. `Bash`/`Write` solo para orquestación **agnóstica**: listar `.sdd/drafts/`, `mv`/`rm` de `design_<n>/`, y escribir los logs de §1.2.

**REQUIRED — el README lo leen los 9 roles.** Todo `README.md` de plantilla (interna o externa) **MUST** delimitar, por rol, qué tarea hace y qué ficheros de la plantilla le aplican: los nueve reciben las mismas rutas y leen el mismo README, pero cada uno necesita un subconjunto distinto. Un README que solo contemple al diseñador es **incompleto**. Roles (orquestación en §2.3):

- **diseñador** — crea el diseño — §6
- **juez** — elige entre dos diseños — §7
- **enriquecedor** — detecta qué ventajas de los descartados incorporar y qué defectos del ganador sanear — §9
- **crítico** — critica con **una sola lente** (una instancia por lente) — §10
- **corrector** — corrige/incorpora en el diseño — §9, §10, §11
- **verificador** — busca problemas de cumplimiento — §11
- **test-unitarios** — describe los tests unitarios — §12
- **verificador-test-unitarios** — comprueba su coherencia con el diseño — §13
- **corrector-test-unitarios** — los corrige — §13

El **editor-especificación** (§8.1) es un rol del motor que **no** lee el README: trabaja sobre la spec. Los README **MUST NOT** delimitarlo.

**REQUIRED — la tabla de lentes.** El README **MUST** declarar los críticos en una tabla markdown cuya **primera columna se titula exactamente `Lente`**, una fila por crítico, nombre en kebab-case entre backticks; las demás columnas dicen qué rasero carga (skills, ficheros, código real) y qué busca.

- El motor extrae de la tabla **solo los nombres** (`{lentes}`, Fase 1); el resto de la fila lo lee el propio crítico.
- Qué principios se critican es propio de cada artefacto: **MUST NOT** enumerarse lentes en este skill.
- ✅ CORRECTO: `| Lente | Rasero que carga | Qué busca |` + fila ``| `mi-lente` | … | … |``
- ❌ INCORRECTO: describir los críticos en prosa o en una tabla sin columna `Lente` (el motor no puede extraer los nombres y salta la Fase 6)

### 2.3 Orquestación de subagentes

- **Diseñadores** en paralelo (§6); **MUST NOT** usar `AskUserQuestion`. No devuelven `=== DUDAS ===` (desviación deliberada de k-skill §6.8): las suposiciones quedan en `decisiones.md`, que el humano ya lee en la salida.
- **Críticos** de una misma ronda en paralelo (§10); tampoco `AskUserQuestion` ni `=== DUDAS ===`: una duda se reporta como crítica.
- **Juez**, **enriquecedor**, **verificador**, **corrector**, **editor-especificación**, **test-unitarios**, **verificador-test-unitarios** y **corrector-test-unitarios**: de uno en uno (cada uno depende del anterior).
- Sin modo subagente propio (desviación deliberada de k-skill §6.10.4): bajo `/sdd`, su ejecutor convierte `AskUserQuestion` y `STOP` en `DECISION-REQUERIDA`.
- **MUST NOT** usar `run_in_background`: el skill necesita cada resultado para continuar.
- Cada rol responde con un **token literal** (definido en su fase) que el skill compara por literal exacto. Los correctores (§9, §10, §11, §13) cierran con `CORREGIDO`: el motor **no ramifica** sobre él, solo comprueba que llegó y continúa.
- **REQUIRED — modelo de diseñadores, juez y críticos.** Lanza los **5 diseñadores**, **cada comparación del juez** y **cada crítico** con `model` fijado al modelo más capaz disponible (el del orquestador o superior). **MUST NOT** dejar que caigan en un modelo rápido o pequeño (ni por omisión ni por un default de subagentes más bajo). El resto de roles puede heredar el default.

### 2.4 Confinamiento de escritura — nunca fuera de la carpeta de la iniciativa

El diseño es un **plan**: ni el motor ni ningún subagente tocan el árbol real del proyecto.

- **CRITICAL — el motor y los 9 roles MUST NOT escribir, crear, editar, mover ni borrar NINGÚN fichero fuera de la carpeta de la iniciativa** (`{iniciativa}/design_<n>/` o `{iniciativa}/design/` según la fase; con `--out=`, la carpeta indicada): ni `src/**`, ni configuración (`axelor-config.properties`, `build.gradle`, cualquier `*.properties`/`*.yml`/`*.xml` real), ni datos iniciales, ni ningún otro artefacto.
- **REQUIRED — todo cambio fuera de la carpeta se DOCUMENTA, no se aplica**: si el diseño requiere uno (propiedad de configuración, clase existente que modificar, dependencia, script), **MUST** quedar descrito dentro del diseño, en el fichero que prescriba la plantilla, para `/sdd-implementer`. **MUST NOT** aplicarlo aquí.
- **Única excepción — la spec.** Solo el **editor-especificación** (§8.1) edita `specification.md` y sus enlazados, y solo para las erratas `PENDIENTE` de `decisiones.md` (§2.6). El resto de roles **MUST NOT** tocarla: proponen, no editan.
- Escrituras del motor fuera del contenido de diseño: sus logs (§1.2), `mv`/`rm` de `design_<n>/`, `design/` y `log_best.txt` (§6, §8), crear `design-guidelines.md` desde el prompt (§4.3) y añadir `template:` a `design.md` cuando falta (§15). Nada más.

- ✅ CORRECTO: el diseño necesita `correos.reintentos.max=3` → se documenta como propiedad a añadir en el fichero de diseño que la plantilla destine a configuración; `/sdd-implementer` la escribirá en `axelor-config.properties`.
- ❌ INCORRECTO: un subagente edita `src/main/resources/axelor-config.properties` (escritura fuera de la carpeta de la iniciativa; es trabajo de `/sdd-implementer`)

### 2.5 Calidad del diseño — pensar antes de escribir y elegir por calidad

Cinco mecanismos, agnósticos al artefacto, para que un diseño que cumple no sea una chapuza:

1. **El diseñador piensa antes de escribir**: `decisiones.md` (plantilla en §6) con las decisiones difíciles, **al menos dos alternativas** por decisión con su coste, la elegida y por qué, y qué tendrá que recordar el siguiente desarrollador. Sin `decisiones.md`, o con decisiones sin alternativas, el diseño se escribió a la primera.
2. **El juez mide calidad, no solo cumplimiento**: entre los que cubren la spec gana el que mejor pasa la **prueba del segundo desarrollador** (`k-code-quality/disenyo.md`, más sus reglas de clases —SOLID— y de métodos): menos piezas, cada decisión con un solo dueño, ninguna regla que se calle confiando en otra, ramas que cubren todos los casos, patrones nuevos declarados. La completitud es condición de entrada; la calidad decide; desempata comparar los `decisiones.md` (§7).
3. **El enriquecedor no hereda complejidad**: descarta las ventajas de los descartados que añadan un olor de `disenyo.md` (§9).
4. **Los críticos atacan la calidad, una lente cada uno** (las declara la plantilla, §2.2), cargan **solo su rasero** y van en paralelo (§10). Una lente mira **el todo**: el diseño frente al resto del proyecto. El **verificador** (§11) queda solo para el **cumplimiento**: **MUST NOT** buscar olores.
5. **Corregir no complica**: una crítica **MUST** decir qué quitar, fundir, mover o sustituir; los correctores **MUST NOT** resolver añadiendo piezas si se resuelve modificando las existentes (§10, §11).

Rasero común: `k-code-quality` (`disenyo.md` para todos; sus reglas de clases y de métodos para el juez y la lente que la plantilla dedique a ello).

### 2.6 Erratas de la especificación — se corrigen en la spec, sin volver atrás

Una **errata pequeña** de la spec la corrige el designer en la propia spec y sigue diseñando; **MUST NOT** detener el pipeline ni mandar al usuario a `/sdd-specification`.

- **Errata pequeña** (se corrige aquí): un detalle que contradice otra parte de la spec, que no se puede hacer con el stack o el framework, que choca con el código real que la spec da por existente, o un dato equivocado (tipo, mensaje, condición, caso que falta en una regla existente).
- **No es errata** (no se corrige aquí): añadir o quitar funcionalidad, escenarios, actores o pantallas; cambiar el alcance o la historia de usuario; lo que el usuario deba decidir. Se sigue la spec tal cual y la duda va a `decisiones.md`.
- **Quién la propone**: el diseñador (§6) y los correctores (§9, §10, §11, §15), como una decisión `D<k>` con `**Cambio en la especificación:** PENDIENTE — …` (plantilla en §6), diseñando **como si la spec ya estuviera corregida**.
- **Quién la aplica**: solo el **editor-especificación** (§8.1), sobre el `design/` ganador y tras cada corrector; la pasa a `APLICADO`. Los 5 diseñadores **MUST NOT** editar la spec: se pisarían y se aplicaría la de los perdedores.
- **Quién la juzga**: el juez (§7) cuenta la errata bien justificada como cumplimiento y cambiar la spec por comodidad o más allá de una errata como **incumplimiento**.

- ✅ CORRECTO: una regla exige formato DNI en un campo que otra parte de la spec admite para extranjeros → decisión `D3` con `**Cambio en la especificación:** PENDIENTE — <fichero-de-la-spec> § <id-regla-del-spec>: dice «formato DNI»; debe decir «formato DNI solo si el tipo de documento es DNI». Motivo: contradice <id-del-spec-que-admite-extranjeros>.`
- ❌ INCORRECTO: el diseñador edita `specification.md` desde su `design_<n>/` (los 5 corren en paralelo y se pisan; se aplicaría la errata de un diseño que puede perder)
- ❌ INCORRECTO: `PENDIENTE — añadir un escenario de baja masiva` (funcionalidad nueva, no errata: la decide el usuario)

## 3. Flujo general

```
┌─────────────────────────────────────────────────────────────────────┐
│  Fase 0  Localizar la iniciativa + specification.md + guías + modo  │
│  Fase 1  Cargar el contrato (README) y resolver rutas de entrada    │
│  Fase 2  5 diseñadores en paralelo → design_1/ … design_5/          │
│  Fase 3  Torneo del juez:  g=design_1                               │
│            para i=2..N:  g = juez(g, design_i)                      │
│            (muestra ventajas+defectos+justificación; acumula        │
│             ventajas y defectos en log_best.txt para auditar luego  │
│             al ganador)                                             │
│  Fase 4  Renombrar el ganador a design/ ; mover log_best.txt;       │
│            borrar el resto                                          │
│  §8.1    ¿erratas PENDIENTE en decisiones.md? → editor-especif.     │
│            (y tras cada corrector de las Fases 5-7)                 │
│  Fase 5  enriquecedor(design/, log_best.txt) → mejoras a aplicar    │
│            → corrector(design/, mejoras)  (ventajas de los          │
│              descartados que faltan en el ganador + defectos que    │
│              el juez detectó en el propio ganador y siguen ahí)     │
│  Fase 6  Bucle (LIMIT 4 rondas):  calidad, una lente por crítico    │
│            críticos(design/) en paralelo → todos OK-SIN-CRITICAS ?  │
│              sí  → fin             (vuelcan JSONL a log_critica.txt)│
│              no  → corrector(design/, críticas) sin complicar → rep.│
│  Fase 7  Bucle (LIMIT 10):  cumplimiento                            │
│            verificador(design/) → OK-CORRECTO ?  (vuelca su JSONL   │
│              sí  → fin                           a log_revision.txt)│
│              no  → corrector(design/, fallos) → repetir             │
│  Fase 8  test-unitarios(design/) → design/test-unit-desc.md         │
│            (descripción de tests unitarios; solo descripción)       │
│  Fase 9  Bucle (LIMIT 10):  coherencia tests unitarios ↔ diseño    │
│            verificador-test-unitarios(design/) → OK-CORRECTO ?      │
│              sí  → fin    (vuelca JSONL a log_revision_unit-test.txt)│
│              no  → corrector-test-unitarios(design/, fallos) → rep. │
│  Fase 10 Mensaje de cierre al usuario                               │
└─────────────────────────────────────────────────────────────────────┘
```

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
2. Quedarte con las que contienen `specification.md`, en orden alfabético (el prefijo timestamp = orden cronológico); la **última** es la recomendada.
3. Si no hay ninguna → indica que no hay especificaciones disponibles y pide una ruta. Detente.
4. `AskUserQuestion` (opciones cerradas): **Usar la última** `{nombre}` (recomendado) o **Elegir otra** (muestra el resto y deja seleccionar).
5. Leer `specification.md` de la elegida y aplicar §4.1.

### 4.3 Guías de diseño opcionales desde el prompt

El guard §4.4 se evalúa **antes** que este apartado, que **solo** aplica en Generar/Regenerar (en Revisar/Modificar el texto adicional es la lista de cambios, §15). Tras confirmar el modo, si en los argumentos queda texto adicional:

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

Comprueba si existe `design/design.md` en la iniciativa (criterio único: una `design/` sin `design.md` cuenta como inexistente).

- No existe → modo **Generar/Regenerar**: §4.3 y luego Fases 1-10.
- Existe → detente y pregunta con `AskUserQuestion`:
  1. **Revisar / modificar el diseño existente** (recomendado si se editó a mano o solo quieres cambios puntuales): **no regenera**; entra en §15.
  2. **Regenerar desde la especificación** (pisa el diseño actual): sigue con §4.3 y la Fase 1; el `design/` actual y los borradores residuales los borra la limpieza previa de la Fase 2 (§6).

Mensaje exacto al usuario:

> Ya existe `design/design.md` en `{iniciativa}`. ¿Qué quieres hacer?
> - **Revisar / modificar el diseño existente**: preserva tus ediciones, aplica los cambios que indiques y pasa los críticos y el verificador. No regenera.
> - **Regenerar desde la especificación**: descarta el diseño actual y vuelve a generarlo desde cero a partir del spec.

---

## 5. Fase 1 — Cargar el contrato y resolver rutas de entrada

1. **REQUIRED — lee con `Read`** `<plantilla-activa>/README.md` (resuelta en §2.2): si no existe → **ERROR** (STOP condition). Entiende a alto nivel qué pide a cada rol; **no** memorices su contenido (los subagentes lo leen de disco y siguen los ficheros que referencia).
2. Resuelve las **rutas** de entrada que se pasarán a los subagentes (no su contenido): el README (reglas para el diseño), `specification.md` (la especificación) y `design-guidelines.md` (guías) **solo si existe**.
3. Extrae `{lentes}` de la tabla de lentes del README (§2.2): los nombres de la columna `Lente`, sin backticks, en el orden de la tabla. **LIMIT**: entre 1 y 4; si hay más, usa las 4 primeras y avísalo. Sin tabla → `{lentes}` vacío y la Fase 6 se salta (§10).
4. Si existe `design-guidelines.md`, valida su frontmatter `type: design-guidelines`; si falta → **ERROR**:
   > Error: el fichero `{ruta}` no es un fichero de guías de diseño válido. Debe empezar con `---` / `type: design-guidelines` / `---`.

El skill no carga skills técnicos ni explora el código: eso lo hace cada subagente leyendo el README.

---

## 6. Fase 2 — Diseñar (5 subagentes en paralelo)

**REQUIRED — limpieza previa.** Antes de lanzar nada, y siempre antes del `mv` del ganador (§8), borra los restos de ejecuciones anteriores o abortadas (con `--out=`, en lugar de `design` borra la carpeta indicada):
```bash
rm -rf {iniciativa}/design {iniciativa}/design_[0-9]* {iniciativa}/log_best.txt
```

**CRITICAL**: lanza **exactamente 5 subagentes diseñadores** en una **única respuesta** con 5 invocaciones a `Agent` simultáneas, cada una con `model` fijado al modelo más capaz (§2.3). **MUST NOT** lanzarlos secuencialmente. **MUST NOT** usar `run_in_background`. Numéralos `n = 1..5`; el diseñador `n` escribe en `design_<n>/` de la iniciativa.

**Prompt de cada subagente diseñador `n`** (igual para los 5 salvo la carpeta):

> Eres un experto arquitecto y diseñador en Java y el framework Axelor, que tienes que crear un diseño en base a una especificación, unas guías de diseño y unas reglas para el diseño.
>
> - **Reglas para el diseño**: lee `{ruta de <plantilla-activa>/README.md}` y **todos los ficheros que referencie**. Son el contrato: define qué producir, cómo, con qué estructura y qué contexto del proyecto cargar. Síguelo al pie de la letra.
> - **Especificación**: lee `{ruta de specification.md}` y todos los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(esta línea solo si el fichero existe)*.
> - **Rasero de calidad**: lee `.claude/skills/k-code-quality/disenyo.md`. Con él elegirá el juez entre tu diseño y los demás y lo exigirán los críticos (uno comparará tu diseño con **el resto del proyecto**: qué reutilizas, qué reinventas, qué añades que nadie pidió): diseña para pasar la **prueba del segundo desarrollador**, no para marcar casillas.
> - **CRITICAL — piensa antes de escribir.** Antes de producir ningún otro fichero, escribe `{iniciativa}/design_<n>/decisiones.md` con la plantilla literal de abajo:
>   1. Identifica las **decisiones difíciles**: dónde hay más de una forma razonable, dónde la especificación pide algo que las guías o recetas no cubren, dónde una pieza va a repetirse en el siguiente caso parecido. **LIMIT**: entre 1 y 6 decisiones (normalmente 3-6; con una sola, incluye igualmente su alternativa descartada).
>   2. Por cada decisión da **al menos 2 alternativas**, con su coste y lo que el siguiente desarrollador tendría que recordar.
>   3. Elige una y di por qué, citando los olores de `disenyo.md` que evita.
>   4. Si una decisión crea un **patrón nuevo** (nada documentado lo cubre), márcalo como tal y di dónde debería vivir la pieza común.
>   5. Si la spec tiene una **errata pequeña** (contradicción interna, algo que no se puede hacer con el stack, choque con el código real, un dato equivocado), regístrala en esa decisión con `**Cambio en la especificación:** PENDIENTE — …` y diseña como si ya estuviera corregida. **MUST NOT** editar la spec tú (la aplica el motor si tu diseño gana). Añadir o quitar funcionalidad **no** es una errata: sigue la spec y deja la duda en la decisión.
>   6. Después escribe el diseño **coherente con lo decidido**.
> - **Salida**: escribe el **diseño completo y autosuficiente** en `{iniciativa}/design_<n>/`, con la estructura exacta que define el README, incluido su índice `design.md` con el frontmatter fijo del motor: `type: design` más `template: {template}`.
> - **CRITICAL — confinamiento de escritura**: **MUST NOT** escribir, crear, editar ni borrar ningún fichero fuera de `{iniciativa}/design_<n>/` (nada de `src/**`, configuración ni otros artefactos del proyecto). El diseño es un **plan**: un cambio que exija fuera de esa carpeta se **documenta dentro del diseño** para `/sdd-implementer`; **MUST NOT** aplicarlo tú.
> - **MUST NOT** usar `AskUserQuestion`. Ante una ambigüedad, toma la decisión más razonable y regístrala como una decisión más en `decisiones.md` (con la alternativa descartada); no la devuelvas en la respuesta.
> - Aplica el **checklist** que prescriba el README antes de terminar (**LIMIT**: 3 iteraciones de autocorrección).
> - Al terminar, responde **exactamente** `ESCRITO: design_<n>` y, opcionalmente, 1-2 líneas de notas. **MUST NOT** pegar el contenido del diseño en la respuesta.

**Plantilla literal de `decisiones.md`** (el diseñador la copia y rellena; una sección `## D<k>` por decisión):

```markdown
# Decisiones de diseño

## D1 — <título corto de la decisión>

**Problema:** <qué hay que resolver y por qué admite más de una solución>

**Alternativas:**
- **A — <nombre>:** <en qué consiste>. Coste: <qué añade o complica>. El siguiente desarrollador tendrá que recordar: <lista o «nada»>.
- **B — <nombre>:** <en qué consiste>. Coste: <…>. El siguiente desarrollador tendrá que recordar: <…>.

**Elegida:** <A|B> — <por qué frente a la otra, citando los olores de `k-code-quality/disenyo.md` que evita>

**Patrón nuevo:** <NO | SÍ — pieza común en `<ruta>` y receta que faltaría escribir>

**Cambio en la especificación:** <NO | PENDIENTE — `<fichero-de-la-spec>` § <id o sección>: dice «…»; debe decir «…». Motivo: <por qué es una errata>>
```

Campo `**Cambio en la especificación:**`:

- Empieza la línea, en negrita, seguido de `NO`, `PENDIENTE`, `APLICADO` o `RECHAZADO`: el motor lo busca por literal (§8.1).
- Solo el diseñador y los correctores escriben `PENDIENTE`; solo el editor-especificación lo cambia a `APLICADO`/`RECHAZADO`.

- ✅ CORRECTO: `**Elegida:** B — una sola rama por campo con la condición explícita; A obligaba a recordar tres reglas y escondía la condición dentro de ellas (olor «una regla que decide sola si aplica»)`
- ❌ INCORRECTO: `**Alternativas:** - A: la única razonable` (una decisión con una sola alternativa no es una decisión)
- ❌ INCORRECTO: un `decisiones.md` escrito **después** del diseño para justificarlo (se decide y luego se escribe)

Tras los 5, valida las carpetas:

- Una `design_<n>/` es **válida** si existe, tiene contenido **y contiene `decisiones.md`**.
- Descarta las no válidas: el torneo opera solo sobre las válidas.
- Si **ninguna** es válida → **ERROR** (STOP condition).

- ✅ CORRECTO (respuesta del diseñador): `ESCRITO: design_3`
- ❌ INCORRECTO: `He guardado el diseño 3` (token no parseable), pegar el `design.md` completo en la respuesta (gasta contexto, ya está en disco)

---

## 7. Fase 3 — Elegir el mejor diseño (torneo del juez)

Torneo acumulativo con un subagente **juez** que compara **dos diseños cada vez**. Sea `D` la lista ordenada de carpetas válidas:

1. `ganador = D[0]`.
2. Para cada `design_i` siguiente: lanza el juez con (`ganador`, `design_i`), con `model` al más capaz (§2.3); su veredicto pasa a ser el nuevo `ganador`.
3. Al agotar la lista, `ganador` es el elegido.

Cada invocación es **secuencial**. Con **una** sola carpeta válida no hay torneo: esa es el ganador.

**Prompt del subagente juez** (en cada comparación):

> Eres un experto arquitecto y diseñador en Java y el framework Axelor, que tienes que elegir entre 2 diseños en base a una especificación, unas guías de diseño y unas reglas para el diseño.
>
> - **Reglas para el diseño**: lee `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie.
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Rasero de calidad**: lee `.claude/skills/k-code-quality/disenyo.md` y, para las clases y métodos que los diseños describan, las reglas de **clases (SOLID)** y de **métodos** de ese mismo skill (su `SKILL.md` indexa los ficheros).
> - **Diseños a comparar**: la carpeta `{iniciativa}/{ganador}` (la llamo `<carpeta-A>`) y la carpeta `{iniciativa}/design_<i>` (la llamo `<carpeta-B>`), incluido el `decisiones.md` de cada una.
> - Elige cuál de los dos es **mejor diseño**, **detallando las ventajas concretas Y los defectos/errores concretos de CADA uno de los dos diseños** y con cuál te quedas. Juzga en este orden:
>   1. **Cumplimiento** de la especificación, las guías y las reglas: cobertura y coherencia. Es condición de entrada: un diseño que deja escenarios sin cubrir o contradice el contrato pierde aunque sea más elegante. Un `**Cambio en la especificación:** PENDIENTE` de `decisiones.md` cuenta como cumplimiento si es una **errata pequeña** de verdad (la spec se contradice, no es realizable, choca con el código real o tiene un dato equivocado) y como **incumplimiento** si cambia la spec por comodidad o añade/quita funcionalidad. Un diseño que vio una errata real que el otro siguió a ciegas gana en ese punto.
>   2. **Calidad**, entre diseños que cumplen: aplica la **prueba del segundo desarrollador** de `disenyo.md` a cada uno (¿cuántas cosas hay que recordar para reproducirlo en el siguiente caso parecido?) y busca sus olores: una decisión con varios dueños, reglas que deciden solas si aplican, retornos defensivos, piezas que se conocen entre sí, ramas que no cubren todos los casos, defensa solo en la vista, patrones nuevos improvisados sin declarar. Busca además las violaciones de **SOLID** en las clases descritas —una clase con varias razones para cambiar, una rama por tipo que habrá que reabrir en el siguiente caso parecido, una dependencia de un concreto donde cabía una abstracción— y los métodos con varias responsabilidades. Cada olor y cada violación es un **defecto** con nombre. Gana el que **menos exige recordar**, no el que tiene más piezas ni el que más literalmente sigue el contrato.
>   3. **Decisiones**: compara los `decisiones.md`: ¿identifican las mismas decisiones difíciles? ¿las alternativas descartadas son reales o de paja? Un diseño que no vio una decisión que el otro sí vio, o que eligió sin alternativas, pierde en ese punto. Este nivel **solo desempata** si el nivel 2 no decide.
>   Un diseño más simple que cumple **MUST** ganar a uno más completo que añade piezas que la especificación no pide.
> - Responde con este formato **exacto** (seis bloques, en este orden):
>   - Primera línea: **exactamente** `GANADOR: <nombre-de-carpeta>` (una de las dos comparadas).
>   - Una línea **exactamente** `=== VENTAJAS <carpeta-A> ===` y debajo, en bullets (`- `), las **ventajas concretas** de ese diseño (qué hace bien, qué punto del spec/guías/reglas cubre mejor — no elogios genéricos). **LIMIT**: 2-6 bullets.
>   - Una línea **exactamente** `=== DEFECTOS <carpeta-A> ===` y debajo, en bullets (`- `), los **defectos/errores/carencias concretos** de ese diseño (qué hace mal, qué punto del spec/guías/reglas incumple o cubre peor, qué regla/escenario falta — no pegas genéricas; si de verdad no le ves ninguno, un único bullet `- Ninguno detectado`). Estos defectos se auditarán en la Fase 5 aunque este diseño acabe ganando. **LIMIT**: 1-6 bullets.
>   - Una línea **exactamente** `=== VENTAJAS <carpeta-B> ===` y debajo, igual, las ventajas concretas del otro diseño. **LIMIT**: 2-6 bullets.
>   - Una línea **exactamente** `=== DEFECTOS <carpeta-B> ===` y debajo, igual, los defectos/errores/carencias concretos del otro diseño (o `- Ninguno detectado`). **LIMIT**: 1-6 bullets.
>   - Una línea **exactamente** `=== JUSTIFICACIÓN ===` y debajo la justificación: **MUST** explicar **por qué** el ganador es mejor **frente al otro diseño**, citando las diferencias decisivas (qué hace mejor el ganador, en qué falla o se queda corto el perdedor) y, cuando aplique, contra qué punto de la especificación, las guías o las reglas, **y** el resultado de la prueba del segundo desarrollador en cada uno (qué habría que recordar para reproducir cada diseño). **LIMIT**: entre 3 y 8 líneas.
>   - `<carpeta-A>`/`<carpeta-B>` son los nombres reales de las dos carpetas comparadas (p.ej. `design_2`, `design_3`).

Parseo: si falta el token `GANADOR: design_<n>`, no es una de las dos carpetas comparadas, o falta alguno de los cinco bloques `=== … ===` (las dos `VENTAJAS`, los dos `DEFECTOS` y la `JUSTIFICACIÓN`) → **reintenta esa comparación 1 vez**; si vuelve a fallar → **STOP** (STOP condition).

**REQUIRED — mostrar y registrar.** Tras cada comparación válida, antes de seguir el torneo, el skill **MUST**:

1. **Mostrar al usuario** el veredicto con este formato:
   ```
   Comparación {k}/{total}: {carpeta-A} vs {carpeta-B} → gana design_<n>
   {bloques === VENTAJAS … ===, === DEFECTOS … === y === JUSTIFICACIÓN === literales del juez}
   ```
   **MUST NOT** ocultar ni resumir las ventajas/defectos/justificación hasta perder el detalle.
2. **Append** a `{iniciativa}/log_best.txt` una sección: cabecera `### Comparación {k}: {carpeta-A} vs {carpeta-B} → gana design_<n>` y debajo, **en este orden**, (a) los cuatro bloques `=== VENTAJAS … ===` y `=== DEFECTOS … ===` **literales** del juez y (b) **al final** un bloque `=== JUSTIFICACION {carpeta-A} vs {carpeta-B} ===` con el **contenido literal** del bloque `=== JUSTIFICACIÓN ===`. Una sección por comparación; la Fase 4 lo mueve a `design/log_best.txt`.

Si solo hay **una** carpeta válida, escribe en `{iniciativa}/log_best.txt` una única línea: `Un único diseño válido (sin torneo ni comparación de ventajas ni defectos).`

- ✅ CORRECTO (respuesta del juez): `GANADOR: design_2` + `=== VENTAJAS design_2 ===` + `=== DEFECTOS design_2 ===` + `=== VENTAJAS design_3 ===` + `=== DEFECTOS design_3 ===` + `=== JUSTIFICACIÓN ===`, cada bloque con sus bullets/líneas
- ❌ INCORRECTO: `Me quedo con el segundo` (sin token), `GANADOR: design_9` (carpeta que no estaba en la comparación), `GANADOR: design_2` sin los bloques `=== VENTAJAS … ===`/`=== DEFECTOS … ===` (nada que registrar en `log_best.txt`), ventaja tipo `design_2 está más completo` o defecto tipo `design_3 es peor` (genéricos)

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
   (Con `--out=`, el destino es `{--out=}/log_best.txt` y el diseño final queda en esa carpeta.)
4. Ejecuta **§8.1** (erratas del diseñador ganador).

### 8.1 Aplicar erratas a la especificación (paso común)

Lleva a la spec las erratas que el diseño ya da por corregidas (§2.6). Se ejecuta:

- al terminar la Fase 4;
- tras **cada** corrector de las Fases 5, 6 y 7 y del paso 3 de §15.

Pasos:

1. Comprueba si hay erratas pendientes (contrato fijo del motor, §6):
   ```bash
   grep -c '^\*\*Cambio en la especificación:\*\* PENDIENTE' {iniciativa}/design/decisiones.md
   ```
   (Con `--out=`, el `decisiones.md` de esa carpeta.) Si da `0`, sigue con la fase que tocara.
2. **Lanza el subagente editor-especificación** (uno solo).
3. Si la respuesta no empieza por `APLICADO:` y no tiene ninguna línea `RECHAZADO:` → **reintenta 1 vez**; si vuelve a fallar → **STOP** y muestra la respuesta.
4. **Muestra al usuario** su respuesta (aplicadas y, si las hay, rechazadas).
5. Si alguna línea empieza por `RECHAZADO:` → **STOP** (STOP condition) mostrando esas líneas y diciendo que ese cambio se decide con `/sdd-specification`. Si no, sigue con la fase que tocara.

**Prompt del subagente editor-especificación**:

> Eres el editor de una especificación funcional. El diseño ha encontrado erratas en ella y tienes que corregirlas **en la propia spec**, con el cambio mínimo.
>
> - **Especificación**: lee `{ruta de specification.md}` y todos los ficheros que enlace.
> - **Erratas**: lee `{iniciativa}/design/decisiones.md`. Son las decisiones con `**Cambio en la especificación:** PENDIENTE — …`.
> - Por **cada** errata `PENDIENTE`:
>   1. Comprueba que es una **errata pequeña**: corrige algo que la spec se contradice, no se puede hacer con el stack, choca con el código real o es un dato equivocado. **No** lo es si añade o quita funcionalidad, escenarios, actores o pantallas, o cambia el alcance o la historia de usuario.
>   2. Si lo es: aplica el cambio **en sitio** (`Edit`) en el fichero de la spec indicado, con el **mínimo** texto y respetando su formato: identificadores, numeración, frontmatter y estructura. **MUST NOT** renumerar ni renombrar identificadores, y arrastra el cambio a todo sitio de la spec que diga lo mismo. Después cambia `PENDIENTE` por `APLICADO` en esa línea de `decisiones.md`.
>   3. Si no lo es: **MUST NOT** tocar la spec. Cambia `PENDIENTE` por `RECHAZADO` en esa línea de `decisiones.md`.
> - **CRITICAL — confinamiento de escritura**: solo puedes editar `specification.md`, los ficheros de la spec que enlace y `{iniciativa}/design/decisiones.md`. **MUST NOT** tocar el resto del diseño, `src/**` ni nada del proyecto.
> - **MUST NOT** usar `AskUserQuestion`.
> - **Formato de salida (REQUIRED)**: primera línea **exactamente** `APLICADO: <n>` (cuántas erratas aplicaste, `0` si ninguna); debajo, una línea por errata aplicada `D<k> — <fichero> § <id o sección>: <cambio en una frase>`; y por cada rechazada, una línea **exactamente** `RECHAZADO: D<k> — <por qué no es una errata pequeña>`. **MUST NOT** pegar la spec en la respuesta.

- ✅ CORRECTO: `APLICADO: 1` + `D3 — <fichero-de-la-spec> § <id-regla-del-spec>: el formato DNI solo se exige si el tipo de documento es DNI`
- ✅ CORRECTO (con un rechazo): `APLICADO: 0` + `RECHAZADO: D5 — añade un escenario nuevo de baja masiva: es funcionalidad, no una errata`
- ❌ INCORRECTO: `He corregido la spec` (token no exacto; el motor no sabe cuántas aplicó ni si rechazó alguna)
- ❌ INCORRECTO: renumerar las reglas de la spec tras quitar una (rompe la trazabilidad del diseño, que las cita por identificador)

---

## 9. Fase 5 — Enriquecer el ganador con las ventajas de los descartados y sanear sus defectos

**Solo en Generar/Regenerar** (depende de `log_best.txt`; en Revisar/Modificar no aplica, §15). En una sola pasada sobre `design/log_best.txt`:

- **(a) Enriquecer**: incorporar las ventajas de los descartados que el ganador no tenga y tengan sentido (los descartados ya no están en disco: la fuente es `log_best.txt`).
- **(b) Sanear**: corregir los defectos que el juez atribuyó al **propio ganador** y **sigan presentes**.

1. **Lanza el subagente enriquecedor** (uno solo): comprueba (a) y (b) y **reporta** las mejoras, no las implementa.
2. **Muestra al usuario** su respuesta.
3. Si respondió **exactamente** `OK-SIN-MEJORAS` → Fase 6.
4. Si respondió líneas **JSONL**: **lanza el subagente corrector** pasándole esas mismas líneas para aplicarlas en sitio sobre `design/`; luego §8.1 y Fase 6.
5. Si no es ni `OK-SIN-MEJORAS` ni JSONL parseable → **reintenta 1 vez**; si vuelve a fallar, trata el enriquecimiento como vacío, avísalo y sigue con la Fase 6. **MUST NOT** bloquear el diseño por esto.

**Prompt del subagente enriquecedor**:

> Eres un experto arquitecto y diseñador en Java y el framework Axelor. Tienes un diseño **ganador** de un torneo y el registro `log_best.txt` con las **ventajas** y los **defectos/errores** que el juez atribuyó a cada diseño comparado (incluidos los **descartados** y el **propio ganador**). Tu tarea tiene dos partes: **(a)** decidir qué ventajas de los diseños descartados **conviene incorporar** al ganador, y **(b)** detectar qué **defectos que el juez le atribuyó al propio ganador siguen presentes** en él, para que se corrijan.
>
> - **Reglas para el diseño**: lee `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie.
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Diseño ganador**: la carpeta `{iniciativa}/design`.
> - **Ventajas y defectos de cada diseño**: lee `{iniciativa}/design/log_best.txt` (bloques `=== VENTAJAS … ===` y `=== DEFECTOS … ===` de cada comparación).
> - **(a) Ventajas de los descartados**: para **cada ventaja** de un diseño **descartado** que aparezca en `log_best.txt`, comprueba (1) **si ya existe** en el diseño ganador, (2) **si tiene sentido aplicarla** (coherente con la especificación, las guías y las reglas, sin contradecir las decisiones del ganador ni su `decisiones.md`) y (3) **si no añade ningún olor** de `.claude/skills/k-code-quality/disenyo.md` (una ventaja que suma una pieza más que recordar no es una ventaja: «complejidad heredada por incorporar ventajas»). Reporta **solo** las que **faltan** en el ganador, tienen sentido **y** no empeoran la prueba del segundo desarrollador.
> - **(b) Defectos del propio ganador**: para **cada defecto** que el juez haya atribuido al **diseño que resultó ganador** (los bloques `=== DEFECTOS <ganador> ===` de `log_best.txt`), comprueba **en la carpeta `design/` actual** si ese defecto **sigue presente**. Reporta **solo** los defectos del ganador que **persisten** y que tiene sentido corregir (coherentes con spec/guías/reglas); descarta los que ya estén resueltos, los marcados `Ninguno detectado` o los que no procedan. **Ignora** los bloques `=== DEFECTOS … ===` de los diseños **descartados**.
> - Reporta tanto (a) como (b) en la **misma** lista de mejoras de salida (un `tipo` distingue cuál es cuál).
> - **MUST NOT** modificar el diseño: solo **detecta y reporta** (las aplicará el corrector).
>
> **Formato de salida (REQUIRED)**:
> - Si **no** hay ninguna mejora que incorporar ni ningún defecto del ganador que persista, responde **exactamente** y solo: `OK-SIN-MEJORAS`.
> - Si hay mejoras, responde **únicamente** con líneas **JSONL**: **una mejora por línea**, sin texto antes ni después, sin envoltorio de array. Cada línea **MUST** ser un objeto JSON con **exactamente** estos campos, en este orden:
>   - `id` — identificador correlativo, formato `M-NNN` (`M-001`, `M-002`, …).
>   - `tipo` — `VENTAJA` (ventaja de un descartado que se incorpora) o `DEFECTO-GANADOR` (defecto del propio ganador que se sanea).
>   - `origen` — de qué diseño/ventaja/defecto del `log_best.txt` procede (p.ej. `design_3: <ventaja del log>`, o `design_2 (ganador): <defecto del log>`).
>   - `fichero` — fichero del diseño donde aplicarla relativo a la iniciativa (p.ej. `design/<fichero-que-declare-la-plantilla>`), o `null`.
>   - `ubicacion` — sección, tabla, clase/método o vista concreta; `null` si no aplica.
>   - `mejora` — qué ventaja falta en el ganador y se quiere incorporar, o qué defecto del ganador hay que corregir.
>   - `justificacion` — contra qué punto del spec/guías/reglas va y, además, para `VENTAJA`: por qué no está ya en el ganador y por qué tiene sentido aplicarla; para `DEFECTO-GANADOR`: por qué el defecto que reportó el juez **sigue presente** en `design/`.
>   - `correccion` — qué cambio concreto hacer para incorporar la ventaja o resolver el defecto.
> - Cada línea **MUST** ser JSON válido en una sola línea (escapa saltos como `\n`). **MUST NOT** añadir comentarios ni texto fuera de las líneas JSONL.
>
> Ejemplo de salida con mejoras:
>
> ```jsonl
> {"id":"M-001","tipo":"VENTAJA","origen":"design_3: <ventaja concreta del log_best.txt>","fichero":"design/<fichero-que-declare-la-plantilla>","ubicacion":"<sección o elemento concreto>","mejora":"Incorporar <la ventaja> que el ganador no tiene.","justificacion":"Cubre <id-regla-del-spec>, que el ganador deja sin <lo que exige la plantilla>; no contradice ninguna decisión de decisiones.md ni añade olores de disenyo.md.","correccion":"Añadir <el elemento concreto> en <fichero>/<ubicacion>, manteniendo lo que ya cubre el ganador."}
> {"id":"M-002","tipo":"DEFECTO-GANADOR","origen":"design_2 (ganador): <defecto concreto del log_best.txt>","fichero":"design/design.md","ubicacion":"<sección o tabla concreta>","mejora":"Corregir el defecto que el juez detectó: <id-regla-del-spec> quedó sin <lo que exige la plantilla>.","justificacion":"El juez marcó este defecto en design_2 y sigue presente en design/: <evidencia concreta>; el spec exige <id-regla-del-spec>.","correccion":"<cambio concreto en fichero/ubicacion que resuelve el defecto>."}
> ```

**Prompt del subagente corrector** (para aplicar las mejoras del enriquecedor):

> Eres un experto arquitecto y diseñador en Java y el framework Axelor, que tienes que **incorporar al diseño** las mejoras indicadas (ventajas de otros diseños que faltan y defectos del propio diseño que hay que sanear).
>
> - **Reglas para el diseño**: lee `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie.
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Diseño a enriquecer y sanear**: la carpeta `{iniciativa}/design` — aplica las mejoras **en sitio** (`Edit`/`Write`), sin renombrar ni mover la carpeta, sin regenerar el diseño ni romper las decisiones del ganador que no estén en falta. Tras editar, aplica la validación que prescriba la plantilla.
> - **CRITICAL — confinamiento de escritura**: **MUST NOT** escribir, editar ni borrar ningún fichero fuera de `{iniciativa}/design/` (nada de `src/**`, configuración ni otros artefactos del proyecto). Una mejora que exija un cambio fuera de esa carpeta se **documenta dentro del diseño** para `/sdd-implementer`; **MUST NOT** aplicarlo tú.
> - **Mejoras a incorporar** (JSONL del enriquecedor, una por línea; `tipo` indica si es una `VENTAJA` que incorporar o un `DEFECTO-GANADOR` que corregir): `{líneas JSONL literales del enriquecedor}`. Aplica cada `correccion` en el `fichero`/`ubicacion` indicados; mantén la trazabilidad y la coherencia que la plantilla exige. Si una mejora cambia una decisión registrada en `decisiones.md`, actualiza su sección `D<k>`.
> - **Erratas de la spec**: si resolver un punto exige corregir una **errata pequeña** de la especificación, **MUST NOT** editar la spec: añade a `decisiones.md` una decisión `D<k>` con `**Cambio en la especificación:** PENDIENTE — …` (la aplica el motor) y corrige el diseño como si ya estuviera corregida. Añadir o quitar funcionalidad no es una errata.
> - Al terminar, responde **exactamente** `CORREGIDO` en la primera línea y debajo 1-3 líneas con las mejoras aplicadas. **MUST NOT** pegar el diseño en la respuesta.

- ✅ CORRECTO (enriquecedor sin mejoras): `OK-SIN-MEJORAS`
- ✅ CORRECTO (enriquecedor con mejoras, una línea JSONL por mejora, sin texto alrededor): `{"id":"M-001","tipo":"VENTAJA","origen":"…","fichero":"…","ubicacion":"…","mejora":"…","justificacion":"…","correccion":"…"}` o `{"id":"M-002","tipo":"DEFECTO-GANADOR",…}`
- ✅ CORRECTO (corrector): `CORREGIDO` + 1-3 líneas de resumen
- ❌ INCORRECTO: `No hace falta nada ✅` o `He aplicado las mejoras` (tokens no exactos), reportar ventajas que el ganador **ya tiene** o defectos **ya resueltos** o de diseños **descartados** (solo importan las que faltan y los que persisten en el ganador), o devolver las mejoras como prosa/array en vez de una línea JSONL por mejora

---

## 10. Fase 6 — Criticar y corregir (críticos en paralelo, LIMIT 4 rondas)

**Común a ambos modos.** El verificador (Fase 7) comprueba que el diseño **cumple**; los **críticos** atacan que sea **bueno**, cada uno con **una sola lente** y cargando **solo su rasero** (tabla de lentes de la plantilla, §2.2).

- **Guard**: si `{lentes}` está vacío (§5 paso 3) → avísalo al usuario, **salta esta fase** y ve a la Fase 7.

Sobre `design/`, repite este bucle **LIMIT** 4 rondas (como mucho 3 correcciones), con contador `{k}` desde 1:

1. **CRITICAL — lanza un crítico por cada lente de `{lentes}`, todos en una única respuesta** con tantas invocaciones a `Agent` simultáneas como lentes, cada una con `model` al más capaz (§2.3). **MUST NOT** lanzarlos secuencialmente. **MUST NOT** usar `run_in_background`.
2. **Append** a `design/log_critica.txt` la respuesta **literal** de cada crítico (JSONL u `OK-SIN-CRITICAS`) bajo la cabecera `# Crítica — ronda {k} — lente {lente}`.
3. Si **todos** respondieron **exactamente** `OK-SIN-CRITICAS` → sal del bucle y ve a la Fase 7.
4. Si alguno respondió JSONL: **MUST** mostrarlas al usuario tal cual (bloque ` ```jsonl `, agrupadas por lente).
   - Si `{k}` = 4 **no se corrige más**: si alguna línea es `BLOCKING` → **STOP** (STOP condition) mostrando esas líneas; si no → avisa de que quedan críticas sin aplicar, refléjalo en el cierre (§14) y ve a la Fase 7. **MUST NOT** bloquear el diseño por críticas no `BLOCKING`.
   - Si `{k}` < 4: **lanza el subagente corrector** (uno solo) pasándole **juntas** las líneas JSONL de todos los críticos de la ronda, y añade su respuesta **literal** a `design/log_critica.txt` bajo `# Corrección — ronda {k}`. Luego §8.1.
5. Incrementa `{k}` y vuelve al paso 1.

Si la respuesta de un crítico no es ni `OK-SIN-CRITICAS` ni JSONL parseable → **reintenta ese crítico 1 vez**; si vuelve a fallar, trátalo como `OK-SIN-CRITICAS` en esa ronda y avísalo.

**Prompt de cada subagente crítico** (igual para todos salvo `{lente}`):

> Eres un **crítico de diseño** senior en Java y el framework Axelor. Miras el diseño con **una sola lente**: `{lente}`. **No** verificas que el diseño cumpla la especificación ni el contrato de la plantilla (eso es del verificador): criticas **que sea un buen diseño** según tu lente.
>
> - **Reglas para el diseño**: lee `{ruta de <plantilla-activa>/README.md}`: tu tarea como **crítico** y, en su **tabla de lentes**, la fila `{lente}` — qué **rasero** cargar (skills, ficheros, código real del proyecto) y qué buscar. Carga **solo** ese rasero y cárgalo **entero**. **MUST NOT** hacer el trabajo de las otras lentes ni ejecutar la validación de la plantilla.
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Diseño a criticar**: la carpeta `{iniciativa}/design`, incluido `decisiones.md`. Una decisión razonada allí **MUST NOT** re-litigarse por preferencia: solo si viola tu rasero, citando la regla.
> - **Rondas anteriores**: si existe `{iniciativa}/design/log_critica.txt`, léelo. **MUST NOT** volver a reportar una crítica ya resuelta ni una que el corrector descartó con motivo (bloque `=== DESCARTADAS ===`). Reporta lo que **persiste** y lo que la corrección anterior haya **empeorado**.
> - *(esta línea solo desde la ronda 2)* **MUST NOT** reportar críticas `MINOR`: a partir de aquí solo lo que de verdad cuesta.
> - **Decisiones del usuario** *(esta línea solo en modo Revisar/Modificar con cambios pedidos)*: `{líneas JSONL U-NNN}`. Son cambios que el usuario ha pedido: **MUST NOT** criticarlos ni proponer deshacerlos.
> - **CRITICAL — una crítica MUST NOT complicar el diseño.** Cada `correccion` dice qué **quitar, fundir, mover o sustituir**. Si el problema solo se resuelve **añadiendo** una pieza (clase, método, campo, regla, fichero), márcalo con `efecto` `AÑADE` y justifica en la `correccion` por qué ninguna pieza existente sirve. Una corrección que deja el diseño con más cosas que recordar que antes no es una crítica válida.
> - **Concreta**: cada crítica señala un fichero y una ubicación y cita en `origen` la regla exacta de tu rasero que se incumple. **MUST NOT** reportar críticas genéricas («podría ser más simple») ni gustos. **LIMIT**: máximo 8 críticas, las más graves primero.
> - **MUST NOT** modificar el diseño ni ningún otro fichero: solo **detectas y reportas**. **MUST NOT** usar `AskUserQuestion`: una duda se reporta como crítica.
>
> **Severidad**: `BLOCKING` si incumple una regla que tu rasero marca como obligatoria (`MUST`/`MUST NOT`/`CRITICAL`) o abre un fallo de seguridad; `IMPORTANT` si viola un principio de tu rasero con coste real de mantenimiento; `MINOR` para el resto.
>
> **Formato de salida (REQUIRED)**:
> - Si **no** tienes ninguna crítica, responde **exactamente** y solo: `OK-SIN-CRITICAS`.
> - Si tienes críticas, responde **únicamente** con líneas **JSONL**: **una crítica por línea**, sin texto antes ni después, sin envoltorio de array. Cada línea **MUST** ser un objeto JSON con **exactamente** estos campos, en este orden:
>   - `id` — formato `C-{lente}-NNN` (`C-{lente}-001`, `C-{lente}-002`, …): la lente evita colisiones entre críticos paralelos.
>   - `severidad` — uno de `BLOCKING` | `IMPORTANT` | `MINOR`.
>   - `fichero` — ruta del fichero del diseño afectado relativa a la iniciativa (p.ej. `design/design.md`), o `null` si es transversal.
>   - `ubicacion` — sección, tabla, clase/método o vista concreta; `null` si no aplica.
>   - `origen` — la regla exacta de tu rasero que se incumple (fichero y sección del skill o documento, o la pieza existente del proyecto que el diseño ignora o duplica).
>   - `problema` — qué está mal y **qué le costará al siguiente desarrollador**.
>   - `correccion` — qué quitar, fundir, mover o sustituir para resolverlo.
>   - `efecto` — uno de `QUITA` | `FUNDE` | `MUEVE` | `SUSTITUYE` | `AÑADE`.
> - Cada línea **MUST** ser JSON válido en una sola línea (escapa los saltos como `\n`). **MUST NOT** añadir comentarios ni texto fuera de las líneas JSONL.
>
> Ejemplo de salida con críticas (lente `mi-lente`):
>
> ```jsonl
> {"id":"C-mi-lente-001","severidad":"IMPORTANT","fichero":"design/design.md","ubicacion":"<clase o sección concreta>","origen":"<fichero-del-rasero> § <regla>","problema":"<la pieza> decide <X> y además <Y>: dos razones para cambiar; el siguiente caso parecido obliga a reabrirla.","correccion":"Mover <Y> a <pieza que ya existe en el diseño o en el proyecto>; <la pieza> se queda solo con <X>.","efecto":"MUEVE"}
> {"id":"C-mi-lente-002","severidad":"BLOCKING","fichero":"design/<fichero-que-declare-la-plantilla>","ubicacion":"<elemento concreto>","origen":"<skill>/<fichero> § <regla MUST>","problema":"El diseño <hace lo que la regla prohíbe>.","correccion":"Sustituir <lo que hay> por <lo que la regla prescribe>.","efecto":"SUSTITUYE"}
> ```

**Prompt del subagente corrector** (para aplicar las críticas):

> Eres un experto arquitecto y diseñador en Java y el framework Axelor, que tienes que **aplicar al diseño las críticas** de varios críticos especializados, **sin complicarlo**.
>
> - **Reglas para el diseño**: lee `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie.
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Diseño a corregir**: la carpeta `{iniciativa}/design` — corrige **en sitio** (`Edit`/`Write`), sin renombrar ni mover la carpeta, sin regenerar el diseño. Mantén la coherencia transversal que la plantilla exige: un cambio en una pieza arrastra todos los ficheros del diseño que la nombran.
> - **CRITICAL — confinamiento de escritura**: **MUST NOT** escribir, editar ni borrar ningún fichero fuera de `{iniciativa}/design/` (nada de `src/**`, configuración ni otros artefactos del proyecto). Una crítica que exija un cambio fuera de esa carpeta se **documenta dentro del diseño** para `/sdd-implementer`; **MUST NOT** aplicarlo tú.
> - **Críticas a aplicar** (JSONL, una por línea; vienen de críticos que han trabajado **en paralelo**, así que pueden solaparse o contradecirse): `{líneas JSONL literales de todos los críticos de la ronda}`.
> - **CRITICAL — corrige sin complicar.** Aplica cada `correccion` quitando, fundiendo, moviendo o sustituyendo piezas. **MUST NOT** añadir piezas nuevas (clases, métodos, campos, reglas, ficheros) salvo en las críticas con `efecto` `AÑADE`, y aun en esas comprueba antes que ninguna pieza existente sirve.
> - **Descartar una crítica** solo está permitido en dos casos: (a) **contradice a otra** de la misma ronda → aplica la que deja **menos cosas que recordar** y descarta la otra; (b) su corrección **contradice** la especificación, las guías o el contrato de la plantilla. **MUST NOT** descartar por esfuerzo ni por preferencia.
> - Si una corrección cambia una decisión registrada en `decisiones.md`, actualiza su sección `D<k>`. Tras editar, aplica la validación que prescriba la plantilla.
> - **Erratas de la spec**: si resolver un punto exige corregir una **errata pequeña** de la especificación, **MUST NOT** editar la spec: añade a `decisiones.md` una decisión `D<k>` con `**Cambio en la especificación:** PENDIENTE — …` (la aplica el motor) y corrige el diseño como si ya estuviera corregida. Añadir o quitar funcionalidad no es una errata.
> - Al terminar, responde **exactamente** `CORREGIDO` en la primera línea y debajo 1-3 líneas con lo aplicado. Si descartaste alguna crítica, añade al final una línea **exactamente** `=== DESCARTADAS ===` y debajo una línea `<id> — <motivo>` por cada una. **MUST NOT** pegar el diseño en la respuesta.

- ✅ CORRECTO (crítico sin críticas): `OK-SIN-CRITICAS`
- ✅ CORRECTO (crítico con críticas, una línea JSONL por crítica, sin texto alrededor): `{"id":"C-mi-lente-001","severidad":"IMPORTANT","fichero":"…","ubicacion":"…","origen":"…","problema":"…","correccion":"…","efecto":"FUNDE"}`
- ✅ CORRECTO (corrector): `CORREGIDO` + 1-3 líneas + (si procede) `=== DESCARTADAS ===` + `C-mi-lente-003 — contradice a C-otra-lente-001, que deja una pieza menos`
- ❌ INCORRECTO: `El diseño me parece bien` (token no exacto), `"id":"C-001"` (sin la lente: colisiona con los otros críticos), `origen` `null` o genérico (no cita la regla del rasero), una `correccion` que añade una clase con `efecto` `SUSTITUYE` (esconde que complica), o un crítico que reporta fallos de cobertura de la spec (es trabajo del verificador)

---

## 11. Fase 7 — Verificar y corregir (bucle, LIMIT 10)

Sobre `design/`, repite este bucle **LIMIT** 10 iteraciones, con contador `{k}` desde 1:

1. **Lanza el subagente verificador** (uno solo).
2. **Append** a `design/log_revision.txt` su respuesta **literal** (JSONL u `OK-CORRECTO`) bajo la cabecera `# Verificación — iteración {k}`.
3. Si respondió **exactamente** `OK-CORRECTO` → sal del bucle y ve a la Fase 8.
4. Si respondió cualquier otra cosa (JSONL de problemas): **MUST** mostrarlas al usuario tal cual (bloque ` ```jsonl `). Si `{k}` = 10, no lances el corrector: **STOP** con estas líneas (STOP condition); **MUST NOT** dar el diseño por bueno. Si no, **lanza el subagente corrector** pasándole esas mismas líneas para corregir en sitio sobre `design/`, y ejecuta §8.1.
5. Incrementa `{k}` y vuelve al paso 1.

**Prompt del subagente verificador**:

> Eres un experto arquitecto y diseñador en Java y el framework Axelor, que tienes que verificar si hay algún error en el diseño en base a una especificación, unas guías de diseño y unas reglas para el diseño.
>
> - **Reglas para el diseño**: lee `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie (incluida la validación que prescriban — **aplícala tal cual, ejecutando los comandos o scripts de validación que la plantilla indique**).
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Solo cumplimiento.** La calidad del diseño (olores, principios, simplicidad, reglas de los skills) ya la atacaron los críticos: **MUST NOT** reportar olores ni preferencias de diseño, solo lo que la validación de la plantilla, la especificación o las guías declaren fallo. En el inventario de ficheros de la plantilla ignora `decisiones.md` (contrato del motor), los logs `log_*.txt` (los escribe el motor) y `test-unit-desc.md` (lo escribe la Fase 8 después de esta verificación): ninguno lo declara la plantilla.
> - **Diseño a verificar**: la carpeta `{iniciativa}/design`.
> - **Erratas de la spec**: las decisiones de `decisiones.md` con `**Cambio en la especificación:** APLICADO` ya están en la spec y las `PENDIENTE` se aplicarán: verifica contra la spec corregida. Si el fallo es que **la propia spec** tiene una errata pequeña (se contradice, no es realizable, choca con el código real o tiene un dato equivocado), repórtalo con `origen` el identificador de la spec y en `correccion` «errata en la especificación: <qué debe decir>».
>
> **Formato de salida (REQUIRED)**:
> - Si **no** has encontrado nada que corregir, responde **exactamente** y solo: `OK-CORRECTO`.
> - Si has encontrado problemas, responde **únicamente** con líneas **JSONL** (JSON Lines): **un problema por línea**, sin texto antes ni después, sin envoltorio de array. Cada línea **MUST** ser un objeto JSON con **exactamente** estos campos, en este orden:
>   - `id` — identificador correlativo del problema, formato `P-NNN` (`P-001`, `P-002`, …).
>   - `severidad` — uno de `BLOCKING` | `IMPORTANT` | `MINOR`.
>   - `fichero` — ruta del fichero del diseño afectado relativa a la iniciativa (p.ej. `design/design.md`), o `null` si es transversal.
>   - `ubicacion` — sección, tabla, clase/método o línea concreta dentro de ese fichero; `null` si no aplica.
>   - `origen` — el identificador del spec/guía/regla que se incumple (p.ej. `<id-regla-del-spec>`, `<id-escenario-del-spec>` o el nombre de la regla de la plantilla), o `null`.
>   - `problema` — descripción clara y concreta del fallo/error/inconsistencia.
>   - `correccion` — qué hay que cambiar para resolverlo.
> - Cada línea **MUST** ser JSON válido en una sola línea (sin saltos de línea internos; escapa los que necesites como `\n`). **MUST NOT** añadir comentarios, numeración ni explicaciones fuera de las líneas JSONL.
>
> Ejemplo de salida con problemas:
>
> ```jsonl
> {"id":"P-001","severidad":"BLOCKING","fichero":"design/design.md","ubicacion":"<sección o tabla concreta>","origen":"<id-regla-del-spec>","problema":"La regla <id-regla-del-spec> del spec no está recogida en el diseño con la forma que exige la plantilla.","correccion":"Añadir <id-regla-del-spec> en <ubicacion> con lo que el contrato de la plantilla exija para ella."}
> {"id":"P-002","severidad":"IMPORTANT","fichero":"design/<fichero-que-declare-la-plantilla>","ubicacion":"<elemento concreto>","origen":"<id-escenario-del-spec>","problema":"El escenario <id-escenario-del-spec> del spec no tiene ningún elemento del diseño que lo materialice.","correccion":"Crear <el elemento que la plantilla prescriba> que cubra <id-escenario-del-spec> con su trazabilidad."}
> ```

**Prompt del subagente corrector**:

> Eres un experto arquitecto y diseñador en Java y el framework Axelor, que tienes que corregir los errores en el diseño en base a una especificación, unas guías de diseño y unas reglas para el diseño.
>
> - **Reglas para el diseño**: lee `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie.
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Diseño a corregir**: la carpeta `{iniciativa}/design` — corrige **en sitio** (`Edit`/`Write` sobre sus ficheros), sin renombrar ni mover la carpeta.
> - **CRITICAL — confinamiento de escritura**: **MUST NOT** escribir, editar ni borrar ningún fichero fuera de `{iniciativa}/design/` (nada de `src/**`, configuración ni otros artefactos del proyecto). Una corrección que exija un cambio fuera de esa carpeta se **documenta dentro del diseño** para `/sdd-implementer`; **MUST NOT** aplicarlo tú.
> - **Problemas a corregir** (los reportó el verificador, en formato JSONL, un problema por línea): `{líneas JSONL literales del verificador}`. Resuelve cada línea (`id`/`severidad`/`fichero`/`ubicacion`/`origen`/`problema`/`correccion`); aplica la `correccion` en el `fichero`/`ubicacion` indicados. **MUST NOT** resolver un problema añadiendo piezas nuevas (clases, métodos, campos, reglas) si se resuelve modificando las que ya hay: la Fase 6 ya no vuelve a pasar sobre lo que añadas. Si una corrección cambia una decisión registrada en `decisiones.md`, actualiza su sección `D<k>`.
> - **Erratas de la spec**: si resolver un punto exige corregir una **errata pequeña** de la especificación, **MUST NOT** editar la spec: añade a `decisiones.md` una decisión `D<k>` con `**Cambio en la especificación:** PENDIENTE — …` (la aplica el motor) y corrige el diseño como si ya estuviera corregida. Añadir o quitar funcionalidad no es una errata.
> - Al terminar, responde **exactamente** `CORREGIDO` en la primera línea y debajo 1-3 líneas con los problemas corregidos. **MUST NOT** pegar el diseño en la respuesta.

- ✅ CORRECTO (verificador sin problemas): `OK-CORRECTO`
- ✅ CORRECTO (verificador con problemas, una línea JSONL por problema, sin texto alrededor): `{"id":"P-001","severidad":"BLOCKING","fichero":"design/design.md","ubicacion":"…","origen":"<id-regla-del-spec>","problema":"…","correccion":"…"}`
- ✅ CORRECTO (corrector): `CORREGIDO` + 1-3 líneas de resumen
- ❌ INCORRECTO: `Todo correcto ✅` o `Ya está arreglado` (tokens no exactos; el skill compara por literal), o devolver los problemas como prosa/array JSON en vez de una línea JSONL por problema

---

## 12. Fase 8 — Tests unitarios (describirlos)

**Común a ambos modos.** Tras `OK-CORRECTO`, un subagente **test-unitarios** escribe `design/test-unit-desc.md` con lo que el **contrato de tests unitarios** de la plantilla declare para este artefacto. **Solo descripción, sin código**; qué cubrir y qué se hace después con el fichero lo declara la plantilla.

1. **Lanza el subagente test-unitarios** (uno solo). Ante una `test-unit-desc.md` previa, la **regenera** para reflejar el diseño actual.
2. Si responde **exactamente** `ESCRITO: test-unit-desc.md` → Fase 9.
3. Si no devuelve el token o no produce el fichero → **reintenta 1 vez**. Si vuelve a fallar, avísalo al usuario (**MUST NOT** bloquear el flujo) y:
   - si `test-unit-desc.md` **existe** (solo faltó el token) → Fase 9;
   - si **no existe** → **salta la Fase 9** y ve a la Fase 10, reflejándolo en el cierre (§14).

**Prompt del subagente test-unitarios**:

> Eres un experto en **tests unitarios** del stack del proyecto. Tu tarea es **describir** —no implementar— los tests unitarios que el contrato de la plantilla declare para un diseño, con el alcance, la forma y la trazabilidad que ese contrato fije.
>
> - **Reglas para el diseño y para los tests unitarios**: lee `{ruta de <plantilla-activa>/README.md}` y **los ficheros que referencie** —en particular el contrato de los **tests unitarios**—. Define el alcance de los tests, la plantilla exacta de `test-unit-desc.md`, la trazabilidad y el checklist. Síguelo al pie de la letra.
> - **Especificación**: lee `{ruta de specification.md}` y todos los ficheros que enlace (para los mensajes/semántica exactos de cada regla).
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Diseño**: lee la carpeta `{iniciativa}/design` —sobre todo `design.md`— como **fuente de verdad** de lo que hay que cubrir. **CRITICAL**: en esta fase **todavía no existe el código** que el diseño planifica (lo creará `/sdd-implementer`); toma **del diseño** todo lo que describas, no del árbol de fuentes. Para lo que el diseño **modifica** (ya existente) o las piezas de las que dependa, puedes explorar el código real.
> - **Salida**: escribe `{iniciativa}/design/test-unit-desc.md` **según la plantilla exacta del contrato**. **MUST NOT** escribir código de tests (ni `@Test`, ni imports, ni cuerpos): solo la descripción, con los apartados, los campos y la trazabilidad que el contrato declare.
> - **CRITICAL — confinamiento de escritura**: **MUST NOT** escribir, editar ni borrar ningún fichero fuera de `{iniciativa}/design/` (nada de `src/**` ni tests reales: explorar el código es solo lectura). Describes; implementa `/sdd-implementer`.
> - **MUST NOT** usar `AskUserQuestion`. Ante una ambigüedad, decide lo más razonable y documéntalo en `test-unit-desc.md`.
> - Aplica el **checklist** del contrato antes de terminar (**LIMIT**: 3 iteraciones de autocorrección).
> - Al terminar, responde **exactamente** `ESCRITO: test-unit-desc.md` y, opcionalmente, 1-2 líneas de notas (cobertura). **MUST NOT** pegar el contenido de `test-unit-desc.md` en la respuesta.

- ✅ CORRECTO: `ESCRITO: test-unit-desc.md`
- ❌ INCORRECTO: `He creado los tests` (token no parseable), pegar `test-unit-desc.md` en la respuesta (ya está en disco), o incluir código de tests en `test-unit-desc.md` (la fase solo describe)

---

## 13. Fase 9 — Verificar y corregir los tests unitarios (bucle, LIMIT 10)

**Común a ambos modos.** Comprueba en bucle que `test-unit-desc.md` es **coherente con el diseño**:

- Solo si `test-unit-desc.md` existe; si no se generó, esta fase se salta (§12 paso 3).
- Aplica las **comprobaciones de coherencia** que declare la plantilla activa; el motor **MUST NOT** enumerarlas aquí.

Sobre `design/`, repite este bucle **LIMIT** 10 iteraciones, con contador `{k}` desde 1:

1. **Lanza el subagente verificador-test-unitarios** (uno solo).
2. **Append** a `design/log_revision_unit-test.txt` su respuesta **literal** (JSONL u `OK-CORRECTO`) bajo la cabecera `# Verificación tests unitarios — iteración {k}`.
3. Si respondió **exactamente** `OK-CORRECTO` → sal del bucle y ve a la Fase 10.
4. Si respondió cualquier otra cosa (JSONL de problemas): **MUST** mostrarlas al usuario tal cual (bloque ` ```jsonl `). Si `{k}` = 10, no lances el corrector: **STOP** con estas líneas (STOP condition); **MUST NOT** dar `test-unit-desc.md` por bueno. Si no, **lanza el subagente corrector-test-unitarios** pasándole esas mismas líneas para corregir en sitio `design/test-unit-desc.md`.
5. Incrementa `{k}` y vuelve al paso 1.

**Prompt del subagente verificador-test-unitarios**:

> Eres un experto en **tests unitarios** del stack del proyecto, que tienes que verificar si la **descripción de los tests unitarios** ya escrita es **coherente con el diseño**. **MUST NOT** regenerar ni completar los tests: solo **detectas y reportas** incoherencias.
>
> - **Reglas para el diseño y para los tests unitarios**: lee `{ruta de <plantilla-activa>/README.md}` y **los ficheros que referencie** —en particular el contrato de los **tests unitarios** y, dentro de él, sus **comprobaciones de coherencia con el diseño**—. Aplícalas tal cual.
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Diseño**: lee la carpeta `{iniciativa}/design` —sobre todo `design.md`— como **fuente de verdad** frente a la que se comprueba la coherencia. Para lo que el diseño **modifica** (ya existente) puedes explorar el código real.
> - **Fichero a verificar**: `{iniciativa}/design/test-unit-desc.md`.
>
> **Formato de salida (REQUIRED)**:
> - Si **no** has encontrado nada incoherente, responde **exactamente** y solo: `OK-CORRECTO`.
> - Si has encontrado problemas, responde **únicamente** con líneas **JSONL** (JSON Lines): **un problema por línea**, sin texto antes ni después, sin envoltorio de array. Cada línea **MUST** ser un objeto JSON con **exactamente** estos campos, en este orden:
>   - `id` — identificador correlativo, formato `P-NNN` (`P-001`, `P-002`, …).
>   - `severidad` — uno de `BLOCKING` | `IMPORTANT` | `MINOR`.
>   - `fichero` — siempre `design/test-unit-desc.md`, o `null` si es transversal.
>   - `ubicacion` — la clase/método/test concreto dentro del fichero; `null` si no aplica.
>   - `origen` — la clase/método/regla del diseño que se incumple (p.ej. `Clase <clase-del-diseño>`, `método <método-del-diseño>`, `<id-regla-del-spec>`), o `null`.
>   - `problema` — descripción clara de la incoherencia (p.ej. clase/método inexistente en el diseño, regla inexistente, cobertura que no cuadra).
>   - `correccion` — qué hay que cambiar en `test-unit-desc.md` para resolverlo.
> - Cada línea **MUST** ser JSON válido en una sola línea (escapa los saltos como `\n`). **MUST NOT** añadir comentarios ni texto fuera de las líneas JSONL.
>
> Ejemplo de salida con problemas:
>
> ```jsonl
> {"id":"P-001","severidad":"BLOCKING","fichero":"design/test-unit-desc.md","ubicacion":"Clase <clase-del-diseño>","origen":"Clase <clase-del-diseño>","problema":"Se describen tests para <clase-del-diseño>, que no existe en el diseño (design.md no la define).","correccion":"Eliminar la sección de <clase-del-diseño> o sustituirla por la clase real del diseño que cubre esa responsabilidad."}
> {"id":"P-002","severidad":"IMPORTANT","fichero":"design/test-unit-desc.md","ubicacion":"<clase-del-diseño>, test <test-descrito>","origen":"método <método-del-diseño>","problema":"El test <test-descrito> ejerce <método-del-diseño>, que el diseño no define para <clase-del-diseño>.","correccion":"Reasignar <test-descrito> al método que sí define el diseño o eliminarlo si la regla no aplica ahí."}
> ```

**Prompt del subagente corrector-test-unitarios**:

> Eres un experto en **tests unitarios** del stack del proyecto, que tienes que corregir las incoherencias detectadas en la **descripción de los tests unitarios**.
>
> - **Reglas para el diseño y para los tests unitarios**: lee `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie (el contrato de los tests unitarios).
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Diseño**: la carpeta `{iniciativa}/design` —sobre todo `design.md`— es la **fuente de verdad**; **MUST NOT** modificar el diseño para que cuadre con los tests: corrige los tests para que cuadren con el diseño.
> - **Fichero a corregir**: `{iniciativa}/design/test-unit-desc.md` — corrige **en sitio** (`Edit`/`Write`), respetando la plantilla del contrato; no toques otros ficheros del diseño.
> - **CRITICAL — confinamiento de escritura**: **MUST NOT** escribir, editar ni borrar ningún fichero fuera de `{iniciativa}/design/` (nada de `src/**` ni tests reales: explorar el código es solo lectura).
> - **Problemas a corregir** (los reportó el verificador-test-unitarios, en formato JSONL, un problema por línea): `{líneas JSONL literales del verificador}`. Aplica cada `correccion` en la `ubicacion` indicada.
> - Al terminar, responde **exactamente** `CORREGIDO` en la primera línea y debajo 1-3 líneas con las incoherencias corregidas. **MUST NOT** pegar `test-unit-desc.md` en la respuesta.

- ✅ CORRECTO (verificador-test-unitarios sin problemas): `OK-CORRECTO`
- ✅ CORRECTO (verificador-test-unitarios con problemas, una línea JSONL por problema, sin texto alrededor): `{"id":"P-001","severidad":"BLOCKING","fichero":"design/test-unit-desc.md","ubicacion":"…","origen":"…","problema":"…","correccion":"…"}`
- ✅ CORRECTO (corrector-test-unitarios): `CORREGIDO` + 1-3 líneas de resumen
- ❌ INCORRECTO: `Todo correcto ✅` o `Corregido todo 👍` (tokens no exactos; el skill compara por literal), o devolver los problemas como prosa/array JSON en vez de una línea JSONL por problema

---

## 14. Fase 10 — Mensaje de cierre al usuario

```
Diseño guardado en {iniciativa}/design/

  - design.md
  - {resto de ficheros y carpetas según la estructura que define la plantilla}
  - test-unit-desc.md (lo que la plantilla activa declare para los tests unitarios)

Crítica del diseño: {OK-SIN-CRITICAS tras {R} ronda(s) | quedan {M} crítica(s) IMPORTANT sin aplicar, ver design/log_critica.txt | no ejecutada: la plantilla no declara lentes}.
Verificación del diseño: OK-CORRECTO (tras {N} iteración(es) de verificar/corregir).
Erratas de la especificación: {ninguna | {E} corregida(s) en la spec, ver las decisiones con «Cambio en la especificación: APLICADO» de design/decisiones.md}.
Tests unitarios: descritos en design/test-unit-desc.md (coherencia con el diseño: OK-CORRECTO).

Si quieres iterar sobre este diseño, puedes:
  1. Editar (o crear) {iniciativa}/design-guidelines.md con guías
     adicionales. Debe empezar con:
       ---
       type: design-guidelines
       ---
  2. Re-ejecutar:
     /sdd-designer {iniciativa}/specification.md
     (preguntará Regenerar o Revisar/Modificar; pasa los cambios puntuales
      como texto tras la ruta).

Para implementar este diseño tal cual ejecuta:
  /sdd-implementer {iniciativa}/design/design.md
```

- Ajusta la lista de ficheros a la estructura real que define la plantilla.
- Si `test-unit-desc.md` no se generó (§12 paso 3), quítalo de la lista y sustituye la línea `Tests unitarios: …` por `Tests unitarios: test-unit-desc.md NO se generó (el subagente test-unitarios falló tras 1 reintento); re-ejecuta en modo Revisar/Modificar para describirlos.`
- **MUST NOT** lanzar `/sdd-implementer` tú mismo: el usuario decide cuándo.

---

## 15. Modo Revisar/Modificar (`design/design.md` existente)

Ruta alternativa desde §4.4 cuando el usuario elige «Revisar / modificar». **No regenera** (ni diseñadores, ni torneo, ni enriquecedor): aplica los cambios puntuales del usuario, pasa las Fases 6 y 7, y regenera **y verifica** los tests unitarios, **preservando las ediciones manuales**.

1. Ejecuta la **Fase 1 (§5)**.
2. Lee `design.md`. Sin `type: design` → **ERROR** y detente. Si le falta `template:`, añade `template: {template}` (§2.2; §1.2 lo exige y `/sdd-implementer` lo necesita). Si lo declara y **no coincide** con `{template}` → **ERROR** y detente (STOP condition): se hizo con otra plantilla y **MUST NOT** mezclarse.
3. **Aplica los cambios pedidos** (si el usuario pasó texto de cambios): envuelve cada cambio en una línea JSONL con los campos del verificador (§11) — `id` correlativo `U-NNN`, `severidad` `IMPORTANT`, `fichero`/`ubicacion` los que indique el usuario o `null`, `origen` `usuario`, `problema` y `correccion` con su texto — y lanza el **corrector** de §11 con esas líneas como «problemas a corregir» sobre `design/`; luego §8.1. Sin cambios pedidos, salta este paso.
   - ✅ CORRECTO: `{"id":"U-001","severidad":"IMPORTANT","fichero":null,"ubicacion":null,"origen":"usuario","problema":"<texto del cambio pedido por el usuario>","correccion":"<texto del cambio pedido por el usuario>"}`
   - ❌ INCORRECTO: pasar al corrector el texto libre del usuario tal cual (no cumple el formato JSONL que su prompt espera)
   - **REQUIRED**: adapta el prompt del corrector de §11: sustituye «(los reportó el verificador, …)» por «(cambios pedidos por el usuario, `origen` `usuario`)», y la regla de no añadir piezas nuevas **MUST NOT** aplicarse a lo que el cambio pide explícitamente.
4. **Fase 6 (§10)**, **LIMIT** 4 rondas. Si en el paso 3 hubo cambios, pasa a cada crítico sus líneas `U-NNN` como **decisiones del usuario**: **MUST NOT** criticarlas.
5. **Fase 7 (§11)**, **LIMIT** 10, hasta `OK-CORRECTO`.
6. **Fase 8 (§12)**: (re)generar `design/test-unit-desc.md` reflejando el diseño modificado.
7. **Fase 9 (§13)**, **LIMIT** 10, hasta `OK-CORRECTO`.
8. **Cierra** con un mensaje análogo al de §14, indicando los cambios aplicados y el resultado de la crítica y la verificación. Si nada hubo que tocar (críticos `OK-SIN-CRITICAS` y verificador `OK-CORRECTO` a la primera): `El diseño ya estaba conforme; solo se ha regenerado test-unit-desc.md.`

**MUST NOT** reconstruir el diseño desde la spec en este modo. Si el verificador detecta que falta una pieza estructural completa, repórtalo en el cierre; **MUST NOT** regenerar el diseño entero.

---

## Quick Guidelines

- **CRITICAL — agnosticismo** (§2.2): este SKILL es un motor de flujo; lo específico lo define `<plantilla-activa>/README.md`. **MUST NOT** nombrar aquí ficheros, identificadores, taxonomías ni validaciones del diseño; contratos fijos: `specification.md`, `design-guidelines.md`, `design.md`, `decisiones.md`, `test-unit-desc.md` (§1.2).
- **Dos modos** (§4.4): sin `design/design.md` → Generar (Fases 1-10); con él → preguntar Regenerar vs Revisar/Modificar (§15).
- **Calidad, no solo cumplimiento** (§2.5): `decisiones.md` antes del diseño; el juez elige por la prueba del segundo desarrollador entre los que cumplen; el enriquecedor no hereda complejidad; críticos = calidad, verificador = cumplimiento; corregir **MUST NOT** complicar.
- **Diseñar y elegir** (§6-§7): **CRITICAL** exactamente 5 diseñadores en **una única respuesta**, `model` al más capaz, sin `AskUserQuestion` ni `run_in_background`; sin `decisiones.md` se descarta. Torneo de dos en dos, secuencial; mostrar y acumular en `log_best.txt` cada comparación.
- **Seleccionar y enriquecer** (§8-§9, solo Generar): ganador a `design/`, mover `log_best.txt`, borrar el resto; enriquecedor → corrector.
- **Criticar/corregir** (§10): un crítico por lente del README, todos en **una única respuesta**, `model` al más capaz; **LIMIT** 4 rondas, **STOP** solo si queda un `BLOCKING`; todo a `log_critica.txt`.
- **Verificar/corregir y tests unitarios** (§11-§13): verificador → corrector hasta `OK-CORRECTO` (**LIMIT** 10, luego **STOP**); las validaciones de la plantilla las ejecuta el verificador, nunca el motor; luego `test-unit-desc.md` solo descripción, con su bucle (**LIMIT** 10).
- **CRITICAL — confinamiento de escritura** (§2.4): nadie escribe fuera de la carpeta de la iniciativa; todo cambio al árbol real se documenta para `/sdd-implementer`.
- **Erratas de la spec** (§2.6, §8.1): `PENDIENTE` en `decisiones.md` → el editor-especificación la aplica; **STOP** solo ante `RECHAZADO:`.
- **Contrato de tokens** (§2.3): literal exacto — `ESCRITO: design_<n>`, `GANADOR: design_<n>`, `OK-SIN-MEJORAS`, `OK-SIN-CRITICAS`, `OK-CORRECTO`, `ESCRITO: test-unit-desc.md`, `APLICADO: <n>`/`RECHAZADO:`, `CORREGIDO`; los subagentes **MUST NOT** pegar el diseño. **MUST NOT** lanzar `/sdd-implementer` tú mismo (§14).

---

## Apéndice A — Override de rutas (para testing y versatilidad)

- `--template-dir=<ruta>` — carpeta de plantillas alternativa a la del frontmatter `template:`; **obligatorio** con `template: external`. Prioridad, mezcla prohibida, `README.md` obligatorio para los 9 roles y con tabla de lentes: §2.2.
- `--in=<ruta>` — `specification.md` explícito. **Desactiva la elección de iniciativa** (§4.2). La carpeta de la iniciativa es la que lo contiene.
- `--out=<ruta>` — **carpeta** del diseño final (sustituye a `{iniciativa}/design/` en las Fases 4-9). Los borradores `design_<n>/` se crean junto a `specification.md`; el ganador se mueve a `--out=`.
- `--root=<ruta>` — raíz alternativa a `.sdd/drafts/`; las rutas relativas se resuelven contra ella.

En uso normal no se especifican.
