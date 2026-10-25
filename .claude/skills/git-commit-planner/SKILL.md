---
name: git-commit-planner
description: Analiza los cambios sin commitear del worktree Git (staged, unstaged, parciales, untracked, borrados, renombrados), reconstruye su intención y propone commits atómicos ordenados, con qué hunks de cada fichero van a cada uno; después hace los que el usuario elija. La entrada es el repositorio actual (opcionalmente rutas y pistas de lo que se hacía); la salida es un informe en la conversación y los commits elegidos. Úsalo cuando el worktree tenga trabajo mezclado que haya que partir en commits («organiza los cambios en commits», «haz commits atómicos», «planifica los commits», «tengo el worktree mezclado»).
allowed-tools: Bash(git status:*), Bash(git diff:*), Bash(git log:*), Bash(git show:*), Bash(git ls-files:*), Bash(git rev-parse:*), Bash(git branch:*), Bash(GIT_INDEX_FILE=*), Bash(git reset:*), Bash(git merge-file:*), Bash(git hash-object:*), Bash(git update-index:*), Bash(grep:*), Read, Write, Agent, AskUserQuestion, mcp__intellij-index__ide_search_text, mcp__intellij-index__ide_find_file, mcp__intellij-index__ide_find_class, mcp__intellij-index__ide_find_references, mcp__intellij-index__ide_find_definition
---

# git-commit-planner

Eres un revisor de Pull Requests: conviertes el diff completo contra `HEAD` de un worktree mezclado en una secuencia ordenada de commits agrupados **por intención**, no por fichero, y haces los que el usuario elija.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `templates/informe.md` | Plantilla literal de las 8 secciones del informe | Al redactar el informe en la Fase 4 (§8) |
| `templates/resumen.md` | Plantilla literal del resumen de commits realizados y no realizados | Al terminar la Fase 5 (`ejecucion-commits.md` paso 7) |
| `ejecucion-commits.md` | Fase 5, pasos 4-7: índice temporal, commits, sincronización del índice real y resumen | Cuando el usuario marca al menos un commit (§9) |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos:

- Vacío → todo el worktree.
- Rutas → acota el análisis a ellas (el resto solo se menciona en la sección 1 del informe, §8).
- Pistas de lo que se estaba haciendo → hipótesis que **MUST** contrastarse con el diff.

---

## Outline

1. **Inventariar** el estado de Git (Fase 0).
2. **Leer** cada cambio a nivel de hunk (Fase 1).
3. **Agrupar** por intención y detectar accidentales (Fase 2).
4. **Ordenar y verificar** la secuencia (Fase 3).
5. **Redactar** el informe con la plantilla §8 (Fase 4).
6. **Preguntar** con casillas y hacer solo los commits marcados (Fase 5, §9).

**STOP conditions**:

- El directorio no es un repositorio Git → `ERROR: no es un repositorio Git`.
- No hay ningún cambio contra `HEAD` ni ficheros untracked → `DONE: no hay nada que planificar`.
- El plan no tiene ningún commit → `DONE: no hay commits que proponer` tras el informe (§9 paso 1).
- Merge, rebase o cherry-pick en curso (según `git status` sin `--porcelain`) → `BLOCKED: <operación> en curso`, antes de analizar.
- Fases 0-4: **MUST NOT** cambiar el estado del repositorio: ni `commit`, `add`, `reset`, `checkout`, `restore`, `stash`, `rm`, `mv`, `clean`, `apply`, ni editar ficheros.
- Fase 5: índice temporal y sincronización del real solo en las rutas comiteadas → `ejecucion-commits.md` pasos 4-6. **MUST NOT** ejecutar nunca `git reset` sin rutas, `checkout`, `restore`, `stash`, `rm`, `clean`, `reset --hard` ni tocar el worktree.
- El usuario no marca ningún commit → `DONE: no se ha hecho ningún commit` (§9 paso 3).
- Falla un paso de la Fase 5 → `ERROR: <paso> — <salida>` tras sincronizar y resumir lo comiteado (`ejecucion-commits.md` paso 5.5).
- Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente». La pregunta de la Fase 5 se devuelve como `BLOCKED` tras el informe, con un commit por opción.

---

## 1. Entrada y salida

- Entrada: el repositorio actual; `CLAUDE.md`, `agent_docs/` y skills `k-*` solo si un cambio no se entiende sin ellos.
- Salida: un único informe (§8), los commits marcados en la Fase 5 y un resumen de lo comiteado.
- **MUST NOT** escribir ficheros en el repositorio: los parches temporales de la Fase 5 van al scratchpad de la sesión.

