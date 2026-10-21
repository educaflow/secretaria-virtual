# Contrato del diseño de un sistema

Define **qué produce el diseño de un sistema y cómo**: conversión de las reglas del spec a V/R/U, clasificación de campos, reglas arquitectónicas y de seguridad, estructura del diseño, orden de los pasos y checklist.
Lo leen, según su rol (`README.md` §2), el **diseñador** (produce el diseño en `design_<n>/`), el **juez** (criterios para comparar), el **verificador** (qué *debería* existir) y el **corrector** (regla a la que ajustar cada corrección).
Vistas, partes condicionales y verificación viven aparte: `vistas.md`, `reglas-complejas.md`, `tests-e2e.md`, `validacion.md`.

> **REQUIRED — coherencia con los skills técnicos.** §2, §3 y §5 **resumen** reglas cuya fuente de verdad son `k-validaciones`, `k-sistemas` y `k-secure-coding` (solo el diseñador carga esos skills; juez, verificador y corrector solo ven este contrato). Si cambia algo aquí o allí, **MUST** sincronizarse.

---

## 1. Qué produce el diseño (estructura de salida)

El diseñador escribe en `design_<n>/` un diseño completo y autosuficiente:

- `design.md` — índice: frontmatter `type: design` + `template:` copiada de la spec (§10); firmas Java con comentario descriptivo, matriz de trazabilidad `Origen spec` → V/R/U → ubicación y un **resumen estructural** de cada XML. **No** duplica el XML: cada XML vive en su fichero.
- `domains/<Entidad>.xml` — uno por entidad, XML completo, válido contra `domain-models.xsd` (ver `validacion.md`).
- `views/<Fichero>.xml` — uno por `<action-view>` (`vistas.md` §1.1), válido contra `object-views.xsd`.
- `menus.xml` — los `<menuitem>` a añadir al fichero único del proyecto, válido contra `object-views.xsd`.
- `test-e2e-desc.md` — tests E2E (`tests-e2e.md`), si el spec tiene escenarios.
- `rules/R-<Entidad>-NNN.md` — solo reglas de negocio complejas (`reglas-complejas.md`).

Al ganar el torneo, `design_<n>/` se renombra a `design/`.
Los XML de `domains/`, `views/` y `menus.xml` están **completos y materializados**: `/sdd-implementer` los **copia verbatim** a `src/main/...` (los `<menuitem>` se fusionan en el fichero único) y **MUST NOT** modificarlos, reescribirlos ni regenerarlos.
El diseño no inventa nada que no se vaya a usar tal cual.

### 1.1 Diseño vs implementación: qué SÍ va y qué NO va

Un diseño describe **la estructura** (ficheros, clases, firmas, vistas, acciones, dónde va cada regla) y materializa como XML real las partes declarativas. **No contiene el código Java de implementación**: eso lo escribe `/sdd-implementer`.

| Va en… | Contenido |
|--------|-----------|
| `design.md` | Lista de ficheros a crear/modificar en el proyecto real; FQN de cada clase y firma completa de cada método con comentario descriptivo del cuerpo (qué reglas aplica, qué llamadas hace, qué efectos colaterales); resumen estructural de cada XML generado; matriz de trazabilidad `Origen spec` → V/R/U → ubicación. |
| `domains/*.xml` | XML completo de cada entidad (campos, tipos, relaciones, enumerados, finders). Es declarativo y va al 100%. |
| `views/*.xml` | XML completo de `<grid>`, `<form>`, `<cards>`, `<action-method>`, `<action-attrs>`, `<action-validate>`, `<action-condition>`, `<action-record>`, `<action-group>`, `<action-view>` — con todos sus campos, panels, condiciones y mensajes literales. |
| `menus.xml` | XML completo de los `<menuitem>` a añadir al `menus.xml` único del proyecto. |
| `test-e2e-desc.md` | Tests E2E `T-NNN` en lenguaje de negocio Given/When/Then (sin código ni selectores). |

**MUST NOT** en ninguna parte del diseño:

