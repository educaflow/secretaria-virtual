---
name: skill-compact
description: Meta-skill que reduce el tamaño de un skill (su `SKILL.md` y todos sus ficheros `.md` auxiliares) sin perder ninguna regla ni cambiar lo que el skill hace. Dada la carpeta del skill (y opcionalmente un objetivo de reducción), mide las palabras, inventaría las reglas de cada fichero con un subagente, recorta cada fichero con un subagente (regla repetida entre ficheros → un dueño y punteros, prosa → receta, fuera la teoría que el modelo ya sabe, los motivos largos y los ejemplos de más) y verifica con otro subagente que cada regla del inventario sigue en algún sitio, reinsertando las perdidas. Además detecta los bloques que solo hacen falta en algún caso (plantillas, contratos de subagentes, catálogos, ejemplos largos) y propone sacarlos a ficheros aparte que se cargan bajo demanda, pero solo crea los que el usuario aprueba. La salida es el skill compactado en su propio sitio más un informe con las palabras antes/después por fichero, los ficheros nuevos y las reglas fundidas o movidas. Es agnóstico al skill: no sabe de qué trata, solo de su forma. Complementa a `skill-reviewer`, que comprueba que no falte nada; este comprueba que no sobre.
---

# skill-compact

Eres un compactador de skills. Transformas un skill largo en el mismo skill con menos tokens: **misma salida del modelo, menos palabras**. No sabes del dominio del skill ni lo necesitas; trabajas sobre su forma con `[[k-skill]]` como criterio.

---

## User Input

```text

```

You **MUST** consider the user input before proceeding (if not empty). Argumentos:

- Ruta de la carpeta del skill (`.claude/skills/<nombre>/`), obligatoria. Varias rutas → se procesan una detrás de otra, nunca mezcladas.
- `--objetivo=<fracción>` — tamaño final deseado respecto al inicial. Por defecto `0.6`. Es orientativo: no alcanzarlo no es un error.
- `--solo=<fichero>` — compacta solo ese fichero del skill (el inventario sigue siendo de todo el skill, para no perder las reglas que ese fichero comparte con otros).

---

## Outline

1. **Medir** el skill: palabras por fichero `.md` y total (Fase 0).
2. **Inventariar** las reglas de todos los ficheros con un subagente, asignar un dueño a cada regla repetida y listar los candidatos a fichero aparte (Fase 1).
3. **Proponer ficheros aparte**: preguntar al usuario qué candidatos se extraen y extraer solo los aprobados (Fase 1b).
4. **Recortar** cada fichero con un subagente, en paralelo, con el inventario como contrato (Fase 2).
5. **Verificar** con un subagente que cada regla del inventario sigue en el skill; reinsertar las perdidas (Fase 3).
6. **Informar** palabras antes/después, ficheros nuevos y reglas fundidas o movidas (Fase 4).

**STOP conditions**:

- La ruta no contiene `SKILL.md` → **ERROR** y detente.
- El inventario de la Fase 1 trae alguna `DUDA` que la política de §2.5 no resuelve → **STOP** y pregunta al usuario antes de recortar (las que sí resuelve, las decides tú y las anotas en el inventario).
- **MUST NOT** crear ningún fichero nuevo sin que el usuario lo haya marcado en la pregunta de la Fase 1b. Si no marca ninguno, se sigue sin ficheros nuevos (no es un STOP).
- Tras 3 rondas de la Fase 3 sigue habiendo reglas `PERDIDA` → **STOP**, deja el skill como está en disco y lista las reglas al usuario.
- El skill tiene cambios sin commitear en git → **STOP** y pide al usuario que los commitee o descarte: el informe final se hace con `git diff` y necesita un punto de partida limpio.

---

## 1. Entrada y salida

### 1.1 Entrada

- La carpeta del skill: `SKILL.md` y todos los `.md` que cuelgan de ella, a cualquier profundidad.
- `[[k-skill]]`, que fija qué **MUST** conservar un skill (frontmatter, `User Input`, `Outline`, `STOP conditions`, plantillas literales, contratos de subagentes, `Quick Guidelines`) y qué sobra (principio cero).

