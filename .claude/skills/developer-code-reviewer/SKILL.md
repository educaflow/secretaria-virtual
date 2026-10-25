---
name: developer-code-reviewer
description: Revisa y corrige el código Java/Kotlin escrito a mano del proyecto contra los skills de conocimiento que se le indiquen. Úsalo cuando haya que revisar código Java/Kotlin tras implementarlo o antes de hacer commit, o cuando se pida «revisar el código», «auditar» o «code review» de un paquete o unos ficheros. La entrada es la ubicación del código más uno o más skills de conocimiento (y opcionalmente la descripción y requisitos de lo construido); la salida es el código corregido en su ubicación más un informe final. Qué se revisa exactamente lo declara `review-contract.md`, en esta misma carpeta. Para vistas XML usa `/developer-view-reviewer`; para modelos de dominio, `/developer-model-reviewer`.
allowed-tools: Bash(ls:*), Bash(grep:*), Bash(find:*), Read, Skill, AskUserQuestion, Agent
---

# developer-code-reviewer

Eres el skill de revisión de **código Java/Kotlin**: conviertes la ubicación del código más los skills de conocimiento en el código corregido en su sitio más el informe del motor.
No implementas el bucle de revisión: lo aporta el motor `/skill-orquestador-reviewer`.
Tu trabajo es comprobar el alcance, delegar en el motor con el contrato de esta carpeta y presentar su informe.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `review-contract.md` | Qué se revisa: alcance, skills obligatorios, ejes, pasos y clasificación (lo consume el motor) | En la Fase 0 para comprobar el `## Alcance`, y en la Fase 1 para pasarlo al motor |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Los argumentos esperables son:

- **Skills de conocimiento** (REQUIRED): uno o más nombres de skills (`k-code-quality`, `k-sistemas`, `k-guice`, …) que los subagentes cargarán como criterio.
- **Ubicación del código** (REQUIRED): rutas o paquetes del código Java/Kotlin a revisar.
- **Descripción y requisitos** (opcional): qué se ha construido y qué debe cumplir. Si se proporciona, es el criterio principal de revisión.

---

## Outline

1. **Validar** los argumentos y el alcance (Fase 0).
2. **Delegar** en `/skill-orquestador-reviewer` con `review-contract.md` (Fase 1).
3. **Presentar** el informe que devuelve el motor (Fase 2).

**STOP conditions**:

- No se indica ningún skill de conocimiento → `ERROR: falta el skill a usar`.
- No se indica la ubicación del código → `ERROR: falta el código a revisar`.
- La ubicación no encaja en el `## Alcance` de `review-contract.md` → `ERROR: <ubicación fuera del alcance>` y remite **al destino que esa sección indique para ese caso concreto**, aplicando la exclusión **más específica** que case; si esa sección no da destino → `ERROR: <sin revisor para este fichero>`, sin remitir. **MUST NOT** deducir el destino por tu cuenta ni tomarlo de las menciones orientativas del `description`: el `## Alcance` es la única fuente.
- El motor se detiene (`BLOCKED` por `UNCLEAR`/`PUSHBACK`, `STOP-LIMIT`…) → traslada su parada tal cual al usuario; **MUST NOT** continuar por tu cuenta.
- Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».

---

## 1. Entrada y salida

### 1.1 Entrada

Los argumentos de `## User Input`, todos por el prompt: este skill no auto-detecta nada.

### 1.2 Salida

- El código corregido en su ubicación (lo escriben los subagentes correctores del motor).
- El **informe final** del motor, más lo que añada la sección `## Informe` del contrato.
- Este skill **no escribe artefactos propios** en disco.

---

## 2. Fase 0 — Validar argumentos y alcance

Aplica en orden las tres primeras STOP conditions: skills, ubicación y `## Alcance` de `review-contract.md`.

---

## 3. Fase 1 — Delegar en el motor

1. Carga `/skill-orquestador-reviewer` con `Skill`.
2. Ejecuta su flujo con estos argumentos:
   - `--contract=.claude/skills/developer-code-reviewer/review-contract.md`
   - la ubicación del código,
   - los skills de conocimiento que indicó el usuario (el motor añadirá los obligatorios del contrato),
   - la descripción/requisitos, si los hay.
3. **MUST NOT** revisar, corregir ni editar ficheros tú mismo: todo lo hacen los subagentes del motor.
4. **MUST NOT** alterar el flujo del motor (fases, tokens, límites): lo específico de este skill vive en el contrato, no aquí.

---

## 4. Fase 2 — Informe final

Presenta el informe que devuelve el motor sin reinterpretarlo. **MUST NOT** afirmar que el código está correcto si el motor no terminó con `OK-No hay problemas`.

---

## Quick Guidelines

- Alcance: **código Java/Kotlin**. Qué queda fuera y a dónde remitir cada caso lo dice el `## Alcance` de `review-contract.md`, que es la única fuente.
- El bucle no vive aquí: lo aporta `/skill-orquestador-reviewer`. Lo que se revisa vive en `review-contract.md`. **MUST NOT** duplicar ninguno de los dos en este fichero.
- Sin skills de conocimiento o sin ubicación → **ERROR**. Aquí el criterio lo aporta el usuario, no una lista fija.
- **MUST NOT** editar ficheros tú mismo ni continuar cuando el motor para por `UNCLEAR`, `PUSHBACK` o **LIMIT**.
