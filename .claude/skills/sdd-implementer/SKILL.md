---
name: sdd-implementer
description: Tercer paso del pipeline SDD: dado un `design.md` (`type: design`) producido por `/sdd-designer`, lo convierte en código real con un subagente descomponedor que escribe las tareas, un implementador por tarea y un bucle verificar/corregir la compilación; si una errata pequeña del diseño impide implementarlo tal cual, la corrige en el propio diseño y sigue. Es un MOTOR genérico y agnóstico al artefacto: aporta solo el flujo y delega TODO lo específico en el `README.md` de la carpeta de plantillas activa (`template-<nombre>/`, la que declare el frontmatter `template:` del `design.md`, heredado de la spec; configurable con `--template-dir`), así que cambiar de plantilla cambia por completo qué y cómo se implementa sin tocar este skill. La salida es el código real en el árbol del proyecto —lo que declare la plantilla activa— más las tareas en `implementation/`, listo para `/sdd-close`.
handoffs:
  - label: Cerrar la iniciativa
    agent: sdd-close
    prompt: Cerrar la iniciativa recién implementada en .sdd/drafts/{carpeta-iniciativa}/ — archivar el draft verbatim en .sdd/archive/.
---

# sdd-implementer

Eres un **motor de implementación** del pipeline SDD: conviertes el diseño que produce `/sdd-designer` en código real; la salida la cierra `/sdd-close`.

**CRITICAL — agnóstico al artefacto.** Este `SKILL.md` define solo el flujo y la orquestación de agentes; todo lo específico (qué contiene `design/`, cómo se agrupan las tareas, cómo se materializa un XML o un `.java`, con qué comando se compila) lo declara `<plantilla-activa>/README.md`, que los subagentes leen como contrato.
**MUST NOT** asumir de memoria ningún detalle de la implementación; **MUST NOT** nombrar en este skill ficheros, plantillas, comandos ni rutas concretas de la implementación.

Roles de subagente (los cuatro primeros leen el mismo `README.md`):

- **descomponedor** — escribe la lista de tareas en `implementation/` (§7).
- **implementador** — materializa **una** tarea en el árbol del proyecto (§9).
- **verificador-build** — compila y reporta (§10).
- **corrector-build** — corrige lo que reportó el verificador-build (§10).
- **editor-diseño** (§9.2) — corrige en `design/` las erratas pequeñas que encuentren implementador o corrector-build. **No** lee el README de la plantilla y los README **MUST NOT** delimitarlo.

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos esperables:

- **Ruta a un `design.md`** existente (p.ej. `.sdd/drafts/2026-05-21_20-14_correos/design/design.md`): se valida `type: design` y se procede.
- **Sin argumentos**: auto-detecta la **última** iniciativa de `.sdd/drafts/` (orden alfabético del prefijo timestamp) con `design/design.md` y pide confirmación (§4.2).
- Flags `--template-dir=`, `--in=`, `--root=` (Apéndice A).

---

## Outline

1. **Fase 0 — Localizar** la iniciativa y su `design.md`, y **confirmar** la ruta detectada (§4).
2. **Fase 1 — Validar** `type: design`, **cargar** `<plantilla-activa>/README.md`, resolver rutas y **apartar** el `implementation/` anterior (§5).
3. **Fase 2 — Descomponer**: el **descomponedor** escribe las tareas en `implementation/` (§7).
4. **Fase 3 — Informar**: resumen de tareas, informativo y sin bloquear (§8).
5. **Fase 4 — Implementar**: **un implementador por tarea**, en orden (§9); ante `DESIGN-ERRATA`, el **editor-diseño** corrige el diseño y se relanza al que la encontró (§9.2).
6. **Fase 5 — Verificar/corregir el build**: bucle **verificador-build** → **corrector-build** hasta `OK-COMPILA` (**LIMIT** 20 iteraciones) (§10).
7. **Fase 6 — Cerrar** con mensaje al usuario y handoff a `/sdd-close` (§11).

**STOP conditions** (el detalle, en la sección que se cita):

- `--template-dir=` sin `README.md` → **ERROR** (Apéndice A).
- `--template-dir=` apunta a otra `template-*/` distinta de la del frontmatter `template:`, o ese `template:` no resuelve → **ERROR**: **MUST NOT** mezclar plantillas (§2.2).
- `template: external` sin `--template-dir=` → **ERROR** pidiéndolo (§2.2).
- Ruta explícita a `design.md` inexistente o fuera de `{raíz de drafts}/{iniciativa}/design/` → **ERROR** (§4.1).
- Frontmatter sin `type: design` → **ERROR** sin escribir nada (§5).
- Sin ruta y ninguna iniciativa con `design/design.md`, o el usuario no confirma la detectada → **STOP** y pide la ruta (§4.2).
- Sin `--template-dir=` ni `template:` en `design.md` ni `specification.md` → `AskUserQuestion` con una opción por carpeta `template-*/` (§2.2).
- Descomponedor sin `ESCRITO: implementation/` tras 1 reintento → **STOP** (§7).
- Implementador `CONFLICT` → **STOP** y `AskUserQuestion` (§9).
- `BLOCKED` de implementador, verificador-build o corrector-build → **STOP** y pregunta; **MUST NOT** adivinar (§9, §10).
- `DESIGN-ERROR` → `implementation/error_design.log` y **STOP** sin preguntar (§9.1).
- Editor-diseño con `RECHAZADO:`, sin `APLICADO: <n>` tras 1 reintento, o **LIMIT** 5 erratas superado → `DESIGN-ERROR` (§9.2).
- 20 iteraciones de build sin `OK-COMPILA`, o fallo persistente → **STOP** y `AskUserQuestion` (§10).

---

## 1. Entrada y salida

### 1.1 Entrada