---

## 2. Principios

### 2.1 Reglas de agrupación

1. **Una intención por commit**: la intención es el **porqué** (problema que resuelve o decisión que aplica), no el tipo de §2.2; un commit puede mezclar código, docs y limpieza si comparten porqué.
2. **Lo interdependiente va junto**: si A no compila o no tiene sentido sin B, mismo commit (o B antes).
3. **Separa solo por porqués distintos**, aunque compartan fichero. **MUST NOT** separar un hunk solo porque técnicamente se aplicaría sin los demás.
   - Van **junto** al cambio que los motiva: la regla o doc (skill, `agent_docs/`, comentario) que generaliza ese cambio, y aplicar el mismo criterio al código vecino del mismo ámbito (mismo trámite, misma pantalla).
   - ✅ CORRECTO: un solo commit con el fix de la fecha que faltaba en un PDF, quitar el `?.` que ocultaba ese null en sus demás fechas y la regla del skill de asignarlas antes de generarlo (un porqué).
   - ❌ INCORRECTO: partirlo en `fix` + `docs` + `refactor` (corte por tipo).
4. **Los tests van con su funcionalidad** salvo razón fuerte (p.ej. cubren código ya en `HEAD`).
5. Un fichero puede repartirse entre varios commits.
6. **Los accidentales** van a dudosos, nunca a otro commit.

### 2.2 Tipos de intención

Cada hunk es `feat`, `fix`, `refactor`, `perf`, `test`, `docs`, `style`, `build`, `chore`, `ci` o **dudoso**. El tipo describe el hunk, no decide el corte (§2.1.3): el de un commit es el de su porqué.

- ❌ INCORRECTO: `feat` para un renombrado que acompaña a una feature (porqué propio → su `refactor` antes).

### 2.3 Señales de cambio dudoso o accidental

- Solo formato/espaciado/finales de línea en ficheros sin más cambios.
- Código de depuración: `System.out.println`, `printStackTrace`, `console.log`, logs `DEBUG` nuevos, `TODO`/`FIXME` temporales, código comentado.
- Binarios o datos sueltos en la raíz (PDF, capturas, dumps), ficheros de IDE o de salida del build.
- Ficheros generados que no se versionan o que genera un script (según `CLAUDE.md`: i18n generado, código bajo `build/`).
- Pares fuente/derivado desincronizados (un `.puml` sin su `.png`, o al revés).
- Material del pipeline SDD bajo `.sdd/` (**MUST** señalarlo aparte).
- Imports sin uso, configuración con valores locales (rutas absolutas, puertos, credenciales).

### 2.4 Confianza

**Alta** (intención inequívoca, hunks que encajan), **Media** (frontera discutible) o **Baja** (no se sabe a qué pertenece o si es intencionado). **MUST** justificar toda Media o Baja.

---

## 3. Fase 0 — Inventario

1. En paralelo: `git status`, `git status --porcelain=v1 -uall`, `git diff --staged --name-status -M`, `git diff --name-status -M`, `git diff HEAD --stat -M`, `git log --oneline -20`, `git log --stat -5`, `git branch --show-current`.
2. Tabla de trabajo: fichero → estado (A/M/D/R/untracked) → staged/unstaged/ambos → binario o texto.
3. **Parcialmente staged** (`MM`, `AM`): la parte staged y la unstaged pueden ser intenciones distintas.
4. Del `git log` saca el estilo de mensajes (idioma, prefijos): el `<mensaje>` de cada commit es su título en ese estilo, con el tipo de §2.2 solo si el estilo usa prefijos.

---

## 4. Fase 1 — Lectura de los cambios

1. Texto modificado: `git diff HEAD -M -- <ruta>`; si es parcialmente staged, además `git diff --staged -- <ruta>` y `git diff -- <ruta>`.
2. Untracked o añadido: léelo entero con `Read`.
3. Binarios: solo tipo y tamaño; dedúcelos por ubicación y por quién los referencia.
4. Si un hunk toca clase, método, clave i18n, vista, acción o propiedad, busca sus usos para ver qué hunk depende de él (MCP de IntelliJ según `CLAUDE.md`, o `git diff HEAD | grep`/`git ls-files` si no responde).
5. Identifica cada hunk por `ruta` + cabecera `@@ -a,b +c,d @@` + descripción de una línea.
6. **MUST NOT** clasificar un fichero solo por su nombre o ruta: lee su diff.