- **MUST NOT** cuerpos de método Java implementados (`for`/`if` reales, `messages.add(...)` con literales): solo firmas + comentario descriptivo.
- **MUST NOT** mensajes de error literales para validaciones Java: se describe qué transmite (valor recibido, dominio válido). Los literales de `<action-validate>` XML sí van (el XML es completo); los que cita `test-e2e-desc.md` se toman del spec/vista.
- **MUST NOT** inventar elementos ausentes del spec (pantalla, campo, regla). **Excepción**: lo preexistente tomado del fichero real base de una fila `Modificar` (§1.3) no es invención; conservarlo es obligatorio.
- **MUST NOT** usar como referencia el código de `expedientes`/`tramites` ni JPQL real.

### 1.2 XML real vs descripción markdown

- XML: ficheros reales en `design_<n>/` (p.ej. `design_<n>/domains/Bar.xml`); en `design.md` solo un **resumen estructural** corto por fichero (vistas, acciones, propósito).
- Java: al revés, sin ficheros `.java`; solo firmas y comentarios en `design.md` (§1.1).

### 1.3 Ficheros existentes — Acción `Modificar`

Aplica cuando la spec declara que modifica un sistema existente (línea `**Modifica:**` bajo `# Objetivo`, o `entity-*.md`/`screen-*.md` marcado como existente). Esos ficheros van en la tabla con `Acción: Modificar` y:

- **XML existente**: el diseñador **MUST** leer el fichero real de `src/main/...` como **base** y producir en `design_<n>/` el **fichero completo resultante** (base + delta). No es una porción a fusionar: `/sdd-implementer` lo sobrescribe verbatim.
- **Conservación por defecto**: **MUST NOT** eliminar ni alterar elementos preexistentes (campos, enums, finders, paneles, botones, acciones) que el delta no mencione, salvo los listados en `## Eliminaciones declaradas`.
- **`## Eliminaciones declaradas`** (sección opcional de `design.md`): por elemento eliminado, ruta del fichero, nombre e ID de spec que lo justifica. Ausente = nada se elimina. `/sdd-implementer` la usa en su comprobación de conservación.
- **Resumen estructural** de un XML modificado: **MUST** separar «preexistente (se conserva)» de «nuevo/cambiado (delta)», sin detallar campo a campo lo preexistente.
- **Mínima intrusión**: **MUST** preferir ampliar clases/vistas/servicios existentes a crear piezas paralelas; a igual cobertura gana la **menor superficie de cambio** (criterio del juez y del enriquecedor).
- **`## Tests E2E supersedidos`** (sección opcional): rutas `src/test/e2e/**/t-NNN-*.spec.ts` de iniciativas anteriores cuyo comportamiento el delta cambia **a propósito**, cada una con el ID de spec. Ausente = ninguno. `/sdd-create-tests-e2e` la usa en su puerta de regresión.

- ✅ CORRECTO: la spec añade el campo `observaciones` a `Correo`; el `design_<n>/domains/Correo.xml` es el fichero real actual + el campo nuevo, y su resumen dice "preexistente (se conserva): 9 campos; delta: + observaciones".
- ❌ INCORRECTO: `design_<n>/domains/Correo.xml` con solo los 3 campos que la spec del delta menciona (perdería los preexistentes al sobrescribir).

---

## 2. Conversión spec → taxonomía técnica V/R/U (con trazabilidad)

El spec trae sus reglas clasificadas y numeradas; el diseño las **convierte** a V/R/U y las ubica en su capa (§5).
Numeración **local** por entidad o pantalla desde `001`; el prefijo (`V-<Entidad>-NNN`, `R-<Entidad>-NNN`, `U-<slug-pantalla>-NNN`) da unicidad global.

**Mapeo** (la decisión final la fija el **efecto real**: bloquea → V, actúa → R, cambia formulario → U):

- `RES-<Entidad>-NNN` → **V** en todas las acciones: declarativa en el modelo si un atributo la cubre (única, obligatoria, min/max); si no (p.ej. comparación entre campos), en `validate*` de **todas** las operaciones aplicables (`k-validaciones/restricciones.md`).
- `VAL-<Entidad>-NNN` → **V** anclada a su operación.
- `RN-<Entidad>-NNN` → **R**; el atributo `fase` del spec (`antes_de_commit`/`después_de_commit`) orienta `Antes`/`Después`.
- `RUI-<pantalla>-<vista>-NNN` → **U** anclada a la vista de su ID (una `RUI-` por vista en el spec → una U cada una).
- `CC-<Entidad>-NNN` → campo **`servidor`** + **R** `Antes` que lo asigna/recalcula (`momento: escritura`), o campo derivado de solo lectura (`momento: lectura`). Si `sobreescribible` lista roles, documentarlo en la R.

