# Contrato de descomposición — del `design.md` a las tareas

Lo lee el **descomponedor** (`README.md` §3.1): convierte el diseño de un tipo de expediente en una lista ordenada de tareas atómicas en `{iniciativa}/implementation/` (ficheros de tarea, índice y copia de `test-e2e-desc.md`), sin implementar nada.

> Tests propios: ninguno salvo la excepción de `tests-code.md` §4 → léelo antes de terminar.

Placeholders (`<tramite>`, `<vN>`, `<Entidad>`, `<FASE>`, `<fase>`, `<doc>`, `<carpeta de versión>`…): `README.md` §0.1.

---

## 1. Leer el `design.md` íntegro

1. Lee **todo** el `design.md`, de la sección 1 a la 15. **MUST NOT** leer solo la tabla de ficheros: §8, §9 y §10 son la **especificación quirúrgica** del código (§4.1).
2. Localiza la tabla **`## 6. Ficheros a crear o modificar`**. Cada fila tiene la forma:

   | Fichero | Acción | Skill | Descripción |
   |---------|--------|-------|-------------|

   Rutas **relativas a la raíz del proyecto**. Si la tabla no existe, o no lista los ficheros obligatorios del inventario (§2) —salvo en una **iniciativa de modificación**, donde lista solo los tocados—, **MUST NOT** inventarla: indica el problema en tu respuesta (el motor lo trata como STOP).
3. Lee los materializados de `design/` **solo para saber cuáles existen** (fases en `design/fases/`, documentos en `design/documentospdf/`). **MUST NOT** volcar su contenido en las tareas: los XML se copian, no se transcriben.
4. Deriva de `## 2. Identidad del trámite y del tipo` los valores de `<tramite>`, `<vN>`, `<carpeta de versión>`, `<Entidad>` y `<basePackageName>`, y úsalos **resueltos** en las rutas de las tareas.

---

## 2. Orden obligatorio de las tareas

**CRITICAL — este orden es normativo y MUST NOT alterarse**: cada bloque lee lo que produjo el anterior (`CreateFilesTask` lee el `TipoExpedienteInstance.xml`; los `views.xml` de fase solo incluyen paneles del form plantilla de la raíz).

Es el orden de las **TAREAS**, no el de los `### Paso N` del diseño (`design-contract.md` §9): son numeraciones independientes y **MUST NOT** confundirse (p. ej. `estados.puml` es el paso 10 del diseño y aquí va en la tarea 2, con el XML del que es proyección).
Por eso una tarea localiza su `### Paso N` **por su fichero**, nunca por su número (§4.1).

| # | Tarea | Ficheros que cubre | Por qué va aquí |
|---|---|---|---|
| 1 | **`TramiteInstance.xml`** | `src/main/java/com/educaflow/tramites/<tramite>/TramiteInstance.xml` | Raíz del árbol: nada depende de nada |
| 2 | **`TipoExpedienteInstance.xml` + `estados.puml`** | `<carpeta de versión>/TipoExpedienteInstance.xml`, `<carpeta de versión>/estados.puml` | El XML maestro es el **input** de `CreateFilesTask` y de `GenerateStatesTask`; el `.puml` es su proyección y se escribe con él |
| 3 | **Ejecutar `CreateFilesTask`** | (no escribe ficheros a mano: los **genera** la tarea Gradle) | Genera los esqueletos a partir del XML maestro **completo** |
| 4 | **`domains.xml`** | `<carpeta de versión>/domains.xml` | Define la entidad, de la que dependen todas las clases y las vistas |
| 5 | **`views.xml` de la raíz de la versión** | `<carpeta de versión>/views.xml` | El **almacén de paneles**: los `views.xml` de fase solo pueden incluir paneles que existan aquí |
| 6 | **`InitialEventManagerImpl.java`** | `<carpeta de versión>/InitialEventManagerImpl.java` | Necesita la entidad (paso 4); su parámetro de tipo es el **único** sitio donde el tipo la declara |
| 7 | **Una tarea POR FASE** | `<carpeta de versión>/<fase>/PhaseEventManagerImpl.java`, `<carpeta de versión>/<fase>/StateEventValidatorImpl.kt`, `<carpeta de versión>/<fase>/views.xml` | Necesitan la entidad y los paneles |
| 8 | **`documentospdf/`** | `<carpeta de versión>/documentospdf/<doc>.xml` y `<carpeta de versión>/documentospdf/_<fragmento>.xml` | Sus rutas `self.*` son campos de la entidad |