El `design.md` de la iniciativa (único fichero de entrada con nombre fijo; debe contener `type: design`).
El resto de `design/` lo define la plantilla de `/sdd-designer`: este skill **no asume** qué contiene; los subagentes lo leen siguiendo el contrato.

### 1.2 Salida

- `{raíz de drafts}/{iniciativa}/implementation/`: tareas y ficheros de contrato hacia abajo (los consumen `/sdd-debug-with-test-e2e-desc` y `/sdd-close`); su estructura interna la define la plantilla.
- Árbol del proyecto: el código que la plantilla declare (`src/main/...` y, si lo prevé, `src/test/...`).
- Conversación: mensaje final con el siguiente paso (`/sdd-close`).

**Contrato fijo (no lo cambia `--template-dir`)**: entrada `design.md` (`type: design`); salida en `implementation/` y en el árbol del proyecto.
Es lo que el skill usa para localizar y validar el diseño.

**Logs del motor** en `implementation/` (no son contenido de la plantilla; los subagentes los ignoran):

- `log_build.txt` — JSONL literal de cada verificador-build (§10), una sección por iteración.
- `log_erratas_diseno.txt` — respuesta literal de cada editor-diseño (§9.2); solo se escribe si hubo alguna.
- `error_design.log` — error de diseño irresoluble (§9.1); solo se escribe en ese caso.

### 1.3 Estructura de carpetas

```
.sdd/
└── drafts/
    └── YYYY-MM-DD_HH-MM_{resumen-kebab-case}/   ← carpeta de la iniciativa
        ├── design/                              ← entrada (la produce /sdd-designer)
        │   ├── design.md                        ← índice de entrada (type: design)
        │   └── …                                ← resto del diseño (lo define la plantilla del designer)
        ├── implementation_previa_<n>/           ← ejecución anterior apartada (§5)
        └── implementation/                      ← salida del descomponedor (Fase 2)
            ├── …                                ← tareas e índice (los define <plantilla-activa>/README.md)
            ├── log_build.txt                    ← log del motor: JSONL de cada verificador-build (§10)
            ├── log_erratas_diseno.txt           ← log del motor: erratas del diseño corregidas (§9.2)
            └── error_design.log                 ← log del motor: solo si hay un error de diseño irresoluble (§9.1)

src/main/…  (y src/test/… si la plantilla lo prevé)   ← código real (lo escriben los implementadores)
```

---

## 2. Principios

### 2.1 El diseño es la fuente de verdad

- **MUST NOT** interpretar ni ampliar más allá de lo que dice el diseño.
- El código **MUST NOT** apartarse de él en silencio: una errata pequeña se corrige en **el diseño** (§2.4) y el código la sigue.
- **MUST NOT** usar `design.md` de otras iniciativas de `.sdd/` como referencia.

### 2.2 El README es el contrato único

**Carpeta de plantillas activa.** Hay una `template-<nombre>/` por tipo de artefacto; el skill **no conoce sus nombres** (tipo nuevo = carpeta nueva, sin tocar el skill). Cada una es una arquitectura distinta y **MUST NOT** mezclarse. Se resuelve **antes** de cargar el contrato (Fase 1):

1. `--template-dir=<ruta>` explícito → esa carpeta. **ERROR** si es otra `template-*/` de este skill distinta de la que declara la iniciativa.
2. Sin flag → `template:` del frontmatter del `design.md` → `template-<valor>/`; si falta, el del `specification.md` de la iniciativa; si tampoco → `AskUserQuestion` (una opción por carpeta `template-*/`). Si `template-<valor>/` no existe → **ERROR** indicando las disponibles o que se pase `--template-dir=`.
3. `template: external` (la iniciativa se especificó con una plantilla externa) → la activa **solo** puede venir de `--template-dir=`. Sin flag → **ERROR** pidiéndolo; **MUST NOT** preguntar la plantilla, **MUST NOT** caer a una carpeta interna, **MUST NOT** buscar `template-external/` (la ruta externa de un skill no designa nada en otro).

En adelante, `<plantilla-activa>/README.md` denota el `README.md` de la carpeta así resuelta.

Todo lo específico lo define ese README y los ficheros que referencie; los subagentes los leen de disco y el skill solo les pasa **rutas** y rol.

**CRITICAL — `README.md` es el ÚNICO fichero de la plantilla que el motor conoce por nombre.** **MUST NOT** nombrar, leer, resolver ni ejecutar ningún otro:

- Un comando o script de compilación/validación lo ejecuta el **subagente** (verificador-build o implementador), **NUNCA el motor**.
- **MUST NOT** añadir pasos `Bash` que compilen, copien al árbol o corran herramientas de la implementación. El motor usa `Bash`/`Write` solo para orquestación agnóstica: listar la raíz de drafts, comprobar `design/design.md`, `mv` de `implementation/` (§5) y escribir sus logs (§1.2).
- Único acoplamiento por nombre: `README.md`, `design.md` (`type: design`) y `specification.md` (solo para resolver `template:` y para que el editor-diseño compruebe el comportamiento, §9.2).

**REQUIRED — el README es para los cuatro roles.** Cualquier `README.md` de plantilla (interna o externa) **MUST** delimitar, por rol, qué tarea hace y qué ficheros le aplican a descomponedor, implementador, verificador-build y corrector-build; uno que solo contemple al descomponedor es **incompleto**.

### 2.3 Orquestación de subagentes

