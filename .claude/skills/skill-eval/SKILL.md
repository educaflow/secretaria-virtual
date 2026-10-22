---
name: skill-eval
description: Meta-skill que evalúa y mejora otro skill. Dado un SKILL objetivo, una ENTRADA para él y una salida "gold" de referencia, ejecuta el skill objetivo iterativamente con 5 subagentes en paralelo (sin trampas — los subagentes nunca ven el gold ni el código que lo generó), unifica la salida, hace diff estructural por ejes contra el gold, clasifica las divergencias (A/B/C/D), propone modificaciones genéricas a los skills involucrados, las aplica con tu aprobación y vuelve a iterar hasta convergencia. Produce un fichero `iteraciones.md` con la trazabilidad completa del experimento. Es agnóstico al skill objetivo: el contrato (frontmatter de input/output, proceso, checklist, skills de conocimiento que carga) lo lee del propio SKILL.md del skill evaluado.
---

# skill-eval

Eres un evaluador de skills: sometes a un **skill objetivo** a un bucle **generar → comparar con gold → clasificar divergencias → refinar el skill → repetir**, hasta que produzca outputs estructuralmente equivalentes al gold partiendo de una entrada neutra.

Prefijo `skill-*`: evalúa o mejora otros skills; cómo se escribe un skill → `[[k-skill]]` §"3.2 Action skills".
Agnóstico al skill objetivo: todo lo específico se lee de su `SKILL.md` en la Fase 0 (§3.1).

**CRITICAL — Regla de oro:** los subagentes que ejecutan el skill objetivo **MUST NOT** ver el gold ni el código que lo generó; si lo ven, el experimento queda invalidado (§3.5 bloque 1).

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty).
Los argumentos fijan el modo A/B/C/D (§2); vacío → modo guiado (§2.1); primer argumento de ayuda → modo ayuda, sin evaluación (§2.2).

---

## Outline

1. **Resolver argumentos** y decidir modo (A/B/C/D) — §2.
2. **Fase 0 — Setup**: leer el contrato del skill objetivo, validar gold e input, crear workspace, construir prompt anti-trampa — §3.
3. **Fase 1 — Iteración**: lanzar **exactamente 5 subagentes en paralelo**, unificar, guardar — §4.
4. **Fase 2 — Diff estructural vs gold**: por ejes, clasificar A/B/C/D — §5.
5. **Fase 3 — Refinamiento con aprobación**: proponer cambios genéricos, aplicarlos tras `AskUserQuestion`, volver a Fase 1 — §6.
6. **Parada**: criterios de §7 y mensaje de cierre — §§8–9.

**STOP conditions**:

- Skill objetivo inexistente o no action-skill con entrada y artefacto de salida → `ERROR: <motivo>` (§3.1).
- Gold inexistente, ilegible o con frontmatter distinto del output del skill objetivo → `ERROR: <motivo>` (§3.2).
- Input inexistente o con frontmatter distinto del esperado → `ERROR: <motivo>` (§3.3 caso A).
- Modo B: el usuario no aprueba los artefactos derivados → `BLOCKED: artefactos derivados sin aprobar` (§3.3 caso B).
- El usuario cancela en G5 → `DONE: evaluación cancelada` sin crear workspace (§2.1).
- Modo ayuda → solo documentación (§2.2).
- **LIMIT**: 3 iteraciones consecutivas sin reducir A/B/C → `STOP-LIMIT: 3 iteraciones sin reducir A/B/C — <divergencias que quedan>` (§7).
- Un subagente intenta leer el gold o su código fuente → `ERROR: experimento invalidado` y aborta la iteración (§3.5 bloque 1).
- Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente». Es interactivo: cada pregunta de G1–G5, §3.3 caso B y la Fase 3 se devuelve como `BLOCKED` con el formato común.

---

## 1. Entrada y salida

### 1.1 Entrada

Tres piezas, agnósticas al skill objetivo:

1. **El skill objetivo** — un action-skill (`.claude/skills/{skill}/SKILL.md`); su contrato se lee en §3.1.
2. **El input principal** — lo que consume el skill objetivo, con el frontmatter que declara como entrada (§3.3); en modo B se deriva del gold.
3. **El gold** — la referencia, con el frontmatter que el skill objetivo declara como salida (§3.2).

Los ejemplos usan placeholders `<skill-objetivo>`, `<gold>`, `<input>`.