**Trazabilidad — `Origen spec`:**

- Cada V/R/U declara su `Origen spec`: IDs `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` que la originaron, o `—` si la añadió el diseño por necesidad técnica (señal de «repásala»).
- **Cobertura total / inversa (REQUIRED)**: cada regla del spec **MUST** ser Origen de ≥1 V/R/U (o de un campo del modelo para un `CC-` de lectura), con entrada en la matriz apuntando a método o acción concreta con comentario; si no, **MUST** listarse en **«Reglas del spec descartadas»** con justificación. Sin ubicación ni justificación, el diseño está incompleto.
- Si el efecto real contradice la categoría del spec (p.ej. una `RUI-` que bloquea), mapear por efecto real y documentar el motivo.

- ✅ CORRECTO: `V-SolicitudCertificado-002` con Origen spec `VAL-SolicitudCertificado-004, RES-SolicitudCertificado-002`
- ❌ INCORRECTO: `V-001` (sin entidad), `V-solicitudCertificado-001` (entidad no en PascalCase), `U-MisSolicitudes-001` (slug de pantalla debe ir en kebab-case), Origen spec `VAL-004` (ID del spec sin entidad: formato global antiguo), Origen spec `VAL-SolicitudCertificado-4` (sin 3 dígitos), celda vacía (debe ir `—` si fue añadida por el diseño)

---

## 3. Clasificación `cliente`/`servidor` por campo (apoyada en el spec)

Cada campo se clasifica por el **origen del valor**: `cliente` (lo aporta el usuario; validable con V; permitido en `AllowProperties`) o `servidor` (lo dicta el servidor: timestamps, estados iniciales, contadores, snapshots, calculados; asignado **incondicionalmente** en `*ServiceImpl.insert/update`). Ver `[[k-secure-coding]]` §3.1.

Se deriva del spec, no se inventa:

- Campo en alguna línea `**Input AllowProperties:**` de una acción → `cliente` para esa acción.
- `CC-` → siempre `servidor`.
- Campo que **nunca** aparece en `Input AllowProperties` y que fija el servidor (estado, auditoría, snapshots) → `servidor`.
- Campo **inmutable** (en `Crear` pero no en `Modificar`) → `cliente` en alta, excluido de la whitelist de `update`.

**Coherencia:** cada `servidor` **DEBE** estar respaldado por ≥1 `R-<Entidad>-NNN` con momento `Antes` que lo asigna, salvo los derivados de solo lectura (`CC-` `momento: lectura`), que no se persisten (documentar el cálculo en notas). Un `cliente` **NO** debe asignarse en una R-Antes-de-Crear (lo convertiría en `servidor`).

---

## 4. Cobertura total de las reglas del spec

→ §2, «Cobertura total / inversa»: toda regla `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` ubicada o descartada con justificación.

---

## 5. Mapeo de capas

- **`V-<Entidad>-NNN`** — **el servidor es siempre la fuente de verdad** (`k-validaciones`): una V solo en cliente no existe.
  - Servidor (**obligatoria**): atributo declarativo del modelo (`required`, `unique`, `min`, `max`) si lo cubre; si no, `validateInsert`/`validateUpdate`/`validateRemove` del `*ServiceImpl`. Las vistas la invocan antes de guardar/borrar vía `remote-validationSave-action`/`remote-validationDelete-action` de `DefaultModelController`.
  - Cliente (**opcional**, solo UX): duplicar en `<action-validate>`/`<action-condition>` las V de campo o entre campos del mismo registro. **MUST NOT** ser la única capa.
  - **Excepción — detalle editado en form modal (`panel-related`): capa cliente REQUIRED y lo más completa posible.** `save-modal`/`delete-modal` no llaman al servidor y el modal **MUST NOT** llevar `remote-validation*`; la validación de servidor del detalle corre al guardar el **maestro** (`ModelServiceValidationWalker`). Por eso el `Local-validate*` del modal **MUST** duplicar **todas** las V del detalle evaluables en cliente (obligatorios, formatos, comparaciones entre campos y con `__parent__`). La capa servidor sigue existiendo en el `validate*` del servicio del detalle. → `vistas.md` §1.6; `k-vistas/forms.md` §"Form modal"; `k-validaciones/validaciones.md` §3.
