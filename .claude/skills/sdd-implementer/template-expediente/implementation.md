# Contrato de materialización — de una tarea al árbol del proyecto

Lo lee el **implementador** (`README.md` §3.2) y lo consulta el **corrector-build** (`README.md` §3.4) para saber qué puede tocar.
Define cómo materializar **una** `task_NN.md` según su naturaleza.
Los placeholders son los de `README.md` §0.1.

---

## 1. Principio rector — qué se copia y qué se escribe

| Artefacto | Qué hay en `design/` | Qué hace el implementador |
|---|---|---|
| **XML y `.puml`** | El fichero **final**, ya escrito y completo | Lo **copia literalmente** a su ruta destino |
| **`.java` y `.kt`** | **Nada**: solo la especificación quirúrgica en `design.md` §8, §9 y §10 | **Escribe el código** a partir de esa especificación, sobre el esqueleto de `CreateFilesTask`, delegando en `developer-code-implementer` (§4) |

- **MUST NOT** reescribir un XML del diseño desde el texto del `design.md`.
- **MUST NOT** reformatearlo (indentación, orden de atributos, saltos de línea).
- **MUST NOT** «mejorarlo», completarlo ni corregirlo: un XML del diseño mal es `DESIGN-ERRATA` o `DESIGN-ERROR` (§6.1).
  Motivo: retocarlo pierde las correcciones que el diseñador validó e introduce divergencias silenciosas entre diseño y árbol.

---

## 2. Tareas de XML y `.puml` — mapeo origen → destino

Copia **literalmente** (con `cp`, creando la carpeta destino con `mkdir -p` si no existe):

| Origen en `design/` | Destino en el árbol |
|---|---|
| `design/TramiteInstance.xml` | `src/main/java/com/educaflow/tramites/<tramite>/TramiteInstance.xml` |
| `design/TipoExpedienteInstance.xml` | `<carpeta de versión>/TipoExpedienteInstance.xml` |
| `design/domains.xml` | `<carpeta de versión>/domains.xml` |
| `design/views.xml` | `<carpeta de versión>/views.xml` |
| `design/estados.puml` | `<carpeta de versión>/estados.puml` |
| `design/fases/<fase>/views.xml` | `<carpeta de versión>/<fase>/views.xml` |
| `design/documentospdf/<doc>.xml` | `<carpeta de versión>/documentospdf/<doc>.xml` |
| `design/documentospdf/_<fragmento>.xml` | `<carpeta de versión>/documentospdf/_<fragmento>.xml` |

- **CRITICAL — `design/fases/<fase>/views.xml` → `<carpeta de versión>/<fase>/views.xml` pierde el segmento `fases/`**: la carpeta de la fase va **directamente bajo la carpeta de versión**, **en minúsculas**; en otra ubicación el preprocesador no la encuentra y el `views.xml` queda muerto.
- La carpeta de documentos **MUST** llamarse `documentospdf`: `documentos/` renderiza pero no se escanea para el enum `TipoDocumentoPdf`.
- Verifica cada copia con un `diff` contra el origen: **MUST** ser vacío.
- Los perfiles viajan en el `<acl>` de `TramiteInstance.xml` y de `TipoExpedienteInstance.xml`: **MUST NOT** escribirse perfiles en ningún otro fichero (ni data-init de demo ni `AceProfileGlobal.xml`/`AceProfileTipoUsuarioTramite.xml` de security).

### 2.1 CRITICAL — copiar ENCIMA del esqueleto es lo esperado, no es un CONFLICT

`CreateFilesTask` (§3) es idempotente y **nunca pisa lo ya escrito**, así que los ficheros que genera (`domains.xml`, `views.xml` de la raíz, `InitialEventManagerImpl.java`, y por fase `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt` y `views.xml`) existen como **cáscaras vacías** cuando llega su tarea.

- Los XML del diseño se copian **encima** de esas cáscaras, sobrescribiéndolas: la fila de §6 dice `Crear` y el destino existe porque lo acaba de crear `CreateFilesTask`.
- **MUST NOT** reportarse `CONFLICT` por ello.
  **MUST NOT** «fusionarse» el XML del diseño con la cáscara.
