# Contrato del diseño de un sistema

Qué produce el diseño de un sistema y cómo.
Vistas, partes condicionales y verificación viven aparte: `vistas.md`, `reglas-complejas.md`, `tests-e2e.md`, `validacion.md`.

> **REQUIRED — coherencia con los skills técnicos.** §2, §3 y §5 **resumen** reglas cuya fuente de verdad son `k-validaciones`, `k-sistemas` y `k-secure-coding` (solo el diseñador carga esos skills; juez, verificador y corrector solo ven este contrato). Si cambia algo aquí o allí, **MUST** sincronizarse.

---

## 1. Qué produce el diseño (estructura de salida)

El diseñador escribe en `design_<n>/` un diseño completo y autosuficiente:

- `design.md` — índice con frontmatter `type: design` + `template:` copiada de la spec (§10); **no** duplica el XML.
- `domains/<Entidad>.xml` — uno por entidad, válido contra `domain-models.xsd` (`validacion.md`).
- `views/<Fichero>.xml` — uno por `<action-view>` (`vistas.md` §1.1), válido contra `object-views.xsd`.
- `menus.xml` — los `<menuitem>` a añadir al fichero único del proyecto, válido contra `object-views.xsd`.
- `test-e2e-desc.md` (`tests-e2e.md`), si el spec tiene escenarios.
- `rules/R-<Entidad>-NNN.md` — solo reglas de negocio complejas (`reglas-complejas.md`).

Al ganar el torneo, `design_<n>/` se renombra a `design/`.
Los XML de `domains/`, `views/` y `menus.xml` están **completos y materializados**: `/sdd-implementer` los **copia verbatim** a `src/main/...` (los `<menuitem>` se fusionan en el fichero único) y **MUST NOT** modificarlos, reescribirlos ni regenerarlos.
El diseño no inventa nada que no se vaya a usar tal cual.

### 1.1 Diseño vs implementación: qué SÍ va y qué NO va

El diseño describe **la estructura** (ficheros, clases, firmas, vistas, acciones, dónde va cada regla) y materializa como XML real lo declarativo.
**No contiene código Java de implementación**: lo escribe `/sdd-implementer`.

| Va en… | Contenido |
|--------|-----------|
| `design.md` | Lista de ficheros a crear/modificar en el proyecto real; FQN de cada clase y firma completa de cada método con comentario descriptivo del cuerpo (qué reglas aplica, qué llamadas hace, qué efectos colaterales); resumen estructural de cada XML generado; matriz de trazabilidad `Origen spec` → V/R/U → ubicación. |
| `domains/*.xml` | XML completo de cada entidad (campos, tipos, relaciones, enumerados, finders). Es declarativo y va al 100%. |
| `views/*.xml` | XML completo de `<grid>`, `<form>`, `<cards>`, `<action-method>`, `<action-attrs>`, `<action-validate>`, `<action-condition>`, `<action-record>`, `<action-group>`, `<action-view>` — con todos sus campos, panels, condiciones y mensajes literales. |
| `menus.xml` | XML completo de los `<menuitem>` a añadir al `menus.xml` único del proyecto. |
| `test-e2e-desc.md` | Tests E2E `T-NNN` en lenguaje de negocio Given/When/Then (sin código ni selectores). |

**MUST NOT** en ninguna parte del diseño:

- Cuerpos de método Java implementados (`for`/`if` reales, `messages.add(...)` con literales): solo firmas + comentario descriptivo.
- Mensajes de error literales para validaciones Java: se describe qué transmite (valor recibido, dominio válido).
  Los literales de `<action-validate>` XML sí van; los que cita `test-e2e-desc.md` se toman del spec/vista.
- Inventar elementos ausentes del spec (pantalla, campo, regla).
  **Excepción**: lo preexistente del fichero real base de una fila `Modificar` (§1.3) no es invención; conservarlo es obligatorio.
- Usar como referencia el código de `expedientes`/`tramites` ni JPQL real.

### 1.2 XML real vs descripción markdown