Reglas de instanciación:

- Bloque **7**: una tarea por **CADA fase** del `TipoExpedienteInstance.xml`, en su **orden de declaración** (`F` fases → `F` tareas). **MUST NOT** fijarse un número a priori ni agrupar dos fases. Cada tarea cubre **los ficheros que §6 declare para esa fase**, ni uno más (fase completa: `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt` y `views.xml`; MODIFICACIÓN: solo los del delta).
  `views.xml` de fase ausente o vacío → DESIGN-ERROR: → `README.md` §2.1.
- Bloque **8**: una sola tarea para **todos** los documentos y fragmentos. Sin PDF, la tarea no existe (sin error).
- Bloques **2, 3, 4, 5 y 6**: exactamente una tarea cada uno, siempre.
- Bloque **1**: condicional como el 8: existe **si y solo si** la tabla §6 lista `TramiteInstance.xml` (trámite nuevo, o diseño que lo cambia, p. ej. un `<ace>` en su `<acl>`), y entonces es una tarea. Los perfiles no tienen bloque: viajan en el `<acl>` de los bloques 1 y 2. **MUST NOT** fabricarse una tarea vacía para un bloque cuyo fichero §6 no liste, ni omitirse la de un bloque cuyo fichero §6 sí liste.
- **Tarea de test**: solo la excepción de `tests-code.md` §4; si aplica, **una**, **al final**, tras el bloque 8, numerada correlativamente.
- Numera `01`, `02`, … correlativo según esta tabla.
- **Iniciativa de MODIFICACIÓN** (fila «Modificación de» en «Identidad del trámite y del tipo»; §6 lista solo los ficheros del delta): **TODOS los bloques son condicionales** con el criterio del bloque 1 —existe si y solo si §6 lista alguno de sus ficheros—, en el orden relativo de la tabla. El bloque 3 existe **solo si** el delta añade fases (la tarea es idempotente: genera solo los esqueletos nuevos).

> **Ejemplo** (ilustrativo, NO normativo): un tipo de un **trámite nuevo** con **3 fases**, y documentos PDF genera 10 tareas (1 trámite + 1 maestro/puml + 1 CreateFilesTask + 1 domains + 1 views raíz + 1 initial + 3 de fase + 1 documentospdf). Un tipo con **1 fase** y sin PDF genera 7.

### 2.1 La tarea 3 es una tarea PROPIA — `CreateFilesTask`

**CRITICAL — `CreateFilesTask` MUST ser una tarea por sí misma**, en la posición 3. **MUST NOT** esconderse dentro de la tarea del `TipoExpedienteInstance.xml` ni del `domains.xml`: su ejecución tiene que ser observable como un `DONE` propio.

El `<texto del prompt>` de esa tarea **MUST** declarar, además del texto verbatim del paso correspondiente del `design.md`:

- El comando exacto, con la ruta resuelta:

  ```
  ./gradlew -q CreateFilesTask -Ptipo=<carpeta de versión>
  ```

- Las reglas de ejecución de `implementation.md` §3: después de que el `TipoExpedienteInstance.xml` esté **completo** y antes de rellenar nada; qué ficheros crea; idempotencia (`CREADO <ruta>` por fichero creado) y su verificación; **MUST NOT** `-Pfase` (si se usara, MUST ir con `-Ptipo`); **MUST NOT** engancharse al build.

---

## 3. Determinar los skills de cada tarea

Los skills salen de la columna `Skill` de la tabla `## 6` del `design.md` para los ficheros de esa tarea, **normalizados al nombre real del skill**.

Mínimos obligatorios por tipo de tarea (añádelos aunque la tabla no los liste):

| Tarea | Skills **MUST** |
|---|---|
| 1 — `TramiteInstance.xml` | `k-tramite` |
| 2 — `TipoExpedienteInstance.xml` + `estados.puml` | `k-tipo-expediente` |
| 3 — `CreateFilesTask` | `k-tipo-expediente` |
| 4 — `domains.xml` | `k-tipo-expediente`, `k-validaciones`, `k-secure-coding` |
| 5 — `views.xml` de la raíz | `k-tipo-expediente` |
| 6 — `InitialEventManagerImpl.java` | `k-tipo-expediente`, `k-secure-coding`, `k-code-quality` |
| 7 — cada fase | `k-tipo-expediente`, `k-validaciones`, `k-secure-coding`, `k-code-quality` |
| 8 — `documentospdf/` | `k-tipo-expediente` |