- **`R-<Entidad>-NNN`** — servidor, método `fireActionRule_*` del `*ServiceImpl` invocado desde `insert`/`update`/`remove`/operación custom: **Antes** de `repository.save/remove` si escribe en el mismo registro, **Después** si tiene efectos colaterales. Persistencia siempre `repository.save/remove`; **MUST NOT** `super.insert/update/remove` (`k-sistemas/servicios.md`).
- **`U-<slug-pantalla>-NNN`** — vista: `showIf`/`hideIf`/`readonlyIf`/`requiredIf` en `<field>`/`<panel>`, o `<action-attrs>`/`<action-record>` desde `onNew`/`onLoad`/`onChange`.

---

## 6. Reglas arquitectónicas obligatorias

- **Vistas (`views/*.xml` + `menus.xml`) = contrato de `vistas.md`** (§1 creación, §2 checklist, §3 verificación y detectores): un `<action-view>` por fichero y nomenclatura `{Variante}-{Entidad}.xml`, menús en el fichero único, PI `sv-*`, `buttons-panel` (nunca la toolbar nativa), `remote-validation*` y `save` → `force-back`, forms modales de detalle, **ASCII Layout**. El diseñador **MUST** aplicarlas y pasar su checklist; juez y verificador las usan como criterios.
- **MUST NOT** crear módulos Guice para `ModelService`: `ModelServiceFactory` los descubre.
- **Cableado Guice no trivial** (objeto que NO es `ModelService` y necesita `Provider`, binding explícito o dependencias de configuración/runtime): el diseño **MUST** describir su `module/<Subsistema>Module.java` según `[[k-guice]]` (forma de binding y, si procede, `Provider`).
- **MUST NOT** crear listeners JPA para lógica de negocio: va al servicio como `fireActionRule_*`.
- **Parámetros del controlador** (`k-sistemas/controladores.md`): con `ActionRequest`/`ActionResponse` **MUST** llamarse `actionRequest` y `actionResponse`.

  - ✅ CORRECTO: `public void miAccion(ActionRequest actionRequest, ActionResponse actionResponse)`
  - ❌ INCORRECTO: `public void miAccion(ActionRequest req, ActionResponse resp)` (abreviado)
  - ❌ INCORRECTO: `public void miAccion(ActionRequest request, ActionResponse response)` (sin prefijo `action`)

---

## 7. Estructura del diseño que produce el diseñador

El **índice** `design.md` tiene esta estructura:

```markdown
---
type: design
template: <valor copiado del specification.md>
---

# Diseño: <Nombre>

**Objetivo:** <Una frase>
**Capa:** system|subsystem/<nombre>
**Especificación de origen:** .sdd/drafts/{carpeta-iniciativa}/specification.md
**Skills necesarios para la implementación:** k-sistemas, k-code-quality, k-secure-coding, k-vistas (+ `k-guice` si el diseño incluye módulos Guice; + `k-scheduler` si incluye jobs programados)

## Ficheros a crear o modificar

| Fichero | Acción | Skill | Descripción |
|---------|--------|-------|-------------|
| `subsystem/foo/domains/Bar.xml` | Crear | k-sistemas (modelos.md) | Entidad Bar |
| `subsystem/foo/views/Main-Bar.xml` | Crear | k-vistas (forms.md, grids.md) | Vistas de Bar |
| `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml` | Modificar | k-vistas (menus.md) | Añadir menú del subsistema |
| ... | | | |

> **Nota para `/sdd-implementer`:** los XML de `domains/`, `views/` y `menus.xml` ya están materializados en la carpeta `design/`. **MUST NOT** modificarlos, reescribirlos ni regenerarlos: se **copian verbatim** a su ubicación final (`menus.xml` se fusiona en el `menus.xml` único del proyecto). El código Java es lo único que se implementa a partir de las firmas y comentarios del diseño.

Reglas de la columna `Acción`:

- Una fila `Crear` cuyo destino **ya exista** en el árbol real es un diseño **erróneo**: debe ser `Modificar` (y seguir §1.3).
- Para una **clase Java** con `Acción: Modificar`, el paso correspondiente declara **solo las firmas nuevas o cambiadas** (el delta) más la nota explícita "el resto de la clase se conserva". **MUST NOT** re-documentar los métodos preexistentes que no cambian.

## Pasos

### Paso N — <Título>
...

## Frontera de confianza — AllowProperties por acción
...

## Trazabilidad Origen spec → V/R/U → ubicación
...

## Tests
- **Tests unitarios** (JUnit + Mockito): descritos en `test-unit-desc.md` (lo materializa una fase posterior del pipeline).

## Reglas del spec descartadas
...

## Eliminaciones declaradas
<solo en iniciativas que modifican (§1.3): elemento preexistente eliminado + fichero + ID de spec que lo justifica; omitir la sección si no se elimina nada>

## Tests E2E supersedidos
<solo en iniciativas que modifican (§1.3): ruta de cada `.spec.ts` previo invalidado a propósito + ID de spec; omitir la sección si no hay ninguno>

## Notas y supuestos
<decisiones tomadas ante ambigüedades del spec, para que el juez y el verificador las vean>
```