- XML: ficheros reales en `design_<n>/`; en `design.md` solo un **resumen estructural** corto por fichero (vistas, acciones, propósito).
- Java: sin ficheros `.java`; solo firmas y comentarios en `design.md` (§1.1).

### 1.3 Ficheros existentes — Acción `Modificar`

Aplica cuando la spec modifica un sistema existente (línea `**Modifica:**` bajo `# Objetivo`, o `entity-*.md`/`screen-*.md` marcado como existente).
Esos ficheros van en la tabla con `Acción: Modificar` y:

- **XML existente**: el diseñador **MUST** leer el fichero real de `src/main/...` como **base** y producir en `design_<n>/` el **fichero completo resultante** (base + delta), no una porción: `/sdd-implementer` lo sobrescribe verbatim.
- **Conservación por defecto**: **MUST NOT** eliminar ni alterar elementos preexistentes (campos, enums, finders, paneles, botones, acciones) que el delta no mencione, salvo los listados en `## Eliminaciones declaradas`.
- **`## Eliminaciones declaradas`** (sección opcional de `design.md`): por elemento eliminado, ruta del fichero, nombre e ID de spec que lo justifica; ausente = nada se elimina.
- **Resumen estructural** de un XML modificado: **MUST** separar «preexistente (se conserva)» de «nuevo/cambiado (delta)», sin detallar campo a campo lo preexistente.
- **Mínima intrusión**: **MUST** preferir ampliar clases/vistas/servicios existentes a crear piezas paralelas; a igual cobertura gana la **menor superficie de cambio** (criterio del juez y del enriquecedor).
- **`## Tests E2E supersedidos`** (sección opcional): rutas `src/test/e2e/**/t-NNN-*.spec.ts` de iniciativas anteriores cuyo comportamiento el delta cambia **a propósito**, cada una con el ID de spec; ausente = ninguno.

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

Cada campo se clasifica por el **origen del valor** (`[[k-secure-coding]]` §3.1):
- `cliente`: lo aporta el usuario; validable con V; permitido en `AllowProperties`.
- `servidor`: lo dicta el servidor (timestamps, estados iniciales, contadores, snapshots, calculados); asignado **incondicionalmente** en `*ServiceImpl.insert/update`.

Se deriva del spec, no se inventa:

- Campo en alguna línea `**Input AllowProperties:**` de una acción → `cliente` para esa acción.
- `CC-` → siempre `servidor`.
- Campo que **nunca** aparece en `Input AllowProperties` y que fija el servidor (estado, auditoría, snapshots) → `servidor`.
- Campo **inmutable** (en `Crear` pero no en `Modificar`; típico `fechaCreacion`, `numeroSecuencial`) → `cliente` en alta; el `design.md` **MUST** excluirlo de la whitelist `allowPropertiesUpdate` (`[[k-secure-coding]]` §3.2).

**Coherencia:**
- Cada `servidor` **MUST** estar respaldado por ≥1 `R-<Entidad>-NNN` `Antes` que lo asigna, salvo los derivados de solo lectura (`CC-` `momento: lectura`), que no se persisten (documentar el cálculo en notas).
- Un `cliente` **MUST NOT** asignarse en una R-Antes-de-Crear (lo convertiría en `servidor`).

---

## 4. Cobertura total de las reglas del spec

→ §2, «Cobertura total / inversa»: toda regla `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` ubicada o descartada con justificación.

---

## 5. Mapeo de capas

