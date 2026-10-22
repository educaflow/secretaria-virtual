# Convenciones de estilo

Reglas de redacción transversales a todos los ficheros de un skill.

## Índice

- §6.1 Formato receta sobre prosa
- §6.2 Marcadores imperativos en inglés
- §6.3 Ejemplos ✅/❌ inline
- §6.4 Límites numéricos duros
- §6.5 Plantillas embebidas literalmente
- §6.6 Checklists con bucle de auto-validación
- §6.7 STOP conditions explícitas
- §6.8 Subagentes: paralelos vs secuenciales
- §6.9 Overrides para testing (Apéndice A)
- §6.10 Contrato de respuesta de los subagentes

---

## 6.1 Formato receta sobre prosa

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

## 6.2 Marcadores imperativos en inglés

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

## 6.3 Ejemplos ✅/❌ inline

Para formatos rígidos (plantillas, IDs, identificadores, frontmatters, comandos) **MUST** dar ejemplos ✅ correctos y ❌ incorrectos; si una regla cabe como ejemplo, va como ejemplo y no como párrafo.

**Patrón**:

```markdown
- ✅ CORRECTO: `<ejemplo>`
- ✅ CORRECTO: `<otro ejemplo válido>`
- ❌ INCORRECTO: `<ejemplo malo>` (<razón corta>)
- ❌ INCORRECTO: `<otro ejemplo malo>` (<razón corta>)
```

**REQUIRED**: cada ❌ **MUST** llevar una razón entre paréntesis.

## 6.4 Límites numéricos duros

Toda instrucción con cardinalidad (preguntas, iteraciones, subagentes) **MUST** expresarse como **LIMIT** numérico explícito, no como adjetivo vago.

- ✅ CORRECTO: `**LIMIT**: máximo 12 preguntas por ronda; máximo 3 rondas antes de proceder con asunciones marcadas con *.` / `**REQUIRED**: exactamente 5 subagentes.`
- ❌ INCORRECTO: `Haz preguntas hasta tener suficiente información, sin abusar.` (sin número)
- ❌ INCORRECTO: `Itera el checklist varias veces si hace falta.` (sin número)

## 6.5 Plantillas embebidas literalmente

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

## 6.6 Checklists con bucle de auto-validación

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

## 6.7 STOP conditions explícitas

El `## Outline` **MUST** terminar con una subsección **STOP conditions** que enumere los casos en que el skill aborta antes de completar.

- ✅ CORRECTO:
  ```markdown
  **STOP conditions**:
  - Frontmatter de entrada inválido → **ERROR** y detente.
  - El fichero de salida ya existe → **STOP** y preguntar al usuario antes de sobrescribir.
  - El usuario no aprueba el borrador → **MUST NOT** guardar nada.
  ```
- ❌ INCORRECTO: `Si el frontmatter es inválido conviene parar y avisar.` (prosa sin marcador **ERROR**/**STOP**)

## 6.8 Subagentes: paralelos vs secuenciales

Si el skill lanza subagentes en paralelo:

- **MUST** indicar el número exacto (`**REQUIRED**: exactamente N subagentes`).
- **MUST** decir explícitamente que se lancen en **una única respuesta** con N invocaciones a `Agent`.
- **MUST NOT** usar `run_in_background` si necesitas los resultados en una fase posterior.
- **MUST** indicar que los subagentes en paralelo **MUST NOT** usar `AskUserQuestion` (el agente principal sí, antes y después); sus dudas van en un bloque parseable (p.ej. `=== DUDAS ===`) que el principal lleva al usuario.

Si los subagentes **pueden necesitar preguntar al usuario**, **MUST** lanzarse secuencialmente: dos preguntas concurrentes no son aceptables.

## 6.9 Overrides para testing (Apéndice A)

Los action-skills que escriben ficheros añaden un Apéndice A con flags `--in=`, `--out=`, `--root=` para ejecutarlos en un sandbox sin tocar el árbol real. Patrón:

```markdown
## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — fichero de entrada explícito. Desactiva la auto-detección.
- `--out=<ruta>` — fichero de salida explícito.
- `--root=<ruta>` — raíz alternativa para resolver rutas relativas.

En uso normal no se especifican.
```

## 6.10 Contrato de respuesta de los subagentes

Si un action-skill lanza subagentes e interpreta su resultado, el contrato de respuesta **MUST** quedar definido en el propio skill: en el `SKILL.md`, o en el `agents/<rol>.md` del subagente (→ `agents.md`).

1. **Estados enumerados con tokens literales**: la respuesta empieza por un estado de una lista cerrada (p.ej. `DONE` / `BLOCKED`, `PASS {id}` / `FAIL {id}`, `OK-No hay problemas`). **MUST** escribir los tokens exactos: el orquestador compara por literal.
   - ✅ CORRECTO: `Si no encuentra problemas responde exactamente: **OK-No hay problemas**`
   - ❌ INCORRECTO: `Si todo está bien, que lo indique de alguna forma` (el orquestador no puede comparar "de alguna forma")
2. **Marcadores parseables**: si el orquestador extrae bloques de la respuesta, los delimitadores van **literales** en el skill (p.ej. `=== FILE: x ===` … `=== END FILE ===`, `BEGIN:----` … `END:----`). **MUST NOT** variar los marcadores entre el ejemplo y el texto.
3. **Contexto mínimo de vuelta**: el subagente devuelve solo estado + resumen corto, o `escrito: <ruta>` por fichero. **MUST NOT** pegar contenido completo que ya está en disco.
4. **Modo subagente**: **MUST** citar la regla común con un puntero de una línea («Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».») y **MUST NOT** redefinirla.
5. **Paradas y reglas comunes**: toda parada usa un token de la lista cerrada de `agent_docs/sdd-workflow.md` §«Tokens de parada», y los prompts de subagentes citan §«Reglas comunes de los subagentes» en vez de copiarlas.