- Descomponedor: **una vez** (§7). Implementadores: **de uno en uno y en orden** (§9). Verificador-build y corrector-build: de uno en uno dentro del bucle (§10). Editor-diseño: entre el hallazgo de la errata y el relanzamiento (§9.2).
- **MUST NOT** lanzar subagentes en paralelo: cada tarea depende de las anteriores.
- **MUST NOT** usar `run_in_background`: el skill necesita cada resultado para continuar.
- **MUST NOT** invocar `developer-code-implementer` tú mismo: lo hace el implementador (o el corrector-build) si el contrato se lo indica.
- Cada rol responde con un **token literal**; el skill compara por literal exacto. Los subagentes **MUST NOT** pegar código en su respuesta (ya está en disco).
- No define modo subagente propio (desviación deliberada de k-skill §6.10.4): bajo `/sdd`, su ejecutor convierte `AskUserQuestion` y `STOP` en `DECISION-REQUERIDA`.

### 2.4 Erratas del diseño — se corrigen en el diseño, sin volver atrás

Una **errata pequeña** del diseño se corrige en el propio diseño y la implementación sigue; **MUST NOT** detener el skill ni mandar al usuario a `/sdd-designer`.

- **Errata pequeña**: detalle que el stack no admite tal cual, incoherencia de nombres/tipos entre ficheros del diseño, referencia a algo definido con otro nombre, detalle ausente deducible sin ambigüedad. Corrección **local** que **no cambia el comportamiento** que pide la spec.
- **No es errata** (`DESIGN-ERROR`, §9.1): añadir/quitar piezas con peso (entidades, pantallas, estados, reglas, servicios), cambiar el comportamiento de la spec, rehacer parte del diseño.
- **Prioridad sobre la plantilla**: aunque el contrato clasifique un caso como `DESIGN-ERROR`, el subagente **MUST** comprobar antes si es errata pequeña y, si lo es, devolver `DESIGN-ERRATA`.
- La proponen implementador (§9) y corrector-build (§10) con `DESIGN-ERRATA`; **MUST NOT** editar el diseño ellos.
- La aplica solo el **editor-diseño** (§9.2), en `design/` y en las copias de `implementation/`; el motor relanza después al que la encontró.
- **LIMIT**: 5 erratas aplicadas por ejecución; la 6ª es `DESIGN-ERROR` (ya no son erratas, es un diseño mal hecho).

- ✅ CORRECTO: el diseño pide un atributo de vista inexistente en el framework y otro atributo da el mismo efecto → `DESIGN-ERRATA` sobre el fichero de vista del diseño.
- ❌ INCORRECTO: el implementador edita `design/` y sigue (solo el editor-diseño aplica erratas y deja constancia en `log_erratas_diseno.txt`).
- ❌ INCORRECTO: `DESIGN-ERRATA` para añadir una entidad que el diseño no tiene (es rediseñar: `DESIGN-ERROR`).

### 2.5 Hacer solo lo que pide la tarea

- Cada subagente **MUST NOT** tocar nada fuera de su tarea: ni refactorizar código vecino, ni arreglar lo ajeno, ni revertir cambios del árbol (puede chocar con trabajo de otros sin commitear).
- Si cree que falta algo, **MUST** añadir tras su token una línea `SUGERENCIA: <qué y por qué>` por cada cosa, sin hacerla.
- El motor acumula las `SUGERENCIA:` y las muestra en el cierre (§11); **MUST NOT** aplicarlas ni relanzar a nadie por ellas.

- ✅ CORRECTO: `DONE: task_03` + `SUGERENCIA: CorreoServiceImpl.insert repite la consulta de GrupoServiceImpl; podría extraerse.`
- ❌ INCORRECTO: el implementador de `task_03` extrae él mismo la consulta repetida a una clase común.

---

## 3. Flujo general

```
┌────────────────────────────────────────────────────────────────────────┐
│  Fase 0  Localizar la iniciativa + design.md (+ confirmar ruta)        │
│  Fase 1  Validar type, cargar el contrato (README), resolver rutas     │
│            apartar implementation/ previa → implementation_previa_<n>  │
│  Fase 2  descomponedor(design) → implementation/ (tareas + índice)     │
│  Fase 3  Mostrar resumen de tareas (informativo, sin bloquear)         │
│  Fase 4  Para cada tarea en orden:                                     │
│            implementador(tarea) → DONE → siguiente tarea               │
│              └ CONFLICT | BLOCKED → STOP + preguntar al usuario        │
│              └ DESIGN-ERROR → error_design.log + STOP                  │
│              └ DESIGN-ERRATA → editor-diseño → relanzar implementador  │
│  Fase 5  Bucle (LIMIT 20), vuelca cada respuesta a log_build.txt:      │
│            verificador-build()                                         │
│              └ OK-COMPILA → Fase 6                                     │
│              └ BLOCKED → STOP + preguntar al usuario                   │
│              └ JSONL → corrector-build(errores)                        │
│                  └ CORREGIDO → repetir                                 │
│                  └ BLOCKED → STOP + preguntar al usuario               │
│                  └ DESIGN-ERROR → error_design.log + STOP              │
│                  └ DESIGN-ERRATA → editor-diseño → relanzar            │
│            LIMIT agotado | mismos errores → STOP + AskUserQuestion     │
│  Fase 6  Mensaje de cierre al usuario (handoff a /sdd-close)           │
└────────────────────────────────────────────────────────────────────────┘
```

Las fases van **estrictamente en orden**.
**CRITICAL — salvo la confirmación de Fase 0, el flujo no pide aprobación**: la lista de tareas (Fase 3) no se aprueba, se implementa.
Las únicas paradas son las de **STOP conditions**: a preguntar (confirmación, `template:` ausente, `CONFLICT`/`BLOCKED`, LIMIT de build) o sin preguntar (`ERROR` de entrada, `DESIGN-ERROR`).

---

## 4. Fase 0 — Localizar la iniciativa

### 4.1 Caso 1 — Ruta explícita

