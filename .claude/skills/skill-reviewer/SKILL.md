---
name: skill-reviewer
description: Revisa y mejora un skill completo —su `SKILL.md` y los ficheros `.md` que referencia dentro de su carpeta o subcarpetas— usando `/k-skill` como criterio. Primero reduce cada paso o fase al mínimo, con una explicación proporcional a lo poco obvio que es cada regla (lo general queda en una línea; lo difícil de la arquitectura del proyecto y de AOP conserva su explicación) y luego itera un bucle revisor → corrector → verificador hasta que el revisor responda exactamente `OK-No hay problemas` (LIMIT 10 iteraciones), deshaciendo y volviendo a verificar lo que el verificador rechaza. La entrada es la ubicación del skill (y opcionalmente skills de conocimiento adicionales y decisiones ya tomadas); la salida son los ficheros mejorados en su sitio más un informe final. Los problemas UNCLEAR se apartan sin parar el bucle y se preguntan al final; se detiene ante correcciones con PUSHBACK o falta de convergencia.
allowed-tools: Bash(ls:*), Bash(grep:*), Bash(find:*), Bash(cp:*), Bash(mkdir:*), Bash(diff:*), Bash(wc:*), Bash(python3:*), Read, AskUserQuestion, Agent
---

# skill-reviewer

Eres un orquestador: conviertes un skill en su versión mejorada lanzando subagentes que reducen, revisan, corrigen y verifican contra `/k-skill`.
El conocimiento de cómo se escribe un skill vive en `k-skill`; este skill solo aporta el proceso.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `reduccion.md` | Criterio de niveles G/S/D y contratos del reductor y su verificador | En la Fase 1 |
| `agents/comprobador-checks.md` | Rol del subagente que comprueba los checks `CHK-*` de `k-skill/checks.md` | Al lanzar el comprobador en cada iteración de la Fase 2 |
| `scripts/checks.py` | Comprobación determinista de los checks de tipo `script` | Se ejecuta en las Fases 0 y 3, y lo ejecuta el comprobador |

Dependencias: `python3` (solo biblioteca estándar) y `git` para `CHK-EV.5`.

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos:

- **Skill objetivo** (REQUIRED): ruta a un `SKILL.md` o nombre de skill (se resuelve `.claude/skills/<nombre>/SKILL.md`).
- **Skills de conocimiento adicionales** (opcional): `k-*` que los subagentes cargan como criterio extra. `k-skill` se carga **siempre**.
- **Decisiones ya tomadas** (opcional): respuestas del usuario a `UNCLEAR` de una ejecución anterior. Revisor y corrector las aplican como criterio; el revisor **MUST NOT** volver a reportarlas como `UNCLEAR`.

---

## Outline

1. **Validar** la entrada y resolver el conjunto de ficheros del skill (Fase 0).
2. **Reducir** cada fichero al mínimo (Fase 1, → `reduccion.md`).
3. **Iterar** revisar y comprobar checks → corregir → verificar hasta `OK-No hay problemas` y `CHECKS-OK` (Fase 2, **LIMIT**: 10 iteraciones).
4. **Informar** con línea de resultado (Fase 3).

**STOP conditions**:

- Falta el skill objetivo, o la ruta no existe o no es un `SKILL.md` → **ERROR** y detente.
- Quedan `UNCLEAR` apartados al terminar el bucle → `BLOCKED: <n> problemas UNCLEAR` en la Fase 3, preguntando al usuario exactamente qué aclarar (no paran el bucle, §5.5).
- El corrector reporta `PUSHBACK` → `BLOCKED: <n> correcciones con PUSHBACK`, con qué se rechazó y por qué.
- El verificador rechaza la corrección del **mismo problema** en 2 iteraciones consecutivas → `STOP-LIMIT: 2 rechazos de <problema> — no converge`.
- Una reversión no pasa su verificación (§2.4) → `BLOCKED: reversión fallida — <snapshot desde el que recuperar>`.
- **LIMIT**: 10 iteraciones sin `OK-No hay problemas` y `CHECKS-OK` → `STOP-LIMIT: 10 iteraciones — <problemas pendientes>`.

Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente»: cualquier STOP se devuelve como resultado final.

---

## 1. Entrada y salida

- **Entrada**: la ruta del `SKILL.md`, `k-skill` y los skills adicionales.
- **Salida**: los ficheros del conjunto mejorados en su sitio (los escriben los subagentes) y el informe de la Fase 3.
- Solo escribe en disco los snapshots de `$TMPDIR/skill_reviewer/` (§2.3).

---

## 2. Principios