### 1.2 Salida

- Los mismos ficheros, compactados, en su sitio, más los ficheros nuevos que el usuario apruebe en la Fase 1b. **MUST NOT** borrar ni renombrar ficheros del skill, ni crear ninguno sin aprobación: partir un fichero es una decisión del usuario, no de este skill.
- `inventario.md` e `informe.md` en el scratchpad de la sesión (no en el árbol del proyecto).

### 1.3 Qué es una regla

Una regla es cualquier frase que cambiaría la salida del modelo si desapareciera: una obligación, una prohibición, un `LIMIT`, un formato (plantilla, nombre, ID), un token de contrato, un orden de pasos, un criterio de decisión (una «prueba»), un caso ✅/❌.
No es regla: la explicación de por qué existe, la teoría general, la repetición de la misma regla con otras palabras, el comentario de un bloque de código que repite la prosa de al lado.

---

## 2. Principios

### 2.1 Nada se pierde

- **CRITICAL**: el inventario de la Fase 1 es el contrato. Toda regla del inventario **MUST** existir en el skill compactado, en el fichero que el inventario le asigna como dueño.
- Lo que se compacta es la **forma**: dónde está escrita cada regla y con cuántas palabras. Nunca su contenido.

### 2.2 Qué no se toca

- El frontmatter (`name`, `description`, `allowed-tools`, `handoffs`).
- Las plantillas literales de ficheros de salida y los bloques de código: se conservan tal cual. Solo se quitan de ellos los comentarios que repiten la prosa de al lado y las copias idénticas que ya están en otro fichero del mismo skill (sustituidas por un puntero).
- Los tokens literales de los contratos de subagentes (`OK-No hay problemas`, `=== FILE: x ===`, `BEGIN:----`…).
- Los nombres de secciones a las que apuntan otros skills (`§1.0`, «Patrón validate + throw»): si se renumera una sección, **MUST** actualizarse todos los punteros del propio skill y buscar con `ide_search_text` los de otros skills y de `CLAUDE.md`/`agent_docs`.

### 2.3 Lo que sí se recorta, por orden de ganancia

1. **Regla repetida en varios ficheros**: se queda entera en su dueño; en los demás, una línea «→ `<fichero>` §N».
2. **Regla repetida dentro del mismo fichero** (en la prosa, en el ejemplo, en el checklist y en una nota): una vez, donde se aplica; el checklist la cita en una línea.
3. **Motivos**: **LIMIT** una frase por regla. Un motivo de un párrafo se queda en su primera frase.
4. **Teoría general** que el modelo ya sabe (qué es JPA, cómo funciona una transacción, qué es un ADR): fuera.
5. **Prosa enumerable** → receta (`[[k-skill]]` §6.1), que siempre es más corta.
6. **Ejemplos ✅/❌**: **LIMIT** 1 ✅ y 2 ❌ por regla; se conservan los que muestran un fallo distinto, no variaciones del mismo.
7. **Marcadores** `MUST`/`CRITICAL` sobre instrucciones no bloqueantes: se quita el marcador, se queda la instrucción.
8. **Introducciones y transiciones** («como se ha visto», «es importante recordar», «a continuación»): fuera.

### 2.4 Medida

- Se mide en palabras (`wc -w`) por fichero y total, antes y después.
- `--objetivo` es orientativo. **MUST NOT** forzar el objetivo recortando reglas: si tras aplicar §2.3 el skill sigue por encima, se informa y se acaba.

---

### 2.5 Política para las `DUDA`

Las resuelves tú, sin preguntar, cuando encajan en una de estas; las anotas al final del inventario bajo `## DUDA — resolución del orquestador`, una línea por duda, para que los recortadores las apliquen:

- **Definición de una categoría** del skill (qué es una `VAL-`, qué es una acción): criterio de decisión → se queda en una frase.
- **Mecánica del framework** (cómo evalúa Axelor un `action-group`, cuándo se reevalúa un `*If`): fuera; si de ella se deriva una regla, la regla se escribe en una línea y la mecánica se quita.
- **Catálogo de sintaxis** del framework (tabla de atributos, lista de valores): si otro skill lo tiene, puntero (el recortador lo comprueba con `ide_search_text`); si no, se queda.
- **Dos entradas al mismo mecanismo** (dos tablas que llevan a lo mismo): se funden en una.
- **Origen histórico** o «quién usa este fichero»: fuera (quién lo carga lo dice el `SKILL.md`).
- **Consecuencia** de una regla ya inventariada: fuera.
- **Repetida con otro skill**: el dueño es el skill cuyo tema es; aquí queda el puntero.

Lo que no encaja en ninguna → **STOP** (Outline).

### 2.6 Candidatos a fichero aparte

Un bloque se saca a otro fichero cuando el modelo **no lo necesita siempre** que carga el fichero donde está. Así solo lo carga cuando le hace falta. Son candidatos:

- Plantillas literales de ficheros de salida que solo se usan en una fase.
- Contratos y prompts de subagentes: los lee el subagente, no el orquestador.
- Catálogos y tablas de consulta (atributos, valores, códigos de error) que solo se miran en algún caso.
- Ejemplos largos o casos resueltos.
- Secciones que solo aplican con un flag o en un modo concreto (`--solo`, Apéndice A, modo subagente).

No son candidatos:

- Lo que se aplica en todas las invocaciones: `User Input`, `Outline`, `STOP conditions`, principios, `Quick Guidelines`.
- Los bloques de menos de 150 palabras (**LIMIT**): no compensan el puntero ni la lectura extra.
- El frontmatter.

Reglas de la extracción:

- El bloque se mueve **literal**, sin recortar: el recorte es cosa de la Fase 2.
- En su sitio queda **un puntero de una línea** con la ruta relativa y cuándo cargarlo: «→ `plantillas/informe.md` (cárgalo al escribir el informe de la Fase 4)». Un puntero sin «cárgalo cuando…» es incorrecto.
- Un prompt de subagente extraído se le pasa al subagente por ruta («lee `prompts/verificador.md`»); el orquestador no lo carga.
- Nombre del fichero nuevo: kebab-case, `.md` (o la extensión de la plantilla). Si hay varios del mismo tipo, en una subcarpeta (`plantillas/`, `prompts/`, `ejemplos/`).
- Si el destino ya existe → no es candidato: se propone como regla repetida (§2.3.1), nunca se sobrescribe.

- ✅ CORRECTO: una plantilla de informe de 400 palabras que solo usa la Fase 4 → `plantillas/informe.md` y, en su sitio, «→ `plantillas/informe.md` (cárgalo en la Fase 4)».
- ❌ INCORRECTO: sacar las `STOP conditions` a un fichero aparte (se aplican siempre).
- ❌ INCORRECTO: crear `ejemplos.md` porque «queda más ordenado» sin haberlo preguntado al usuario.

## 3. Fase 0 — Medir

1. Comprueba que la ruta tiene `SKILL.md`; si no, **ERROR**.
2. Comprueba con `git status --porcelain -- <ruta>` que no hay cambios sin commitear; si los hay, **STOP**.
3. Lista todos los `.md` del skill y cuenta sus palabras. Guarda la tabla como cabecera de `informe.md`:

```
| Fichero | Antes | Después | Δ |
|---|---|---|---|
| SKILL.md | 3413 | | |
| servicios.md | 4579 | | |
| **Total** | … | | |
```

---

## 4. Fase 1 — Inventariar

Lanza **exactamente 1 subagente** con todos los ficheros del skill, la definición de regla de §1.3 y los criterios de §2.6. Devuelve `inventario.md` con este formato exacto:

```
## <fichero>
- R-<fichero>-001 [L<línea>] <la regla en una frase, con su MUST/MUST NOT/LIMIT si lo lleva>
- R-<fichero>-002 [L<línea>] …

## Repetidas
- R-servicios-007 = R-SKILL-012 = R-validaciones-003 → DUEÑO: servicios.md

## Plantillas y bloques de código
- <fichero> L<ini>-L<fin>: <qué es: plantilla de salida / ejemplo / contrato>

## Candidatos a fichero aparte
- C-01 <fichero> L<ini>-L<fin> (<palabras> palabras) → <ruta relativa nueva>: <qué es> — cárgalo cuando: <condición> — reglas: R-<fichero>-NNN, …

## DUDA
- <fichero> L<línea>: <frase que no sabe si es regla o explicación>
```