- **`V-<Entidad>-NNN`** — **el servidor es siempre la fuente de verdad** (`k-validaciones`): una V solo en cliente no existe.
  - Servidor (**obligatoria**): atributo declarativo del modelo (`required`, `unique`, `min`, `max`) si lo cubre; si no, `validateInsert`/`validateUpdate`/`validateRemove` del `*ServiceImpl`. Las vistas la invocan antes de guardar/borrar vía `remote-validationSave-action`/`remote-validationDelete-action` de `DefaultModelController`.
  - Cliente (**opcional**, solo UX): duplicar en `<action-validate>`/`<action-condition>` las V de campo o entre campos del mismo registro. **MUST NOT** ser la única capa.
  - **Excepción — detalle editado en form modal (`panel-related`): capa cliente REQUIRED y lo más completa posible**, porque `save-modal`/`delete-modal` no llaman al servidor.
    - El modal **MUST NOT** llevar `remote-validation*`.
    - Su `Local-validate*` **MUST** duplicar **todas** las V del detalle evaluables en cliente (obligatorios, formatos, comparaciones entre campos y con `__parent__`).
    - La capa servidor sigue en el `validate*` del servicio del detalle (corre al guardar el **maestro**).
    - → `vistas.md` §1.6; `k-vistas/forms.md` §"Form modal"; `k-validaciones/validaciones.md` §3.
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

→ `plantillas/design-md.md` (cárgalo cuando escribas `design.md` o, como corrector o verificador, revises su estructura): plantilla literal del índice y reglas de la columna Acción.

### 7.1 Tareas internas del diseñador (en orden)

1. **Leer la especificación dos veces**: la 1.ª enmarca el alcance (entidades, pantallas); la 2.ª convierte cada regla a su V/R/U (§2) y clasifica cada campo `cliente`/`servidor` (§3).
2. **Escribir el `design.md`**: cabecera (Objetivo, Capa, Especificación de origen, Skills necesarios), tabla de ficheros y pasos en el orden de §8.
3. **Escribir los ficheros reales** de §1, con su resumen estructural en `design.md`, y en `design.md`:
   - Servicios y controladores: clases con FQN y todas las firmas (modificadores, retorno, parámetros, excepciones) con comentario descriptivo del cuerpo (§1.1).
   - Seguridad: permisos, roles, grupos por nombre y regla de acceso en lenguaje natural.
   - Trazabilidad: matriz con tres bloques (`V-<Entidad>-NNN`, `R-<Entidad>-NNN`, `U-<slug>-NNN`), cada fila con `Origen spec` y **ubicación** (clase.método o fichero XML + acción) según §5; lo no mapeado, en «Reglas del spec descartadas» con justificación.
4. **Aplicar el checklist (`checklist-diseno.md`) y corregir**; **MUST NOT** dar el diseño por terminado con algún punto sin cumplir.

---

## 8. Reglas para los pasos

Cada paso del `design.md`:

- Título claro; qué se crea o modifica **a nivel de estructura** (XML en `design_<n>/` resumido en el paso; Java según §1.1; seguridad en lenguaje natural).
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
3. V: **contenido del mensaje de error** (valor recibido + dominio válido), no el literal (§1.1).
4. R: **momento** (Antes/Después, §5) y **efectos colaterales**.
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

Campos inmutables tras crear → §3.

### 8.3 Sección "Frontera de confianza — AllowProperties por acción"

El `design.md` **MUST** llevar `## Frontera de confianza — AllowProperties por acción` siempre que declare al menos una acción del servicio invocada desde un `@CallMethod`: una tabla por acción, partiendo de las líneas `**Input AllowProperties:**` del `entity-*.md` del spec.
Sin `@CallMethod`, la sección se omite.
Las reglas de validez (qué forma elegir, qué campos pueden estar) viven en `[[k-secure-coding]]` §3; aquí solo el **formato**.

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

---

## 9. Checklist del diseño

→ `checklist-diseno.md` (cárgalo cuando, como diseñador, termines el diseño o, como verificador, lo reapliques).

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

- `template:` se **copia verbatim** del frontmatter del `specification.md` de la iniciativa, incluido el valor `external`; **MUST NOT** escribirse de memoria el nombre de esta carpeta de plantillas (con un `--template-dir` externo sería falso).
- Secciones y contenido: los de la estructura de §7 (resumen estructural por XML en vez del XML inline, matriz de trazabilidad, «Frontera de confianza» de §8.3, «Tests» referenciando `test-unit-desc.md`, «Notas y supuestos» y, si aplican, las secciones opcionales de §1.3 y «Reglas del spec descartadas»).