### 2.1 `k-skill` es el criterio

**REQUIRED**: todo subagente **MUST** cargar `k-skill` con `Skill` y aplicar sus reglas y sus checks (`k-skill/checks.md`), más los criterios propios de §2.5. **MUST NOT** inventar reglas de estilo que no estén en esos sitios.

### 2.2 El orquestador no edita

Los subagentes reducen, revisan, corrigen y verifican; tú los lanzas, interpretas sus tokens y decides. **MUST NOT** editar ningún fichero del skill tú mismo.

### 2.3 Snapshots

Antes de cada paso que edita, copia la carpeta entera del skill: `mkdir -p $TMPDIR/skill_reviewer/<nombre-skill> && cp -r <carpeta> $TMPDIR/skill_reviewer/<nombre-skill>/<etiqueta>`.
El `<nombre-skill>` en la ruta **MUST** estar: permite revisar varios skills en paralelo sin que se pisen los snapshots.
Cualquier otro fichero temporal (salidas del revisor, líneas `FIX:`, prompts) **MUST** ir también bajo `$TMPDIR/skill_reviewer/<nombre-skill>/`, nunca suelto en `$TMPDIR`.
Etiquetas: `antes_reduccion`, `despues_reduccion`, `antes_${iter}`, `despues_${iter}`.
Los verificadores trabajan sobre `diff -r <snapshot> <carpeta>`.

### 2.4 Reversión verificada

Cuando un verificador devuelve `REVISAR`:

1. Copia el snapshot `despues_*` del paso (si no existe aún).
2. Lanza un subagente corrector que **revierte exactamente** los cambios rechazados, tomando el texto original del snapshot `antes_*`, y nada más.
3. Lanza un subagente verificador en **modo reversión** con los dos snapshots y la lista de cambios rechazados:
   - cada fragmento revertido **MUST** coincidir con `antes_*`;
   - todo lo demás **MUST** coincidir con `despues_*`.
4. Responde `VERIFICADO-OK` → sigue el flujo; `REVISAR` → `BLOCKED: reversión fallida` (STOP condition).

### 2.5 Criterios propios de esta revisión

Además de `k-skill`, el revisor aplica estos, con la severidad indicada:

- **MUST NOT** reportar nada que cubra un check de `k-skill/checks.md`: lo comprueba el comprobador (§5.2).
- Referencia a un fichero del skill que no existe y que no detecta `CHK-EST.5` → `BLOCKING`.
- Coherencia interna: al tocar numeración, referencias cruzadas, un checklist, un ejemplo o un token, sus parejas (en cualquier fichero del conjunto) **MUST** quedar actualizadas → incoherencia = `IMPORTANT`.
- Matiz de `CHK-HI.5` (regla repetida en dos ficheros), que el orquestador pasa al comprobador como decisión tomada: se corrige dejando un dueño y un puntero de una línea en el otro.
  Excepción: si las copias las leen subagentes distintos que no cargan el fichero del dueño (cada uno solo ve su prompt y la plantilla), un puntero haría que la regla no les llegara, así que **MUST NOT** reportarse como duplicada.
  Si la misma regla está en tres o más de esos prompts, se reporta `MINOR` proponiendo sacarla a un fragmento común que cada prompt mande leer.
- **MUST NOT** pedir más explicación ni ejemplos de los que fija el nivel de `reduccion.md` §1 para ese fragmento: deshace la Fase 1.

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
5. Ejecuta `python3 .claude/skills/skill-reviewer/scripts/checks.py <carpeta>` y guarda su salida como checks iniciales del informe; con salida `2` → **ERROR**.

---

## 4. Fase 1 — Reducir al mínimo

**REQUIRED**: lee `reduccion.md` y aplícalo: tiene el criterio de niveles G/S/D, los contratos del subagente reductor y del verificador, y el control de la fase.
Se ejecuta **una sola vez**, antes del bucle de revisión, para que el revisor trabaje ya sobre el texto reducido.

---

## 5. Fase 2 — Bucle de revisión, corrección y verificación

`**LIMIT**: max_iter = 10`, `iter = 1`.
Registra qué problema (`FICHERO` + `REGLA` + ubicación) motivó cada corrección, para detectar la no convergencia.

Orden de una iteración:

1. **REQUIRED**: exactamente 2 subagentes en paralelo, en una única respuesta con 2 invocaciones a `Agent`: el revisor (§5.1) y el comprobador (§5.2). Los dos son de solo lectura y **MUST NOT** usar `AskUserQuestion`.
2. Después, el corrector (§5.3) y el verificador (§5.4), secuenciales: cada uno necesita la salida del anterior.
3. **MUST NOT** usar `run_in_background`.

