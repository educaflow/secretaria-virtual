# Checks de un skill

Catálogo de comprobaciones que todo skill **MUST** pasar.
Sustituye al antiguo checklist final: aplícalo a cualquier skill que escribas o revises, y `/skill-reviewer` lo comprueba con un subagente propio.

## Índice

1. Cómo se leen los checks
2. FM — Frontmatter
3. EST — Estructura
4. AG — `agents/`
5. SC — Scripts
6. EV — `evals/`
7. ES — Estilo
8. HI — Higiene

---

## 1. Cómo se leen los checks

Columnas de cada tabla:

- **ID**: `CHK-<área>.<n>`. Es estable: un check que se borra deja su número sin reutilizar.
- **Aplica a**: `todos`, `action` (prefijo distinto de `k-`), `agents/`, `scripts`, `evals/` (solo si el skill tiene ese contenido). `no sdd` = los skills `sdd-*` están exentos (→ `estructura.md`).
- **Tipo**:
  - `script`: lo comprueba `python3 .claude/skills/skill-reviewer/scripts/checks.py <carpeta-skill>`, que imprime una línea `PASS|FAIL|N/A CHK-<ID> …` por check.
  - `juicio`: lo evalúa un modelo leyendo los ficheros.
- **Si falla**:
  - `corregir`: se arregla editando el texto del skill, o moviendo o renombrando un fichero cuando la regla fija el destino, y actualizando todas sus referencias.
  - `UNCLEAR`: arreglarlo exige partir, inventar contenido o elegir un destino o nombre que la regla no fija; decide el usuario.
    Si en el caso concreto el arreglo es único y mecánico (`script/` → `scripts/`, un rol de subagente suelto en la raíz → `agents/`), se trata como `corregir`.
    Sigue siendo `UNCLEAR` si mover o renombrar rompe algo que no se arregla actualizando referencias (p. ej. un `import` de Python, que no admite guiones).
  - `informe`: se mide y se informa, sin corregir en la revisión.

Al escribir un skill a mano, **MUST NOT** entregarlo con checks en FAIL.
**LIMIT**: máximo 3 iteraciones de corrección; si tras la 3.ª siguen fallando, documenta lo que queda y avisa al usuario.

---

## 2. FM — Frontmatter

| ID | Comprueba | Aplica a | Tipo | Si falla | Origen |
|---|---|---|---|---|---|
| CHK-FM.1 | `name` existe y coincide con la carpeta | todos | script | corregir | `frontmatter.md` §1 |
| CHK-FM.2 | `description` existe y tiene ≤1.024 caracteres | todos | script | corregir | `frontmatter.md` §2 |
| CHK-FM.3 | `description` en tercera persona, sin «Puedo», «Te ayuda» ni «Usa esto» | todos | juicio | corregir | `frontmatter.md` §2 |
| CHK-FM.4 | `description` dice cuándo usarlo, con las situaciones o palabras del usuario | todos | juicio | corregir | `frontmatter.md` §2 |
| CHK-FM.5 | `description` no explica el proceso: sin fases, subagentes, bucles ni límites | todos | juicio | corregir | `frontmatter.md` §2 |
| CHK-FM.6 | `description` empieza por el caso principal | todos | juicio | corregir | `frontmatter.md` §2 |
| CHK-FM.7 | `allowed-tools`, si existe, incluye toda herramienta que el cuerpo ordena usar | action | juicio | corregir | `frontmatter.md` §3 |
| CHK-FM.8 | Con siguiente paso claro hay `handoffs`, y cada `prompt` lleva la ruta del artefacto | action | juicio | corregir | `frontmatter.md` §3 |

---

## 3. EST — Estructura