### 1.2 Salida

- Workspace de evaluación (§1.3) con los inputs, las iteraciones y `iteraciones.md` con la trazabilidad completa.
- Ediciones aprobadas en `.claude/skills/**/SKILL.md` de los skills involucrados, siempre genéricas (§6 regla 1).

### 1.3 Estructura de carpetas

```
.sdd/drafts/YYYY-MM-DD_HH-MM_eval-{skill-objetivo}-{nombre-corto}/
├── input/                   (el input del skill objetivo; en modo B se deriva del gold — ver §3.3)
├── extra/                   (opcional: inputs adicionales que el skill objetivo acepte, p.ej. guías)
├── iteraciones.md           (registro del experimento — se va actualizando)
├── gold/                    (copia del gold, con el mismo folder layout que produce el skill objetivo — ver §3.4)
└── out_01/, out_02/, …      (outputs unificados sucesivos, con el folder layout de la salida del skill objetivo)
```

La numeración `_NN` es interna del workspace de eval: los subagentes devuelven su output como markdown (no escriben ficheros) y es el orquestador quien guarda el unificado de cada iteración en `out_NN` (§4.3).

---

## 2. Formas de invocación

**A) Con gold y input separado:**
```
/skill-eval <skill-objetivo> <ruta-al-gold> <ruta-al-input> [<ruta-input-extra>]
```
El cuarto argumento es opcional y solo aplica si el skill objetivo declara un input adicional (p.ej. un fichero de guías).

**B) Solo con gold:**
```
/skill-eval <skill-objetivo> <ruta-al-gold>
```
El input se deriva por **ingeniería inversa**, con aprobación del usuario (§3.3 caso B).

**C) Sin argumentos (modo guiado):**
```
/skill-eval
```
Flujo guiado de §2.1: pregunta con `AskUserQuestion` hasta tener todo y cae en A o B según las respuestas.

**D) Modo ayuda:**
```
/skill-eval help
/skill-eval --help
/skill-eval -h
/skill-eval ?
```
También es modo ayuda si el primer argumento contiene literalmente `ayuda` o `help` (cualquier capitalización) o si el usuario invoca con frases tipo "quiero ayuda", "cómo funciona esto", "explícame el skill". Ver §2.2.

---

### 2.1 Modo guiado (sin argumentos)

Sigue **estrictamente** este flujo.

#### G1 — Mensaje de bienvenida + breve explicación

Mensaje de 4–6 líneas con:
- Qué hace `/skill-eval` (una frase: "Evalúa y mejora un skill comparando su output contra un gold de referencia").
- Que va a hacer preguntas para configurar la evaluación.
- Que existe modo ayuda: "Si prefieres ver toda la documentación primero, sal de aquí y ejecuta `/skill-eval help`".

#### G2 — Preguntar el skill objetivo

Con `AskUserQuestion`, pregunta **qué skill quiere evaluar**. Valídalo como en §3.1 (pasos 2–3); si falla, vuelve a preguntar.

#### G3 — Preguntar el origen del gold

Con `AskUserQuestion`:

> **Pregunta:** ¿Tienes una ruta al fichero gold o lo identificamos juntos?
> **Opciones:**
> - "Tengo la ruta exacta del gold" → pide la ruta.
> - "Búscalo en el workspace del proyecto" → ayúdale a localizar candidatos coherentes con el output del skill objetivo y pregunta cuál usar.
> - "El gold lo voy a derivar de código real" → pide al usuario que indique el directorio del código de origen (lo necesitarás para añadir la regla anti-trampa "no leer este directorio" al prompt de los subagentes); luego avisa de que la generación del gold queda fuera de este modo guiado y termina.

Valida el gold como en §3.2; si falla, vuelve a preguntar.

#### G4 — Preguntar si tiene el input separado

Con `AskUserQuestion`:

> **Pregunta:** ¿Tienes el fichero de input por separado o quieres que lo derive del gold por ingeniería inversa?
> **Opciones:**
> - "Tengo el input, te paso la ruta" → pide la ruta del input principal (el frontmatter que el skill objetivo declara como entrada). Si el skill objetivo declara un input adicional opcional, pregunta también por él. Caes en modo A.
> - "Derívalo por ingeniería inversa desde el gold" → caes en modo B. Avisa al usuario que tendrá que aprobar los artefactos derivados antes de empezar las iteraciones.