- **CRITICAL** — `k-secure-coding` va en **toda** tarea que toque la entidad, un `trigger*` o el validador: el `StateEventValidatorImpl` es la **lista de campos que el cliente puede dictar** en ese evento.
- Añade `k-i18n` a cualquier tarea cuyo texto del diseño incluya mensajes, títulos o textos visibles al usuario.
- Las tareas de una versión `<vN>` con `N > 1` siguen la receta de versionado de `k-tipo-expediente`.
- `k-vistas` en tareas de vistas de tipo de expediente: **MUST NOT** → `implementation.md` §5.

---

## 4. Escribir cada `task_NN.md`

Por cada tarea, escribe `{iniciativa}/implementation/task_NN.md` con **exactamente** esta plantilla:

```
---
type: implementation-task
template: <valor copiado del design.md>
---

# Tarea NN a implementar

## Skills a usar
Para hacer esta tarea vas a usar estos skills
- <skill A>
- <skill B>

<texto del prompt>
```

- `NN`: **dos dígitos** (`01`, `02`, …).
- `template:` se **copia verbatim** del frontmatter del `design.md` de entrada, incluido el valor `external`. Es solo trazabilidad (los skills siguientes la resuelven del `design/design.md`), pero **MUST NOT** escribirse de memoria: con un `--template-dir` externo sería un dato falso.
  - ✅ CORRECTO: el `design.md` dice `template: expediente` → la tarea dice `template: expediente`.
  - ❌ INCORRECTO: el `design.md` dice `template: external` y la tarea dice `template: expediente`.
- La lista de skills es la de §3.
- ✅ CORRECTO: `# Tarea 03 a implementar` con `type: implementation-task` a ras de margen.
- ❌ INCORRECTO: `# Tarea 3` (sin dos dígitos), o frontmatter `type: design`.

### 4.1 Qué texto del `design.md` va, VERBATIM, en cada tarea

**CRITICAL — el código Java y Kotlin NO está materializado en `design/`: solo existe como especificación quirúrgica en §8, §9 y §10 del `design.md`.** Una tarea de `.java`/`.kt` sin esa especificación **copiada verbatim dentro de sí** es una tarea vacía.

| Tarea | Secciones del `design.md` que se copian **verbatim** en su `<texto del prompt>` |
|---|---|
| 1 — `TramiteInstance.xml` | La(s) fila(s) de §6 de sus ficheros; el `### Paso N` correspondiente; la tabla entera de **§2 Identidad del trámite y del tipo**; **§12 Asignación de perfiles** (su `<acl>` viaja en este fichero) |
| 2 — `TipoExpedienteInstance.xml` + `estados.puml` | Sus filas de §6; los `### Paso N` de ambos ficheros; **§3 Máquina de estados completa** (las tablas por fase **y** la tabla de transiciones); **§12 Asignación de perfiles** si el fichero lleva `<acl>` |
| 3 — `CreateFilesTask` | El `### Paso N` de `CreateFilesTask` **íntegro**, más lo que exige §2.1 de este contrato |
| 4 — `domains.xml` | Su fila de §6; su `### Paso N`; **§4 Modelo completa** (tabla de campos con la columna «quién lo rellena», tabla de enums, bloque `<extra-code-model>`); **§5 Documentos PDF** (para saber qué constantes lleva el enum `TipoDocumentoPdf`); las filas de **§11 Reparto de reglas** que ubiquen una regla en el modelo |
| 5 — `views.xml` de la raíz | Su fila de §6; su `### Paso N` **con el resumen estructural de paneles** que el diseño incluye ahí |
| 6 — `InitialEventManagerImpl.java` | Su fila de §6; su `### Paso N`; **§8 Especificación del InitialEventManagerImpl, ÍNTEGRA** (la tabla ordenada de asignaciones, las dependencias a inyectar y las reglas explícitas que §8 declare: la de lo que el `Tramitador` ya rellena y, **cuando aplique**, la de `personaSolicitante`/`personaInteresada` —solo si algún `trigger*` crea registro de entrada—; si el tipo no crea registro de entrada, §8 lo dice explícitamente y esa ausencia **MUST NOT** leerse como diseño incompleto); las filas de §11 que ubiquen una regla en el `triggerInitialEvent` |
| 7 — cada fase `<FASE>` | **Todas** las filas de §6 de esa fase, sean las que sean (las tres de una fase completa; menos en una **iniciativa de MODIFICACIÓN**, donde §6 lista solo los ficheros que el delta toca); los `### Paso N` de **cada uno** de esos ficheros; la subsección **`### Fase <FASE>` de §9 (Especificación de los PhaseEventManagerImpl), ÍNTEGRA** —cabecera, lista de `trigger<Evento>` con sus **listas numeradas de acciones en orden**, lista de `onEnter<Estado>` y **lista de cobertura**—; la subsección **`### Fase <FASE>` de §10 (Especificación de los StateEventValidatorImpl), ÍNTEGRA** —tabla de cobertura y el contenido de cada método con sus `field(...)` y **argumentos literales**—; el resumen estructural `(estado, perfil) → paneles → botones` de esa fase; la **tabla de transiciones de §3** filtrada a las filas cuyo origen sea un estado de esa fase; las filas de §11 que apliquen |
| 8 — `documentospdf/` | Sus filas de §6; su `### Paso N`; **§5 Documentos PDF completa** |

