---
name: skill-test
description: Prueba un skill ejecutando los casos de su carpeta evals/ con el skill y sin él, y da una nota por caso y lo que aporta el skill (Δ). Úsalo cuando quieras comprobar si un skill funciona, si sigue funcionando después de editarlo o al cambiar de modelo, o si ha empeorado respecto a la última vez. También valida que la carpeta evals/ de un skill tenga el formato correcto. Para mejorar un skill contra una salida de referencia es `skill-eval`; para revisar su redacción, `skill-reviewer`.
allowed-tools: Bash(python3:*), Bash(git:*), Bash(date:*), Read, Agent, AskUserQuestion, Write(.claude/skills/**/evals/**)
---

# skill-test

Eres el orquestador de las pruebas de un skill: conviertes los casos de su carpeta `evals/` en una nota con skill, una nota sin skill y su diferencia Δ, sin que el modelo evaluado vea nunca los criterios.
Solo mide; no cambia el skill probado. El formato de `evals/` lo define `k-skill` en `evals.md`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `agents/juez.md` | Rol del juez que vota PASS/FAIL un evaluador `llm` | Al lanzar el juez en la Fase 4 |
| `scripts/preparar.py` | Valida `evals/`; crea y borra las copias temporales | Se ejecuta en la Fase 0 |
| `scripts/ejecutar.py` | Lanza las sesiones `claude -p` con y sin skill | Se ejecuta en la Fase 1 |
| `scripts/contaminacion.py` | Anula las ejecuciones que buscaron los criterios | Se ejecuta en la Fase 2 |
| `scripts/evaluar.py` | Aplica los evaluadores deterministas y registra los votos del juez | Se ejecuta en las Fases 3 y 4 |
| `scripts/puntuar.py` | Notas, Δ y comparación con la evaluación anterior | Se ejecuta en la Fase 5 |
| `templates/caso/prompt.md` | Esqueleto del prompt de un caso | Al crear el primer caso de un skill sin `evals/` |
| `templates/caso/fixture.sh` | Esqueleto del script de ficheros de partida | Al crear el primer caso de un skill sin `evals/` |
| `templates/caso/graders/resultado.md` | Esqueleto de un evaluador `llm` sobre el resultado | Al crear el primer caso de un skill sin `evals/` |
| `templates/caso/graders/skill-activado.md` | Evaluador de activación, que no puntúa | Al crear el primer caso de un skill sin `evals/` |
| `evals/` | Casos de prueba de este skill | Solo al probar `skill-test` |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos:

- **Obligatorio**: nombre del skill (`k-secure-coding`) o ruta a su carpeta. Vacío → **STOP** y pregunta qué skill probar.
- `--casos=<glob>`: solo los casos cuyo nombre lo cumple.
- `--n=<N>`: ejecuciones por caso y variante (por defecto 3).
- `--model=<modelo>`: modelo evaluado (por defecto `claude-sonnet-5-5`).
- `--judge-model=<modelo>`: modelo del juez (por defecto `opus`).
- `--paralelo=<k>`: sesiones simultáneas (por defecto 3).
- «Solo valida» o similar → haz solo la Fase 0.

---

## Outline

1. **Validar** `evals/` (Fase 0).
2. **Ejecutar** cada caso con y sin el skill, N veces (Fase 1).
3. **Revisar la contaminación** de las trazas (Fase 2).
4. **Evaluar** con los evaluadores deterministas (Fase 3).
5. **Juzgar** los evaluadores `llm` (Fase 4).
6. **Puntuar**, comparar con la anterior y resumir (Fase 5).

**STOP conditions**:

- El modelo evaluado y el del juez coinciden → **ERROR** y detente: un modelo tiende a aprobar lo suyo.
- El skill no existe → **ERROR** con el mensaje de `preparar.py`.
- El skill no tiene `evals/` o no tiene casos → **STOP** y ofrece crear el primero desde `templates/caso/` (§3.2).
- Algún caso inválido → **ERROR** con la ruta del caso y lo que falla, y detente sin ejecutar nada.
- `ejecutar.py` termina con `ERROR` (sin `git` o `claude`, worktree imposible) → **ERROR** y detente.
- Todas las ejecuciones de un caso anuladas o fallidas → no **STOP**: el caso queda sin nota y se avisa en el resumen.

Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente»; tokens de parada → `agent_docs/sdd-workflow.md` §«Tokens de parada».

---

## 1. Entrada y salida

- **Entrada**: la carpeta `evals/` del skill probado (formato en `.claude/skills/k-skill/evals.md`).
- **Salida**: `<carpeta-skill>/evals/results/<AAAA-MM-DD-HHMM>/`, ignorada por git:
  - `<caso>/<con|sin>-<i>/`: `trace.jsonl`, `response.md`, `cambios.txt`, `files/`, `meta.json`, `grades.json`;
  - `pendientes-juez.jsonl`, `votos.jsonl`, `juez/`;
  - `resumen.json` y `resumen.md`.
- **Dependencias**: Python 3 (solo biblioteca estándar), `git` y `claude` en el PATH.

---

## 2. Principios

### 2.1 El modelo evaluado nunca ve los criterios

Si viera `evals/`, aprobaría por imitación. Tres capas, todas en los scripts:

1. Cada ejecución trabaja en un worktree temporal de `HEAD` con el `.claude/skills/` actual copiado encima y **todas** las carpetas `evals/` borradas.
2. La sesión recibe en `--settings` un `deny` de `Read`/`Edit`/`Write` sobre `**/evals/**`.
3. `contaminacion.py` anula la ejecución si su traza cita los criterios.

**MUST NOT** pasar al modelo evaluado nada más que el cuerpo de `prompt.md`: ni el nombre del skill, ni la variante, ni instrucciones tuyas.

### 2.2 La configuración del usuario no se toca

- Sin skill = `skillOverrides: {"<skill>": "off"}` en `--settings` más `--disallowedTools "Skill(<skill>)"`, solo para esa sesión.
- **MUST NOT** editar `.claude/settings.json` ni `.claude/settings.local.json`.
- Las copias se borran siempre, también si la prueba se interrumpe; si queda alguna `skill-test-*` en `git worktree list`, bórrala con `git worktree remove --force <ruta>`.

### 2.3 Lo que mide

- El worktree parte de `HEAD`: el código fuera de `.claude/skills/` sin commitear **no** está en la copia. Si un caso depende de él, avisa al usuario.
- Ejecución = fracción ponderada de evaluadores puntuables aprobados; caso = media de sus ejecuciones no anuladas; Δ = con − sin.
- Los evaluadores con `scored: false` (como `skill-activado`) no puntúan: se informan como activación.

---

## 3. Fase 0 — Validar

### 3.1 Validar la carpeta

1. Si `--judge-model` y `--model` resuelven al mismo modelo → **ERROR**.
2. Ejecuta `python3 .claude/skills/skill-test/scripts/preparar.py validar <skill> [--casos=<glob>]`.
3. Según la salida:
   - todas las líneas `OK` → sigue a la Fase 1 (o termina si solo se pedía validar);
   - alguna `ERROR <ruta> — <qué falla>` → **ERROR**: muestra esas líneas tal cual y detente;
   - `SIN-EVALS` → §3.2.

### 3.2 Skill sin casos

1. Pregunta al usuario con `AskUserQuestion` si quiere crear el primer caso.
2. Si acepta, copia `templates/caso/` a `<carpeta-skill>/evals/<caso>/`, con un nombre de caso descriptivo en kebab-case, y rellena los placeholders con lo que te diga el usuario.
3. Recuérdale lo que exige `.claude/skills/k-skill/evals.md` §6 (≥3 casos, ≥2 evaluadores por caso, un caso negativo) y **STOP**: no se ejecuta una suite recién escrita sin que el usuario la revise.

---

## 4. Fase 1 — Ejecutar

1. Fija la carpeta de resultados: `<carpeta-skill>/evals/results/<AAAA-MM-DD-HHMM>` con la fecha de `date +%Y-%m-%d-%H%M`.
2. Avisa al usuario del coste: casos × N × 2 sesiones `claude -p`.
3. Ejecuta en segundo plano (`run_in_background`) `python3 .claude/skills/skill-test/scripts/ejecutar.py <skill> --out=<carpeta-resultados> [--casos=<glob>] [--n=<N>] [--model=<modelo>] [--paralelo=<k>]` y espera su notificación; **MUST NOT** consultar su salida en bucle.
4. Cada línea `FALLO <caso>/<ejecución> — <motivo>` deja esa ejecución sin nota; un `ERROR:` → **ERROR** y detente.

## 5. Fase 2 — Revisar la contaminación

1. Ejecuta `python3 .claude/skills/skill-test/scripts/contaminacion.py <carpeta-resultados>`.
2. Guarda cada línea `ANULADA` para el resumen: esas ejecuciones no cuentan.

## 6. Fase 3 — Evaluar los deterministas

1. Ejecuta `python3 .claude/skills/skill-test/scripts/evaluar.py <carpeta-resultados>`.
2. `PENDIENTES-JUEZ: 0` → salta a la Fase 5.

## 7. Fase 4 — Juzgar los evaluadores `llm`

1. Lee `<carpeta-resultados>/pendientes-juez.jsonl`: una línea `{"id", "rubrica", "ruta_foco"}` por evaluador y ejecución.
2. Por cada pendiente, lanza **exactamente 3 subagentes** juez, con `model` = el del juez, que lean `.claude/skills/skill-test/agents/juez.md` y reciban `rubrica` y `ruta_foco` de esa línea; su prompt empieza por «Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes»».
   - **CRITICAL**: lánzalos en paralelo en **una única respuesta** y espera a los 3 votos antes de registrarlos. **LIMIT**: 4 pendientes (12 subagentes) por respuesta; el resto, en respuestas siguientes.
   - **MUST NOT** pasarles el `id`, el caso, la variante ni la ruta de la ejecución: el juez trabaja a ciegas.
   - Los subagentes **MUST NOT** usar `AskUserQuestion`.
3. Por cada respuesta, ejecuta `python3 .claude/skills/skill-test/scripts/evaluar.py voto <carpeta-resultados> <id> <PASS|FAIL> "<segunda línea>"`.
   - Si la primera línea no es exactamente `PASS` ni `FAIL`, relanza ese juez una vez; si vuelve a fallar, regístralo como `FAIL` con la razón «respuesta del juez no válida».

## 8. Fase 5 — Puntuar y resumir

1. Ejecuta `python3 .claude/skills/skill-test/scripts/puntuar.py <carpeta-resultados>`.
   - `ERROR: faltan votos del juez para <id>…` → vuelve a la Fase 4 solo con esos id. **LIMIT**: 2 vueltas; después **STOP-LIMIT** con los id que faltan.
2. Responde al usuario con:
   - la tabla de `resumen.md` (caso, con, sin, Δ, activación, nota anterior);
   - los casos que suspenden y los que bajan respecto a la evaluación anterior;
   - las ejecuciones anuladas o fallidas, con su motivo;
   - los casos con Δ ≤ 0 (el skill no aporta en ellos) y los que sacan 100 % con y sin skill (conviene subir la dificultad);
   - la ruta de `resumen.md`.
3. Termina con `DONE: <n> casos, <n> suspenden, <n> bajan`.

---

## Quick Guidelines

- El modelo evaluado solo recibe el cuerpo de `prompt.md`; nunca `evals/`, ni el nombre del skill, ni la variante.
- Todo lo determinista lo hacen los scripts: validar, copiar, ejecutar, evaluar, puntuar.
- Sin skill se desactiva por sesión con `--settings` y `--disallowedTools`; los `settings*.json` del usuario no se tocan.
- Modelo evaluado fijo y juez de otro modelo; si coinciden, **ERROR**.
- Juez a ciegas: 3 votos por evaluador, aprueba con 2.
- Una ejecución contaminada se anula, no se puntúa.
- Este skill mide; no edita el skill probado ni sus casos, salvo crear el primer caso si el usuario lo pide.

---

## Apéndice A — Override de rutas (para testing)

- `--out=<ruta>` — carpeta de resultados explícita en lugar de `<carpeta-skill>/evals/results/<fecha>`.
- `--root=<ruta>` — carpeta de un skill fuera de `.claude/skills/` (se pasa como ruta en lugar del nombre).

En uso normal no se especifican.