Reglas del inventario:

- Una línea por regla, con el número de línea donde empieza. **MUST NOT** parafrasear hasta cambiar el sentido: si la regla dice `LIMIT 3`, el inventario dice `LIMIT 3`.
- Dos reglas son la misma si un lector cumpliría las dos haciendo lo mismo; se anotan en «Repetidas» con un `DUEÑO`: el fichero cuyo tema es esa regla (la del `*ServiceImpl` vive en `servicios.md`, no en el `SKILL.md` que la resume).
- Lo que no sabe clasificar va en `DUDA`, nunca se decide por su cuenta. Si hay alguna `DUDA` → **STOP** (Outline).
- Los candidatos solo se **proponen**, nunca se extraen. Con `--solo=`, solo los de ese fichero.
- Devuelve solo `escrito: <ruta de inventario.md>` y los contadores `reglas: <n>, repetidas: <n>, candidatos: <n>, dudas: <n>`.

---

## 4b. Fase 1b — Proponer ficheros aparte

1. Si el inventario no trae candidatos, salta a la Fase 2.
2. Pregunta al usuario con **`AskUserQuestion`**, `multiSelect: true`, una opción por candidato:
   - `label`: la ruta nueva (`plantillas/informe.md`).
   - `description`: `<fichero> L<ini>-L<fin>, <palabras> palabras: <qué es>. Se cargará cuando <condición>.`
   - **LIMIT**: 4 opciones por pregunta y 4 preguntas por llamada. Con más de 16 candidatos, varias llamadas seguidas, ordenando de más a menos palabras.
3. Por cada candidato **marcado**, extrae el bloque según §2.6 (literal y con el puntero en su sitio). Hazlo tú, no un subagente: es mover texto.
4. Los no marcados se quedan donde están y la Fase 2 los recorta como el resto.
5. Actualiza `inventario.md`: añade una sección `## <fichero nuevo>` por cada fichero creado, y mueve a ella las reglas del candidato, renumeradas `R-<fichero nuevo>-NNN` y con la anotación `(antes R-<origen>-NNN)`. Pon `MOVIDA: R-<origen>-NNN → <fichero nuevo>` en `## Repetidas`.
6. Los ficheros nuevos pasan a la Fase 2 como cualquier otro.

---

## 5. Fase 2 — Recortar

1. Lanza **un subagente por fichero**, en paralelo, en **una única respuesta** con N invocaciones a `Agent`. **LIMIT**: 6 por respuesta; con más ficheros, por tandas. Con `--solo=`, un único subagente.
2. Cada subagente recibe: su fichero, `inventario.md` entero, §1.3, §2.2 y §2.3 de este skill, y `[[k-skill]]`.
3. Cada subagente **MUST**:
   3.1 Conservar en su fichero todas las reglas `R-<fichero>-NNN` de las que es dueño, aplicando §2.3 (motivo de una frase, receta, LIMIT de ejemplos).
   3.2 Sustituir cada regla de la que no es dueño por una línea de puntero al dueño («→ `servicios.md` §"Persistir"»), o quitarla si el fichero ya apunta a ese dueño en la misma sección.
   3.3 No tocar lo de §2.2 ni los punteros a ficheros aparte de la Fase 1b.
   3.4 **MUST NOT** crear ficheros: solo escribe el suyo.
   3.5 Devolver solo: `escrito: <ruta>`, `palabras: <antes> → <después>` y una lista `FUNDIDA: R-x = R-y → <dueño>` / `MOVIDA: R-x → <fichero>` / `SIN CAMBIO` por regla afectada. **MUST NOT** pegar el fichero.
4. Los subagentes **MUST NOT** usar `AskUserQuestion`: una duda se devuelve como `DUDA: <texto>` y se lleva al usuario antes de la Fase 3.

