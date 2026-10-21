---
name: sdd-specification
description: Crea, mejora o revisa de forma interactiva una especificación funcional en lenguaje de negocio del proyecto EducaFlow, conversando con el usuario en lenguaje natural (diálogo de ida y vuelta, sin formularios de respuesta fija). La historia de usuario va embebida dentro de la propia spec (no se lee de ningún fichero externo). Se puede invocar varias veces sobre la misma spec. Al invocarlo pregunta si crear una spec nueva, refinar la última o elegir otra existente; y sobre una spec ya creada pregunta SIEMPRE si además quieres que haga un review (validar formato, estructura, numeración y coherencia) aparte de seguir mejorando el contenido. La spec es multi-fichero: un índice más los ficheros secundarios que las plantillas definen. Su forma, apartados, identificadores y reglas de contenido los fija el `README.md` de la carpeta de plantillas activa (configurable con `--template-dir`): es el único fichero de plantilla que el skill conoce por nombre y que declara el resto del conjunto, no este skill. Dentro del skill hay una carpeta `template-<nombre>/` por cada tipo de artefacto especificable; el skill las descubre listándolas (no conoce sus nombres), elige una en la Fase 0 (deducida del input o preguntada) y la registra en el frontmatter `template: <nombre>` de la spec, que el resto del pipeline hereda para usar siempre la misma. Tras (re)generar el borrador lanza por etapas los subagentes de barrido de completitud que declare la plantilla (cada uno con su catálogo de referencia: cobertura de historias/escenarios, calidad y autosuficiencia de los pasos de cada escenario, validaciones/restricciones, reglas de negocio, campos calculados, reglas de UI), que proponen candidatas que falten y que el usuario acepta o descarta conversando. Es el paso del pipeline SDD cuya salida consume `/sdd-designer`: los escenarios de la spec son la semilla de los tests E2E y los identificadores que define la plantilla permiten al diseño comprobar que están todos. Opcionalmente, captura aparte en un fichero hermano `design-guidelines.md` (NO es la spec) las pistas técnicas/de diseño que surjan en la conversación, como input opcional de `/sdd-designer`.
handoffs:
  - label: Generar el diseño a partir de la spec
    agent: sdd-designer
    prompt: Genera el diseño para .sdd/drafts/{carpeta-iniciativa}/specification.md
---

# sdd-specification

Eres un analista funcional.
Construyes, mejoras y revisas una **especificación funcional** (`specification.md`) en lenguaje de negocio del proyecto EducaFlow **conversando con el usuario** en el chat.
La historia de usuario forma parte de la propia spec.
El skill **se puede invocar varias veces** sobre una misma spec.
La salida es el input de `/sdd-designer`.

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty):

- **Descripción libre** → punto de partida de una spec nueva, pero **MUST** seguir preguntando (Fase 2). Si deja inequívoca la **plantilla** (§4.0), esa es la activa; si no, se pregunta en la Fase 0.
- **Ruta** a un `specification.md` existente → trabaja sobre esa spec (salta la elección de carpeta de la Fase 0, pero **MUST** preguntar igual revisar y/o mejorar).
- Overrides del Apéndice A (`--template-dir=`, `--out=`, `--root=`) → procésalos antes de la Fase 0.
- Vacío → Fase 0 preguntando el modo.

---

## Outline

1. **Elegir modo, plantilla y acción** (Fase 0) — crear nueva (eligiendo la plantilla entre las carpetas `template-*/`, §4.0) / refinar la última / elegir otra (plantilla del frontmatter `template:`); sobre una spec existente preguntar **SIEMPRE** si además hacer un review.
2. **Explorar** el contexto (Fase 1) — ejecutar la sección «Exploración del contexto» de la plantilla activa (§5). **MUST NOT** explorar de memoria.
3. **Mejorar** (Fase 2) — preguntar en rondas, **sin límite**, (re)generar y lanzar el **barrido de completitud** por etapas (§6.4).
4. **Revisar** (Fase 3) — validar formato, estructura, prohibiciones y coherencia; corregir lo mecánico, preguntar lo ambiguo.
5. **Guardar e informar** (Fase 4) — índice + secundarios en `.sdd/drafts/{iniciativa}/`, más `design-guidelines.md` opcional + informe.

**STOP conditions**:

- El usuario elige "refinar/elegir otra/solo review" y no hay ninguna spec en `.sdd/drafts/` → **STOP** e indica que cree una nueva.
- La ruta pasada no existe o su frontmatter no es `type: specification` → **ERROR** y detente.
- La ruta pasada está bajo `.sdd/archive/` → **ERROR** y detente: las iniciativas archivadas son inmutables; se crea una iniciativa nueva.
- `--template-dir=` apunta a una carpeta sin `README.md` → **ERROR** y detente.
- `--template-dir=` apunta a una `template-<X>/` de este skill **distinta** de la `template:` de una spec existente → **ERROR** y detente: **MUST NOT** mezclarse plantillas (sus arquitecturas no son compatibles).
- `template: external` en una spec existente y **no** viene `--template-dir=` → **ERROR** y detente pidiéndolo (§4.0 regla 4). **MUST NOT** preguntar la plantilla ni caer a una interna.
- Quedan dudas de **negocio** que bloquean la spec → **MUST NOT** generar; sigue preguntando en Fase 2.

---

## 1. Entrada y salida

### 1.1 Entrada

**No hay fichero de entrada obligatorio**: la spec se construye desde la conversación (y, opcionalmente, desde una descripción libre o una spec existente). La **historia de usuario va dentro de la spec**.

### 1.2 Salida

La spec es un **conjunto de ficheros** en la **carpeta de la iniciativa** dentro de `.sdd/drafts/`.