### 7.1 Tareas internas del diseñador (en orden)

1. **Leer la especificación dos veces.** 1.ª: enmarcar el alcance (entidades, pantallas). 2.ª: convertir cada regla del spec a su V/R/U (§2) y clasificar cada campo `cliente`/`servidor` (§3).
2. **Escribir el `design.md`**: cabecera (Objetivo, Capa, Especificación de origen, Skills necesarios), tabla de ficheros y pasos en el orden obligatorio (§8).
3. **Escribir los ficheros reales** en `design_<n>/`:
   - **Dominios**: `domains/<Entidad>.xml` por entidad, completo y válido contra `domain-models.xsd`; resumen estructural en `design.md`.
   - **Servicios y controladores**: en `design.md`, clases con FQN y todas las firmas (modificadores, retorno, parámetros, excepciones) con comentario descriptivo del cuerpo; sin código Java (§1.1).
   - **Vistas**: `views/<Fichero>.xml` por `<action-view>`, válido contra `object-views.xsd`; resumen en `design.md`.
   - **Menús**: `menus.xml`, válido contra `object-views.xsd`.
   - **Seguridad**: en `design.md`, permisos, roles, grupos por nombre y regla de acceso en lenguaje natural.
   - **Trazabilidad**: matriz con tres bloques (`V-<Entidad>-NNN`, `R-<Entidad>-NNN`, `U-<slug>-NNN`), cada fila con `Origen spec` y **ubicación** (clase.método o fichero XML + acción), según §5; lo no mapeado, en «Reglas del spec descartadas» con justificación.
   - **Condicionales**: `rules/R-*.md` (`reglas-complejas.md`) y `test-e2e-desc.md` (`tests-e2e.md`), cuando apliquen.
4. **Aplicar el checklist (§9) y corregir**; **MUST NOT** dar el diseño por terminado con algún punto sin cumplir.

---

## 8. Reglas para los pasos

Cada paso del `design.md`:

- Título claro; qué se crea o modifica **a nivel de estructura**, no de implementación.
- **Dominios**/**vistas**/**menús**: el fichero XML correspondiente en `design_<n>/` (§1), resumido en el paso.
- **Servicios/controladores**: FQN + firma completa + comentario del cuerpo por método; sin cuerpo implementado (§1.1).
- **Seguridad**: permisos, roles, grupos y reglas en lenguaje natural.
- Lo bastante pequeño para implementarse y verificarse de forma independiente (≤ 30 minutos).
- Qué verificar al final (¿compila?, ¿qué grep confirma que está bien?).

**Orden obligatorio de los pasos:**