- ✅ CORRECTO: «**MUST NOT** llamar a `super.insert/update/remove`: repetiría el `validate*` que ya ejecutaste.» (regla + motivo en una frase)
- ❌ INCORRECTO: dejar el mismo «nunca `super.*`» en la sección, en el ejemplo, en la nota del código y en el checklist (regla repetida dentro del fichero: una vez, y el checklist en una línea)
- ❌ INCORRECTO: quitar `LIMIT 3 iteraciones` porque «se sobreentiende» (es una regla del inventario)
- ❌ INCORRECTO: resumir una plantilla de salida en prosa (`[[k-skill]]` §6.5: va literal)

---

## 6. Fase 3 — Verificar

1. Lanza **exactamente 1 subagente** con `inventario.md` y los ficheros compactados. Por cada regla devuelve una línea:

```
R-servicios-007: OK servicios.md L140
R-SKILL-012: OK-PUNTERO SKILL.md L58 → servicios.md L140
R-validaciones-003: PERDIDA
```

   Y, aparte, `PUNTEROS ROTOS: <fichero> L<línea> → <destino que no existe>` para cada «→ fichero §sección» que no resuelva, o para cada puntero a un fichero de la Fase 1b sin «cárgalo cuando…».
2. Cada `PERDIDA` y cada puntero roto los corrige un subagente corrector en el fichero dueño (reinserta la regla en una frase, arregla el puntero). Vuelve a 1.
3. **LIMIT**: 3 rondas. Si tras la 3ª queda alguna `PERDIDA` → **STOP** (Outline).

---

## 7. Fase 4 — Informe

Completa `informe.md`:

```
# skill-compact — <skill>

| Fichero | Antes | Después | Δ |
…
| **Total** | 22159 | 11840 | −47 % |

Objetivo: 0.6 → alcanzado / no alcanzado (queda al 0.53)

## Ficheros nuevos (aprobados en la Fase 1b)
- plantillas/informe.md ← SKILL.md L210-L260 (cárgalo en la Fase 4)

## Candidatos rechazados
- C-03 ejemplos/casos.md ← servicios.md L300-L380

## Reglas fundidas (misma regla en varios ficheros → un dueño)
- R-servicios-007 = R-SKILL-012 → servicios.md §"Persistir"

## Reglas movidas
- …

## Verificación
- Reglas del inventario: <n>; OK: <n>; OK-PUNTERO: <n>; PERDIDA: 0
- Rondas: <n>
```

Muestra al usuario la tabla, los ficheros nuevos, las reglas fundidas y el `git diff --stat` del skill (los ficheros nuevos salen como untracked en `git status`). Recomienda pasar `/skill-reviewer` sobre el `SKILL.md` si se han movido secciones.

---

## Quick Guidelines

- Misma salida del modelo con menos palabras: se compacta la **forma**, nunca el contenido.
- El inventario de reglas de la Fase 1 es el contrato; la Fase 3 lo verifica regla a regla y **LIMIT** 3 rondas.
- Regla repetida → un dueño y punteros; motivo → una frase; prosa → receta; ejemplos → **LIMIT** 1 ✅ + 2 ❌ por regla; teoría general → fuera.
- No se tocan frontmatter, plantillas literales, bloques de código ni tokens de contrato; no se borran ni renombran ficheros.
- Lo que no hace falta siempre (plantillas, prompts de subagentes, catálogos, ejemplos largos; **LIMIT** ≥ 150 palabras) se propone como fichero aparte con un puntero «cárgalo cuando…»; solo se crea si el usuario lo marca en la Fase 1b.
- Un subagente por fichero en una única respuesta (**LIMIT** 6 por tanda); los subagentes no preguntan al usuario, devuelven `DUDA`.
- `--objetivo` es orientativo: no se fuerza recortando reglas.
- Punto de partida limpio en git: el informe es el `git diff`.

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — carpeta del skill a compactar (equivale al argumento posicional).
- `--out=<ruta>` — carpeta donde escribir el resultado en vez de en sitio (copia el skill y compacta la copia).
- `--root=<ruta>` — raíz alternativa a `.claude/skills/`.

En uso normal no se especifican.