| ID | Comprueba | Aplica a | Tipo | Si falla | Origen |
|---|---|---|---|---|---|
| CHK-EST.1 | Hay un único `SKILL.md` en la carpeta y sus subcarpetas | todos | script | UNCLEAR | `SKILL.md` §1 |
| CHK-EST.2 | El H1 del `SKILL.md` coincide con `name` | todos | script | corregir | `SKILL.md` §5.3 |
| CHK-EST.3 | Si hay más ficheros, el `SKILL.md` tiene en `## Índice` la tabla `Fichero \| Qué contiene \| Cuándo cargarlo` antes de cualquier otra sección `##` | todos, no sdd | script | corregir | `estructura.md` §3.1 |
| CHK-EST.4 | Todo fichero de la carpeta aparece en la tabla índice: no hay huérfanos | todos, no sdd | script | corregir | `estructura.md` §3.1 |
| CHK-EST.5 | Toda fila de la tabla, todo enlace markdown y toda ruta a `agents/`, `templates/`, `examples/`, `recetas/`, `references/`, `scripts/`, `assets/` o `evals/` apunta a un fichero que existe | todos | script | corregir | `estructura.md` §3.1 |
| CHK-EST.6 | Cada fichero se cita también en la sección donde se usa, diciendo cuándo cargarlo | todos, no sdd | juicio | corregir | `estructura.md` §3.2 |
| CHK-EST.7 | En la raíz del skill solo hay las carpetas del árbol | todos, no sdd | script | UNCLEAR | `estructura.md` §1 |
| CHK-EST.8 | Nombres de ficheros y carpetas en `kebab-case`, salvo `SKILL.md` y `README.md` | todos, no sdd | script | corregir | `estructura.md` §3.3 |
| CHK-EST.9 | Ningún nombre repite su carpeta (`agents/juez-agent.md`) | todos, no sdd | script | corregir | `estructura.md` §3.3 |
| CHK-EST.10 | Todo `.md` de más de 100 líneas tiene `## Índice` en sus primeras 40 líneas tras el frontmatter | todos, no sdd | script | corregir | `estructura.md` §3.4 |
| CHK-EST.11 | Ningún `.md` supera 2.500 palabras | todos | script | informe | `estructura.md` §3.5 |
| CHK-EST.12 | Cada contenido está en su carpeta: rol de subagente en `agents/`, plantilla literal en `templates/`, caso resuelto en `examples/`, documentación de terceros en `references/` | todos, no sdd | juicio | UNCLEAR | `estructura.md` §2 |
| CHK-EST.13 | El `SKILL.md` tiene `## User Input` con el placeholder de argumentos, `## Outline` y **STOP conditions** | action | script | corregir | `SKILL.md` §3.2 |
| CHK-EST.14 | Hay una sección de detalle por cada fase del Outline | action | juicio | corregir | `SKILL.md` §3.2 |
| CHK-EST.15 | Hay `## Quick Guidelines` (o `## N. Quick Guidelines`) con ≤10 bullets | action | script | corregir | `SKILL.md` §3.2 |
| CHK-EST.16 | `Quick Guidelines` va al final del cuerpo, antes de checklists finales y apéndices | action | juicio | corregir | `SKILL.md` §3.2 |
| CHK-EST.17 | Si escribe ficheros, tiene el Apéndice A de overrides | action | juicio | corregir | `estilo.md` §6.9 |
| CHK-EST.18 | Hay frase de entrada tras el H1: action, rol y qué transforma en qué; knowledge, qué cubre y a quién va | todos | juicio | corregir | `SKILL.md` §3 |
| CHK-EST.19 | Ningún encabezado pasa de H4 | todos | script | corregir | `SKILL.md` §5.3 |

---

## 4. AG — `agents/`

| ID | Comprueba | Aplica a | Tipo | Si falla | Origen |
|---|---|---|---|---|---|
| CHK-AG.1 | Cada fichero tiene `## Rol`, `## Entradas`, `## Proceso`, `## Criterios`, `## Salida` y `## Pautas`, en ese orden | agents/ | script | corregir | `agents.md` §2 |
| CHK-AG.2 | Ningún fichero cita secciones del `SKILL.md` (`SKILL.md §…`) | agents/ | script | corregir | `agents.md` §3 |
| CHK-AG.3 | Es autocontenido: todo lo que usa le llega como entrada con nombre en `## Entradas` | agents/ | juicio | corregir | `agents.md` §3 |
| CHK-AG.4 | `## Criterios` tiene «OK cuando», «Fallo cuando» y «En la duda» | agents/ | script | corregir | `agents.md` §2 |
| CHK-AG.5 | `## Salida` da el formato exacto con un ✅ y un ❌ | agents/ | script | corregir | `agents.md` §2 |
| CHK-AG.6 | El `SKILL.md` cita cada `agents/<rol>.md` fuera de la tabla índice | agents/ | script | corregir | `agents.md` §1 |
| CHK-AG.7 | Esa cita dice cuándo lanzarlo y qué valores de entrada pasarle | agents/ | juicio | corregir | `agents.md` §1 |
| CHK-AG.8 | Si juzga o compara, el `## Rol` dice qué sesgo evita | agents/ | juicio | corregir | `agents.md` §3 |
| CHK-AG.9 | Si el rol es mecánico, la cita del `SKILL.md` indica el modelo con que se lanza (`model: haiku`) | agents/ | juicio | corregir | `agents.md` §1 |
| CHK-AG.10 | Ningún subagente se lanza como `fork` (`subagent_type: "fork"`) | todos | juicio | corregir | `agents.md` §1 |

---

## 5. SC — Scripts