1. Comprueba que el fichero existe y está dentro de `{raíz de drafts}/{iniciativa}/design/` (raíz: `.sdd/drafts/` o la de `--root=`); si no → **ERROR** y detente.
2. La **carpeta de la iniciativa** es la que contiene `design/`.
3. Pasa a la Fase 1.

### 4.2 Caso 2 — Sin ruta (auto-detección)

1. Listar las subcarpetas de la raíz de drafts cuyo nombre cumple `^[0-9]{4}-[0-9]{2}-[0-9]{2}_[0-9]{2}-[0-9]{2}_`:
   ```bash
   ls -d {raíz de drafts}/[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]_[0-9][0-9]-[0-9][0-9]_*/ 2>/dev/null
   ```
2. Ordenar alfabéticamente y tomar la **última** que contenga `design/design.md`.
3. Si no hay ninguna → indica que no hay diseños y pide una ruta. Detente.
4. Mostrar la ruta detectada y preguntar con `AskUserQuestion`: Sí → Fase 1; No → pedir la ruta y detente.

- **MUST NOT** elegir una iniciativa que no sea la última por orden alfabético del timestamp; **MUST NOT** usar `mtime` ni otro criterio.
- **MUST NOT** continuar sin confirmación del usuario.

---

## 5. Fase 1 — Cargar el contrato y validar el diseño

1. **Validar el frontmatter** (antes de resolver la plantilla): `design.md` debe empezar por un bloque `---` … `---` con la línea `type: design`. Si no, **STOP** con este **ERROR**:

   > Error: el fichero `{ruta}` no es un diseño válido. Debe contener en el frontmatter:
   > ```
   > ---
   > type: design
   > ---
   > ```
   > Para generar un diseño, usa `/sdd-designer`.
2. **REQUIRED — lee con `Read` `<plantilla-activa>/README.md`** (resuelto según §2.2): confirma que existe (si no → **ERROR**) y entiende qué rol pide a cada subagente; no hace falta memorizarlo (los subagentes lo leen de disco).
3. **Resolver las rutas** que se pasarán a los subagentes: la del README y la de `design.md` (y su carpeta `design/`).
4. **Apartar la ejecución anterior**: si existe `{iniciativa}/implementation/`, `mv` a `{iniciativa}/implementation_previa_<n>/` (`<n>` = primer entero libre desde 1) y díselo al usuario. **MUST NOT** borrar nada.

El skill no carga skills técnicos ni explora el código: eso lo hace cada subagente según el README.

---

## 6. Fases con subagentes — patrón común del prompt

Lanza **todos** los subagentes con `subagent_type: claude`. Cada prompt de los cuatro roles (§7, §9, §10; no el del editor-diseño, §9.2) **MUST** pasar además:

- **Reglas para la implementación**: `lee {ruta de <plantilla-activa>/README.md} y todos los ficheros que referencie. Es el contrato: define qué hacer, cómo y con qué estructura. Síguelo al pie de la letra.`
- **Diseño**: `lee la carpeta {iniciativa}/design (sobre todo design.md) y los ficheros que el contrato indique.`
- **Alcance**: `haz solo lo que pide tu tarea. Si crees que hace falta algo más, no lo hagas: añade tras tu token una línea "SUGERENCIA: <qué y por qué>" por cada cosa.` (§2.5)
- **MUST NOT** usar `AskUserQuestion`: implementador, verificador-build y corrector-build reportan la duda con el token de bloqueo de su rol; el descomponedor la resuelve y la documenta en la tarea (§7).

---

## 7. Fase 2 — Descomponer (subagente descomponedor)

Lanza **un** descomponedor: lee el diseño y escribe las tareas en `{iniciativa}/implementation/` según el contrato. **MUST NOT** implementar nada.

**Prompt del subagente descomponedor**:

> Eres un experto arquitecto en Java y el framework Axelor, que tienes que **descomponer un diseño en una lista de tareas de implementación** siguiendo unas reglas.
>
> - **Reglas para la descomposición**: lee `{ruta de <plantilla-activa>/README.md}` y **todos los ficheros que referencie** —en particular el contrato de **descomposición** (qué tareas crear, cómo agruparlas, qué skills lleva cada una, qué texto del diseño copiar **verbatim**, la propagación de los ficheros de contrato, las plantillas exactas de cada fichero y el checklist)—. Síguelo al pie de la letra.
> - **Diseño**: lee la carpeta `{iniciativa}/design` —sobre todo `design.md` y los ficheros que el contrato indique—.
> - **Salida**: escribe en `{iniciativa}/implementation/` las tareas, su índice y los ficheros propagados, con la estructura exacta del contrato. **MUST NOT** materializar código en `src/...`.
> - **MUST NOT** usar `AskUserQuestion`: ante una ambigüedad, toma la decisión más razonable y documéntala en la propia tarea.
> - Aplica el **checklist** del contrato antes de terminar (**LIMIT**: 3 iteraciones de autocorrección).
> - Responde con este formato **exacto**:
>   - Primera línea: **exactamente** `ESCRITO: implementation/`.
>   - Una línea **exactamente** `=== TAREAS ===` y, debajo, **una línea por tarea** en orden de implementación: `{ruta-relativa-de-la-tarea} | {título} | {ficheros que cubre}` (p.ej. `task_02.md | Servicio Bar | service/BarService.java (+impl, DTO)`).
>   - **MUST NOT** pegar el contenido de las tareas (ya está en disco).

El skill parsea `ESCRITO: implementation/` y la lista tras `=== TAREAS ===`: la primera columna para iterar en Fase 4 (en ese orden), el resto para el resumen de Fase 3.
Sin token o sin tareas → **reintenta 1 vez**; si falla → **STOP**.

- ✅ CORRECTO: `ESCRITO: implementation/` + `=== TAREAS ===` + `task_01.md | Dominio Bar | domains/Bar.xml`
- ❌ INCORRECTO: `He generado 5 tareas` (no parseable), pegar las `task_NN.md` en la respuesta, materializar código en `src/...`.