1. **Ficheros estáticos y recursos** (si los hay): plantillas PDF, esquemas XSD, certificados.
2. **Dominios**: `design_<n>/domains/<Entidad>.xml` por entidad.
3. **Servicios**: interfaz `<Entidad>Service` (extiende `ModelService<Entidad>`) + `<Entidad>ServiceImpl` (extiende `DefaultModelService<Entidad>`); firma + comentario por método (constructor, CRUD, `validateInsert`/`validateUpdate`/`validateRemove`, `fireActionRule_*`, negocio).
4. **Repositorios** (si hay queries propias): `db/repo/` con los finders adicionales (firma + comentario).
5. **Controladores** (si hay lógica de botones): FQN; por `@CallMethod`, firma y a qué método de servicio delega; parámetros según §6.
6. **Módulos Guice** (solo cableado DI no trivial, §6): `module/<Subsistema>Module.java`, binding y `Provider` según `[[k-guice]]`. Omitir si todo es `ModelService`.
7. **Jobs programados** (si el spec implica tarea recurrente): clase del job + entrada `MetaSchedule` (cron, descripción), según `[[k-scheduler]]`.
8. **Vistas**: un XML por `<action-view>`.
9. **Menús**: la porción a fusionar en el `menus.xml` único, en `design_<n>/menus.xml`.
10. **Seguridad**: `data-init/input/` con permisos, roles, grupos y la regla de acceso de cada uno en lenguaje natural.
11. **Datos iniciales**: qué registros se precargan (descripción, no el XML de import).
12. **Verificación final**: compilar y confirmar que arranca; comando exacto.

### 8.1 Detalle del paso de servicios (cómo documentar V y R)

El comentario de cada `validateInsert`/`validateUpdate`/`validateRemove` (V) y `fireActionRule_*` (R) lleva, **por cada regla ubicada ahí**:

1. **Identificador** (`V-<Entidad>-NNN` / `R-<Entidad>-NNN`) y su **`Origen spec`** (IDs o `—`).
2. **Lógica resumida**: qué se comprueba (V) o qué hace el sistema (R).
3. V: **contenido del mensaje de error** (valor recibido + dominio válido), **no el literal**.
4. R: **momento** (Antes/Después de `repository.save/remove`, nunca `super.*`) y **efectos colaterales**.
5. Si los valores válidos o dependencias vienen de BD, la fuente (catálogo, repositorio…).

Ejemplo:

```java
// Clase: com.educaflow.subsystem.foo.service.impl.BarServiceImpl
// Método:
public Optional<BusinessMessages> validateInsert(Bar entidad);
//   Aplica:
//     - V-Bar-001 (Origen spec: VAL-Bar-007) alias del HSM: comprueba que el alias exista en el
//       slot indicado. Mensaje debe transmitir: alias recibido + slot recibido + lista de
//       aliases disponibles (del repositorio de aliases del slot, en try/catch para que un
//       fallo de conectividad no bloquee otras validaciones).
//     - V-Bar-002 (Origen spec: RES-Bar-003) longitud del nombre: comprueba 3..50 caracteres.
//       Mensaje debe transmitir: nombre recibido + longitud actual + rango.
```

### 8.2 Detalle del paso de servicios (cómo documentar campos `servidor` — defensa anti mass-assignment)

Por cada R `Antes` que asigna un campo `servidor` (§3), el comentario del `fireActionRule_*` **MUST** documentar:

1. Que la asignación es **incondicional** (sin `if (campo == null)`); `[[k-secure-coding]]` §3.3.
2. El origen del valor (`LocalDateTime.now()`, `SecurityUtil.getUser().getCentro()`, constante del enum…).
3. Que el cliente NO puede dictar el campo aunque venga en el JSON del endpoint REST genérico.

✅ CORRECTO (comentario en `design.md`):

```java
private void fireActionRule_AsignarFechaCreacion(Bar bar);
//   Aplica R-Bar-001 (Origen spec: CC-Bar-002, campo `fechaCreacion` clasificado `servidor`):
//   asignación INCONDICIONAL `bar.setFechaCreacion(LocalDateTime.now())`.
//   MUST NOT añadir guarda `if (bar.getFechaCreacion() == null)`: permitiría que un
//   atacante por el endpoint REST genérico cuele una fecha falsificada (ver k-secure-coding §3.3).
```

❌ INCORRECTO:

```java
private void fireActionRule_AsignarFechaCreacion(Bar bar);
//   Si fechaCreacion es null, asignar LocalDateTime.now().
```

Campos inmutables tras crear (típico `fechaCreacion`, `numeroSecuencial`; en `Input AllowProperties` de `Crear` pero no de `Modificar`): el `design.md` **MUST** excluirlos de la whitelist `allowPropertiesUpdate` (`[[k-secure-coding]]` §3.2).

