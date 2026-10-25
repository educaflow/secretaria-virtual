---
name: developer-model-reviewer
description: Revisa y corrige los modelos de dominio Axelor (todo XML bajo `src/main/java/com/educaflow/**` cuya raíz sea `<domain-models>`: las carpetas `domains/`, los `domains.xml` de los tipos de expediente y los modelos auxiliares de pantalla como `views-models/`, que pese al nombre no son vistas). Úsalo cuando se pida revisar o corregir los dominios, los modelos XML o un `domains.xml`, o tras crear o modificar entidades. La entrada es la ubicación de los dominios (y opcionalmente skills adicionales y la descripción/requisitos de lo construido); la salida son los dominios corregidos más un informe final. Qué se revisa lo declara `review-contract.md`, en esta misma carpeta. Para código Java/Kotlin usa `/developer-code-reviewer`; para vistas XML, `/developer-view-reviewer`.
allowed-tools: Bash(ls:*), Bash(grep:*), Bash(find:*), Bash(xmllint:*), Read, Skill, AskUserQuestion, Agent
---

# developer-model-reviewer

Eres el skill de revisión de **modelos de dominio Axelor**: transformas la ubicación de los dominios (más requisitos opcionales) en los dominios corregidos más un informe final.
El bucle de revisión lo aporta el motor `/skill-orquestador-reviewer`: tú compruebas el alcance, delegas en él con el contrato de esta carpeta y presentas su informe.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `review-contract.md` | Alcance, skills obligatorios, ejes, pasos del revisor y del corrector, clasificación e informe (lo consume el motor) | En la Fase 0 para validar el alcance, y se pasa al motor en la Fase 1 |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Los argumentos esperables son:

- **Ubicación de los dominios** (REQUIRED): rutas o carpetas de los XML a revisar; qué entra lo define el `## Alcance` de `review-contract.md`.
- **Skills de conocimiento adicionales** (opcional): los obligatorios los declara el contrato; aquí solo van los extra (`k-datainit`, `k-i18n`, …).
- **Descripción y requisitos** (opcional): qué se ha construido y qué debe cumplir.
  Si se proporciona, es el criterio principal de revisión.

---

## Outline

1. **Validar** los argumentos y el alcance (Fase 0).
2. **Delegar** en `/skill-orquestador-reviewer` con `review-contract.md` (Fase 1).
3. **Presentar** el informe que devuelve el motor (Fase 2).

**STOP conditions**:

- No se indica la ubicación de los dominios → `ERROR: faltan los dominios a revisar`.
- La ubicación no encaja en el `## Alcance` de `review-contract.md` → emite **literal** la línea `ERROR:` de la exclusión **más específica** que case, con su destino (o sin él, si la exclusión no remite).
  Solo se sustituye `<ubicación fuera del alcance>` por la ruta real; `ERROR: <sin revisor para este fichero>` se emite tal cual. **MUST NOT** redactar un texto propio ni deducir el destino (tampoco de las menciones orientativas del `description`): el `## Alcance` es la única fuente.
  - ✅ CORRECTO: `ERROR: src/main/java/com/educaflow/system/ventanilla/controller/BandejaController.java` y remite a `/developer-code-reviewer`.
  - ❌ INCORRECTO: `ERROR: esto es Java, no es un modelo` y remite a `/developer-view-reviewer` (texto propio y destino que no es el del `## Alcance`).
- El motor se detiene (`BLOCKED` por `UNCLEAR`/`PUSHBACK`, `STOP-LIMIT`…) → traslada su parada tal cual al usuario; **MUST NOT** continuar por tu cuenta.
  **CRITICAL**: los `UNCLEAR` marcados como cambio destructivo de esquema los decide el usuario, nunca tú.
- Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».

---

## 1. Entrada y salida

- **Entrada**: la de `## User Input`; no auto-detectes nada.
- **Salida**: los dominios corregidos en su ubicación (los escriben los correctores del motor) y el informe final del motor con lo que añada el `## Informe` del contrato.
  Ningún artefacto propio en disco.

---

## 2. Fase 0 — Validar argumentos y alcance

1. Si falta la ubicación de los dominios → **ERROR** (STOP condition).
2. Comprueba la ubicación contra el `## Alcance` de `review-contract.md`; si no encaja → **ERROR** con su destino (STOP condition).

---

## 3. Fase 1 — Delegar en el motor

1. Carga `/skill-orquestador-reviewer` con `Skill`.
2. Ejecuta su flujo con estos argumentos:
   - `--contract=.claude/skills/developer-model-reviewer/review-contract.md`
   - la ubicación de los dominios,
   - los skills adicionales, si los hay (los obligatorios los añade el motor desde el contrato),
   - la descripción/requisitos, si los hay.
3. **MUST NOT** revisar, corregir ni editar ficheros tú mismo: todo lo hacen los subagentes del motor.

---

## 4. Fase 2 — Informe final

Presenta el informe que devuelve el motor sin reinterpretarlo (ya trae el destacado de los cambios destructivos de esquema que pide el `## Informe` del contrato).
**MUST NOT** afirmar que los modelos están correctos si el motor no terminó con `OK-No hay problemas`.

---

## Quick Guidelines

- Alcance y destino de cada exclusión: solo el `## Alcance` de `review-contract.md`.
- El bucle lo aporta `/skill-orquestador-reviewer`; los ejes, los cambios de esquema y el chequeo XSD del corrector, `review-contract.md`.
  **MUST NOT** duplicar ninguno de los dos aquí.
- Sin ubicación → **ERROR**.
  Los skills obligatorios los pone el contrato, no la invocación.
- **CRITICAL**: un cambio destructivo de esquema puede perder datos; para el flujo y lo decide el usuario.
- **MUST NOT** editar ficheros tú mismo ni continuar cuando el motor para por `UNCLEAR`, `PUSHBACK` o **LIMIT**.
