---
name: k-skill
description: Reglas y plantilla para escribir skills del proyecto EducaFlow en `.claude/skills/`: los dos tipos (knowledge `k-*` y action `sdd-*`/`developer-*`/`skill-*`/`git-*`), el frontmatter, la estructura de un action-skill al estilo `github/spec-kit` (User Input, Outline, Fases, Quick Guidelines), la redacción (español con palabras-clave MUST/STOP/LIMIT…), ejemplos ✅/❌, límites numéricos, plantillas literales y checklists de auto-validación. Recibe la ruta de un `SKILL.md`, el nombre y propósito de un skill nuevo o una pregunta de convenciones, y produce el `SKILL.md` revisado o creado, o la respuesta. Úsalo siempre que diseñes, revises o refactorices un SKILL.md.
---

# k-skill

Eres un autor de skills: produces o revisas `SKILL.md` en `.claude/skills/` siguiendo las convenciones del proyecto.
Este skill es meta y se aplica a sí mismo como ejemplo (por eso, aun siendo `k-*`, tiene User Input, Outline y STOP conditions).

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos:

- Ruta a un `SKILL.md` existente → revísalo/refactorízalo contra estas reglas.
- Nombre de skill nuevo (`k-foo`, `sdd-bar`) + descripción funcional → créalo desde cero.
- Pregunta puntual sobre convenciones → respóndela.
- Vacío → se pide la referencia completa: muestra el índice de secciones.

---

## Outline

1. **Decidir el tipo de skill** (§3) — knowledge (`k-*`) o action (`sdd-*`/`developer-*`/`skill-*`/`git-*`/imperativo).
2. **Escribir el frontmatter** (§4).
3. **Escribir el cuerpo** (§5) — H1 + frase de entrada + estructura según tipo.
4. **Aplicar las convenciones de estilo** (§6).
5. **Validar contra el checklist final** (§9, con su **LIMIT** de iteraciones).

**STOP conditions**:

- Falta `name` o `description` en el frontmatter (§4.1) → **ERROR** y detente.
- El fichero no es exactamente `SKILL.md` dentro de una carpeta con el nombre del skill (§1) → **ERROR**.
- El skill mezcla knowledge y action sin justificación (§7) → **STOP** y pregunta al usuario qué quiere.

Dentro de un subagente, devuelve el bloqueo como resultado final en vez de preguntar o esperar (§6.10.4).

---

## 1. Qué es un skill

Un skill es una unidad de conocimiento o de proceso que el modelo carga al invocarlo con `/<nombre-skill>` o cuando otro skill lo pide por nombre. Vive en:

```
.claude/skills/<nombre-skill>/SKILL.md
```

**REQUIRED**:

- La carpeta **MUST** llamarse exactamente igual que el `name:` del frontmatter.
- El fichero **MUST** llamarse `SKILL.md` (mayúsculas, sin extensión adicional).
- **MUST NOT** existir más de un `SKILL.md` por skill.
- El material auxiliar (plantillas, ejemplos, scripts) puede colgar de la misma carpeta; el `SKILL.md` lo referencia por ruta relativa.

---

## 2. Principio cero — claridad sobre exhaustividad

Un skill se carga en contexto cada vez que se invoca: cada línea **cuesta tokens**.

- **MUST** decir lo imprescindible para que el modelo haga bien su trabajo.
- **MUST NOT** repetir teoría general que el modelo ya sabe (qué es JPA, cómo funciona git).
- **MUST NOT** convertirse en un manual de usuario (→ §7).
- Lo que quepa como ejemplo va como ✅/❌ (§6.3), y lo enumerable en formato receta (§6.1), no como párrafo.
- Prueba de duda: ¿esta línea cambiaría la salida del modelo si la quito? Si **no**, sobra.
- **LIMIT**: 2.500 palabras por fichero (`SKILL.md` o auxiliar `.md`).
  Si lo supera: pásalo por `/skill-compact`, o pártelo por tema si de verdad tiene más de un tema (`/skill-reviewer` no lo corrige: lo mide y lo deja en su informe).