Reglas de relleno del `<texto del prompt>`:

- **MUST** conservarse la columna `Acción` (`Crear` / `Modificar`) de cada fila de §6: el implementador la usa para decidir cómo materializar.
- **MUST NOT** resumirse, reescribirse ni parafrasearse el texto del diseño: se copia **verbatim**.
- **MUST NOT** inventarse pasos, campos, estados, eventos, métodos, paneles, botones ni ficheros que el `design.md` no declare.
- **MUST NOT** duplicarse una misma subsección `### Fase <FASE>` en dos tareas: la de §9 y la de §10 de una fase van **solo** en la tarea de esa fase.
- Tarea de **XML o `.puml` ya materializado**: el `<texto del prompt>` **MUST** indicar el fichero de origen en `design/...`, la **ruta destino resuelta** y que se **copia literalmente**, **sobrescribiendo** el esqueleto de `CreateFilesTask` si lo hay, **sin regenerarlo** (`implementation.md` §2).
- Toda tarea de `.java` / `.kt` **MUST** incluir la frase de que la especificación del diseño es **contrato fijo** y la **superficie es cerrada**: **MUST NOT** crearse ningún método, clase, campo ni acción que la especificación no liste.

- ✅ CORRECTO: la tarea de la fase `<FASE>` lleva pegada, palabra por palabra, la subsección `### Fase <FASE>` de §9 con sus listas numeradas de acciones y la de §10 con sus `field(...)`.
- ❌ INCORRECTO: la tarea dice «implementa los triggers de la fase `<FASE>` según el diseño» y remite al `design.md` sin copiar nada.
- ❌ INCORRECTO: pegar en la tarea el contenido de `design/fases/<fase>/views.xml` (el XML se **copia**, no se transcribe en la tarea).

---

## 5. Escribir el índice `tasks.md` y propagar `test-e2e-desc.md`

1. Escribe `{iniciativa}/implementation/tasks.md` con **exactamente** esta plantilla, una línea por tarea generada, en orden, cada una con un **checkbox sin marcar**:

```
---
type: implementation-tasks
template: <valor copiado del design.md>
---

# Lista de tareas a implementar
- [ ] [Tarea 01](task_01.md)
- [ ] [Tarea 02](task_02.md)
```

- Un enlace por cada `task_NN.md` creado, en orden, precedido de `- [ ]`; texto `Tarea NN`, destino `task_NN.md`.
- `template:` se copia verbatim del `design.md`, igual que en `task_NN.md` (§4).
- Checkboxes **sin marcar**: **MUST NOT** marcarlos al crear el índice (los marca el implementador → `implementation.md` §7).
- ✅ CORRECTO: `- [ ] [Tarea 01](task_01.md)`.
- ❌ INCORRECTO: `- [Tarea 01](task_01.md)` (sin checkbox), `- [x] [Tarea 01](task_01.md)` (marcado al crear), `- [ ] [Tarea 1](tarea_01.md)` (número sin dos dígitos y fichero que no existe).