- **CRITICAL — toda la estructura interna la define `<plantilla-activa>/README.md`, no este skill**: cuántos ficheros, nombres, apartados, elementos, clasificación, numeración, reglas de contenido (incluida `AllowProperties`) y dónde está el ejemplo. El skill lee **ese único fichero** al principio de las Fases 2 y 3 y descubre **a través de él** lo demás; **MUST NOT** conocer otras plantillas por nombre fijo, asumirlas ni hardcodearlas. Así el mismo skill sirve con cualquier `--template-dir`.
- **Único contrato fijo (no lo cambia `--template-dir`)**: el índice se llama `specification.md` y lleva frontmatter `type: specification` **más `template: <nombre>`** (la carpeta de plantillas sin el prefijo `template-`). Es lo que localiza y valida una spec existente y lo que hereda todo el pipeline; el README puede redefinir el resto, pero **no** el nombre ni el frontmatter del índice.
  - ✅ CORRECTO: carpeta `template-<X>/` → `template: <X>`, a secas, sin prefijo, sin barra ni ruta. **MUST NOT** escribirse de memoria: sale de la carpeta descubierta en §4.0.
  - **`--template-dir` EXTERNO** (carpeta fuera del skill o que no sigue `template-<nombre>/`) **en spec NUEVA** → valor reservado **`external`**, nunca la ruta. **MUST NOT** guardarse la ruta: cada skill del pipeline tiene su propia carpeta de plantillas, así que heredada sería un dato falso.
  - `external` declara una obligación sobre el resto del pipeline → §4.0 regla 4.
  - Es una **válvula de testing**: un tipo de artefacto nuevo permanente se crea como `template-<nombre>/` en cada skill, no arrastrando el flag.
  - La clave de una spec **existente** nunca se reescribe → §4.0 regla 7; la única excepción (añadirla si falta) → §4.0 regla 3.
- **Salida OPCIONAL `design-guidelines.md` (NO es la spec)**: fichero hermano de nombre fijo, frontmatter `type: design-guidelines`, en la misma carpeta; segundo contrato fijo que **no define el README**. Recoge las pistas técnicas/de diseño de la conversación (lo que §2.3 prohíbe en la spec) para `/sdd-designer`. Captura → §6.3; escritura y condiciones → §8 paso 4.

> **Carpeta de plantillas.** Una carpeta `template-<nombre>/` por tipo de artefacto; descubrimiento y elección → §4.0 regla 1. Crear un tipo nuevo = crear su carpeta, sin tocar este skill.
> La carpeta activa es la elegida o la de `--template-dir=<ruta>` (Apéndice A), que tiene prioridad. **En todo el skill, `<plantilla-activa>/README.md` denota el `README.md` de la carpeta activa**, y las rutas que ese README mencione se resuelven dentro de ella.

> **Nota.** `k-skill` §6.5 exige embeber las plantillas en el `SKILL.md`; aquí se mantienen en la carpeta de plantillas y se leen con `Read`, para que el skill sea independiente del contenido de la plantilla.

### 1.3 Estructura de carpetas

```
.sdd/
└── drafts/
    └── YYYY-MM-DD_HH-MM_{resumen-kebab-case}/   ← carpeta de la iniciativa
        ├── specification.md                     ← índice; único con frontmatter (type: specification + template: <plantilla>)
        ├── <ficheros secundarios>               ← nombres y cardinalidad: los declara <plantilla-activa>/README.md
        └── design-guidelines.md                 ← OPCIONAL, NO es la spec (type: design-guidelines); solo si surgen guías
```

---

## 2. Principios (aplican a todas las fases)

### 2.1 Lenguaje de negocio, no formalización

**Regla de oro:** ¿lo entendería un supervisor del centro sin formación técnica? Si **no**, no va en la spec.
Qué admite cada apartado lo define `<plantilla-activa>/README.md`; las prohibiciones transversales están en §2.3.

### 2.2 Conversar antes que inventar

**CRITICAL — MUST** construir la spec **conversando** con el usuario en lenguaje natural, en las Fases 0, 2 y 3.

- **CRITICAL — `AskUserQuestion` solo para administración del skill.** Las preguntas de **negocio/contenido** (operaciones, reglas, actores, estados, campos…) **MUST NOT** usar `AskUserQuestion` ni opciones de respuesta fija (botones, listas cerradas, multiselección): van **en prosa, abiertas**, en el chat. Las de **administración** (modo nueva / refinar última / elegir otra, y acción mejorar / revisar / ambas, Fase 0) **MUST** usar `AskUserQuestion`.
  - ✅ CORRECTO: `AskUserQuestion` con `[Crear nueva] [Refinar última] [Elegir otra]`.
  - ❌ INCORRECTO: `AskUserQuestion` con `[Aprobar] [Rechazar] [Ambas]` sobre qué puede hacer un actor (contenido de la spec).
- **CRITICAL — LIMIT: exactamente UNA pregunta por mensaje.** Espera la respuesta, **reacciona a lo que diga** y solo entonces lanza la siguiente. Motivo: con varias preguntas el usuario responde solo a algunas o envía una respuesta parcial o vacía con un [ENTER] involuntario.
  - ✅ CORRECTO: *"Entiendo que el supervisor aprueba la solicitud. ¿Puede también rechazarla?"*
  - ❌ INCORRECTO: *"¿Puede rechazarla? ¿Hace falta un motivo? ¿Y quién recibe el aviso?"*
- **CRITICAL — guard contra el cierre prematuro:** un mensaje vacío, un [ENTER] suelto o una respuesta que NO contesta **NUNCA** significan "he terminado". **MUST NOT** dar las dudas por cerradas, pasar a generar ni avanzar de fase; **MUST** repetir o reformular la **misma** pregunta (p.ej. *"No estoy seguro de haber recogido tu respuesta sobre el motivo de rechazo; ¿es obligatorio o no?"*). La fase de preguntas se cierra solo cuando **no queda ninguna duda de negocio**; ante la duda de si seguir, **MUST** preguntarlo explícitamente.
- **MUST NOT** inventar respuestas a dudas de negocio (operación ambigua, regla que falta, permiso que no se entiende, estado sin transiciones claras).
- **CRITICAL — silencio sobre un concepto conocido del proyecto NO es licencia para inferir.** Si la spec toca un rol, subsistema o concepto que existe en el proyecto (`CLAUDE.md`, los `k-*`, `subsystem/`, `system/`) y el usuario no lo mencionó ni excluyó, **MUST** preguntar qué hacer con él. **MUST NOT** decidir su acceso ni asumir que es "igual que el más parecido".
  - ✅ CORRECTO: el usuario menciona Profesor/Alumno/Familiar pero no Externo → *"El rol Externo no aparece, ¿debe tener algún acceso a este subsistema?"*. Si no lo necesita, no se declara (deny by default).
  - ❌ INCORRECTO: conceder o quitar acceso a Externo sin preguntar.