### 8.3 Sección "Frontera de confianza — AllowProperties por acción"

El `design.md` **MUST** llevar `## Frontera de confianza — AllowProperties por acción` siempre que declare al menos una acción del servicio invocada desde un `@CallMethod`, con una tabla por acción, partiendo de las líneas `**Input AllowProperties:**` del `entity-*.md` del spec. Sin `@CallMethod`, la sección se omite.

> Las reglas de validez (qué forma elegir, qué campos pueden estar) viven en `[[k-secure-coding]]` §3; aquí solo el **formato**.

**Formato de cada tabla**:

```markdown
### `BarServiceImpl.<accion>` (invocado desde `BarController.<callMethod>`)

Entidad: `Bar`. **Forma elegida**: `createAllowProperties` | `createAllowAllProperties` | `createDenyAllProperties`.
**Origen spec:** `Input AllowProperties` de la acción `<Acción>` de `entity-Bar.md`.

| Campo            | Origen   | En whitelist | Justificación / Ubicación de la asignación              |
|------------------|----------|--------------|---------------------------------------------------------|
| `nombre`         | cliente  | sí           | Input directo del usuario (en `Input AllowProperties`). |
| `fechaCreacion`  | servidor | **NO**       | Asignada en `BarServiceImpl.insert` → `fireActionRule_…`; en `update` no se toca (excluida de la whitelist). |
| `estado`         | servidor | **NO**       | Recalculada en `BarServiceImpl.update` → `fireActionRule_…`. |
```

Alta programática vía DTO (`record`): sub-apartado `### DTO de alta programática` con los campos del record y justificación de cualquier `servidor`.

Es el contrato de seguridad: el verificador lo comprueba con `[[k-secure-coding]]` §3, `/sdd-implementer` genera de él el `allowPropertiesXxx` real y los code-reviews lo consultan ante cualquier campo nuevo.

---

## 9. Checklist del diseño

El diseñador revisa y corrige contra esta lista antes de terminar; con algún punto sin cumplir **MUST NOT** dar el diseño por terminado. El verificador la vuelve a aplicar (`validacion.md`).