---

## 8. Fase 3 — Mostrar el resumen de tareas (informativo)

1. Muestra el número de tareas y, por cada una, título y ficheros (de `=== TAREAS ===`), más la ruta de `{iniciativa}/implementation/`.
2. **Continúa automáticamente** a la Fase 4: si hubo `ESCRITO: implementation/`, **MUST NOT** pedir aprobación ni detener el flujo.
3. **MUST NOT** usar `AskUserQuestion` en esta fase; las interrupciones posteriores son solo las de **STOP conditions**.

---

## 9. Fase 4 — Implementar las tareas (un subagente por tarea)

Recorre la lista de `=== TAREAS ===` y, por **cada** tarea **en orden**, lanza **un implementador** (nunca en paralelo ni con `run_in_background`, §2.3).

**Prompt del subagente implementador** (el mismo para todas salvo la ruta de la tarea):

> Eres un experto arquitecto en Java y el framework Axelor, que tienes que **materializar una tarea de implementación** en el árbol del proyecto siguiendo unas reglas.
>
> - **Reglas para la implementación**: lee `{ruta de <plantilla-activa>/README.md}` y **todos los ficheros que referencie** —en particular el contrato de **materialización**: cómo colocar los XML ya materializados (contrato fijo: se copian/fusionan **tal cual**, **NO** se regeneran), cómo cargar con `Skill` los skills de la tarea **antes de implementar** y cómo delegar el código en `developer-code-implementer` con el texto de la tarea **verbatim**—. Síguelo al pie de la letra.
> - **Diseño**: la carpeta `{iniciativa}/design`.
> - **Tarea a implementar**: `{ruta de la tarea, p.ej. {iniciativa}/implementation/task_03.md}`. Léela entera (skills + texto del diseño verbatim) y materialízala según el contrato.
> - **MUST NOT** usar `AskUserQuestion`. Ante un bloqueo **MUST NOT** adivinar: repórtalo con el token según su **origen**. Problema del **diseño** (XML materializado mal formado o inconsistente, referencia a entidad/campo/acción que el diseño no define, reglas contradictorias, información imprescindible ausente) → `DESIGN-ERROR`, salvo que sea una **errata pequeña** (§2.4) → `DESIGN-ERRATA`, aunque el contrato de la plantilla lo llame `DESIGN-ERROR`; en ambos **MUST NOT** editar el diseño. Problema del **entorno** (dependencia inexistente, recurso no disponible, instrucción ambigua que no es culpa del diseño) → `BLOCKED`.
> - Responde con **exactamente uno** de estos tokens en la primera línea, y 1-2 líneas de resumen:
>   - `DONE: {ruta de la tarea}` — tarea materializada.
>   - `CONFLICT: {ruta de la tarea} — {qué fichero o elemento destino ya existe}` — requiere decisión del usuario.
>   - `BLOCKED: {ruta de la tarea} — {motivo}` — bloqueo del entorno.
>   - `DESIGN-ERROR: {ruta de la tarea} — {motivo detallado}` — el diseño está mal (§9.1). Da el **máximo detalle**: qué fichero, qué es inconsistente o falta, y por qué no se resuelve escribiendo código.
>   - `DESIGN-ERRATA: {ruta de la tarea}` — errata pequeña (§2.4). Debajo, una línea por errata con el formato exacto `ERRATA: <fichero-del-diseño> § <ubicación>: dice «…»; debe decir «…». Motivo: <por qué no se puede implementar tal cual>`.
>   - **MUST NOT** pegar el código implementado.

El skill parsea la primera línea:

- `DONE:` → siguiente tarea.
- `CONFLICT:` → **STOP** y `AskUserQuestion` (**Sobrescribir** / **Mantener** / **Abortar**); relanza el implementador de esa tarea con la decisión, o aborta. **MUST NOT** sobrescribir sin preguntar.
- `BLOCKED:` → **STOP**, muestra el motivo y pregunta cómo proceder. **MUST NOT** continuar con las tareas siguientes.
- `DESIGN-ERROR:` → §9.1. **MUST NOT** continuar, preguntar ni pasar a la Fase 5.
- `DESIGN-ERRATA:` → §9.2 y, si se aplicaron, relanza el implementador de esa misma tarea.
- Otra cosa → **reintenta 1 vez**; si falla, trátalo como `BLOCKED`.

**MUST NOT** pasar a la Fase 5 hasta que todas las tareas estén materializadas (o el skill se haya detenido).

- ✅ CORRECTO: `DONE: task_03.md` + 1 línea de resumen
- ✅ CORRECTO (errata): `DESIGN-ERRATA: task_03.md` + `ERRATA: <fichero-del-diseño> § <ubicación>: dice «<nombre A>»; debe decir «<nombre B>». Motivo: el modelo del diseño define el campo como <nombre B>`
- ❌ INCORRECTO: `Tarea hecha` (no parseable), pegar el `.java` en la respuesta, sobrescribir un fichero existente sin `CONFLICT`.
- ❌ INCORRECTO: `BLOCKED` cuando el problema es del diseño (debe ser `DESIGN-ERROR`).

### 9.1 Error de diseño irresoluble (`DESIGN-ERROR` → `error_design.log`)

Un **error de diseño** es un problema de `design/` que **no se resuelve** implementando ni corrigiendo código y **no es errata pequeña** (§2.4): XML materializado mal formado o inconsistente, referencia a algo que el diseño no define, reglas contradictorias, información imprescindible ausente.
Lo señalan implementador (§9) y corrector-build (§10) con `DESIGN-ERROR: {motivo detallado}` en la primera línea, en vez de `BLOCKED` o de seguir corrigiendo.