- Una regla vive en **un solo fichero** del skill; los demás la citan con un puntero de una línea («→ `servicios.md` §"Persistir"»), nunca la repiten.

---

## 3. Tipos de skill

El proyecto distingue **dos tipos**, cada uno con su estructura mínima.

### 3.1 Knowledge skills (`k-*`)

Encapsulan **conocimiento de dominio reutilizable** (convenciones, patrones, vocabulario, decisiones arquitectónicas) que otros skills cargan como referencia.
Ejemplos: `k-sistemas`, `k-vistas`, `k-code-quality`.
No hacen cosas, las describen: sin fases ni subagentes.

**Estructura mínima**:

```markdown
---
name: k-<tema>
description: <Una a tres oraciones: qué cubre, qué entrada espera, qué salida produce y cuándo aplicarlo.>
---

# k-<tema>

<Frase de entrada: qué cubre, a quién va dirigido (qué otros skills lo usan).>

## 1. Conceptos clave
<Vocabulario y modelo mental del dominio.>

## 2. Convenciones del proyecto
<Reglas específicas de EducaFlow, no del framework genérico.>

## 3. Patrones recomendados
<Plantillas literales de código/XML/markdown para copiar y adaptar.>

## 4. Ejemplos ✅/❌
<Casos correctos e incorrectos con explicación corta.>

## 5. Anti-patrones
<Qué NUNCA hacer y por qué.>
```

### 3.2 Action skills (`sdd-*`, `developer-*`, `skill-*`, `git-*`, imperativos)

Ejecutan un **proceso multi-fase** (leen artefactos, preguntan, generan ficheros, invocan subagentes, validan). Familias por prefijo:

- `sdd-*` → pasos del pipeline SDD (ver `agent_docs/sdd-workflow.md`).
- `developer-*` → producen o revisan código real en el árbol del proyecto.
- `skill-*` → meta: ayudan a otros skills de forma abstracta, sin conocimiento del dominio (motores de proceso o evaluar/mejorar skills).
- `git-*` → operaciones sobre el repositorio Git.

Ejemplos: `sdd-designer`, `developer-code-reviewer`, `skill-reviewer`.

Estructura inspirada en `github/spec-kit` → plantilla copy-paste en el Apéndice B.

**REQUIRED — secciones que siempre aparecen** en un action-skill:

1. Frontmatter con `name` + `description`.
2. `## User Input` con un bloque `text` cuyo único contenido es el placeholder de argumentos: `$` seguido de `ARGUMENTS`, escrito junto (aquí va partido porque el harness lo sustituye al cargar este skill).
3. `## Outline` con pasos numerados y **STOP conditions** (§6.7).
4. Al menos una sección de detalle por fase del Outline.
5. `## Quick Guidelines` (o `## N. Quick Guidelines` si el skill numera sus secciones) al final con los principios condensados, antes de checklists finales y apéndices; **LIMIT**: 10 bullets.

---

## 4. Frontmatter

### 4.1 Campos obligatorios

| Campo | Obligatorio | Para qué sirve |
|-------|-------------|----------------|
| `name` | **MUST** | Identificador del skill. **MUST** coincidir con el nombre de la carpeta contenedora. |
| `description` | **MUST** | Frase larga (1-3 oraciones) que el orquestador lee para decidir si carga este skill. **MUST** mencionar qué hace, qué entrada espera y qué salida produce. |

### 4.2 Campos opcionales

| Campo | Cuándo se usa |
|-------|---------------|
| `allowed-tools` | Action-skills que restringen las herramientas. Lista **separada por comas**, con scoping opcional: `Bash(xmllint:*)`, `Write(.sdd/**)`, `Edit(tests/**)`, `Read`, `Skill`, `Agent`. **MUST** incluir toda herramienta que el cuerpo ordena usar (si manda editar, `Edit(...)` está en la lista). |
| `handoffs` | Action-skills con siguiente paso en el pipeline: lista de `label`/`agent`/`prompt` (sintaxis en el Apéndice B); cada `prompt` **MUST** incluir la ruta del artefacto (o el placeholder `{carpeta-iniciativa}`). |