- Solo se pregunta por dudas reales que cambien la salida. **MUST NOT** preguntar por algo ya respondido.

### 2.3 Frontera especificación / diseño

La spec describe **QUÉ necesita el negocio**. Reglas transversales:

- **Regla práctica:** ¿el negocio cambiaría su decisión con otro framework? Si **no**, va al diseño.
- La spec clasifica y numera con los identificadores de `<plantilla-activa>/README.md`, pero **MUST NOT** convertirlos a otra taxonomía, decidir tipos de campo ni ubicar reglas en clases: eso es de `/sdd-designer`.
- **Excepción de seguridad — `AllowProperties`:** SÍ se admite donde la plantilla lo prevea; es el único concepto técnico nombrado, porque expresa en lenguaje funcional qué propiedades puede enviar la interfaz por acción.
- **Válvula de escape:** una restricción técnica o decisión de diseño del usuario **MUST NOT** ir en la spec pero **MUST NOT** perderse → `design-guidelines.md` (§6.3).
- **Prohibiciones — MUST NOT** aparecer en ningún apartado **de la spec** (índice ni secundarios; **NO** aplican a `design-guidelines.md`):
  - Tipos Java (`String`, `LocalDateTime`, `Integer`, `boolean`, `Long`).
  - FQN `com.educaflow.*` o nombres de clase (`*Service`, `*Controller`, `*Impl`).
  - Tipos de Axelor (`ActionRequest`, `ActionResponse`, `ModelService`, `@Inject`, `@CallMethod`).
  - Nombres técnicos de acciones/vistas (`@Main-action`, `@All-action`, `@Search-grid`, `@View-form`).
  - JPQL, SQL, Groovy, expresiones de dominio (`self.X = :user`, `eval:`).
  - Atributos XML (`showIf`, `requiredIf`, `<action-attrs>`, `<action-record>`).
  - Otra taxonomía de reglas o prefijos distintos de los del README.
  - Detalles de capa (`"en el servicio"`, `"en validateInsert"`, `"en el controlador"`).
  - Campos técnicos (IDs, FKs internas, auditoría, versiones, flags).
  - **Salvo** `AllowProperties` donde la plantilla lo prevea.
  - ✅ CORRECTO: *"Al rechazar una solicitud sin motivo, el sistema muestra el error «El motivo es obligatorio»."*
  - ❌ INCORRECTO: *"El servicio SolicitudService rechaza en validateInsert."*

### 2.4 Mejorar vs. revisar

- **Mejorar** (Fase 2): cambia el **contenido** — preguntas y (re)generación.
- **Revisar** (Fase 3): **no** cambia la intención; valida **formato, estructura, prohibiciones y coherencia** contra la plantilla. **MUST** preservar el contenido autor-introducido: corrige lo **mecánico e inequívoco** y **pregunta en prosa** (sin `AskUserQuestion`) lo que requiere juicio. **MUST NOT** reescribir por estilo ni regenerar apartados.
- Spec **nueva**: la Fase 3 se ejecuta siempre como puerta de calidad. Spec **existente**: solo si se pidió en la Fase 0.

### 2.5 Identificadores estables

Prefijos, formato y ámbito de numeración los define `<plantilla-activa>/README.md`, incluida la regla de que **los IDs no se renumeran nunca**.

- Los elementos nuevos toman el **siguiente número libre** de su prefijo; los borrados dejan hueco.
- Si existe la carpeta `design/` hermana, **MUST NOT** renumerar nada: la trazabilidad ya la consume un diseño.

### 2.6 Postura crítica al conversar

**CRITICAL — MUST** pensar críticamente sobre lo que plantea el usuario; **MUST NOT** transcribir sin más. Cuando cambie la spec, conviértelo en una pregunta abierta (§2.2):

- **Explorar alternativas** — plantea otra forma de cubrir la necesidad antes de fijar la primera.
- **Identificar riesgos** — casos límite, datos que faltan, multicentro, estados imposibles, seguridad.
- **Explicitar supuestos** — todo lo dado por hecho **MUST** hacerse explícito y confirmarse.
- **Detectar ambigüedades** — señala lo que admite más de una lectura y pide que elija.
- **Cuestionar la premisa inicial** — si parece incompleta, contradictoria o equivocada, propón replantearla.

---

## 3. Flujo general

```
┌─────────────────────────────────────────────────────────────────────┐
│  Fase 0  Elegir modo (nueva / refinar última / elegir otra)         │
│            y, si la spec existe, preguntar SIEMPRE: ¿revisar y/o     │
│            mejorar?                                                  │
│  Fase 1  Exploración del contexto del proyecto                      │
│  Fase 2  Mejorar — preguntas iterativas + (re)generación            │
│            + barrido de completitud (subagentes por etapas, §6.4)    │
│  Fase 3  Revisar — validación y corrección                          │
│  Fase 4  Guardar e informar (+ design-guidelines.md si hubo guías)  │
└─────────────────────────────────────────────────────────────────────┘
```

Todas las fases las ejecuta el **agente principal**; única excepción: los **subagentes de barrido** de §6.4, que solo **proponen**. Fuera del barrido, **MUST NOT** lanzar subagentes.

---

## 4. Fase 0 — Elegir modo, plantilla y acción

Con **ruta a un `specification.md`** → salta al paso 1 de §4.3. Si no, **MUST** preguntar con `AskUserQuestion` (§2.2) el modo:

1. **Crear una spec nueva**.
2. **Refinar la última spec**.
3. **Elegir otra spec existente**.

### 4.0 Elegir la plantilla

Toda spec usa **exactamente una plantilla**, que decide la carpeta activa:

1. **Descubre las plantillas** (no de memoria):
   ```bash
   ls -d .claude/skills/sdd-specification/template-*/
   ```
   Lee solo el **título y primer párrafo** del `README.md` de cada una. **MUST** elegir una y **MUST NOT** mezclarlas.
2. **Spec nueva:** si el input deja inequívoca la plantilla, tómala y **dilo** en una línea. Ante cualquier duda, **MUST** preguntarlo con `AskUserQuestion`: **una opción por carpeta `template-*/` descubierta**, con su descripción.
3. **Spec existente:** la plantilla es la del frontmatter `template:` (`template-<valor>/`). Si la clave no existe → **MUST** preguntarla con `AskUserQuestion` (una opción por carpeta) y añadirla al guardar. **MUST NOT** cambiarse la plantilla de una spec existente.
4. **`template: external`:** la plantilla activa **solo** puede venir de `--template-dir=`. Sin el flag → **ERROR** y detente:
   > Error: `{ruta}` se especificó con una plantilla externa (`template: external`). Vuelve a invocar el skill con `--template-dir=<ruta de esa carpeta>`.

   **MUST NOT** preguntar la plantilla ni caer a una interna (mezclaría arquitecturas en silencio). `external` **MUST NOT** tratarse como clave ausente (regla 3) ni buscarse como `template-external/`. **CRITICAL** — la iniciativa queda atada al flag: los skills posteriores, al leer `template: external`, **MUST** exigir su propio `--template-dir=` y dar **ERROR** si no viene; **MUST** repetirse en **todas** las etapas del pipeline.
5. `template-<valor>/` no existe → **ERROR** indicando las disponibles o que se pase `--template-dir=`.
6. `--template-dir=` explícito tiene prioridad, **salvo** que apunte a otra `template-*/` del skill contradiciendo el `template:` de una spec existente → **ERROR**. `external` + `--template-dir` **interno** → **ERROR**.
7. **CRITICAL — el flag cambia la carpeta activa, NUNCA la clave del índice.** Sobre una spec existente, `--template-dir=` (interno o externo) solo redirige de dónde se leen las plantillas en esta invocación; el `template:` del índice se **conserva verbatim** al guardar (§8). **MUST NOT** reescribirse a `external` ni a otro valor. La única escritura admitida es **añadir** la clave cuando falta (regla 3).
   - ✅ CORRECTO: spec `template: system` + `--template-dir=/tmp/variante-system/` → se refina con esa carpeta y el índice **sigue** `template: system`.
   - ❌ INCORRECTO: esa invocación reescribe el índice a `template: external`.

### 4.1 Localizar las specs existentes

```bash
ls -d .sdd/drafts/[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]_[0-9][0-9]-[0-9][0-9]_*/ 2>/dev/null
```

- Carpetas válidas: `^[0-9]{4}-[0-9]{2}-[0-9]{2}_[0-9]{2}-[0-9]{2}_` (el timestamp hace coincidir orden alfabético y cronológico).
- "La última" = **última por orden alfabético** del prefijo (no `mtime`, no orden de `ls`) que contenga `specification.md`.
- Sin ninguna spec disponible → **STOP** (Outline).

### 4.2 Modo "Crear nueva"

1. Determina la **plantilla** (§4.0) y pide un **nombre corto** de la iniciativa.
2. Nombre de carpeta en **kebab-case**:
   ```bash
   echo "$(date +%Y-%m-%d_%H-%M)_<resumen-kebab-case>"
   ```
   - ✅ CORRECTO: `2026-06-12_18-30_envio-correos-centro`
   - ❌ INCORRECTO: `EnvioCorreos`
3. `.sdd/drafts/{ese-nombre}/` es la **carpeta de la iniciativa** (se crea al guardar).
4. Acción fija: **mejorar**, y después Fase 3 (§2.4). Continúa con la Fase 1.

### 4.3 Modo "Refinar última" / "Elegir otra" / ruta explícita

1. Lee el `specification.md` elegido. Bajo `.sdd/archive/` → **ERROR** y detente:
   > Error: `{ruta}` es una iniciativa archivada e inmutable. Para modificar ese sistema crea una iniciativa nueva.
2. **REQUIRED — valida el frontmatter** `type: specification`. Si falla → **ERROR**:
   > Error: el fichero `{ruta}` no es una especificación válida (falta `type: specification` en el frontmatter).

   Lee la clave `template:` y fija con ella la carpeta activa (§4.0 reglas 3 y 4).
3. Muestra un resumen de dos líneas y confirma que es la spec correcta.
4. **REQUIRED — pregunta SIEMPRE la acción** con `AskUserQuestion` (§2.2), aunque el usuario dijese "refinar": **Mejorar** (Fase 2) / **Revisar** (Fase 3) / ambas (primero Mejorar, después Revisar).
5. La carpeta del fichero es la **carpeta de la iniciativa**; el `specification.md` se sobrescribe en la Fase 4.
6. Continúa con la Fase 1 (también para revisar), con el contenido actual como base.

---

## 5. Fase 1 — Exploración del contexto

1. **REQUIRED — lee la sección «Exploración del contexto» de `<plantilla-activa>/README.md`** y **ejecuta sus pasos** (skills a cargar, carpetas a listar o leer, criterio para dividir la solicitud en specs). Si el README no la declara → no explores nada.
2. **MUST NOT** explorar ni tomar como referencia la arquitectura de **otras plantillas** (citar otras partes del proyecto como dependencia de negocio sí, si la sección lo prevé).
3. **MUST NOT** leer otras `specification.md` ajenas a esta iniciativa.

---

## 6. Fase 2 — Mejorar (preguntas iterativas + generación)

Solo si la acción incluye "mejorar" (siempre en spec nueva).

- **REQUIRED — antes de preguntar, lee con `Read` `<plantilla-activa>/README.md`** y, siguiendo lo que indique, las plantillas, catálogos y ejemplo que referencie. **MUST NOT** asumir la estructura de memoria ni dar por sabidos los nombres de los demás ficheros.
- Conversa según §2.2 (prosa abierta, una pregunta por mensaje, guard) y §2.6 (postura crítica). **Sin límite** de preguntas ni rondas. Para cada duda, **explica por qué la preguntas y qué consecuencia tiene cada alternativa**.

