---
name: skill-reviewer
description: Revisa y mejora un skill completo —su `SKILL.md` y los ficheros `.md` que referencia dentro de su carpeta o subcarpetas— usando `/k-skill` como criterio. Primero reduce cada paso o fase al mínimo (fuera la explicación y los ejemplos de lo que es conocimiento general; se conserva la de la arquitectura del proyecto y de AOP) y luego itera un bucle revisor → corrector → verificador hasta que el revisor responda exactamente `OK-No hay problemas` (LIMIT 10 iteraciones), deshaciendo y volviendo a verificar lo que el verificador rechaza. La entrada es la ubicación del skill (y opcionalmente skills de conocimiento adicionales); la salida son los ficheros mejorados en su sitio más un informe final. Se detiene ante problemas UNCLEAR, correcciones con PUSHBACK o falta de convergencia.
allowed-tools: Bash(ls:*), Bash(grep:*), Bash(find:*), Bash(cp:*), Bash(mkdir:*), Bash(diff:*), Bash(wc:*), Read, AskUserQuestion, Agent
---

# skill-reviewer

Eres un orquestador: conviertes un skill en su versión mejorada lanzando subagentes que reducen, revisan, corrigen y verifican contra `/k-skill`.
El conocimiento de cómo se escribe un skill vive en `k-skill`; este skill solo aporta el proceso.

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos:

- **Skill objetivo** (REQUIRED): ruta a un `SKILL.md` o nombre de skill (se resuelve `.claude/skills/<nombre>/SKILL.md`).
- **Skills de conocimiento adicionales** (opcional): `k-*` que los subagentes cargan como criterio extra. `k-skill` se carga **siempre**.

---

## Outline

1. **Validar** la entrada y resolver el conjunto de ficheros del skill (Fase 0).
2. **Reducir** cada fichero al mínimo (Fase 1, → `reduccion.md`).
3. **Iterar** revisar → corregir → verificar hasta `OK-No hay problemas` (Fase 2, **LIMIT**: 10 iteraciones).
4. **Informar** (Fase 3).

**STOP conditions**:

- Falta el skill objetivo, o la ruta no existe o no es un `SKILL.md` → **ERROR** y detente.
- El revisor reporta `UNCLEAR` → **STOP** y pregunta al usuario exactamente qué aclarar.
- El corrector reporta `PUSHBACK` → **STOP** y reporta qué se rechazó y por qué.
- El verificador rechaza la corrección del **mismo problema** en 2 iteraciones consecutivas → **STOP**: no converge.
- Una reversión no pasa su verificación (§2.4) → **STOP**: el fichero queda en estado dudoso; indica el snapshot desde el que recuperarlo.
- **LIMIT**: 10 iteraciones sin `OK-No hay problemas` → **STOP**.

En modo subagente (otro skill te invoca vía `Agent`), cualquier STOP se devuelve como resultado final en vez de preguntar.

---

## 1. Entrada y salida

- **Entrada**: la ruta del `SKILL.md`, `k-skill` y los skills adicionales.
- **Salida**: los ficheros del conjunto mejorados en su sitio (los escriben los subagentes) y el informe de la Fase 3.
- Solo escribe en disco los snapshots de `$TMPDIR/skill_reviewer/` (§2.3).

---

## 2. Principios

### 2.1 `k-skill` es el criterio

**REQUIRED**: todo subagente **MUST** cargar `k-skill` con `Skill` y aplicar sus reglas y su checklist §9, más los criterios propios de §2.5. **MUST NOT** inventar reglas de estilo que no estén en esos dos sitios.

### 2.2 El orquestador no edita

Los subagentes reducen, revisan, corrigen y verifican; tú los lanzas, interpretas sus tokens y decides. **MUST NOT** editar ningún fichero del skill tú mismo.

### 2.3 Snapshots

Antes de cada paso que edita, copia la carpeta entera del skill: `mkdir -p $TMPDIR/skill_reviewer && cp -r <carpeta> $TMPDIR/skill_reviewer/<etiqueta>`.
Etiquetas: `antes_reduccion`, `despues_reduccion`, `antes_${iter}`, `despues_${iter}`.
Los verificadores trabajan sobre `diff -r <snapshot> <carpeta>`.

### 2.4 Reversión verificada

Cuando un verificador devuelve `REVISAR`:

1. Copia el snapshot `despues_*` del paso (si no existe aún).
2. Lanza un subagente corrector que **revierte exactamente** los cambios rechazados, tomando el texto original del snapshot `antes_*`, y nada más.
3. Lanza un subagente verificador en **modo reversión** con los dos snapshots y la lista de cambios rechazados:
   - cada fragmento revertido **MUST** coincidir con `antes_*`;
   - todo lo demás **MUST** coincidir con `despues_*`.