### 4.3 Ejemplos ✅/❌

- ✅ CORRECTO:
  ```yaml
  ---
  name: sdd-implementer
  description: Dado un `design.md` producido por `/sdd-designer`, lo convierte en código real con un descomponedor de tareas, un implementador por tarea y un bucle verificar/corregir la compilación. La salida es el código en el árbol del proyecto más las tareas en `implementation/`, listo para `/sdd-close`.
  ---
  ```

- ❌ INCORRECTO:
  ```yaml
  ---
  name: SDD Analyst
  description: Analyzes specs.
  ---
  ```
  (`name` con espacios y mayúsculas, no coincide con la carpeta; `description` corta y sin entrada/salida)

- ❌ INCORRECTO:
  ```yaml
  ---
  description: ...
  ---
  ```
  (falta `name` → **ERROR**)

- ✅ CORRECTO (`handoffs`): `prompt: Implementar el diseño recién generado en .sdd/drafts/{carpeta-iniciativa}/design/design.md`
- ❌ INCORRECTO (`handoffs`): `prompt: Implementar el diseño` (sin ruta: el siguiente skill no sabe qué artefacto procesar)
- ✅ CORRECTO (`allowed-tools`): `allowed-tools: Bash(ls:*), Bash(grep:*), Bash(find:*), Read, Skill, AskUserQuestion, Agent`
- ❌ INCORRECTO (`allowed-tools`): `allowed-tools: Read, Skill` en un skill cuyo cuerpo ordena editar ficheros (falta `Edit(...)`: la herramienta queda bloqueada)

---

## 5. Cuerpo del skill

### 5.1 Idioma

- **MUST** escribir el cuerpo del skill en **español**.
- **MUST** mantener las **palabras-clave imperativas en inglés**: `MUST`, `MUST NOT`, `REQUIRED`, `CRITICAL`, `STOP`, `ERROR`, `LIMIT` (el modelo las trata como señales imperativas con peso especial).
- **MUST NOT** mezclar prosa en inglés con prosa en español dentro del mismo párrafo (salvo las palabras-clave y la línea literal de spec-kit del `User Input`: `You **MUST** consider the user input…`).

### 5.2 Tono

- Directo, técnico, sin adornos ni introducciones literarias.
- Imperativo en segunda persona del singular («lee», «valida», «lanza»), no condicional («podrías leer», «sería buena idea validar»).

### 5.3 Encabezados

- H1 (`#`) **MUST** coincidir con el `name:` del frontmatter.
- H2 (`##`) para secciones principales (User Input, Outline, Fases, Quick Guidelines).
- H3 (`###`) para subdivisiones de fase.
- **MUST NOT** anidar más allá de H4; si necesitas H5, replantea la estructura.

---

## 6. Convenciones de estilo (transversales)

### 6.1 Formato receta sobre prosa

**CRITICAL**: todo contenido que sea una secuencia de acciones o un conjunto de reglas **MUST** ir en **formato receta** (estructura escaneable), **no** en párrafos.
Vale cualquiera de estas estructuras; la elección es libre, lo obligatorio es que no sea prosa:

1. **Lista numerada jerárquica** (`1.`, `1.1`, `2.`…) — proceso con orden y sub-pasos.
2. **Lista con guiones** (`-`) — reglas o elementos sin orden estricto.
3. **Fases** (`## N. Fase N — <Nombre>`) — procesos largos multi-etapa.

Reglas:

1. **MUST** convertir cada párrafo de «qué hacer» o «qué reglas aplican» en una de esas estructuras (un ítem = una acción o una regla).
2. **MUST NOT** dejar un párrafo de más de ~3 líneas cuando su contenido es enumerable.
3. **REQUIRED**: la prosa se reserva para una frase de contexto que introduce la lista o la fase.
4. Al **revisar** un skill: detecta los párrafos enumerables y reescríbelos en receta manteniendo el sentido.