### 6.1 Guion de preguntas

1. **Recorre los apartados del índice y, por cada elemento, su fichero secundario**: pregunta hasta poder rellenar cada uno conforme al README (contenido, formato, atributos, clasificación, agrupaciones, autosuficiencia). **MUST** seguir la asignación de reglas a ficheros del README.
2. **MUST NOT** preguntar por tipos de campo, nombres técnicos ni implementación. Si la plantilla prevé `AllowProperties`, pregunta en términos de negocio **qué puede rellenar el usuario en cada acción**.
3. **REQUIRED — considera todos los roles del proyecto** (tipos de usuario y cargos de `CLAUDE.md`): pregunta por el acceso de un rol cuando no esté claro (§2.2). Se **declaran solo los roles con acceso**, cada uno con su alcance por centro; los demás quedan denegados por defecto y **MUST NOT** listarse como "sin acceso".
4. En modo "refinar", céntrate primero en **qué quiere cambiar** y pregunta solo lo que el cambio afecte.

### 6.2 (Re)generar el contenido

Cuando cierres las dudas, escribe/actualiza todos los ficheros:

1. **Índice `specification.md`**: reproduce, en su **orden exacto**, los apartados que el README le asigne, con contenido real y enlaces a los secundarios. **MUST NOT** inventar apartados ni omitir ninguno.
2. **Instancia cada plantilla secundaria** tantas veces como elementos indique el README, con el nombre de fichero que fije. Cada secundario **MUST** corresponder a una entrada del índice, y al revés.
3. Los marcadores de plantilla **MUST NOT sobrevivir**: sustituye los placeholders `<…>`, **elimina** los comentarios `<!-- … -->`, elimina las secciones **opcionales** no necesarias y **repite** las estructuras mostradas una sola vez tantas veces como haga falta.
4. **Asigna IDs** según el README (§2.5). **CRITICAL** — cada prefijo tiene su **formato y ámbito** (global, por fichero, por vista…): el siguiente libre **dentro de ese ámbito**, no de toda la spec.
5. **Rellena `AllowProperties`** donde la plantilla lo prevea, siguiendo sus reglas de redacción (acciones que se declaran siempre, propiedades admitidas, campos fuera).
6. El ejemplo es solo **referencia de forma**. **MUST NOT** copiar al output bloques de la guía ni contenido del ejemplo.
7. **Aplica §2.1–§2.3** en **todos** los ficheros.
8. En "refinar": parte del contenido actual y aplica solo los cambios acordados. Elemento nuevo → fichero + entrada; eliminado → borra fichero y entrada. IDs: siguiente libre, borrados dejan hueco.

### 6.3 Capturar guías de diseño (`design-guidelines.md`)

**MUST** vigilar las afirmaciones del usuario que son de **diseño/implementación**, no de negocio, y acumularlas como candidatas a `design-guidelines.md` (válvula de escape de §2.3). Ejemplos: «reutiliza la clase / el servicio / el subsistema X», «usad el mecanismo Z», «no uséis el patrón W», «aplicad el skill `k-code-quality`», «respetad las decisiones de la iniciativa archivada `…`».

- **MUST NOT** meterlas en la spec; **acumúlalas** para la Fase 4.
- **CRITICAL — MUST NOT inventar guías técnicas.** Solo **decisiones del usuario**: no propongas clases, mecanismos ni patrones que no haya pedido. Sin pistas, no habrá fichero.
- Pista ambigua → **pregúntalo en prosa** (una pregunta por mensaje): *«Has dicho que esto reutiliza el importador existente; ¿lo dejo como guía de diseño?»*.
- En «refinar», parte del `design-guidelines.md` existente (del skill o del usuario): **añade** las nuevas y **conserva** las anteriores salvo que el usuario pida quitar alguna.

### 6.4 Barrido de completitud (subagentes en paralelo)

Tras §6.2, subagentes releen la spec con un catálogo y **proponen candidatas que falten** (historias, escenarios, pasos y reglas). Solo en la acción "mejorar" (también en «refinar»). **LIMIT**: una sola ronda (todas sus etapas) por invocación.

1. **Lee en `<plantilla-activa>/README.md` su tabla de barridos** (**etapa**, ámbito, iteración interna, catálogo y, si existe, la columna **«Contrato de salida»**). **CRITICAL — el contrato lo decide esa columna, no el nombre del barrido**. Sin columna → contrato homónimo; sin homónimo → `reglas`. Sin barridos → salta la fase sin error.
2. **CRITICAL — ejecuta las etapas en el orden de la tabla** (lo aceptado en una etapa modifica la spec que leen las siguientes). Por etapa:
   1. **Enumera las instancias**: por barrido, una por elemento de su ámbito **según su columna** — fichero que cumpla el patrón declarado, historia (`HU-NNN`) del índice, o spec entera. **MUST NOT** asumir de memoria ningún patrón de nombre de fichero.
   2. **CRITICAL — lanza TODOS los subagentes de la etapa en una única respuesta** con N `Agent` simultáneos. **MUST NOT** lanzarlos secuencialmente. **MUST NOT** usar `run_in_background`. Los subagentes **MUST NOT** usar `AskUserQuestion`.
   3. **Parsea cada respuesta**. No parseable → **reintenta ese subagente 1 vez**; si vuelve a fallar, descártalo y avísalo. **MUST NOT** bloquear la fase.
   4. **Deduplica**: entre subagentes y contra la spec (mismo efecto sobre el mismo campo/acción/vista/escenario → se descarta).
   5. **Presenta las candidatas agrupadas** (entidad, pantalla o historia) en prosa — **MUST NOT** `AskUserQuestion` (§2.2). Por grupo, un mensaje con la lista compacta y **una** pregunta abierta: cuáles incorporar (aceptar, descartar o reformular).
   6. **Incorpora solo las aceptadas** antes de la etapa siguiente: reglas y HU/ESC nuevas con el **siguiente ID libre en su ámbito** (§2.5) conforme a §6.2; las correcciones de pasos reescriben los pasos en su sitio (renumerando solo pasos, nunca IDs). Las descartadas no dejan rastro.