- [ ] ¿Cada paso tiene toda la información para que un implementador entienda qué hay que crear sin leer el resto del diseño?
- [ ] ¿Los nombres de clases, métodos, ficheros y acciones son coherentes entre todos los pasos?
- [ ] ¿Ningún paso contiene placeholders del tipo "TBD", "similar a", "según convenga"? (si los hay, sustituir por contenido concreto)
- [ ] ¿El paso de verificación final incluye el comando exacto de compilación?
- [ ] ¿Existe un fichero `design_<n>/domains/<Entidad>.xml` por entidad, con XML completo y válido contra `domain-models.xsd`?
- [ ] ¿El paso de servicios contiene SOLO firmas de método con comentarios descriptivos del cuerpo, y NO cuerpos implementados? Si hay código Java real (lógica, `if`, `for`, `messages.add(...)` con literales), eliminarlo y dejarlo como comentario.
- [ ] ¿Existe un fichero `design_<n>/views/<Fichero>.xml` por `<action-view>`, con XML completo y válido contra `object-views.xsd`, y su resumen estructural en el `design.md`?
- [ ] ¿Existe `design_<n>/menus.xml`, válido contra `object-views.xsd`?
- [ ] ¿Cada fichero de `views/*.xml` y `menus.xml` cumple el contrato de vistas de `vistas.md` §1 y pasa su **checklist de vistas** (`vistas.md` §2) — un `<action-view>` por fichero, menús en el fichero único, PI `sv-*`, `buttons-panel`, validación remota global y `save` → `force-back`, forms modales, ASCII Layout coherente con el `design.md`?
- [ ] ¿Los parámetros de los métodos del controlador se llaman `actionRequest` y `actionResponse`?
- [ ] ¿Cada V/R/U tiene su columna **`Origen spec`** con los IDs `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` que la originaron (que existen realmente en el spec), o `—` si la añadió el diseño?
- [ ] ¿Cada campo de cada dominio está clasificado `cliente` o `servidor` de forma coherente con las líneas `Input AllowProperties` y los `CC-` del spec? ¿Cada `servidor` está respaldado por una R-Antes (salvo derivados de solo lectura) y ningún `cliente` aparece asignado por una R-Antes-de-Crear?
- [ ] ¿Cada `CC-` del spec está reflejado como campo `servidor` + R-Antes (escritura) o campo derivado de solo lectura (lectura)?
- [ ] ¿Cada método en el paso de servicios tiene un comentario que indica qué reglas `V-`/`R-` aplica (con su `Origen spec`), qué lógica ejecuta y qué transmiten los mensajes de error?
- [ ] ¿Cada acción de vista declarada tiene un comentario de su propósito y los campos/condiciones que intervienen?
- [ ] ¿Las reglas están mapeadas a la capa correcta según §5?
- [ ] ¿El diseño tiene la sección `## Frontera de confianza — AllowProperties por acción` con una tabla por cada acción del servicio invocada desde un `@CallMethod`, en el formato de §8.3, y pasando las reglas de `[[k-secure-coding]]` §3?
- [ ] ¿Cada R-<Entidad>-NNN con momento `Antes` que asigna un campo `servidor` documenta asignación **incondicional** (sin `if (campo == null)`) y referencia `[[k-secure-coding]]` §3.3?
- [ ] ¿Ningún cuerpo de método del diseño contiene el anti-patrón `if (campo == null) setCampo(...)` para campos `servidor`?
- [ ] ¿TODAS las reglas `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` del spec están mapeadas a una V/R/U ubicada (o a un campo del modelo, para `CC-` de lectura), **o** listadas en "Reglas del spec descartadas" con justificación?
- [ ] ¿La matriz de trazabilidad tiene una entrada por cada V/R/U y cada entrada apunta a una clase + método o fichero XML + nombre de acción/atributo y declara su `Origen spec`?
- [ ] ¿Ningún paso crea un módulo Guice para un `ModelService`? (si lo crea, eliminarlo — §6)
- [ ] ¿Ningún paso crea un listener JPA para lógica de negocio? (si lo crea, moverlo al servicio como `fireActionRule_*`)
- [ ] ¿Cada paso es lo suficientemente pequeño para implementarse y verificarse en ≤ 30 minutos?
- [ ] ¿Los pasos respetan el orden obligatorio de §8?
- [ ] ¿El `design.md` lleva frontmatter `type: design` con la clave `template:` copiada **verbatim** del `specification.md` (incluido el valor `external`), tal como exige §10?
- [ ] ¿El diseño referencia el `specification.md` en la cabecera?
- [ ] ¿El `design.md` tiene la sección `## Tests` que referencia `test-unit-desc.md` (tests unitarios)?
- [ ] ¿El diseño respeta todas las guías de `design-guidelines.md` (si existe)? Si alguna no se ha podido respetar por incompatibilidad con el spec, ¿está documentada en "Notas y supuestos"?
- [ ] (Solo si la iniciativa modifica un sistema existente, §1.3) ¿Cada XML de una fila `Modificar` parte del fichero real como base y conserva todo lo no cubierto por el delta o por "Eliminaciones declaradas"?
- [ ] ¿Ninguna fila `Crear` colisiona con un fichero ya existente en el árbol real? (si colisiona, cambiarla a `Modificar` y aplicar §1.3)
- [ ] (Solo si la iniciativa modifica) ¿El diseño minimiza la superficie de cambio sobre el sistema existente — amplía piezas existentes en vez de crear paralelas (§1.3, mínima intrusión)?

---

## 10. El `design.md`: estructura y secciones obligatorias

Frontmatter del `design.md`:

```
---
type: design
template: <valor copiado del specification.md>
---

{contenido del diseño, con resumen estructural por cada XML — no el XML inline}
```

- `template:` se **copia verbatim** del frontmatter del `specification.md` de la iniciativa, incluido el valor `external`. **MUST NOT** escribirse de memoria el nombre de esta carpeta de plantillas: con un `--template-dir` externo sería un dato falso y `/sdd-implementer` lo heredaría.
- Secciones y contenido: los de la estructura de §7 (resumen estructural por XML en vez del XML inline, matriz de trazabilidad, «Frontera de confianza» de §8.3, «Tests» referenciando `test-unit-desc.md`, «Notas y supuestos» y, si aplican, las secciones opcionales de §1.3 y «Reglas del spec descartadas»).