- ✅ CORRECTO (pasos numerados):
  ```markdown
  1. Lee el fichero de entrada.
     1.1 Valida el frontmatter.
     1.2 Si falta `name` → **ERROR** y detente.
  2. Genera el artefacto y aplica el checklist §N.
  ```
- ✅ CORRECTO (guiones para reglas): `- **MUST** validar el frontmatter antes de generar nada.` / `- **MUST NOT** sobrescribir un fichero existente sin preguntar.`
- ✅ CORRECTO (fases): `## 4. Fase 1 — Generar artefactos`
- ❌ INCORRECTO: `Primero lee el fichero, y una vez leído conviene validar el frontmatter; si por casualidad falta el name entonces es un error y debes detenerte antes de generar nada.` (prosa enumerable → **MUST** ser formato receta)

### 6.2 Marcadores imperativos en inglés

Usa estos marcadores **solo** en instrucciones realmente bloqueantes o críticas; si están por todo el documento pierden peso.

| Marcador | Cuándo usarlo |
|----------|---------------|
| `**MUST**` | Obligación absoluta: sin ella el resultado es incorrecto. |
| `**MUST NOT**` | Prohibición absoluta. |
| `**REQUIRED**` | MUST más suave: requisito previo o sección obligatoria. |
| `**CRITICAL**` | Refuerza algo que el modelo suele equivocar (p.ej. lanzar subagentes en paralelo en una única respuesta). |
| `**STOP**` | Detenerse y esperar al usuario o salir limpiamente. |
| `**ERROR**` | Error que aborta el flujo con un mensaje al usuario. |
| `**LIMIT**` | Límite numérico duro (máx N preguntas, máx N iteraciones, exactamente N subagentes). |

- ✅ CORRECTO: `**CRITICAL**: Lanza **exactamente 5 subagentes en paralelo** en una única respuesta. **MUST NOT** lanzarlos secuencialmente.`
- ❌ INCORRECTO: `**MUST** leer el fichero. **MUST** validar el frontmatter. **MUST** continuar con la Fase 1. **MUST** preguntar al usuario.` (uso excesivo, pierden peso)
- ❌ INCORRECTO: `Es muy importante que recuerdes leer el fichero antes de continuar.` (prosa débil; debe ser `**MUST** leer el fichero antes de continuar`)

### 6.3 Ejemplos ✅/❌ inline

Para formatos rígidos (plantillas, IDs, identificadores, frontmatters, comandos) **MUST** dar ejemplos ✅ correctos y ❌ incorrectos; si una regla cabe como ejemplo, va como ejemplo y no como párrafo.

**Patrón**:

```markdown
- ✅ CORRECTO: `<ejemplo>`
- ✅ CORRECTO: `<otro ejemplo válido>`
- ❌ INCORRECTO: `<ejemplo malo>` (<razón corta>)
- ❌ INCORRECTO: `<otro ejemplo malo>` (<razón corta>)
```

**REQUIRED**: cada ❌ **MUST** llevar una razón entre paréntesis.

### 6.4 Límites numéricos duros

Toda instrucción con cardinalidad (preguntas, iteraciones, subagentes) **MUST** expresarse como **LIMIT** numérico explícito, no como adjetivo vago.

- ✅ CORRECTO: `**LIMIT**: máximo 12 preguntas por ronda; máximo 3 rondas antes de proceder con asunciones marcadas con *.` / `**REQUIRED**: exactamente 5 subagentes.`
- ❌ INCORRECTO: `Haz preguntas hasta tener suficiente información, sin abusar.` (sin número)
- ❌ INCORRECTO: `Itera el checklist varias veces si hace falta.` (sin número)

### 6.5 Plantillas embebidas literalmente

Si un skill produce un fichero con estructura fija, **MUST** embeber dentro del skill la plantilla literal del fichero: el modelo copia y rellena.