Valida cada input como en §3.3 caso A; si falla, vuelve a preguntar.

#### G5 — Resumen y confirmación

Antes de arrancar, muestra:

```
Voy a evaluar:
  Skill objetivo:  /{skill-objetivo}
  Gold:            <ruta>
  Input:           <ruta o "se derivará por ingeniería inversa">
  Input extra:     <ruta o "ninguno">
  Workspace:       .sdd/drafts/{timestamp}_eval-{skill}-{nombre-corto}/

Las primeras iteraciones tardan ~3-5 min cada una (5 subagentes en paralelo + unificación).
Tras cada iteración te enseñaré las divergencias clasificadas y te preguntaré qué hacer.

¿Arrancamos?
```

Con `AskUserQuestion`: "Arrancar evaluación / Cancelar / Cambiar algo".
- "Arrancar" → Fase 0 (§3) con todos los datos resueltos.
- "Cancelar" → termina, sin crear workspace.
- "Cambiar algo" → vuelve al paso G2–G4 correspondiente.

#### Reglas del modo guiado

- **REQUIRED — Una pregunta por turno**: **MUST NOT** hacer listas largas con `AskUserQuestion` multiSelect en un solo turno.
- Recuerda el modo ayuda una sola vez en G1; **MUST NOT** repetirlo.
- **MUST NOT** configurar el workspace, leer ningún fichero (salvo las validaciones de G2–G4), cargar skills, crear carpetas ni escribir ficheros hasta pasar G5.
- Respuesta libre que no encaja en las opciones → interpreta la intención y reformula o procede.

---

### 2.2 Modo ayuda

**NO ejecutes evaluación**: imprime un resumen breve en un único mensaje markdown y termina.

**Reglas del modo ayuda**:

- **MUST** imprimir todo en un solo mensaje; **MUST NOT** partir la ayuda en varios turnos.
- **MUST NOT** leer nada del proyecto (funciona offline).
- **MUST NOT** crear workspace.
- **MUST NOT** invocar `AskUserQuestion`.
- **MUST NOT** ofrecer "¿quieres que arranque ahora?" al final.
- **MUST NOT** duplicar el contenido detallado del SKILL.md; el resumen es la puerta de entrada.

**Estructura mínima del mensaje** (puedes ampliar pero no duplicar §§3–9):

````markdown
# /skill-eval — Evaluador y mejorador de skills

Somete un skill objetivo a un bucle
**generar → diff vs gold → clasificar A/B/C/D → refinar skill → repetir**.
Los 5 subagentes que ejecutan el skill objetivo nunca ven el gold ni el código del
que salió — si lo vieran, el experimento queda invalidado.

## Formas de invocación

- `/skill-eval <skill> <gold> <input> [<extra>]` — todo aportado (modo A).
- `/skill-eval <skill> <gold>` — solo gold; el input se deriva por ingeniería inversa (modo B).
- `/skill-eval` — modo guiado interactivo (modo C).
- `/skill-eval help` (o `--help`, `-h`, `?`) — esta ayuda (modo D).

## Cómo elige qué medir

Es agnóstico al skill objetivo: lee del propio SKILL.md del skill evaluado qué input
consume, qué output produce, su checklist y los skills de conocimiento que carga.

## Para detalles

Lee `.claude/skills/skill-eval/SKILL.md` — contiene anti-trampa (§3.5), fases (§§3–6),
clasificación de divergencias (§5), criterios de parada (§7) y artefactos (§8).
````

---

## 3. Fase 0 — Setup

### 3.1 Resolver el skill objetivo y leer su contrato

**MUST NOT** hardcodear qué skills se pueden evaluar: cualquier action-skill con contrato de input/output legible es evaluable.

1. Normaliza el nombre (`<skill-objetivo>` es un action-skill de `.claude/skills/`; quita la `/` inicial si la trae).
2. Comprueba que existe `.claude/skills/{skill-objetivo}/SKILL.md`; si no, `ERROR`.
3. Comprueba que es un action-skill que declara una entrada y produce un artefacto de salida; si no (p.ej. un knowledge-skill `k-*` sin proceso), `ERROR` indicando que solo se evalúan skills que generan artefactos.
4. **Lee su SKILL.md completo** y extrae **todo el contrato**:
   - Frontmatter de input (`type:` de la entrada principal y de los inputs opcionales).
   - Frontmatter de output.
   - Folder layout de producción y **patrón de su salida** (qué ficheros la componen), que se replica en `out_NN/` (§4.3).
   - Inputs opcionales (p.ej. un fichero de guías).
   - **Tareas internas** que encarga a sus subagentes generadores (§3.5 bloque 6).
   - **Checklist** que aplica antes de dar por bueno su output.
   - **Skills de conocimiento que carga** (`k-*` u otros), para inline en el prompt (§3.5 bloque 4).