Al recibirlo (Fase 4 o 5) el motor **MUST**:

1. Escribir con `Write` `{iniciativa}/implementation/error_design.log` con la plantilla de abajo, motivo **verbatim**.
2. **Detener el skill inmediatamente** (**STOP**): **MUST NOT** preguntar, relanzar subagentes, continuar con tareas ni pasar a la Fase 5/6.
3. Mostrar la ruta del log y avisar: corregir con `/sdd-designer` y relanzar `/sdd-implementer`. **MUST NOT** lanzar `/sdd-designer` tú mismo.

**Plantilla de `error_design.log`** (literal; rellena los `{…}`):

```
# Error de diseño — implementación detenida

Iniciativa: {carpeta-iniciativa}
Detectado por: {implementador {ruta-tarea} | corrector-build iteración {k}}
Fase: {Fase 4 — implementar | Fase 5 — build}

## Problema
{motivo detallado del token DESIGN-ERROR, verbatim}

## Por qué no se puede resolver implementando
{por qué es un fallo del diseño y no del código: el diseño es contrato fijo y corregir el código no lo arregla}

## Acción requerida
Corregir el diseño con /sdd-designer y volver a lanzar /sdd-implementer.
```

### 9.2 Erratas del diseño (`DESIGN-ERRATA` → editor-diseño)

Ante `DESIGN-ERRATA` de un implementador (§9) o un corrector-build (§10), el motor **MUST**:

1. Comprobar el **LIMIT** de §2.4: si se pasaría de 5 aplicadas → `DESIGN-ERROR` (§9.1) con las líneas `ERRATA:` como motivo.
2. Lanzar **un** editor-diseño con las líneas `ERRATA:` literales.
3. Añadir (append) su respuesta literal a `implementation/log_erratas_diseno.txt` bajo `# Erratas — {tarea | corrector-build iteración {k}}`, y mostrarla al usuario.
4. Según su respuesta:
   - Alguna línea `RECHAZADO:` → `DESIGN-ERROR` (§9.1) con esas líneas como motivo.
   - `APLICADO: <n>` sin rechazos → relanza al que la encontró (implementador de la misma tarea, o corrector-build con el mismo JSONL) añadiendo a su prompt: «El diseño se ha corregido por erratas (ver `implementation/log_erratas_diseno.txt`). Lo que el árbol ya tenga copiado tal cual de los ficheros corregidos del diseño **MUST** volver a cuadrar con ellos».
   - Ni lo uno ni lo otro → **reintenta 1 vez**; si falla → `DESIGN-ERROR`.

El editor-diseño **MUST NOT** tocar el árbol del proyecto: el código de tareas anteriores lo arregla el bucle de build (Fase 5).

**Prompt del subagente editor-diseño**:

> Eres el editor de un diseño de software. Al implementarlo se han encontrado erratas y tienes que corregirlas **en el propio diseño**, con el cambio mínimo.
>
> - **Diseño**: la carpeta `{iniciativa}/design` (sobre todo `design.md`).
> - **Especificación**: `{iniciativa}/specification.md` y los ficheros que enlace, para comprobar que no cambias el comportamiento que pide.
> - **Erratas**: `{líneas ERRATA: literales}`.
> - Por **cada** errata:
>   1. Comprueba que es **pequeña**: corrección local que no cambia el comportamiento de la spec ni añade o quita piezas con peso (entidades, pantallas, estados, reglas, servicios).
>   2. Si lo es: corrige **en sitio** (`Edit`) el fichero indicado, respetando su formato; arrastra el cambio a todo fichero de `design/` que nombre lo mismo; actualiza igual todas las copias del texto en `{iniciativa}/implementation/` (las tareas copian el diseño literal).
>   3. Si no lo es: **MUST NOT** tocar nada.
> - **CRITICAL — confinamiento de escritura**: solo `{iniciativa}/design/` e `{iniciativa}/implementation/` (salvo sus `log_*.txt` y `error_design.log`). **MUST NOT** tocar `src/**` ni nada del proyecto.
> - **MUST NOT** usar `AskUserQuestion`.
> - **Formato de salida (REQUIRED)**: primera línea **exactamente** `APLICADO: <n>`; debajo, una línea por errata aplicada `<fichero-del-diseño> § <ubicación>: <cambio en una frase> (+ <n> copias en implementation/)`; y por cada errata no pequeña, una línea **exactamente** `RECHAZADO: <fichero-del-diseño> § <ubicación> — <por qué no es una errata pequeña>`. **MUST NOT** pegar el diseño.

- ✅ CORRECTO: `APLICADO: 1` + `<fichero-del-diseño> § <ubicación>: el campo pasa a llamarse <nombre B> (+ 2 copias en implementation/)`
- ✅ CORRECTO (rechazo): `APLICADO: 0` + `RECHAZADO: design.md § <sección> — exige un servicio nuevo: es rediseñar, no una errata`
- ❌ INCORRECTO: `He corregido el diseño` (token no exacto; el motor no sabe si rechazó alguna).
- ❌ INCORRECTO: corregir `design/` sin actualizar las copias de `implementation/` (los implementadores siguientes leerían la versión vieja).

---

## 10. Fase 5 — Verificar y corregir el build (bucle, LIMIT 20)

Bucle de **LIMIT** 20 iteraciones con contador `{k}` desde 1; guarda el JSONL de la iteración previa para detectar fallos persistentes.

1. Lanzar **un** verificador-build.
2. Append de su respuesta **literal** (JSONL, `OK-COMPILA` o `BLOCKED: …`) a `implementation/log_build.txt` bajo la cabecera `# Build — iteración {k}`.
3. Si respondió:
   - **Exactamente** `OK-COMPILA` → Fase 6.
   - `BLOCKED:` → **STOP**, muestra el motivo y pregunta. **MUST NOT** incrementar `{k}` ni volver al paso 1 sin respuesta.
   - Ni lo uno ni lo otro y alguna línea no es JSON válido con los campos del formato → **reintenta 1 vez** sin incrementar `{k}`; si falla, trátalo como `BLOCKED`.