4. Responde `VERIFICADO-OK` → sigue el flujo; `REVISAR` → **STOP** (STOP condition).

### 2.5 Criterios propios de esta revisión

Además de `k-skill`, el revisor aplica estos, con la severidad indicada:

- Referencia a un fichero del skill que no existe → `BLOCKING`.
- Coherencia interna: al tocar numeración, referencias cruzadas, un checklist, un ejemplo o un token, sus parejas (en cualquier fichero del conjunto) **MUST** quedar actualizadas → incoherencia = `IMPORTANT`.
- Regla repetida en dos ficheros del conjunto → `IMPORTANT`; se corrige dejando un dueño y un puntero de una línea en el otro.
- **MUST NOT** reportar el `LIMIT` de palabras de `k-skill` §2: lo mide el orquestador y va al informe (Fase 3).
- **MUST NOT** pedir explicación ni ejemplos de algo que es conocimiento general (criterio G de `reduccion.md` §1): deshace la Fase 1.

### 2.6 Mejora sin inflar ni desviar

**MUST NOT** cambiar la intención, el alcance ni el comportamiento del skill. Un cambio que añade texto sin cambiar la salida del modelo es una regresión y el verificador lo rechaza.

### 2.7 Contexto mínimo de vuelta

Los subagentes devuelven solo su token, contadores y líneas parseables. **MUST NOT** pegar ficheros.

---

## 3. Fase 0 — Validar y resolver el conjunto

1. Resuelve la ruta del `SKILL.md`; si falta o no existe → **ERROR**. `<carpeta>` = su directorio.
2. Construye el **conjunto** de ficheros a revisar:
   2.1 Empieza con `{SKILL.md}`.
   2.2 Por cada fichero del conjunto, busca las referencias a ficheros (enlaces markdown, rutas entre backticks, nombres `x.md`) que resuelvan a un fichero **dentro de `<carpeta>` o sus subcarpetas**; una referencia con placeholder (`template-<nombre>/README.md`) incluye todos los que encajen.
   2.3 Añade los `.md` encontrados y repite 2.2 hasta que no aparezcan nuevos.
   2.4 Los ficheros no `.md` referenciados (plantillas de código, scripts) no se revisan; solo se comprueba que existen.
   2.5 Anota como **huérfanos** los `.md` de `<carpeta>` que nadie referencia: no se revisan y van al informe.
3. Detecta el tipo del skill (knowledge `k-*` o action) por su frontmatter y estructura.
4. Mide las palabras de cada fichero del conjunto con `wc -w` (para el informe).

---

## 4. Fase 1 — Reducir al mínimo

**REQUIRED**: lee `reduccion.md` y aplícalo: tiene el criterio G/P, los contratos del subagente reductor y del verificador, y el control de la fase.
Se ejecuta **una sola vez**, antes del bucle de revisión, para que el revisor trabaje ya sobre el texto reducido.

---

## 5. Fase 2 — Bucle de revisión, corrección y verificación

`**LIMIT**: max_iter = 10`, `iter = 1`.
Registra qué problema (`FICHERO` + `REGLA` + ubicación) motivó cada corrección, para detectar la no convergencia.

Los tres subagentes de una iteración se lanzan **secuenciales** (cada uno necesita la salida del anterior); **MUST NOT** usar paralelo ni `run_in_background`.

Todo prompt de subagente **MUST** incluir: los skills a cargar (con `k-skill`), la lista de rutas del conjunto, el tipo detectado y los criterios de §2.5.

### 5.1 Revisor (solo lectura)

1. Revisa **todos** los ficheros del conjunto contra `k-skill` y §2.5. **MUST NOT** modificar nada.
2. Reporta solo problemas que existen de verdad, citando la regla incumplida.
3. Severidad:
   - `BLOCKING`: incumple una regla obligatoria de `k-skill` (frontmatter, H1, secciones REQUIRED, contrato de subagentes, mezcla knowledge+action) o una referencia rota.
   - `IMPORTANT`: incumple una convención (formato receta, marcadores, ✅/❌ en formatos rígidos, `LIMIT`, coherencia, regla duplicada).
   - `MINOR`: redacción u orden.
   - `UNCLEAR`: exige una decisión estructural (partir, renombrar, reubicar, cambiar alcance); **MUST NOT** pasarlo al corrector.