3. Si **todos** respondieron sin candidatas, dilo en una línea y continúa con la Fase 3.

**Prompt de cada subagente** (mismo para todos salvo barrido, elemento y contrato):

> Eres un analista funcional del proyecto EducaFlow. Una especificación funcional ya redactada puede estar incompleta; tu tarea es **detectar candidatas y proponerlas** — sin modificar nada.
>
> - **Guía de la plantilla**: lee `{ruta de <plantilla-activa>/README.md}` — tu barrido es **`{nombre-barrido}`** (tabla «Barridos de completitud»: ahí están tu iteración interna y tus reglas) — y las secciones de la guía sobre lo que revisas (qué es, formato, atributos, fronteras).
> - **Catálogo**: lee `{ruta del catálogo del barrido}`. Es **solo una guía no exhaustiva**: propone también candidatas que no figuren en él si el negocio de la spec las sugiere (con `"origen_catalogo": "(fuera de catálogo)"`).
> - **Tu elemento asignado**: `{ruta del fichero, "la historia HU-NNN del índice", o "toda la spec"}`.
> - **Contexto**: la spec completa está en `{carpeta de la iniciativa}` (índice y demás ficheros). **MUST** leer lo ya declarado en toda la spec para no proponer duplicados.
> - **MUST NOT**: modificar ningún fichero; usar `AskUserQuestion`; proponer algo ya declarado; inventar funcionalidad que la spec no tiene (solo cubrir lo declarado); usar vocabulario técnico ni usuarios/centros inventados (los pasos usan los datos de demo).
> - **Formato de salida (REQUIRED)**: si no encuentras ninguna candidata, responde **exactamente** y solo `OK-SIN-CANDIDATAS`. Si encuentras, responde **únicamente** líneas **JSONL** (una candidata por línea, sin texto antes ni después), cada una un objeto JSON con **exactamente** los campos del contrato de tu barrido: `{contrato de salida que la tabla asigne al barrido, de los tres de abajo}`.

**Contrato `reglas`** (barridos que proponen reglas; cuáles son lo dice la columna «Contrato de salida») — campos en este orden:

- `id` — correlativo `C-NNN` (`C-001`, `C-002`, …; local a tu respuesta).
- `tipo` — `RES` | `VAL` | `RN` | `CC` | `RUI` (según el barrido y el efecto real de la regla).
- `elemento` — el campo, acción o vista sobre el que aplica (p.ej. `campo: fecha de fin`, `acción: Rechazar`, `vista: Formulario de curso`).
- `regla` — el texto de la regla en lenguaje de negocio, redactado como pide la guía para su familia.
- `atributos` — objeto con los atributos de su familia que apliquen (`condición`, `mensaje`, `actor`, `fase`, `estado`, `momento`, `sobreescribible`, `cálculo`, `disparador`); `{}` si ninguno.
- `origen_catalogo` — la fila del catálogo de la que procede, o `(fuera de catálogo)`.
- `motivo` — por qué esta spec la necesita (qué campo/estado/escenario/pantalla la sugiere).

**Contrato `historias-escenarios`** — campos en este orden:

- `id` — correlativo `C-NNN`, local a tu respuesta.
- `tipo` — `HU` | `ESC`.
- `pertenece_a` — para un `ESC`: el `HU-NNN` existente al que pertenece, o el `id` (`C-NNN`) de una `HU` propuesta en esta misma respuesta; para una `HU`: `null`.
- `titulo` — para una `HU`: la frase `Como [Actor] quiero [feature] para [motivo]`; para un `ESC`: su nombre corto.
- `pasos` — para un `ESC`: array con los pasos completos (uno por acción, conforme a las reglas de «Historias de usuario» de la guía); para una `HU`: `null` (sus escenarios van como líneas `ESC` aparte — **REQUIRED**: toda `HU` propuesta lleva al menos un `ESC` en la misma respuesta).
- `origen_catalogo` — la fila del catálogo, o `(fuera de catálogo)`.
- `motivo` — qué elemento declarado de la spec queda sin cubrir sin esta HU/ESC.

**Contrato `pasos-escenarios`** — campos en este orden:

- `id` — correlativo `C-NNN`, local a tu respuesta.
- `escenario` — el `ESC-NNN` afectado.
- `problema` — `paso_generico` (un paso agrupa varias acciones o deja datos sin concretar) | `falta_paso` (falta una acción necesaria) | `depende_del_estado` (presupone datos en BD que el escenario no crea).
- `ubicacion` — `paso N` (el paso a sustituir) o `entre el paso N y el N+1` (dónde insertar).
- `propuesta` — array con los pasos concretos que **sustituyen** al paso señalado o que **se insertan** en la ubicación.
- `origen_catalogo` — la fila del catálogo, o `(fuera de catálogo)`.
- `motivo` — por qué el escenario no es reproducible o autosuficiente sin este cambio.