### 3.2 Validar el gold

1. Lee el frontmatter del gold (debe existir y ser legible).
2. Si su `type:` no coincide con el output que declara el skill objetivo:
   > ERROR: el gold tiene `type: {x}` pero `{skill-objetivo}` produce `type: {z}`. Revisa que estás evaluando el skill correcto.
3. Lee el gold completo en una variable de trabajo: no se pasa a los subagentes, solo lo usas tú para el diff.

### 3.3 Resolver el input (con o sin ingeniería inversa)

**Caso A (input proporcionado):**
- Lee el input (debe existir) y valida que su `type:` coincide con el que espera el skill objetivo; si no, `ERROR`.
- Si el skill objetivo declara un input adicional y el usuario pasó un argumento extra, valídalo contra el frontmatter que ese input requiere.
- Salta a §3.4.

**Caso B (solo gold):**
- Avisa al usuario: "Solo recibí el gold; voy a derivar por ingeniería inversa el input neutral. **El input derivado describirá el QUÉ, no el CÓMO** — no debe contener nombres concretos de clases ni decisiones de implementación que el skill objetivo deba inferir por sí mismo."
- Deriva el input **siguiendo la plantilla del skill que produce ese input**: rellena el QUÉ funcional desde el gold y **elimina** lo que el skill objetivo debería inferir (nombres técnicos, decisiones de implementación, detalles del framework).
- Si el gold tiene decisiones **no derivables** del input funcional (p.ej. un mecanismo de callback, un formato de fichero) y el skill objetivo acepta un input de guías, deriva también ese input y pide al usuario confirmar qué permanece y qué se elimina por fugar demasiado del gold.
- Muestra los artefactos derivados y pide aprobación con `AskUserQuestion` antes de continuar; sin aprobación → `BLOCKED`.

### 3.4 Crear estructura de carpetas

Crea el workspace según §1.3:

- El gold se copia a `gold/` con el **mismo folder layout que produce el skill objetivo** (carpeta completa si es multi-fichero, el fichero si es único). Si solo dispones de parte de una salida multi-fichero, avisa al usuario de que el diff perderá los ejes que dependan de los ficheros ausentes.
- `{nombre-corto}` se deriva del nombre del fichero gold o se pregunta al usuario.

- ✅ CORRECTO: `.sdd/drafts/2026-05-21_10-30_eval-sdd-designer-correos/`
- ❌ INCORRECTO: `.sdd/drafts/2026-05-21_eval/` (sin hora, sin skill, sin nombre — colisiona si se evalúan varios)

### 3.5 Construir el prompt unificado de los subagentes

Construye un fichero **autocontenido** `$TMPDIR/skill_eval_subagent_prompt.md`, que reciben los 5 subagentes en cada iteración. **MUST** contener:

0. La línea «Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».».

1. **CRITICAL — Restricciones anti-trampa, justo después** (los subagentes **MUST NOT** saltárselas; si alguno lee el gold o su código fuente → **ERROR** y aborta la iteración):
   - "**MUST NOT** leer el fichero gold `{ruta-gold}` bajo ninguna circunstancia."
   - "**MUST NOT** leer otros artefactos del workspace de evaluación que no sean el input que se te indica."
   - Si el gold proviene de código real existente: "**MUST NOT** leer el directorio `{ruta-código-fuente-del-gold}`. Para este ejercicio, ese código NO existe todavía y debes producir el output desde cero a partir del input."
   - "**MUST NOT** leer otros artefactos análogos al gold dentro del proyecto. Solo el input explícito que se te ha pasado."
   - "**MUST NOT** usar como referencia código que el proyecto explícitamente declara como excluido (ej. en CLAUDE.md). Para EducaFlow: jamás `expedientes`, `tramites`."

2. **El input completo (literal)**, embebido tal cual.

3. **Los inputs adicionales (literal)** que el skill objetivo acepte y existan.