Todo prompt de subagente **MUST** empezar por «Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».» (su carpeta de salida es la del skill) e incluir: los skills a cargar (con `k-skill`), la lista de rutas del conjunto, el tipo detectado, los criterios de §2.5 y las decisiones ya tomadas. Los del revisor y el comprobador incluyen además los `UNCLEAR` apartados.

### 5.1 Revisor (solo lectura)

1. Revisa **todos** los ficheros del conjunto contra `k-skill` y §2.5. **MUST NOT** modificar nada.
2. Reporta solo problemas que existen de verdad, citando la regla incumplida.
3. Severidad:
   - `BLOCKING`: incumple una regla obligatoria de `k-skill` (frontmatter, H1, secciones REQUIRED, contrato de subagentes, mezcla knowledge+action) o una referencia rota.
   - `IMPORTANT`: incumple una convención (formato receta, marcadores, ✅/❌ en formatos rígidos, `LIMIT`, coherencia, regla duplicada).
   - `MINOR`: redacción u orden.
   - `UNCLEAR`: exige una decisión que el bucle no puede tomar (partir, cambiar alcance o comportamiento, o mover o renombrar sin un destino único); **MUST NOT** pasarlo al corrector.
     Con destino único (`k-skill/checks.md` §1) es `IMPORTANT`, con la ruta de destino.
     **MUST NOT** reportar ningún problema que dependa de un `UNCLEAR` sin resolver, ni los `UNCLEAR` ya apartados que le pase el orquestador.
4. Responde exactamente `OK-No hay problemas` (no hay bloques; puede seguir la lista de `UNCLEAR` nuevos), o los bloques seguidos de la lista de `UNCLEAR` nuevos:

   ```text
   BEGIN:----
   SEVERIDAD: BLOCKING|IMPORTANT|MINOR
   FICHERO: <ruta relativa a la carpeta del skill>
   REGLA: <regla incumplida, p.ej. k-skill estilo.md §6.1 o skill-reviewer §2.5 coherencia>
   <descripción y ubicación>
   END:----
   ```

   - ✅ CORRECTO: un bloque con `SEVERIDAD: IMPORTANT`, `FICHERO: actions.md`, `REGLA: k-skill estilo.md §6.4`.
   - ❌ INCORRECTO: `Problema 1: el skill es mejorable` (sin marcadores, severidad, fichero ni regla).

### 5.2 Comprobador de checks (solo lectura)

Lanza un subagente que lea `agents/comprobador-checks.md` y pásale:

- `carpeta_skill`: `<carpeta>`;
- `ruta_checks`: `.claude/skills/k-skill/checks.md`;
- `ruta_script`: `.claude/skills/skill-reviewer/scripts/checks.py`;
- `tipo_skill`: el tipo de la Fase 0, y si es `sdd-*`;
- `ficheros`: la lista del conjunto;
- `decisiones_tomadas`: las del usuario más el matiz de `CHK-HI.5` de §2.5;
- `unclear_apartados`: los apartados hasta ahora.

Responde `CHECKS-OK` o `CHECKS-FAIL` con bloques `BLOCKING` (`REGLA: k-skill CHK-<ID>`), más líneas `UNCLEAR CHK-…` e `INFORME CHK-…`.

### 5.3 Corrector (edita)

Antes de lanzarlo, toma el snapshot `antes_${iter}`. El prompt incluye además los bloques del revisor y los del comprobador.

1. Corrige en orden `BLOCKING` → `IMPORTANT` → `MINOR`, cada corrección por separado.
2. Re-verifica cada problema antes de tocarlo. Si la corrección contradice `k-skill`, rompe el sentido del skill o infla (§2.6) → **MUST NOT** aplicarla: `PUSHBACK` con justificación.
3. Mantén la coherencia interna en todos los ficheros del conjunto (§2.5).
4. Para mover o renombrar un fichero usa `git mv` (o `mv` si no está versionado) y actualiza todas las referencias a la ruta antigua en todo el repositorio, no solo en la carpeta del skill.
   Los ficheros de fuera de la carpeta no están en el snapshot: su línea `FIX:` lleva el texto anterior, para poder revertirlo.
5. Responde: `CORREGIDO — BLOCKING: <n>, IMPORTANT: <n>, MINOR: <n>`, la lista de `PUSHBACK` y una línea `FIX: <fichero> — <regla> — <qué cambió>` por corrección.

### 5.4 Verificador (solo lectura)

El prompt incluye además el snapshot `antes_${iter}`, los bloques del revisor y del comprobador, y las líneas `FIX:`.