**Patrón**:

````markdown
#### N.N.N Plantilla de salida

El subagente devuelve un fichero con esta estructura exacta:

```
## <Título>

**Campo:** <valor>

### <Sección>
- <bullet>
```
````

**MUST NOT** sustituir la plantilla por una descripción en prosa («la salida tiene un título, un campo y una sección de bullets»): el modelo inventa formato.

### 6.6 Checklists con bucle de auto-validación

Si un skill genera un artefacto, **MUST** incluir un checklist explícito de calidad al final de la fase de generación y un bucle de auto-corrección con **LIMIT** numérico.

**Patrón**:

```markdown
#### N.N.N Checklist del subagente

- [ ] ¿<verificación 1>?
- [ ] ¿<verificación 2>?
…

El subagente **MUST NOT** devolver el artefacto si queda algún punto del checklist sin cumplir.

**LIMIT**: máximo 3 iteraciones de corrección. Si tras la 3ª siguen fallando ítems, documenta las inconsistencias residuales y avísalo al usuario.
```

### 6.7 STOP conditions explícitas

El `## Outline` **MUST** terminar con una subsección **STOP conditions** que enumere los casos en que el skill aborta antes de completar.

- ✅ CORRECTO:
  ```markdown
  **STOP conditions**:
  - Frontmatter de entrada inválido → **ERROR** y detente.
  - El fichero de salida ya existe → **STOP** y preguntar al usuario antes de sobrescribir.
  - El usuario no aprueba el borrador → **MUST NOT** guardar nada.
  ```