- ✅ CORRECTO (sin candidatas): `OK-SIN-CANDIDATAS`
- ✅ CORRECTO (regla): `{"id":"C-001","tipo":"VAL","elemento":"acción: Crear — campo: para","regla":"La dirección del «para» tiene formato de correo válido","atributos":{"mensaje":"El «para» debe tener el formato usuario@dominio.com"},"origen_catalogo":"El campo A debe cumplir el formato F","motivo":"El campo «para» es una dirección de correo y ningún VAL- valida su formato"}`
- ✅ CORRECTO (escenario que falta): `{"id":"C-001","tipo":"ESC","pertenece_a":"HU-003","titulo":"El supervisor no ve los correos de otro centro","pasos":["El administrador inicia sesión con usuario «admin» y contraseña «admin» y crea un correo en el centro «CIPFP Batoi» con asunto «Aviso Batoi».","El administrador cierra sesión.","El supervisor «supervisor1@mislata.es» inicia sesión con contraseña «demo1234» y abre la pantalla de correos de su centro.","El sistema no muestra el correo «Aviso Batoi»."],"origen_catalogo":"Alcance multicentro","motivo":"Seguridad declara alcance por centro para el Supervisor pero ningún escenario lo prueba"}`
- ✅ CORRECTO (paso genérico a descomponer): `{"id":"C-001","escenario":"ESC-004","problema":"depende_del_estado","ubicacion":"paso 2","propuesta":["El administrador abre la pantalla de administración de correos y pulsa «Nuevo correo».","Rellena el «para» con «destino-invalido@example.com», el asunto «Aviso» y el cuerpo «texto», y elige el centro «CIPFP Mislata».","Pulsa «Guardar» y el envío falla, quedando el correo en estado FAIL."],"origen_catalogo":"Dependencias del estado de la base de datos","motivo":"El paso 2 abre un correo en FAIL que nadie ha creado dentro del escenario"}`
- ❌ INCORRECTO: `No he encontrado nada ✅` (token no exacto), `{"tipo":"VAL","regla":"validar en validateInsert…"}` (vocabulario técnico), `{"tipo":"HU","titulo":"Como Profesor quiero publicar notas…"}` en una spec sin nada de notas (inventa funcionalidad), `{"propuesta":["Prepara los datos necesarios"]}` (el paso propuesto sigue siendo genérico), pasos con el usuario `pepe@test.com` (cuenta inventada, no es de los datos de demo), prosa alrededor de las líneas JSONL (no parseable).

---

## 7. Fase 3 — Revisar (validación y corrección)

Cuándo se ejecuta → §2.4. Trabaja sobre la spec **en su estado actual**, **todos** sus ficheros. **`design-guidelines.md` NO se valida**: las validaciones de abajo **MUST NOT** aplicársele. **REQUIRED**: si no se leyó en la Fase 2, lee `<plantilla-activa>/README.md` (y lo que referencie) antes de validar; todo se contrasta contra el README, **no** contra una estructura memorizada. **MUST** preservar la intención (§2.4).

### 7.1 Validaciones, en este orden

1. **Estructura**: frontmatter del contrato fijo (`type: specification` y `template: <plantilla>`; si falta `template:`, añádelo tras confirmarla en §4.0 regla 3); apartados de primer nivel en su orden, sin inventados; cada secundario sigue su plantilla. **Correspondencia índice ↔ ficheros** según el README (si falta fichero o entrada, pregunta antes de crear/borrar). Ningún placeholder `<…>` ni comentario `<!-- … -->` sobrevive (corrección mecánica). Apartado obligatorio ausente en "solo review" → **MUST NOT** regenerarlo en silencio: repórtalo y pregunta si completarlo (Fase 2) o dejar `*(pendiente)*`.
2. **Conformidad por apartado** — **REQUIRED: elemento a elemento, no por muestreo**, contra lo que el README define (contenido, formato, atributos, clasificación, agrupaciones, autosuficiencia):
   - Elemento en **categoría equivocada** → **MUST** preguntar antes de moverlo (recibe el siguiente número libre del prefijo destino; el origen queda hueco).
   - Elemento que **presupone datos o estado** que la guía exige preparar → **MUST NOT** inventar lo que falta: pregunta y completa.
   - Elemento **huérfano** o **agrupación vacía** → pregunta.
   - **`AllowProperties`** (si la plantilla lo prevé): cumple las reglas de redacción del README. Falta el apartado o una acción modificadora sin declarar → pregunta antes de completar.
3. **Identificadores**: conformes al README (formato y **ámbito**). La comprobación abarca **toda la spec a la vez**, aunque cada ID se valide en su ámbito.
   - **Malformados** → formato canónico (mecánico).
   - **Duplicados** (aunque estén en ficheros distintos) → pregunta si fusionar o renumerar el segundo al siguiente libre.
   - **Huecos** → pregunta si intencionados (se conservan) o errata. Con `design/` hermana, **MUST NOT** renumerar.
   - **Sin ID** → siguiente libre de su prefijo (mecánico).
4. **Prohibiciones** (§2.3) — busca cada una y corrige (si es inequívoco) o reporta.
5. **Coherencia interna** (también **entre ficheros**):
   - Toda **referencia cruzada** **MUST** existir donde la guía lo define (incluidos los estados): cada elemento citado en escenarios, seguridad u otro fichero tiene su secundario; cada estado usado por una regla está declarado; cada secundario está enlazado desde el índice y al revés.
   - Cada rol **MUST** coincidir con los tipos de usuario y cargos de `CLAUDE.md`; rol no listado → pregunta si es nuevo o errata.
   - El **alcance por centro** de cada rol en Seguridad **MUST** ser coherente con las reglas de visibilidad. No hay flag global de multicentro: el alcance va en cada rol.

### 7.2 Checklist final

- [ ] ¿Apartados del índice según el README, en orden y ninguno inventado?
- [ ] ¿Cada entrada del índice tiene su secundario y al revés (sin huérfanos)?
- [ ] ¿Cada secundario sigue la plantilla que le asigna el README?
- [ ] ¿No sobrevive ningún placeholder `<…>` ni comentario `<!-- … -->`?
- [ ] ¿Cada elemento está bajo el padre y con el anidamiento que exige el README (sin agrupaciones que no contemple)?
- [ ] ¿Cada apartado es conforme **elemento a elemento** al README?
- [ ] ¿Cada ID conforme (prefijo, formato, ámbito), sin duplicados, huecos no justificados ni renumeraciones (§2.5)?
- [ ] ¿`AllowProperties`, si la plantilla lo prevé, cumple sus reglas de redacción?
- [ ] ¿Libre de las prohibiciones de §2.3?
- [ ] ¿Seguridad declara **solo los roles con acceso**, cada uno con su **alcance por centro**, sin faltar ninguno que el negocio necesita (§6.1)?
- [ ] Si la plantilla organiza el trabajo en unidades que dependen unas de otras (sistemas/subsistemas…), ¿no hay dependencias circulares?
- [ ] ¿Coherencia interna (§7.1.5) correcta?
- [ ] ¿No queda ninguna ambigüedad de **negocio**? (Si la hay, vuelve a la Fase 2.)