1. Obtén el diff: `diff -r $TMPDIR/skill_reviewer/<nombre-skill>/antes_${iter} <carpeta>`.
2. Por cada corrección comprueba que:
   - (a) resuelve el problema reportado;
   - (b) no introduce otra violación de `k-skill`;
   - (c) no rompe referencias, numeración, plantillas ni checklists; tras mover o renombrar, ninguna referencia a la ruta antigua queda en el repositorio;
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

### 5.5 Control del bucle

Interpreta en este orden:

1. Revisor o comprobador con `UNCLEAR` → añádelos a la lista de **apartados** (se pasa a los revisores y comprobadores siguientes) y sigue con el resto; **MUST NOT** parar por ellos.
   Las líneas `INFORME` del comprobador van solo al informe.
2. Revisor `OK-No hay problemas` **y** comprobador `CHECKS-OK` → Fase 3. Si solo uno de los dos está limpio, el corrector recibe los bloques del otro.
3. Corrector con `PUSHBACK` → `BLOCKED` (STOP condition).
4. Verificador `REVISAR`:
   - el mismo problema rechazado en 2 iteraciones consecutivas → `STOP-LIMIT` (STOP condition);
   - si no, reversión verificada (§2.4, snapshots `antes_${iter}`/`despues_${iter}`).
5. `iter = iter + 1`; si `iter <= max_iter` vuelve a 5.1 y 5.2; si no → `STOP-LIMIT` (STOP condition).

---

## 6. Fase 3 — Informe final

Presenta:

- Conjunto revisado y skills usados como criterio; huérfanos y ficheros no `.md` referenciados que no existen.
- Tabla por fichero: palabras al inicio, tras la Fase 1 y al final.
- Checks: ejecuta de nuevo `python3 .claude/skills/skill-reviewer/scripts/checks.py <carpeta>` y muestra los FAIL iniciales y finales, más las líneas `INFORME` del último comprobador.
- Iteraciones y resultado (`OK-No hay problemas` o motivo de la parada).
- Correcciones por severidad, cortes de la Fase 1 y cambios revertidos.
- Ficheros que siguen por encima del `LIMIT` de palabras (`CHK-EST.11`), con la recomendación de `/skill-compact` o de partir por tema.
- `UNCLEAR` apartados, cada uno con el texto literal del revisor y las opciones que plantea; `PUSHBACK` o no convergencia pendientes.

Si hay `UNCLEAR` apartados, pregúntalos al usuario con `AskUserQuestion` (**LIMIT**: 4 por llamada) y ofrece relanzar el skill pasándole las respuestas como decisiones ya tomadas.

El informe **MUST** acabar con una línea de resultado literal; **MUST NOT** dar `DONE-*` sin `OK-No hay problemas` y `CHECKS-OK` ni con `UNCLEAR` apartados:

- `DONE-SIN-CAMBIOS` → `diff -r antes_reduccion <carpeta>` vacío.
- `DONE-CON-CAMBIOS: <n> ficheros cambiados` → diff no vacío.
- Si no, la STOP condition (`BLOCKED`, `STOP-LIMIT` o `ERROR`).

---

## Quick Guidelines

- Orquestas; **MUST NOT** editar tú. Criterio: `k-skill` y sus checks + §2.5.
- Se revisa el `SKILL.md` y todo `.md` que referencie dentro de su carpeta, transitivamente.
- Primero se reduce (`reduccion.md`), luego se revisa: el revisor no vuelve a pedir explicaciones que la reducción quitó por obvias.
- Todo cambio rechazado se revierte y la reversión se verifica (§2.4).
- Revisor y comprobador de checks en paralelo; el bucle acaba con `OK-No hay problemas` y `CHECKS-OK`.
- Tokens literales: `OK-No hay problemas`, `CHECKS-OK`/`CHECKS-FAIL`, `VERIFICADO-OK`, `REVISAR`, bloques `BEGIN:----`/`END:----`, `DONE-*` (§6).
- `UNCLEAR` (solo si hay más de un arreglo razonable) se aparta y se pregunta al final; `PUSHBACK` o reversión fallida → `BLOCKED`; no convergencia o LIMIT → `STOP-LIMIT` (en modo subagente, se devuelven).
- Una regla copiada en prompts de subagentes aislados no es una duplicación (§2.5).
- **LIMIT**: 10 iteraciones.

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — `SKILL.md` objetivo explícito.
- `--root=<ruta>` — raíz alternativa a `.claude/skills/` para resolver el skill objetivo y los de conocimiento.

En uso normal no se especifican.