- `CONFLICT` **sí** procede cuando el destino existía **antes de esta iniciativa** con contenido propio y la fila dice `Crear` (el diseño debería decir `Modificar`; lo decide el usuario).
- Fila `Acción: Modificar` cuyo destino **no exista** → `BLOCKED: {tarea} — la base que el diseño asume no existe: {ruta destino}`.
- **Iniciativa de MODIFICACIÓN** (fila «Modificación de» de la sección «Identidad del trámite y del tipo» del diseño): sobrescribir con una fila `Modificar` un fichero real con contenido propio **es lo esperado, no un `CONFLICT`**; **MUST NOT** tocarse ningún fichero de la carpeta de versión sin fila en la tabla del diseño.

- ✅ CORRECTO: `cp design/fases/<fase>/views.xml <carpeta de versión>/<fase>/views.xml`, sobrescribiendo la cáscara con `<button name="">` sin rellenar.
- ❌ INCORRECTO: devolver `CONFLICT: … ya existe <carpeta de versión>/domains.xml` cuando ese fichero es el esqueleto que la tarea 3 acaba de generar.
- ❌ INCORRECTO: conservar del esqueleto un `<include-panels>` vacío o un `<button name="">` «por si acaso»: un `<button name="">` viola la regla **Y1** y hace fallar el build.

---

## 3. La tarea de `CreateFilesTask`

No escribe ficheros a mano: ejecuta la tarea Gradle que genera los esqueletos.

```bash
./gradlew -q CreateFilesTask -Ptipo=<carpeta de versión>
```

- **MUST** ejecutarse con `Bash` desde la raíz del proyecto, con la ruta **resuelta** que la tarea trae escrita.
- **MUST** haberse copiado antes el `TipoExpedienteInstance.xml` **completo**: lo lee para saber qué subcarpetas de fase crear; si falta, falla con mensaje explícito.
- **Verificación:** por cada fichero esperado, o aparece una línea `CREADO <ruta>` o el fichero ya existía:
  - raíz de la versión: `domains.xml`, `views.xml`, `InitialEventManagerImpl.java`;
  - **cada** subcarpeta `<fase>/`: `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt`, `views.xml`.
- Falta una subcarpeta de fase esperada → el `TipoExpedienteInstance.xml` no la declara: `DESIGN-ERROR` si el diseño la declara en otras secciones, `BLOCKED` si el fallo es del entorno.
- **MUST NOT** usarse `-Pfase` ni engancharse la tarea al build; las demás prohibiciones de Gradle → `build.md` §1.
- **MUST NOT** darse por hecho que sobrescribe: si un fichero no aparece como `CREADO` y tampoco existe, repórtalo.
- Relanzarla más adelante (p. ej. tras añadir una fase) es seguro: solo crea lo que falte.

---

## 4. Tareas de `.java` y `.kt` — rellenar sobre el esqueleto

**CRITICAL — el implementador MUST NOT escribir el código Java/Kotlin directamente**: se delega en `developer-code-implementer`.

**OBLIGATORIO**, en este orden:

1. Lee `## Skills a usar` de la tarea y **carga cada skill con la herramienta `Skill`**; **MUST NOT** empezar sin haberlos cargado.
2. Comprueba que el esqueleto existe en la ruta destino (lo dejó `CreateFilesTask`); si no, `BLOCKED`.
3. **Invoca `developer-code-implementer`** con el `<texto del prompt>` de la tarea **verbatim** (ya incluye la especificación del `design.md`: §8 para el `InitialEventManagerImpl`; `### Fase <FASE>` de §9 y §10 para una fase).

Al invocarlo, inclúyele además estas notas:

- **Se rellena SOBRE el esqueleto existente**: paquete, nombre de la clase, supertipo y ubicación ya vienen dados y **MUST NOT** cambiarse (carpeta de fase en minúsculas → `tests-code.md` §2.1 H1).
- **`domains.xml` y `views.xml` ya están colocados y son contrato fijo**: los nombres de los campos del Java **MUST** coincidir con los del dominio y los `trigger<Evento>` con los `name` de los botones; **MUST NOT** editarlos para que cuadre el código.
- **La especificación del diseño es contrato fijo y su ORDEN es normativo**: la lista numerada de acciones de un `trigger*` se implementa en ese orden y los argumentos literales del DSL del validador se escriben tal cual.
- **Superficie cerrada (CRITICAL)**: **MUST** implementarse **exactamente** los métodos que la especificación lista, ni uno más ni uno menos.
  Forma y cardinalidad de `trigger<Evento>`, `onEnter<Estado>`, `getForState<Estado>InEvent<Evento>` y del único `triggerInitialEvent` → `tests-code.md` §2.
  - **MUST NOT** crearse métodos, clases, campos, enums, constantes ni acciones no listados; si «haría falta» algo → `BLOCKED: {tarea} — superficie insuficiente: {qué falta y por qué}` (ampliarla lo decide `/sdd-designer`).
  - **MUST NOT** clonarse el patrón de otro trámite → `README.md` §4.1.
  - **MUST NOT** factorizarse ningún `trigger*` / `onEnter*` / `getForState*InEvent*` en una superclase compartida entre fases o versiones: el dispatcher usa `getDeclaredMethods()` y un método heredado no cuenta; la lógica común se declara en cada fase delegando en un helper o servicio.
- `import` de `States` de la propia versión → `tests-code.md` §2.2 R1.
- **MUST NOT** usarse `System.out`: logger slf4j.
- Los errores de negocio se lanzan como `BusinessException`.
- **Comentarios**: **MUST** aplicarse `k-code-quality/comentarios.md` (sin comentarios salvo el *por qué*; los separadores de bloque se conservan).
- Parar y reportar ante cualquier bloqueo, sin adivinar → `SKILL.md` §9.

---

## 5. Prohibiciones duras

- **CRITICAL — MUST NOT crearse JAMÁS `i18n_es.csv` ni `i18n_ca.csv`**, en ninguna carpeta (trámite, versión ni fase): los genera el build (`managei18nfiles`) a partir de los `title`/`help`/`name` del fuente; fallo **bloqueante**.
  Tampoco se añaden ni quitan filas a un CSV existente.
- **MUST NOT** escribirse `States.java`: la emite `GenerateStatesTask` en `build/src-gen-states/main/java` en cada build.
- **MUST NOT** escribirse ni editarse `estados.png`: lo renderiza `GenerateDocs` (§5.1).
- **MUST NOT** editarse el bloque `<extra-code-model>` de un `domains.xml` ya colocado: `RichDomainXmlTask` lo reescribe en cada build.
- **MUST NOT** escribirse a mano el data-init de trámites ni de tipos de expediente: lo generan `generateDataInitTramites` y `generateDataInitTiposExpedientes` en `build/`.
- **MUST NOT** crearse `documentospdf/originales/` ni añadirse `.pdf` binarios: un impreso oficial es material aportado a mano.
- **MUST NOT** escribirse a mano la `<permission name="<Entidad>.all">` del tipo (ni en `auth-expedientes.xml` ni en otro `auth-*.xml`): la genera el build en el `auth-<Code>.xml` del data-init del tipo.
  Se genera sin `condition` (agujero conocido documentado en `CLAUDE.md`); **MUST NOT** taparse añadiéndole aquí una `condition` suelta.
- **MUST NOT** escribirse nada bajo `src/test/...` salvo la excepción de `tests-code.md` §4, que se materializa como cualquier tarea de código (§4).
- **MUST NOT** aplicarse a los `views.xml` de un tipo de expediente las reglas `VAR-` de `agent_docs/view-rules.md` ni las convenciones de `k-vistas`: son vistas **preprocesadas** y están excluidas.

### 5.1 `GenerateDocs` tras tocar un `.puml`

Al colocar (o cambiar) `<carpeta de versión>/estados.puml`, la tarea **MUST** regenerar su PNG:

```bash
./gradlew -q GenerateDocs
```

- Genera un `<nombre>.png` junto a cada `<nombre>.puml` de `src/`; es incremental por fecha, así que si no se relanza el PNG queda desincronizado en silencio.
- Lánzala suelta al terminar la tarea del `.puml` (el build completo también la ejecuta).
- **MUST NOT** editarse el `.png` a mano ni invocarse el jar de PlantUML por separado.

