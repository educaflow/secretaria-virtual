# Contrato de materialización — de una tarea al árbol del proyecto

Lo lee el **implementador** (`README.md` §3.2) y lo consulta el **corrector-build** (`README.md` §3.4): cómo materializar **una** `task_NN.md` según su naturaleza.
Placeholders: `README.md` §0.1.

---

## 1. Principio rector — qué se copia y qué se escribe

| Artefacto | Qué hay en `design/` | Qué hace el implementador |
|---|---|---|
| **XML y `.puml`** | El fichero **final**, ya escrito y completo | Lo **copia literalmente** a su ruta destino |
| **`.java` y `.kt`** | **Nada**: solo la especificación quirúrgica en `design.md` §8, §9 y §10 | **Escribe el código** a partir de esa especificación, sobre el esqueleto de `CreateFilesTask`, delegando en `developer-code-implementer` (`materializar-java.md`) |

- **MUST NOT** reescribir un XML del diseño desde el texto del `design.md`.
- **MUST NOT** reformatearlo (indentación, orden de atributos, saltos de línea).
- **MUST NOT** «mejorarlo», completarlo ni corregirlo: un XML del diseño mal es `DESIGN-ERRATA` o `DESIGN-ERROR` (`tokens-bloqueo.md` §6.1).
  Motivo: retocarlo pierde correcciones validadas e introduce divergencias silenciosas.

---

## 2. Tareas de XML y `.puml` — mapeo origen → destino

→ `materializar-xml.md` (cárgalo cuando la tarea sea de XML o de `.puml`).

---

## 3. La tarea de `CreateFilesTask`

→ `createfilestask.md` (cárgalo cuando la tarea sea la de `CreateFilesTask`).

---

## 4. Tareas de `.java` y `.kt` — rellenar sobre el esqueleto

→ `materializar-java.md` (cárgalo cuando la tarea sea de `.java`/`.kt`, o seas el corrector-build y vayas a delegar Java/Kotlin).

---

## 5. Prohibiciones duras

- **CRITICAL — MUST NOT crearse JAMÁS `i18n_es.csv` ni `i18n_ca.csv`** en ninguna carpeta (los genera el build), ni añadirse o quitarse filas a uno existente.
- **MUST NOT** escribirse `States.java`: la emite `GenerateStatesTask`.
- **MUST NOT** escribirse ni editarse `estados.png`: lo renderiza `GenerateDocs` (§5.1).
- **MUST NOT** editarse el `<extra-code-model>` de un `domains.xml` ya colocado: `RichDomainXmlTask` lo reescribe.
- **MUST NOT** escribirse a mano el data-init de trámites ni de tipos: lo generan `generateDataInitTramites` y `generateDataInitTiposExpedientes`.
- **MUST NOT** crearse `documentospdf/originales/` ni añadirse `.pdf` binarios.
- **MUST NOT** escribirse a mano la `<permission name="<Entidad>.all">` del tipo en ningún `auth-*.xml`: la genera el build.
  **MUST NOT** taparse añadiéndole aquí una `condition` suelta (→ `CLAUDE.md` §PENDIENTE).
- Nada bajo `src/test/...` → `tests-code.md` §4 (su excepción se materializa con `materializar-java.md`).
- **MUST NOT** aplicarse a los `views.xml` del tipo las reglas `VAR-` de `agent_docs/view-rules.md` ni `k-vistas`: son vistas **preprocesadas**.

### 5.1 `GenerateDocs` tras tocar un `.puml`

Al colocar (o cambiar) `<carpeta de versión>/estados.puml`, la tarea **MUST** regenerar su PNG:

```bash
./gradlew -q GenerateDocs
```

- Es incremental por fecha: sin relanzarla, el PNG queda desincronizado.
- Lánzala suelta al terminar la tarea del `.puml`.
- **MUST NOT** editarse el `.png` a mano ni invocarse el jar de PlantUML por separado.

---

## 6. Detenerse y reportar — qué token usar

→ `tokens-bloqueo.md` (cárgalo ante un bloqueo, antes de responder con un token distinto de `DONE`).

---

## 7. Marcar la tarea como completada en el índice

**Solo al devolver `DONE`**, antes de responder, marca **esta** tarea en `{iniciativa}/implementation/tasks.md` cambiando con `Edit` su línea de `- [ ] [Tarea NN](task_NN.md)` a `- [x] [Tarea NN](task_NN.md)`.

- **MUST** marcarse **solo** la línea de la tarea recibida; **MUST NOT** tocarse las demás.
- **MUST NOT** marcarse ante `CONFLICT`, `BLOCKED`, `DESIGN-ERROR` o `DESIGN-ERRATA`.
- Si el índice no existe, omite este paso sin error.