- ❌ INCORRECTO: `Si el frontmatter es inválido conviene parar y avisar.` (prosa sin marcador **ERROR**/**STOP**)

### 6.8 Subagentes: paralelos vs secuenciales

Si el skill lanza subagentes en paralelo:

- **MUST** indicar el número exacto (`**REQUIRED**: exactamente N subagentes`).
- **MUST** decir explícitamente que se lancen en **una única respuesta** con N invocaciones a `Agent`.
- **MUST NOT** usar `run_in_background` si necesitas los resultados en una fase posterior.
- **MUST** indicar que los subagentes en paralelo **MUST NOT** usar `AskUserQuestion` (el agente principal sí, antes y después); sus dudas van en un bloque parseable (p.ej. `=== DUDAS ===`) que el principal lleva al usuario.

Si los subagentes **pueden necesitar preguntar al usuario**, **MUST** lanzarse secuencialmente: dos preguntas concurrentes no son aceptables.

### 6.9 Overrides para testing (Apéndice A)

Los action-skills que escriben ficheros añaden un Apéndice A con flags `--in=`, `--out=`, `--root=` para ejecutarlos en un sandbox sin tocar el árbol real. Patrón:

```markdown
## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — fichero de entrada explícito. Desactiva la auto-detección.
- `--out=<ruta>` — fichero de salida explícito.
- `--root=<ruta>` — raíz alternativa para resolver rutas relativas.

En uso normal no se especifican.
```

### 6.10 Contrato de respuesta de los subagentes

Si un action-skill lanza subagentes e interpreta su resultado, el contrato de respuesta **MUST** quedar definido en el propio skill:

1. **Estados enumerados con tokens literales**: la respuesta empieza por un estado de una lista cerrada (p.ej. `DONE` / `BLOCKED`, `PASS {id}` / `FAIL {id}`, `OK-No hay problemas`). **MUST** escribir los tokens exactos: el orquestador compara por literal.
   - ✅ CORRECTO: `Si no encuentra problemas responde exactamente: **OK-No hay problemas**`
   - ❌ INCORRECTO: `Si todo está bien, que lo indique de alguna forma` (el orquestador no puede comparar "de alguna forma")
2. **Marcadores parseables**: si el orquestador extrae bloques de la respuesta, los delimitadores van **literales** en el skill (p.ej. `=== FILE: x ===` … `=== END FILE ===`, `BEGIN:----` … `END:----`). **MUST NOT** variar los marcadores entre el ejemplo y el texto.
3. **Contexto mínimo de vuelta**: el subagente devuelve solo estado + resumen corto, o `escrito: <ruta>` por fichero. **MUST NOT** pegar contenido completo que ya está en disco.
4. **Modo subagente**: si el propio skill puede ejecutarse **dentro de un subagente** (otros skills lo invocan vía `Agent`), **MUST** definir el comportamiento sin usuario: ante un bloqueo, **devolver el estado de bloqueo como resultado final** en vez de `AskUserQuestion`/esperar.

---

## 7. Lo que un skill NUNCA debe hacer

- **MUST NOT** lanzar otros skills tú mismo si el flujo del proyecto dice que el usuario decide cuándo: indica el comando exacto (`/sdd-foo …`) y **STOP**.
- **MUST NOT** suponer que el usuario ha leído el SKILL.md: el skill se dirige al **modelo**, no es un manual para un humano.
- **MUST NOT** repetir convenciones generales del proyecto que ya están en `CLAUDE.md`: referéncialas.
- **MUST NOT** mezclar knowledge y action en el mismo skill salvo justificación explícita en la frase de entrada; si necesitas ambos, dos skills (`k-tema` + `sdd-tema`).
- **MUST NOT** documentar contenido derivable del código (estructuras de clases, listas de subsistemas) sin un puntero «leer en tiempo real desde `src/main/java/...`».
- **MUST NOT** depender de información volátil (fechas, versiones, IDs de ticket) en el cuerpo.

---

## 8. Quick Guidelines

- Cuerpo en español, palabras-clave en inglés (§5.1).
- Formato receta sobre prosa (§6.1).
- Frontmatter: `name` + `description` larga; `handoffs` si hay siguiente paso (§4).
- `k-*` describe convenciones; action ejecuta un proceso por fases (§3).
- Action-skill: `User Input` → `Outline` con `STOP conditions` → fases → `Quick Guidelines` (§3.2).
- Plantillas literales, nunca en prosa (§6.5).
- ✅/❌ con razón en cada ❌ (§6.3); cardinalidades como `LIMIT` (§6.4).
- Contrato de subagentes y modo subagente (§6.10).
- Cada línea cuesta tokens: si quitarla no cambia la salida, sobra (§2).

---

## 9. Checklist final del skill

Aplica este checklist a cualquier `SKILL.md` que escribas o revises.
**MUST NOT** entregarlo con ítems pendientes.
**LIMIT**: máximo 3 iteraciones de corrección; si tras la 3.ª siguen fallando, documenta lo que queda y avisa al usuario.

### 9.1 Frontmatter

- [ ] ¿`name` existe y coincide con la carpeta? ¿`description` de 1-3 oraciones con qué hace, entrada y salida (§4.1)?
- [ ] Si es un action-skill con siguiente paso claro: ¿tiene `handoffs` (§4.2)?

### 9.2 Estructura

- [ ] ¿El H1 coincide con `name:` (§5.3)?
- [ ] ¿Hay frase de entrada? Action: rol del modelo y qué transforma en qué; knowledge: qué cubre y a quién va dirigido (§3.1).
- [ ] Si es action-skill: ¿cumple las secciones REQUIRED de §3.2 (`User Input` con el placeholder de argumentos (§3.2), `Outline` con STOP conditions, una sección por fase)?
- [ ] Si es action-skill: ¿tiene `## Quick Guidelines` al final del cuerpo (encabezado, bullets escaneables y **LIMIT** de §3.2), antes de checklists finales y apéndices?
- [ ] Si escribe ficheros: ¿tiene el Apéndice A de §6.9?

### 9.3 Estilo

- [ ] ¿Español, con palabras-clave en inglés (§5.1) y solo en instrucciones bloqueantes (§6.2)?
- [ ] ¿Imperativo de segunda persona (§5.2)?
- [ ] ¿Lo enumerable está en formato receta y no queda ningún párrafo de más de ~3 líneas reescribible (§6.1)?

### 9.4 Contenido

- [ ] ¿Ejemplos ✅/❌ con razón en cada ❌ para cada formato rígido (§6.3)?
- [ ] ¿Cardinalidades como `**LIMIT**: N` (§6.4)?
- [ ] ¿Plantillas de salida embebidas literalmente (§6.5)?
- [ ] Si genera artefactos: ¿checklist y bucle de auto-corrección con `**LIMIT**` (§6.6)?
- [ ] Si lanza subagentes en paralelo: ¿cumple §6.8?
- [ ] Si lanza subagentes: ¿contrato de respuesta definido (§6.10)? Si puede ejecutarse dentro de un subagente: ¿modo subagente (§6.10.4)?
- [ ] Si tiene `handoffs`: ¿cada `prompt` incluye la ruta del artefacto (§4.2)?

### 9.5 Higiene

- [ ] ¿Sin teoría general (§2), sin copiar `CLAUDE.md`, sin mezclar tipos, sin información volátil (§7)?
- [ ] ¿Cada línea pasa la prueba de duda (§2)?
- [ ] ¿Ningún fichero supera el **LIMIT** de 2.500 palabras y ninguna regla está en dos ficheros (§2)?

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — fichero `SKILL.md` a revisar/refactorizar explícito.
- `--out=<ruta>` — destino alternativo si se reescribe el skill.
- `--root=<ruta>` — raíz alternativa a `.claude/skills/`.

En uso normal no se especifican.

---

## Apéndice B — Plantilla copy-paste para un action-skill nuevo

Copia este bloque, sustituye los `<placeholders>` y bórralos. Cumple por construcción el checklist §9.

````markdown
---
name: <nombre-skill>
description: <Una a tres oraciones: qué hace, qué entrada espera, qué salida produce, en qué pipeline encaja.>
handoffs:
  - label: <Acción siguiente legible>
    agent: <nombre del skill siguiente>
    prompt: <prompt sugerido, con la ruta del artefacto o {carpeta-iniciativa}>
---

# <nombre-skill>

<Frase de entrada: rol que asume el modelo + qué transforma en qué + posición en el pipeline.>

---

## User Input

```text
<placeholder de argumentos de §3.2>
```

You **MUST** consider the user input before proceeding (if not empty). <Explicación de qué argumentos espera.>

---

## Outline

1. **<Verbo>** … (Fase 0)
2. **<Verbo>** … (Fase 1)
3. **<Verbo>** … (Fase 2)
4. **<Verbo>** … (Fase 3)

**STOP conditions**:

- <Caso bloqueante 1> → **ERROR** y detente.
- <Caso bloqueante 2> → **STOP** y pregunta al usuario.
- <Caso bloqueante 3> → **MUST NOT** continuar sin aprobación.

---

## 1. Entrada y salida

### 1.1 Entrada
<Fichero(s) que lee.>

### 1.2 Salida
<Fichero(s) que escribe.>

### 1.3 Estructura de carpetas
<Diagrama ASCII.>

---

## 2. Principios

### 2.1 <Principio 1>
### 2.2 <Principio 2>

---

## 3. Flujo general
<Diagrama ASCII de las fases.>

---

## 4. Fase 0 — <Nombre>
<Pasos detallados.>

## 5. Fase 1 — <Nombre>
<Pasos detallados.>

## 6. Fase N — <Nombre>
<Pasos detallados.>

### 6.N Checklist
- [ ] ¿<verificación>?

**MUST NOT** devolver el artefacto con ítems pendientes.
**LIMIT**: máximo 3 iteraciones de corrección; si siguen fallando, documenta lo residual y avisa al usuario.

---

## Quick Guidelines

- <Principio 1 condensado.>
- <Principio 2 condensado.>
- <…>

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — …
- `--out=<ruta>` — …
- `--root=<ruta>` — …

En uso normal no se especifican.
````