2. **Copia literalmente** `{iniciativa}/design/test-e2e-desc.md` a `{iniciativa}/implementation/test-e2e-desc.md`. Es **contrato fijo hacia abajo** (lo ejecuta `/sdd-debug-with-test-e2e-desc` contra la aplicación real): **MUST NOT** modificarlo, resumirlo, renumerarlo ni ejecutarlo aquí. Si no existe, no pasa nada.

3. Tareas de tests y `design/test-unit-desc.md`: → `tests-code.md` §1/§4.

---

## 6. Token de salida

Formato de respuesta: → `SKILL.md` §7 (`ESCRITO: implementation/`, `=== TAREAS ===`, una línea `task_NN.md | {título} | {ficheros que cubre}` por tarea; **MUST NOT** pegar el contenido de las tareas).

> **Ejemplo** (ilustrativo, NO normativo) de las primeras líneas del bloque, con nombres inventados:
>
> ```
> ESCRITO: implementation/
> === TAREAS ===
> task_01.md | Trámite | tramites/solicitud_de_ejemplo/TramiteInstance.xml
> task_02.md | Máquina de estados | v1/TipoExpedienteInstance.xml, v1/estados.puml
> task_03.md | Generar esqueletos (CreateFilesTask) | (tarea Gradle)
> task_07.md | Fase REVISION | v1/revision/PhaseEventManagerImpl.java, v1/revision/StateEventValidatorImpl.kt, v1/revision/views.xml
> ```

---

## 7. Checklist del descomponedor

Antes de devolver el token, **MUST** recorrer este checklist. Si algo falla, corrige y repite. **LIMIT**: 3 iteraciones de corrección; si sigue fallando algo, anótalo en tu respuesta.

**Lectura y cobertura**

- [ ] ¿`design.md` leído **íntegro**, incluidas §8, §9 y §10?
- [ ] ¿**Cada fila** de la tabla `## 6` cubierta por **exactamente una** tarea?
- [ ] ¿Fases (`design/fases/`) y documentos (`design/documentospdf/`) contados, no asumidos?

**Orden**

- [ ] ¿Orden exacto de §2: trámite → maestro+puml → **CreateFilesTask** → domains → views raíz → initial → una por fase → documentospdf?
- [ ] ¿`CreateFilesTask` es **tarea propia** en la posición 3, con su comando y ruta resuelta (§2.1)?
- [ ] ¿**Una tarea por fase**, en orden de declaración, con **todos los ficheros que §6 declare para ella**?
- [ ] ¿`documentospdf/` existe si y solo si hay algún documento?

**Contenido de las tareas**

- [ ] ¿Cada `task_NN.md` tiene `type: implementation-task`, su lista de skills y el texto del diseño **verbatim**?
- [ ] ¿La tarea del `InitialEventManagerImpl` lleva **§8 íntegra**?
- [ ] ¿Cada tarea de fase lleva **su** `### Fase <FASE>` de **§9** y de **§10**, íntegras, con listas numeradas de acciones y argumentos literales del DSL?
- [ ] ¿La tarea del `domains.xml` lleva §4 completa con la columna «quién lo rellena»?
- [ ] ¿Ninguna tarea transcribe un XML de `design/`, y cada tarea de XML/`.puml` indica origen, **destino resuelto** y «cópialo literalmente, sobrescribiendo el esqueleto»?

**Skills**

- [ ] ¿`k-secure-coding` en toda tarea que toca la entidad, un `trigger*` o el validador; `k-code-quality` en toda tarea `.java`/`.kt`; `k-vistas` en ninguna tarea de vistas?

**Salida**

- [ ] ¿`implementation/tasks.md` con `type: implementation-tasks` y, por tarea, checkbox **sin marcar** + enlace correcto, en orden?
- [ ] ¿`design/test-e2e-desc.md` copiado a `implementation/` **sin modificarlo**?
- [ ] ¿Ninguna tarea de tests ni fichero bajo `src/test/...`, salvo la excepción de `tests-code.md` §4?
- [ ] ¿Ninguna tarea para `i18n_*.csv`, `estados.png`, `States.java`, un data-init generado ni nada bajo `build/`?
- [ ] ¿Respuesta con `ESCRITO: implementation/` + bloque `=== TAREAS ===` con una línea por tarea?