---

## 6. Detenerse y reportar — qué token usar

El token depende del **origen** del problema:

| Token | Cuándo | Ejemplos de este artefacto |
|---|---|---|
| `DONE: {tarea}` | La tarea quedó materializada correctamente | — |
| `CONFLICT: {tarea} — {qué destino ya existe}` | El destino **preexistía a la iniciativa** con contenido propio y la fila dice `Crear`; lo decide el usuario | La carpeta del trámite ya existía con su `TramiteInstance.xml`; ya existe una carpeta de versión con el mismo nombre |
| `BLOCKED: {tarea} — {motivo}` | Bloqueo del **entorno**, no culpa del diseño | `CreateFilesTask` falla porque Gradle no arranca; falta un esqueleto que la tarea 3 debía crear; una fila `Modificar` cuyo destino no existe; superficie insuficiente para implementar lo que la especificación pide |
| `DESIGN-ERRATA: {tarea}` + sus líneas `ERRATA:` | El problema está **en el diseño** pero es una **errata pequeña**; tiene prioridad sobre `DESIGN-ERROR`. Definición y formato en `SKILL.md` §2.4/§9; la corrige el editor-diseño (`SKILL.md` §9.2) | Ver §6.1 |
| `DESIGN-ERROR: {tarea} — {motivo detallado}` | El problema está **en el diseño**, no es una errata pequeña y no se resuelve escribiendo código | Ver §6.1 |

Solo el token + 1-2 líneas de resumen → `SKILL.md` §2.3.

### 6.1 Qué es un `DESIGN-ERRATA` y un `DESIGN-ERROR` en este artefacto

**MUST NOT** editarse el diseño ni su copia en el árbol → `SKILL.md` §2.4.
Da el **máximo detalle**: qué fichero del diseño, qué es inconsistente o qué falta, y por qué no se resuelve con código.

**Errata pequeña** (`DESIGN-ERRATA`):

- XML de `design/` **mal formado** (etiqueta sin cerrar, atributo mal escrito) cuya forma correcta es evidente.
- Nombre que no cuadra entre ficheros del diseño pero existe con otro: `trigger<Evento>` de §9 o método de §10 frente al evento o estado declarado, estado de un `UPDATE_STATE`, campo que §8/§9/§10 usan y `domains.xml` define con otro nombre, `<include-panels>` frente al panel de la plantilla de la raíz, constante `TipoDocumentoPdf` frente al nombre de su documento.
- Falta la constante `TipoDocumentoPdf` de un documento que sí está en `design/documentospdf/`.

**`DESIGN-ERROR`** (no se deduce sin ambigüedad o cambia piezas o comportamiento):

- XML de `design/` incompleto o con restos de esqueleto (`TODO`, `...`, `<button name="">`) cuyo contenido no se deduce del resto del diseño.
- Fase declarada sin `design/fases/<fase>/views.xml`, o al revés → `README.md` §2.1.
- **Falta** el `trigger<Evento>` de §9 de un evento declarado o el método de §10 de una pareja (estado, evento) declarada; o §10 incluye un `getForState<Estado>InEventDelete` (prohibido).
- Un `UPDATE_STATE` contradice la tabla de transiciones.
- `domains.xml` no define, con ningún nombre, un campo que §8, §9 o §10 asignan o validan; o un `field(...)` del validador menciona un campo clasificado como `servidor`.
- Un `views.xml` de fase incluye un panel que el form plantilla de la raíz no declara con ningún nombre.
- Dos reglas del diseño se contradicen entre secciones.

---

## 7. Marcar la tarea como completada en el índice

**Solo al devolver `DONE`**, antes de responder, marca **esta** tarea en `{iniciativa}/implementation/tasks.md` cambiando con `Edit` su línea de `- [ ] [Tarea NN](task_NN.md)` a `- [x] [Tarea NN](task_NN.md)`.

- **MUST** marcarse **solo** la línea de la tarea recibida; **MUST NOT** tocarse las demás.
- **MUST NOT** marcarse ante `CONFLICT`, `BLOCKED`, `DESIGN-ERROR` o `DESIGN-ERRATA`.
- Si el índice no existe, omite este paso sin error.