| ID | Comprueba | Aplica a | Tipo | Si falla | Origen |
|---|---|---|---|---|---|
| CHK-SC.1 | Ningún script (`.py`, `.sh`, `.js`, `.ts`, `.rb`, `.pl`) fuera de `scripts/`, salvo en `evals/` y `templates/` | todos | script | corregir | `scripts.md` |
| CHK-SC.2 | Cada script de `scripts/` se cita con su comando exacto entre backticks en una línea con «ejecuta» | scripts | script | corregir | `scripts.md` |
| CHK-SC.3 | El `SKILL.md` declara las dependencias de los scripts | scripts | juicio | corregir | `scripts.md` |
| CHK-SC.4 | Los errores dicen qué falta y cómo arreglarlo, y cada constante lleva su porqué | scripts | juicio | corregir | `scripts.md` |

---

## 6. EV — `evals/`

| ID | Comprueba | Aplica a | Tipo | Si falla | Origen |
|---|---|---|---|---|---|
| CHK-EV.1 | Cada caso tiene `prompt.md` y ≥2 evaluadores en `graders/` | evals/ | script | UNCLEAR | `evals.md` §6 |
| CHK-EV.2 | Hay ≥3 casos | evals/ | script | UNCLEAR | `evals.md` §6 |
| CHK-EV.3 | Cada evaluador tiene `type` válido en su frontmatter | evals/ | script | corregir | `evals.md` §5 |
| CHK-EV.4 | Ningún `fixture.sh` menciona rutas de `evals/` | evals/ | script | corregir | `evals.md` §6 |
| CHK-EV.5 | `evals/results/` está ignorado por git | evals/ | script | corregir | `evals.md` §6 |
| CHK-EV.6 | Ningún `prompt.md` nombra el skill | evals/ | script | corregir | `evals.md` §6 |
| CHK-EV.7 | Cada caso tiene un evaluador sobre el resultado y otro sobre el proceso, y hay ≥1 caso negativo | evals/ | juicio | UNCLEAR | `evals.md` §6 |
| CHK-EV.8 | Los evaluadores `llm` tienen condiciones PASS y FAIL concretas | evals/ | juicio | corregir | `evals.md` §6 |

---

## 7. ES — Estilo

| ID | Comprueba | Aplica a | Tipo | Si falla | Origen |
|---|---|---|---|---|---|
| CHK-ES.1 | Cuerpo en español con las palabras-clave en inglés | todos | juicio | corregir | `SKILL.md` §5.1 |
| CHK-ES.2 | Marcadores solo en instrucciones bloqueantes o críticas | todos | juicio | corregir | `estilo.md` §6.2 |
| CHK-ES.3 | Imperativo de segunda persona, no condicional | todos | juicio | corregir | `SKILL.md` §5.2 |
| CHK-ES.4 | Lo enumerable va en formato receta; ningún párrafo enumerable de más de ~3 líneas | todos | juicio | corregir | `estilo.md` §6.1 |
| CHK-ES.5 | Cada formato rígido tiene ✅/❌, y cada ❌ lleva su razón entre paréntesis | todos | juicio | corregir | `estilo.md` §6.3 |
| CHK-ES.6 | Toda cardinalidad se expresa como `**LIMIT**: N` | todos | juicio | corregir | `estilo.md` §6.4 |
| CHK-ES.7 | Las plantillas de salida van literales, no descritas en prosa | todos | juicio | corregir | `estilo.md` §6.5 |
| CHK-ES.8 | Si genera artefactos, tiene checklist y bucle de auto-corrección con `**LIMIT**` | action | juicio | corregir | `estilo.md` §6.6 |
| CHK-ES.9 | Si lanza subagentes en paralelo, cumple `estilo.md` §6.8 | action | juicio | corregir | `estilo.md` §6.8 |
| CHK-ES.10 | Si lanza subagentes, define su contrato de respuesta, cita el modo subagente común y para con tokens de la lista cerrada | action | juicio | corregir | `estilo.md` §6.10 |

---

## 8. HI — Higiene

| ID | Comprueba | Aplica a | Tipo | Si falla | Origen |
|---|---|---|---|---|---|
| CHK-HI.1 | Sin teoría general: cada línea pasa la prueba de duda | todos | juicio | corregir | `SKILL.md` §2 |
| CHK-HI.2 | No copia convenciones de `CLAUDE.md`: las referencia | todos | juicio | corregir | `SKILL.md` §7 |
| CHK-HI.3 | No mezcla knowledge y action sin justificación en la frase de entrada | todos | juicio | UNCLEAR | `SKILL.md` §7 |
| CHK-HI.4 | Sin información volátil: fechas, versiones, IDs de ticket, listas de casos actuales | todos | juicio | corregir | `SKILL.md` §7 |
| CHK-HI.5 | Ninguna regla está en dos ficheros del skill | todos | juicio | corregir | `estructura.md` §3.6 |
| CHK-HI.6 | Lo derivable del código lleva un puntero para leerlo en tiempo real | todos | juicio | corregir | `SKILL.md` §7 |
| CHK-HI.7 | Nada es regla solo porque aparece en `examples/` | todos | juicio | corregir | `estructura.md` §2 |