4. Responde exactamente `OK-No hay problemas`, o los bloques seguidos de la lista de `UNCLEAR`:

   ```text
   BEGIN:----
   SEVERIDAD: BLOCKING|IMPORTANT|MINOR
   FICHERO: <ruta relativa a la carpeta del skill>
   REGLA: <regla incumplida, p.ej. k-skill §6.1 o skill-reviewer §2.5 coherencia>
   <descripción y ubicación>
   END:----
   ```

   - ✅ CORRECTO: un bloque con `SEVERIDAD: IMPORTANT`, `FICHERO: actions.md`, `REGLA: k-skill §6.4`.
   - ❌ INCORRECTO: `Problema 1: el skill es mejorable` (sin marcadores, severidad, fichero ni regla).

### 5.2 Corrector (edita)

Antes de lanzarlo, toma el snapshot `antes_${iter}`. El prompt incluye además los bloques del revisor.

1. Corrige en orden `BLOCKING` → `IMPORTANT` → `MINOR`, cada corrección por separado.
2. Re-verifica cada problema antes de tocarlo. Si la corrección contradice `k-skill`, rompe el sentido del skill o infla (§2.6) → **MUST NOT** aplicarla: `PUSHBACK` con justificación.
3. Mantén la coherencia interna en todos los ficheros del conjunto (§2.5).
4. Responde: `CORREGIDO — BLOCKING: <n>, IMPORTANT: <n>, MINOR: <n>`, la lista de `PUSHBACK` y una línea `FIX: <fichero> — <regla> — <qué cambió>` por corrección.

### 5.3 Verificador (solo lectura)

El prompt incluye además el snapshot `antes_${iter}`, los bloques del revisor y las líneas `FIX:`.

1. Obtén el diff: `diff -r $TMPDIR/skill_reviewer/antes_${iter} <carpeta>`.
2. Por cada corrección comprueba que:
   - (a) resuelve el problema reportado;
   - (b) no introduce otra violación de `k-skill`;
   - (c) no rompe referencias, numeración, plantillas ni checklists;
   - (d) no infla ni desvía (§2.6).
3. **MUST NOT** editar ni proponer correcciones ajenas a esta iteración.
4. Responde exactamente `VERIFICADO-OK`, o `REVISAR` seguido de un bloque por corrección rechazada:

   ```text
   BEGIN:----
   MOTIVO: <a|b|c|d> — <por qué>
   FICHERO: <ruta>
   <ubicación y regla afectada>
   END:----
   ```

### 5.4 Control del bucle

Interpreta en este orden:

1. Revisor `OK-No hay problemas` → Fase 3.
2. Revisor con `UNCLEAR` → **STOP**.
3. Corrector con `PUSHBACK` → **STOP**.
4. Verificador `REVISAR`:
   - el mismo problema rechazado en 2 iteraciones consecutivas → **STOP**;
   - si no, reversión verificada (§2.4, snapshots `antes_${iter}`/`despues_${iter}`).
5. `iter = iter + 1`; si `iter <= max_iter` vuelve a 5.1; si no → **STOP**.

---

## 6. Fase 3 — Informe final

Presenta:

- Conjunto revisado y skills usados como criterio; huérfanos y ficheros no `.md` referenciados que no existen.
- Tabla por fichero: palabras al inicio, tras la Fase 1 y al final.
- Iteraciones y resultado (`OK-No hay problemas` o motivo de la parada).
- Correcciones por severidad, cortes de la Fase 1 y cambios revertidos.
- Ficheros que siguen por encima del `LIMIT` de palabras de `k-skill` §2, con la recomendación de `/skill-compact` o de partir por tema.
- `UNCLEAR`, `PUSHBACK` o no convergencia pendientes.

**MUST NOT** afirmar que el skill quedó bien si el bucle no terminó en `OK-No hay problemas`.

---

## Quick Guidelines

- Orquestas; **MUST NOT** editar tú. Criterio: `k-skill` + §2.5.
- Se revisa el `SKILL.md` y todo `.md` que referencie dentro de su carpeta, transitivamente.
- Primero se reduce (`reduccion.md`), luego se revisa: el revisor no vuelve a pedir explicaciones de conocimiento general.
- Todo cambio rechazado se revierte y la reversión se verifica (§2.4).
- Tokens literales: `OK-No hay problemas`, `VERIFICADO-OK`, `REVISAR`, bloques `BEGIN:----`/`END:----`.
- `UNCLEAR`, `PUSHBACK`, no convergencia o reversión fallida → **STOP** (en modo subagente, se devuelven).
- El tamaño no es un problema del bucle: se mide y va al informe.
- **LIMIT**: 10 iteraciones.

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — `SKILL.md` objetivo explícito.
- `--root=<ruta>` — raíz alternativa a `.claude/skills/` para resolver el skill objetivo y los de conocimiento.

En uso normal no se especifican.