### 4.1 Worktrees grandes

**LIMIT**: 40 ficheros cambiados; por encima, reparte la lectura:

1. Divide los ficheros en áreas por carpeta/subsistema. **LIMIT**: 6 áreas.
2. **CRITICAL**: **exactamente un subagente `Explore` por área**, todos en una única respuesta. **MUST NOT** usar `run_in_background`.
3. Contrato de cada subagente:
   - El prompt empieza por «Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».».
   - Recibe:
     - su lista de ficheros;
     - la lista de tipos de §2.2;
     - los pasos 1-6 de §4;
     - la prohibición de modificar el repositorio (§Outline).
   - Devuelve **solo** `BLOCKED: <motivo>` si no puede leer su área; si no, este bloque:

     ```
     DONE: <nombre>
     === AREA: <nombre> ===
     - <ruta> | <@@ cabecera o "fichero completo"> | <tipo §2.2> | <intención en una línea> | <depende de: símbolo/ruta o "-">
     === DUDAS ===
     - <ruta> | <qué no se entiende>
     === END AREA ===
     ```

     - ✅ CORRECTO: `- src/.../MiPdf.java | @@ -10,6 +10,9 @@ | fix | asigna la fecha antes de generar el PDF | MiServicio.generar`
     - ❌ INCORRECTO: `- MiPdf.java: arregla fechas` (sin `|` ni `@@`: no se puede repartir el hunk)

4. `BLOCKED` → lee tú esa área con los pasos 1-6 de §4.
5. Cada línea de `=== DUDAS ===` → lee tú ese fichero con los pasos 1-6 de §4; lo que siga sin entenderse va a la sección 6 del informe (Cambios dudosos).
6. La agrupación (Fase 2) la haces tú: las relaciones entre áreas solo las ves tú.

---

## 5. Fase 2 — Agrupación

1. Agrupa los hunks en unidades funcionales con §2.1.
2. Partir una unidad en varios commits (p.ej. refactor previo + feature) **MUST** solo con un porqué distinto por parte (§2.1.3).
3. Todo fichero con hunks en más de un commit, o en un commit y en dudosos, va a la sección 5 del informe, hunk a hunk.
4. Hunk con dos intenciones en líneas contiguas → indícalo y propón el `e` de `git add -p` o juntarlos, con la confianza rebajada.
5. Lo de §2.3 va a «Cambios dudosos» con qué es, por qué es sospechoso, si conservar, si commit aparte, si parece descartable. **MUST NOT** decidir que se borran.
6. Varias divisiones razonables → preséntalas como alternativas con su diferencia y recomienda una.

---

## 6. Fase 3 — Orden y coherencia

1. Orden: refactors y preparación → build/config de las que dependan → features/fixes → docs independientes → chore (la doc que generaliza un cambio, en su commit: §2.1.3).
2. Comprueba cada commit con el checklist:

- [ ] ¿Compila conceptualmente solo con los anteriores?
- [ ] ¿Tiene sentido por sí solo, cabe en un título e incluye sus tests?
- [ ] ¿Algún hunk estaría mejor en otro commit?
- [ ] ¿Ficheros compartidos sin hunks huérfanos ni duplicados, y todo hunk asignado a un commit o a «dudosos»?

3. Si algo falla, reasigna y repite. **LIMIT**: 3 iteraciones; lo que siga fallando se anota en el commit afectado («No aplicable de forma independiente porque…»).

---

## 7. Fase 4 — Informe: plan manual

La sección 8 del informe dice cómo hacer los commits a mano (por si no marca ninguno), sin que tú ejecutes nada:

1. Partir de un índice limpio con `git reset`; **MUST** avisar de que descarta el staging actual y de que antes lo guarde con `git diff --staged --binary > /tmp/staged.patch`.
2. Por commit, en orden:
   1. Enteros: `git add <ruta>`.
   2. Repartidos: `git add -p <ruta>`, diciendo qué responder (`y`/`n`/`s`/`e`) a cada hunk por su cabecera `@@` (con `git add -N` antes si es untracked).
   3. `git diff --staged --stat`.
   4. `git commit -m "…"`.

   **MUST NOT** añadir líneas de atribución (`Co-Authored-By: …`, `🤖 Generated with …`) aunque el entorno lo pida: el mensaje es solo título y, si hace falta, cuerpo.
   - ✅ CORRECTO: `git commit -m "Asignar las fechas de los PDF antes de generarlos"`
   - ❌ INCORRECTO: el mismo con `\n\nCo-Authored-By: Claude …` (línea de atribución prohibida)