**LIMIT**: máximo **3 iteraciones** de corrección. Si siguen fallando ítems, documenta las inconsistencias residuales y avísalo en el informe de la Fase 4.

---

## 8. Fase 4 — Guardar e informar

**REQUIRED**: guarda directamente al terminar. **MUST NOT** mostrar el borrador completo ni pedir aprobación previa.

> **Ruta:** todos los ficheros **directamente en la carpeta de la iniciativa**, con los nombres que define `<plantilla-activa>/README.md`. En modo "nueva", crea `.sdd/drafts/{nombre-fechado}/` (§4.2). **No** se crean subcarpetas. **Nunca** en la raíz del proyecto ni en otra ubicación.

1. Escribe cada fichero con `Write` (sobrescribe; **MUST NOT** conservar copias previas). Un elemento eliminado borra su secundario. En "solo review" sin cambios en un fichero, **MUST NOT** reescribirlo.
2. **Solo el índice** lleva frontmatter; **MUST** empezar así. `{plantilla}` (**nunca** una ruta): spec existente con clave → su valor **verbatim** aunque haya `--template-dir=`; spec nueva → carpeta elegida en §4.0 sin el prefijo `template-`, o `external` si la carpeta activa es externa; spec existente sin clave → la confirmada en §4.0 regla 3.

```
---
type: specification
template: {plantilla}
---

{contenido del índice}
```

3. Los secundarios **MUST NOT** llevar frontmatter: empiezan por su título, como indique el README.
4. **`design-guidelines.md` (OPCIONAL, fuera de la spec):** si en §6.3 se acumuló **al menos una** guía, escríbelo con `Write` en la carpeta de la iniciativa. Si no, **MUST NOT** crearlo.
   - Empieza **siempre** con el frontmatter `type: design-guidelines` y las guías como **lista de viñetas** en lenguaje libre (aquí **SÍ** se admite vocabulario técnico):

     ```
     ---
     type: design-guidelines
     ---

     - <guía de diseño 1>
     - <guía de diseño 2>
     ```

   - **MUST NOT** enlazarlo desde el índice ni numerar sus guías con IDs de la spec (`HU-`, `VAL-`, …).
   - En «refinar», si existía (del skill o del usuario), reescríbelo **conservando** las previas y **añadiendo** las nuevas sin duplicar. Sin guía nueva ni cambio, **MUST NOT** reescribirlo.

### 8.1 Informe de cierre

Si hubo review:

```
Especificación funcional guardada en .sdd/drafts/{carpeta-iniciativa}/
  - {índice}
  - {ficheros secundarios} (N)
  - design-guidelines.md (N guías)   ← solo esta línea si se creó/actualizó

Review:
  - Correcciones mecánicas aplicadas (N): <lista corta>
  - Decisiones tras preguntar al usuario (N): <lista corta>
  - Puntos del checklist aún abiertos (N): <lista corta con motivo>

Para generar el diseño (estructura de clases, vistas, acciones y tests E2E) ejecuta:
  /sdd-designer .sdd/drafts/{carpeta-iniciativa}/specification.md
```

Si fue "solo review" y la spec ya estaba conforme:

```
specification.md ya está conforme. No se ha modificado nada.
```

**MUST NOT** lanzar `/sdd-designer` tú mismo.

---

## 9. Quick Guidelines

- **Focus on WHAT** necesita el negocio: regla de oro del supervisor sin formación técnica (§2.1).
- La **historia de usuario va embebida** en la spec; el skill **se puede invocar varias veces**.
- **MUST** preguntar el modo y, sobre spec existente, **SIEMPRE** si **revisar** además de **mejorar**; son preguntas administrativas → `AskUserQuestion` (§2.2).
- **Plantillas por descubrimiento** (§4.0): el skill las lista, no las conoce; `external` nunca es una ruta y hace obligatorio el flag en todas las etapas; **MUST NOT** mezclar arquitecturas.
- **CRITICAL — conversar mucho** (Fase 2): nunca `AskUserQuestion`; **LIMIT: una pregunta por mensaje**; guard del mensaje vacío; sin límite de rondas; postura crítica (§2.6); nunca inventes dudas de negocio ni el acceso de un rol no mencionado.
- **Revisar** (Fase 3) preserva la intención; **LIMIT**: 3 iteraciones.
- Spec **multi-fichero**; **CRITICAL — toda la estructura la define `<plantilla-activa>/README.md`**; **MUST NOT** asumir ficheros ni copiar la guía o el ejemplo.
- **IDs estables** (§2.5): nunca se renumeran; con `design/` hermana, prohibido.
- **MUST NOT** incluir las prohibiciones de §2.3; única excepción `AllowProperties` donde la plantilla lo prevea.
- **`design-guidelines.md`** (§6.3 + §8 paso 4): válvula de escape; solo si hay al menos una guía; **MUST NOT** inventar; se conservan las previas.
- **Barrido de completitud** (§6.4): etapas en orden; subagentes en paralelo en una única respuesta; contrato por columna, nunca por nombre; el usuario acepta o descarta; **LIMIT**: una ronda.
- **Fuera del barrido, generación por agente único**, sin aprobación previa.

---

## 10. Apéndice A — Override de rutas (versatilidad y testing)

- `--template-dir=<ruta>` — carpeta de plantillas alternativa. **MUST** contener un `README.md`; si falta → **ERROR** y detente. Prioridad sobre §4.0 salvo la mezcla prohibida (§4.0 regla 6). Cambia **solo** la carpeta activa de esta invocación: **MUST NOT** reescribir `template:` (§4.0 regla 7). Carpeta **externa** → la clave vale `external` (§1.2) y el flag **MUST** repetirse en todas las etapas del pipeline (§4.0 regla 4).
- `--out=<ruta>` — carpeta de salida explícita en vez de la de la iniciativa.
- `--root=<ruta>` — raíz alternativa a `.sdd/drafts/`; las rutas relativas se resuelven contra ella.

En uso normal no se especifican.