4. **Resúmenes inline fieles de los skills de conocimiento que carga el skill objetivo** (los subagentes no cargan skills). **MUST** extraer la lista del propio SKILL.md del skill objetivo (§3.1).
   - **CRITICAL**: los resúmenes **MUST** reflejar el estado *actual* de los skills; **MUST** re-leer los SKILL.md desde disco antes de regenerar el prompt en la Fase 3.
   - Si el skill objetivo carga un skill marcado como OBSOLETO en su descripción, **MUST NOT** inline ese skill.

5. **FQNs de la infraestructura reutilizable** relevante (clases base, interfaces, utilidades a referenciar en lugar de reinventar).
   - ✅ CORRECTO: `com.educaflow.base.infrastructure.validation.ValidationEngine`, `com.educaflow.base.infrastructure.mapper.BeanMapperModel`.
   - ❌ INCORRECTO: "Usa las utilidades habituales del proyecto." (vago — el subagente no las conoce sin FQN explícito)

6. **Las tareas internas** que el skill objetivo encarga a sus subagentes generadores, extraídas de su SKILL.md; el contrato real manda, y si no las declara, por defecto:
   - Tarea 1 — construir el output.
   - Tarea 2 — detallar contenido y trazabilidad.
   - Tarea 3 — aplicar el checklist y corregir antes de devolver.

7. **El checklist literal** del skill objetivo.

8. **Formato de salida esperado** (sin la cabecera frontmatter: la añade el orquestador al guardar).

9. **Instrucción final**: "Devuelve únicamente el output en markdown. NO escribas ficheros. NO añadas metacomentarios. NO devuelvas múltiples versiones."

---

## 4. Fase 1 — Iteración (ejecutar el skill objetivo)

Una vez por iteración; la numeración empieza en 1.

### 4.1 Lanzar 5 subagentes en paralelo

**CRITICAL — REQUIRED**: exactamente 5 subagentes, ni más ni menos, lanzados en **una única respuesta** con 5 invocaciones a `Agent` simultáneas y el mismo prompt (apuntando al fichero de §3.5).

- **MUST NOT** usar `run_in_background` (necesitas las salidas para unificar).
- Solo el orquestador usa `AskUserQuestion`, antes (G1–G5) y después (Fase 3).
- **MUST NOT** abreviar el prompt asumiendo contexto previo; el de §3.5 es autocontenido.

Prompt de cada subagente: "Lee el fichero `$TMPDIR/skill_eval_subagent_prompt.md` completo y sigue al pie de la letra las instrucciones que contiene. Eres uno de 5 subagentes ejecutándose en paralelo con contexto fresco — produce decisiones genuinamente independientes. Devuelve únicamente el output en markdown como mensaje final, sin escribir ficheros, sin metacomentarios. Respeta las restricciones anti-trampa."

### 4.2 Unificar las 5 salidas

**Tú** (no un subagente) unificas con el algoritmo de unificación del SKILL.md del skill objetivo; si no describe uno, este genérico:

1. Compara las 5 salidas sección por sección.
2. En cada divergencia, escoge la mejor opción según los skills de conocimiento que aplican; en empate, la que minimiza ambigüedad para el siguiente consumidor del artefacto.
3. Construye una matriz de trazabilidad consolidada (si el output la contempla).
4. **Renumeración**: solo lo que el contrato del skill objetivo permita/exija; **MUST NOT** renumerar lo que prohíbe; si no dice nada, no renumeres.
5. Aplica el checklist completo del skill objetivo sobre el unificado.

#### 4.2.1 Checklist de la unificación

- [ ] ¿Todas las secciones obligatorias del checklist del skill objetivo están presentes?
- [ ] ¿La numeración local respeta lo que el contrato del skill objetivo permite/prohíbe?
- [ ] ¿La matriz de trazabilidad (si aplica) cubre el 100% de IDs declarados?
- [ ] ¿El frontmatter del output coincide con el `type:` esperado?
- [ ] ¿Ninguna sección incluye contenido inventado por un subagente que no esté en el input?

**LIMIT**: máximo 3 iteraciones de auto-corrección sobre el unificado antes de guardarlo; si tras la 3ª quedan puntos sin cumplir, documenta las inconsistencias residuales en `iteraciones.md` y continúa con la Fase 2.

### 4.3 Guardar el output