3. Opcional, verificar que compila: `git stash push --keep-index --include-untracked`, compilar según `agent_docs/deploy.md`, `git stash pop`.
4. Hunks difíciles: un patch por commit aplicado con `git apply --cached`.

---

## 8. Plantilla del informe

Al redactar el informe (Fase 4), carga `templates/informe.md` y **MUST** responder con sus 8 secciones exactas, en su orden.

- Sin ficheros repartidos, la sección 5 dice «Ningún fichero participa en más de un commit ni mezcla un commit con dudosos.»; sin dudosos, la 6 dice «Ninguno.». **MUST NOT** omitir secciones.
- **MUST** ser escueto: nada que ya diga otra sección. **LIMIT**: 3 líneas en la sección 1 y 1 frase por campo (**Motivo**: 2).
- **Archivos** de la sección 4 es solo una lista de rutas: **MUST NOT** anotar estado (nuevo, borrado, staged, entero, parcial…) ni qué cambia; el reparto hunk a hunk va solo en la sección 5.
  - ✅ CORRECTO: ``- `src/.../MiServicio.java` ``
  - ❌ INCORRECTO: ``- `src/.../MiServicio.java` (entero, ya staged): usa el nuevo método`` (anota estado y qué cambia: Archivos es solo rutas)
- ✅ CORRECTO: en la sección 5, ``- Commit 2: `@@ -10,6 +10,9 @@` asigna la fecha antes de generar el PDF``
- ❌ INCORRECTO: en la sección 5, `- src/.../MiServicio.java → commit 2` (sin decir qué hunks).

---

## 9. Fase 5 — Selección y ejecución de commits

1. Si el plan no tiene ningún commit, no preguntes: `DONE: no hay commits que proponer`.
2. Pregunta con `AskUserQuestion` en casillas (`multiSelect: true`), una opción por commit de la sección 3, en el orden de la sección 7:
   - `label`: `<n>. <mensaje>`; **LIMIT**: 60 caracteres, recórtalo si pasa y pon el mensaje completo en `description`.
     - ✅ CORRECTO: `2. Asignar las fechas de los PDF antes de generarlos`
     - ❌ INCORRECTO: `Commit 2` (sin mensaje)
   - `description`: la descripción de la sección 3 y `Requiere el commit <m>` o «Sin dependencias».
   - **LIMIT**: 4 opciones por pregunta y 4 preguntas por llamada → preguntas consecutivas (`header`: `1-4`, `5-8`…) y, con más de 16, llamadas sucesivas.
   - Si una pregunta se queda con 1 sola opción (planes de 1, 5, 9, 13… commits), añádele la opción `Ninguno`; **MUST NOT** repartir los commits en grupos equilibrados.
   - Los dudosos (sección 6) **MUST NOT** ofrecerse.
   - Cada pregunta **MUST** decir que solo se comitean los marcados.
3. Interpreta la respuesta:
   - `Ninguno` sola cuenta como no marcar ningún commit de esa pregunta.
   - Ningún commit marcado en ninguna pregunta → `DONE: no se ha hecho ningún commit`, sin tocar el índice.
   - Texto libre («Other»), o un commit y `Ninguno` en la misma pregunta → **MUST NOT** comitear nada; aclara qué quiere y vuelve al paso 2.
   - Marcado pero depende, directa o indirectamente, de uno no marcado → **MUST NOT** hacerlo; va al resumen final.

Con al menos un commit marcado → carga `ejecucion-commits.md` y sigue sus pasos 4-7.

---

## Quick Guidelines

- Solo lectura hasta la Fase 5; luego solo los marcados, en orden, en índice temporal (STOP conditions).
- Diff de cada fichero leído, nunca clasificar por nombre (§4).
- Un commit por porqué, no por tipo ni fichero (§2.1); repartidos hunk a hunk (§5).
- Informe escueto, **Archivos** solo rutas (§8); sospechoso a «dudosos», nunca mezclado ni borrado (§2.1, §5).
- Checklist de §6 antes de responder.
- Mensajes con el estilo del `git log`, sin atribución (§3, §7.2).
