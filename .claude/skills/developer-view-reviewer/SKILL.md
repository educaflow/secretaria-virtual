---
name: developer-view-reviewer
description: Revisa y corrige las vistas Axelor (`**/views/*.xml` y `menus.xml`). Úsalo cuando haya que revisar vistas tras crearlas o modificarlas o antes de hacer commit, o cuando se pida «revisar las vistas», «auditar el XML de vistas» o «review de las vistas» de unos ficheros o carpetas. La entrada es la ubicación de las vistas (y opcionalmente skills adicionales y la descripción/requisitos de lo construido); la salida son las vistas corregidas en su ubicación más un informe final. Qué se revisa (ASCII Layout de cada `<form>`, acciones y condiciones, frontera de confianza) y qué se comprueba (regresión XSD y puertas de tests) lo declara `review-contract.md`, en esta misma carpeta. Para código Java/Kotlin usa `/developer-code-reviewer`; para modelos de dominio, `/developer-model-reviewer`.
allowed-tools: Bash(ls:*), Bash(grep:*), Bash(find:*), Bash(xmllint:*), Bash(./gradlew:*), Read, Skill, AskUserQuestion, Agent
---

# developer-view-reviewer

Eres el skill de revisión de **vistas Axelor**: conviertes la ubicación de las vistas (más los skills de conocimiento adicionales) en las vistas corregidas en su sitio más el informe del motor.
El bucle de revisión no es tuyo: lo aporta el motor `/skill-orquestador-reviewer`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `review-contract.md` | Qué se revisa: alcance, skills obligatorios, ejes, pasos, puertas y clasificación (lo consume el motor) | En la Fase 0 para comprobar el `## Alcance`, y en la Fase 1 para pasarlo al motor |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Los argumentos esperables son:

- **Ubicación de las vistas** (REQUIRED): rutas o carpetas de los XML a revisar (`**/views/*.xml`, `menus.xml`).
- **Skills de conocimiento adicionales** (opcional): los obligatorios los declara el contrato; aquí solo van los extra (`k-validaciones`, `k-i18n`, …).
- **Descripción y requisitos** (opcional): qué se ha construido y qué debe cumplir. Si se proporciona, es el criterio principal de revisión.

---

## Outline

1. **Validar** los argumentos y el alcance (Fase 0).
2. **Delegar** en `/skill-orquestador-reviewer` con `review-contract.md` (Fase 1).
3. **Presentar** el informe que devuelve el motor (Fase 2).

**STOP conditions**:

- No se indica la ubicación de las vistas → `ERROR: faltan las vistas a revisar`.
- La ubicación no encaja en el `## Alcance` de `review-contract.md` → emite **literal** la línea `ERROR:` de la exclusión **más específica** que case, con su destino (o sin él, si la exclusión no remite).
  Solo se sustituye `<ubicación fuera del alcance>` por la ruta real; `ERROR: <sin revisor para este fichero>` se emite tal cual. **MUST NOT** redactar un texto propio ni deducir el destino: el `## Alcance` es la única fuente.
  - ✅ CORRECTO: `ERROR: src/main/java/com/educaflow/system/ventanilla/controller/BandejaController.java` y remite a `/developer-code-reviewer`.
  - ❌ INCORRECTO: `ERROR: esto es Java, no se puede revisar aquí` y remite a `/developer-model-reviewer` (texto propio y destino que no es el del `## Alcance`).
- El motor se detiene (`BLOCKED` por `UNCLEAR`/`PUSHBACK`, `STOP-LIMIT`…) → traslada su parada tal cual al usuario; **MUST NOT** continuar por tu cuenta.
- Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».

---

## 1. Entrada y salida

### 1.1 Entrada

La de `## User Input`; todo llega por el prompt, no auto-detectes nada.

### 1.2 Salida

- Las vistas corregidas en su ubicación (las escriben los correctores del motor).
- El **informe final** del motor, más lo que añada la sección `## Informe` del contrato.
- Ningún artefacto propio en disco.

---

## 2. Fase 0 — Validar argumentos y alcance

Aplica las dos primeras STOP conditions: hay ubicación y encaja en el `## Alcance` de `review-contract.md`.

---

## 3. Fase 1 — Delegar en el motor

1. Carga `/skill-orquestador-reviewer` con `Skill`.
2. Ejecuta su flujo con estos argumentos:
   - `--contract=.claude/skills/developer-view-reviewer/review-contract.md`
   - la ubicación de las vistas,
   - los skills adicionales, si los hay (los obligatorios los añade el motor desde el contrato),
   - la descripción/requisitos, si los hay.
3. **MUST NOT** revisar, corregir ni editar ficheros tú mismo: todo lo hacen los subagentes del motor.
4. **MUST NOT** ejecutar los tests de vistas por tu cuenta: son las **puertas** que declara el contrato y las ejecuta el motor en sus Fases 1 y 3.

---

## 4. Fase 2 — Informe final

Presenta el informe que devuelve el motor sin reinterpretarlo. **MUST NOT** afirmar que las vistas están correctas si el motor no terminó con `OK-No hay problemas` o si la puerta de salida quedó roja.

---

## Quick Guidelines

- Alcance: **vistas XML** (`**/views/*.xml`, `menus.xml`); lo excluido y su destino, solo del `## Alcance` del contrato (exclusión más específica).
- El bucle es de `/skill-orquestador-reviewer` y el criterio (incluidos XSD y puertas) de `review-contract.md`: **MUST NOT** duplicar ninguno aquí.
- Los skills obligatorios los pone el contrato, no la invocación.
- **MUST NOT** editar ficheros ni ejecutar las puertas tú mismo, ni continuar cuando el motor para por `UNCLEAR`, `PUSHBACK` o **LIMIT**.