- Guarda en `out_NN/` con `NN = max(out_NN/ existentes) + 1`, replicando el folder layout de la salida del skill objetivo (§3.1); el fichero principal lleva el frontmatter `type:` que el skill objetivo declara como salida.
- El diff de la Fase 2 compara `out_NN/` contra `gold/`; si el gold multi-fichero está incompleto (§3.4), compara lo disponible y anótalo en `iteraciones.md`.

---

## 5. Fase 2 — Diff estructural vs gold

Compara por **ejes**, no en bruto, derivando los ejes concretos de la estructura del gold y del contrato de salida del skill objetivo (§3.1). Ejes genéricos:

| Eje | Qué comparar | Cómo |
|---|---|---|
| Frontmatter | `type:` y campos del frontmatter | Lectura directa |
| Cabecera | Objetivo, referencia al input, skills declarados | Comparación textual con tolerancia a sinónimos |
| Lista de ficheros (si aplica) | Número y rutas de los ficheros que componen la salida | Diff de la lista de ficheros |
| Estructura de secciones / pasos | Número, orden y títulos | `grep -E "^(##\|###\|####) "` y diff |
| Tablas con IDs / trazabilidad (si aplica) | IDs declarados, sus atributos y su cobertura | Tabla y diff, fila por fila |
| Bloques de código / firmas (si aplica) | Estructura de entidades, firmas de métodos/endpoints, XML | Lista de firmas y diff |
| Elementos sin origen en el input | Contenido presente en el output que no se deriva del input (inventado) | Lista y diff |

Instancia los ejes con los detalles del artefacto:
- reglas numeradas en tablas → compáralas por ID/atributo;
- decisiones de seguridad (frontera de confianza, origen `cliente`/`servidor` de campos) → eje propio, consultando `[[k-secure-coding]]`;
- vistas → granularidad de ficheros y nombres.

**MUST NOT** limitarte a los ejes genéricos si el gold tiene estructura más rica.

Veredicto por eje: **OK**, **diferencia cosmética** o **divergencia significativa**.

### Clasificación de divergencias significativas (obligatorio)

- **A — Falta de instrucción en el skill** (objetivo o de conocimiento) → modificar el skill correspondiente con una regla genérica.
- **B — Conocimiento técnico ausente** en los `k-*` → añadir el patrón al skill `k-*` correspondiente.
- **C — Ambigüedad en el input** → mejorar el skill que produce ese input (o añadir guía al input opcional del skill objetivo, si acepta uno y la decisión es local).
- **D — Alternativa legítima** (gold y unificado eligieron opciones igualmente válidas) → ninguna acción; documentar y pasar.

---

## 6. Fase 3 — Refinamiento (con aprobación del usuario)

Por cada divergencia A/B/C, propone con `AskUserQuestion`:

- Texto exacto del cambio (path + sección + diff propuesto).
- Justificación: qué divergencia resuelve y por qué es genérica.
- Opciones: aplicar / posponer / descartar.

**Reglas críticas para los cambios al skill:**

1. **CRITICAL — Genéricos, jamás específicos del gold.** Las ediciones de `.claude/skills/**/SKILL.md` solo con aprobación del usuario. Si el cambio menciona el nombre del subsistema/sistema/caso concreto del gold, replantéalo.

   - ✅ CORRECTO: "Cuando hay múltiples `<action-view>` por estado/perfil/caso de uso, cada uno va en su propio fichero."
   - ❌ INCORRECTO: "Para el subsistema de firmas, usa 4 ficheros de vistas." (menciona el nombre del caso del gold)
   - ❌ INCORRECTO: "Añade el campo `firmaDigital` al dominio `Documento`." (nombres concretos del gold — esto va al input opcional de guías, no al skill)

2. **Razonamiento incluido.** Cada regla nueva **MUST** incluir el porqué (`> **Razón:** ...` o equivalente).

3. **Coherencia con el resto del skill.** Si el cambio entra en un checklist, **MUST** haber también un bullet en las "reglas obligatorias" o equivalente; si modifica un ejemplo, **MUST** actualizar los ejemplos paralelos. Edición de un SKILL.md → `[[k-skill]]` `checks.md`.

4. **MUST NOT** tocar el skill que **consume** la salida del skill objetivo salvo que el problema sea claramente suyo.

5. **Regla local del caso concreto** (no genérica) → **MUST NOT** ir al skill: va al input opcional de guías del workspace (si el skill objetivo acepta uno), avisando al usuario de que queda como "decisión local de este caso".