4. Si respondió JSONL válido: **MUST** mostrarlo al usuario tal cual (bloque ` ```jsonl `).
   - **Fallo persistente**: mismo conjunto de pares (`fichero`, `mensaje`) que la iteración anterior (sin contar `id`, `tarea`, `correccion`) → trátalo como `k == 20` (paso 5).
   - Si `k < 20`: lanza el corrector-build con esas líneas JSONL, para que corrija en sitio:
     - `DESIGN-ERROR:` → §9.1. **MUST NOT** incrementar `{k}`.
     - `DESIGN-ERRATA:` → §9.2; si se aplicaron, relanza el corrector-build con el mismo JSONL y trata su respuesta con estas mismas viñetas.
     - `BLOCKED:` → **STOP**, muestra el motivo y pregunta. **MUST NOT** incrementar `{k}` ni volver al paso 1 sin respuesta.
     - `CORREGIDO` → incrementa `{k}` y vuelve al paso 1.
     - Otra cosa → **reintenta 1 vez**; si falla, trátalo como `BLOCKED`.
5. Tras la 20ª iteración sin `OK-COMPILA` (o fallo persistente) → **STOP** y `AskUserQuestion`:
   1. **Dejar el reporte** (`log_build.txt`) para investigación manual → Fase 6 con el aviso **CRITICAL** de §11.
   2. **Revisar el diseño** → **STOP** indicando que lo corrija con `/sdd-designer` y relance `/sdd-implementer`. **MUST NOT** lanzar `/sdd-designer` tú mismo (§9.1).
   3. **Continuar sin compilación limpia** (no recomendado) → Fase 6 con el aviso **CRITICAL** de §11.

   **MUST NOT** dar la implementación por buena.

**Prompt del subagente verificador-build**:

> Eres un experto en build de proyectos Java/Gradle sobre el framework Axelor, que tienes que **compilar el proyecto y reportar el resultado**.
>
> - **Reglas para el build**: lee `{ruta de <plantilla-activa>/README.md}` y **los ficheros que referencie** —en particular el contrato de **build**: con qué comando se compila, qué cuenta como éxito y cómo reportar—. **Ejecuta tú mismo** el comando que la plantilla prescriba.
> - **Diseño**: lee la carpeta `{iniciativa}/design` (sobre todo `design.md`) y los ficheros que el contrato indique.
> - **MUST NOT** corregir nada: solo **compilas y reportas**.
> - **MUST NOT** usar `AskUserQuestion`: si no puedes compilar (comando inexistente, entorno no disponible), token `BLOCKED`. **MUST NOT** inventar un JSONL.
>
> **Formato de salida (REQUIRED)**:
> - Si la compilación **pasa**: **exactamente** y solo `OK-COMPILA`.
> - Si **no puedes compilar**: una sola línea `BLOCKED: {motivo}`.
> - Si **falla**: **únicamente** líneas **JSONL**, **un error por línea**, sin texto antes ni después ni envoltorio de array. Cada línea **MUST** ser un objeto JSON con **exactamente** estos campos, en este orden:
>   - `id` — correlativo `E-NNN` (`E-001`, `E-002`, …).
>   - `tipo` — **exactamente** uno de los valores que define el contrato de build de la plantilla (p.ej. `COMPILE`).
>   - `fichero` — ruta del fichero afectado, o `null`.
>   - `ubicacion` — línea/método/test; `null` si no aplica.
>   - `tarea` — la tarea de `implementation/` de la que probablemente proviene (p.ej. `task_03.md`), o `null`.
>   - `mensaje` — el mensaje **literal** del compilador o del test.
>   - `correccion` — qué cambiar para resolverlo.
> - Cada línea **MUST** ser JSON válido en una sola línea (escapa los saltos como `\n`). **MUST NOT** añadir comentarios ni texto fuera de las líneas JSONL.
>
> Ejemplo de salida con errores:
>
> ```jsonl
> {"id":"E-001","tipo":"COMPILE","fichero":"src/main/java/com/educaflow/system/bar/service/BarServiceImpl.java","ubicacion":"línea 42","tarea":"task_03.md","mensaje":"cannot find symbol: method getNombre()","correccion":"Usar getName() según el dominio Bar.xml ya materializado, o añadir el campo nombre."}
> ```

**Prompt del subagente corrector-build**:

> Eres un experto arquitecto en Java y el framework Axelor, que tienes que **corregir los errores de compilación** reportados, indicando con claridad qué has corregido.
>
> - **Reglas para el build y la implementación**: lee `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie (en particular qué puedes y qué **no** puedes tocar al corregir, y si delegas el código Java en `developer-code-implementer` cargando antes los skills aplicables).
> - **Diseño**: la carpeta `{iniciativa}/design`. Los XML materializados son **contrato fijo**: **MUST NOT** editarlos; corrige el Java para que cuadre con ellos. Si el error **solo** se resuelve cambiando el diseño → primera línea `DESIGN-ERROR: {motivo detallado}` (qué fichero, qué es inconsistente, por qué no se arregla con código) y termina (§9.1); si es una **errata pequeña** (§2.4) → primera línea `DESIGN-ERRATA: corrector-build` y debajo una línea `ERRATA: <fichero-del-diseño> § <ubicación>: dice «…»; debe decir «…». Motivo: <…>` por errata, aunque el contrato lo llame `DESIGN-ERROR`. En ambos casos **MUST NOT** editar el diseño ni adivinar.
> - **Errores a corregir** (JSONL del verificador-build, un error por línea): `{líneas JSONL literales del verificador-build}`. Resuelve cada línea.
> - **MUST NOT** usar `AskUserQuestion`: bloqueo del entorno → `BLOCKED`; error del diseño → `DESIGN-ERROR`.
> - Responde con **exactamente uno** de estos tokens en la primera línea:
>   - `CORREGIDO` — y debajo, una línea por error corregido (`E-NNN: <qué cambiaste>`).
>   - `BLOCKED: {motivo}` — bloqueo del entorno (dependencia inexistente, recurso no disponible); no es culpa del diseño.
>   - `DESIGN-ERROR: {motivo detallado}` — ver arriba.
>   - `DESIGN-ERRATA: corrector-build` — ver arriba.
>   - **MUST NOT** pegar el código corregido.

- ✅ CORRECTO (verificador-build): `OK-COMPILA`; o una línea JSONL por error, sin texto alrededor: `{"id":"E-001","tipo":"COMPILE","fichero":"…","ubicacion":"…","tarea":"task_03.md","mensaje":"…","correccion":"…"}`
- ✅ CORRECTO (corrector-build): `CORREGIDO` + `E-001: BarServiceImpl usa getName() como define Bar.xml`
- ❌ INCORRECTO: `Compila bien ✅` (token no exacto), errores como prosa o array JSON, o que el corrector-build **edite un XML del diseño** en vez de devolver `DESIGN-ERROR`.
- ❌ INCORRECTO: `No he podido corregirlo porque falta una librería` (bloqueo sin token `BLOCKED`: el motor no lo lleva al usuario).

---

## 11. Fase 6 — Mensaje de cierre al usuario

```
Implementación completada en {raíz de drafts}/{carpeta-iniciativa}/

  - implementation/ : tareas e índice (+ ficheros de contrato propagados según la plantilla)
  - código real escrito en el árbol del proyecto (src/main/... y, si la plantilla lo prevé, src/test/...)

Tareas generadas e implementadas: N.
Build: {OK-COMPILA tras M iteración(es) | NO limpio tras M iteración(es) — ver implementation/log_build.txt}.
Erratas del diseño: {ninguna | {E} corregida(s) en design/, ver implementation/log_erratas_diseno.txt}.
Sugerencias no aplicadas: {ninguna | una línea por cada SUGERENCIA de los subagentes (§2.5)}.

Los artefactos del draft se mantienen en {raíz de drafts}/{carpeta-iniciativa}/ — no se ha archivado nada en .sdd/archive/.
Si la plantilla propagó tests E2E a implementation/, puedes ejecutarlos contra la aplicación real con /sdd-debug-with-test-e2e-desc.

Para cerrar la iniciativa (archivar el draft verbatim en .sdd/archive/) ejecuta:
  /sdd-close
```

Ajusta la lista de ficheros a la estructura real que define la plantilla.

**CRITICAL**: si la Fase 5 acabó sin compilación limpia, **MUST** decirlo explícitamente:

> Atención: el proyecto no compila limpio tras {M} iteración(es). Revisa `implementation/log_build.txt` antes de lanzar `/sdd-close`, o relanza este skill tras corregir el diseño.

**MUST NOT** lanzar `/sdd-close` tú mismo: el usuario decide cuándo.

---

## Quick Guidelines

- **Agnosticismo**: todo lo específico lo define `<plantilla-activa>/README.md`, único fichero de plantilla que el motor conoce; **MUST NOT** nombrar ficheros, plantillas, comandos ni rutas de la implementación, ni compilar él mismo (§2.2).
- **Localizar y validar**: última iniciativa por orden alfabético (nunca `mtime`) con confirmación; `type: design` obligatorio; `implementation/` previa se aparta con `mv`, nunca se borra (§4, §5).
- **Subagentes**: de uno en uno, nunca en paralelo ni `run_in_background`; cada uno responde con su token literal, sin pegar código, sin `AskUserQuestion` y sin invocar tú `developer-code-implementer` (§2.3, §6).
- **Sin aprobaciones**: tras la confirmación de Fase 0 el flujo solo se detiene en las STOP conditions (§3, §8).
- **Erratas vs errores de diseño**: errata pequeña → `DESIGN-ERRATA`, la aplica solo el editor-diseño, **LIMIT** 5; lo demás → `DESIGN-ERROR`, `error_design.log` y STOP sin preguntar (§2.4, §9.1, §9.2).
- **Build**: bucle verificador-build → corrector-build hasta `OK-COMPILA`, **LIMIT** 20 o fallo persistente → `AskUserQuestion`; todo JSONL va a `log_build.txt` (§10).
- **Solo lo pedido**: lo que falte va como `SUGERENCIA:` y se lista en el cierre sin aplicarlo; **MUST NOT** lanzar `/sdd-close` (§2.5, §11).

---

## Apéndice A — Override de rutas (para testing y versatilidad)

- `--template-dir=<ruta>` — carpeta de plantillas alternativa a la de §2.2. Tiene prioridad salvo la mezcla de plantillas prohibida (§2.2 → **ERROR**); obligatoria con `template: external` (§2.2). **MUST** contener un `README.md`; si falta → **ERROR** y detente. El skill resuelve `README.md` contra esta carpeta y pasa esa ruta a los subagentes; **MUST NOT** resolver ni ejecutar ningún otro fichero de la carpeta (§2.2). Ese `README.md` **MUST** estar redactado para los cuatro roles (§2.2).
- `--in=<ruta>` — `design.md` de entrada explícito; desactiva la auto-detección de §4.2. La carpeta de la iniciativa es la que contiene `design/`.
- `--root=<ruta>` — raíz alternativa a `.sdd/drafts/`; las rutas relativas se resuelven contra ella.

En uso normal no se especifican.