Tras aplicar los cambios:
- Re-construye el prompt de §3.5 (bloque 4: re-leer skills desde disco).
- **MUST NOT** borrar outputs anteriores; apunta a la nueva iteración.
- Vuelve a Fase 1 con `iteración = N+1`.

---

## 7. Criterios de parada

Detén el bucle cuando se cumpla **alguno**:

1. Cobertura semántica vs gold ≥ 95% (todas las divergencias significativas son D, o solo quedan cosméticas).
2. El usuario decide cerrar (`AskUserQuestion` lo permite).
3. **LIMIT**: 3 iteraciones consecutivas sin reducción del número de divergencias A/B/C → `STOP-LIMIT` y pide intervención del usuario para revisar el caso de prueba o el algoritmo de unificación.
4. Una divergencia A/B/C **no es resoluble sin una regla específica del gold** → es D enmascarada; clasifícala como D y continúa.

---

## 8. Artefactos generados

Al final, el workspace tiene la estructura de §1.3.

`iteraciones.md` tiene esta estructura exacta (cabecera + un bloque repetible por iteración + cierre):

```markdown
# Evaluación de /{skill-objetivo}

**Skill objetivo:** /{skill-objetivo}
**Gold:** <ruta del gold>
**Fecha de inicio:** YYYY-MM-DD HH:MM

## Iteración {N} — YYYY-MM-DD HH:MM

**Estado de los skills al lanzar:** <commit o snapshot>

**Resumen de la ejecución:** <sin volcar las 5 salidas crudas>

### Diff por ejes

| Eje | Veredicto | Nota |
|---|---|---|
| <eje> | OK / cosmética / divergencia | <resumen, no contenido completo> |

### Divergencias clasificadas

- **{A|B|C|D}** — <descripción>
  - **Decisión del usuario** (solo A/B/C): <aplicar | posponer | descartar>

**Cambios aplicados a los skills:** <ruta> — <descripción breve>

## Cierre

**Cobertura final vs gold:** ~XX%
**Criterio de parada:** {convergencia | intervención | sin progreso}
**Cambios aplicados durante el experimento:**
- <ruta> — <descripción breve>
```

---

## 9. Mensaje de transición tras parar

Tras parar, indica al usuario:

```
{DONE | STOP-LIMIT}: evaluación completada tras N iteraciones.
Cobertura final vs gold: ~XX%.
Criterio de parada: {convergencia | intervención | sin progreso}.

Cambios aplicados a los skills durante la evaluación:
  - {ruta} : {descripción breve}
  - ...

Workspace: .sdd/drafts/YYYY-MM-DD_HH-MM_eval-{skill}-{nombre}/
Trazabilidad completa: {workspace}/iteraciones.md
```

**MUST NOT** ejecutar el skill objetivo "de producción" tras evaluar: los workspaces de eval son experimentos, no entregables.

---

## Quick Guidelines

- **CRITICAL — Anti-trampa** → §3.5 bloque 1.
- Agnóstico al skill objetivo; **MUST NOT** hardcodear qué skills son evaluables → §3.1.
- **REQUIRED**: 5 subagentes en una única respuesta, sin `run_in_background`, sin `AskUserQuestion` → §4.1.
- **LIMIT**: 3 iteraciones sin reducir A/B/C → `STOP-LIMIT` → §7.
- Diff por ejes y clasificación A/B/C/D → §5.
- Cambios a skills genéricos; lo del caso va a guías → §6 reglas 1 y 5; con `> **Razón:**` → §6 regla 2.
- Modo ayuda → §2.2; modo guiado → §2.1.

---

## Apéndice A — Override de rutas (para testing)

Para evaluar sobre un workspace alternativo sin tocar el árbol real:

- `--in=<ruta>` — input principal explícito.
- `--gold=<ruta>` — fichero gold explícito.
- `--out=<ruta>` — carpeta de workspace de evaluación explícita (en lugar de `.sdd/drafts/YYYY-MM-DD_HH-MM_eval-...`).
- `--root=<ruta>` — raíz alternativa para resolver rutas relativas y resolver skills (`.claude/skills/` cuelga de aquí).
- `--extra=<ruta>` — input opcional adicional explícito (solo si el skill objetivo acepta uno).

En uso normal no se especifican.
