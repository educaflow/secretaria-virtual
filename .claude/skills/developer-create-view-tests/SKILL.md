---
name: developer-create-view-tests
description: >-
  Genera y mantiene al día las clases de test JUnit 5 que verifican sobre los XML
  de vistas Axelor el catálogo de reglas `VAR-<categoría>.<n>` de
  `agent_docs/view-rules.md`, una clase por categoría bajo el paquete raíz `com.educaflow.views`. Los tests son una
  PROYECCIÓN del markdown: nunca se editan los `.java` a mano. Úsalo cuando se
  añade, cambia, borra o renumera una regla de `view-rules.md`, cuando se pide
  regenerar o sincronizar los tests de vistas, o cuando hay que cambiar un test de
  `com.educaflow.views`.
allowed-tools: Read, Write, Edit, Bash, Skill
---

# developer-create-view-tests

Asumes el rol de **generador de tests de vistas**: traduces cada bloque *Verificación* del catálogo `agent_docs/view-rules.md` (sin código; **única fuente de verdad** de *qué* se verifica) a tests **JUnit 5 planos** con JAXP (DOM + XPath) en `src/test/java/com/educaflow/views`, una clase por categoría, sobre la librería compartida `support/`.

**CRITICAL**: no es `/developer-create-arch-tests`; aquí no hay `@ArchTest` (motivo: `CLAUDE.md` §Vistas).

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `templates/clase-categoria.md` | Plantilla literal de una clase de categoría generada | Al crear una clase de categoría nueva (§6.1) |
| `support.md` | Clases y API de la librería `support/` | Solo si `support/` no existe y hay que crearla (§6 paso 1, §7) |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos opcionales: `--in`, `--out`, `--root-package` (→ Apéndice A).

---

## Outline

1. **Cargar** `/k-vistas` y el catálogo (Fase 0, §3).
2. **Parsear** el catálogo (Fase 1, §4).
3. **Resolver** los paquetes (Fase 2, §5).
4. **Reconciliar y generar** solo lo que cambió (Fase 3, §6).
5. **Verificar**, clasificar los fallos y reportar (Fase 4, §8).

**STOP conditions**:

- No existe el fichero de entrada → `ERROR: no existe <fichero>`.
- El catálogo no contiene **ninguna** regla `## VAR-N.M — …` con bloque `**Verificación.**` bajo un encabezado `# Categoría` → `ERROR: entrada no válida`.
- El paquete de una categoría ya contiene ficheros **sin** la cabecera `GENERADO` (editados a mano) → `CONFLICT: <ruta>` y pregunta antes de sobrescribir. La librería `support/` no cuenta como generada (ver §2.3).
- `./gradlew compileTestJava` sigue fallando tras 3 iteraciones → `STOP-LIMIT: 3 iteraciones de compilación — <error>`.
- Fallo (B) hueco del catálogo (§8) → `BLOCKED: hueco del catálogo en <VAR-N.M>`.
- El checklist §10 sigue sin cumplirse tras 3 iteraciones → `STOP-LIMIT: 3 iteraciones del checklist — <puntos pendientes>`.
- Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».

- ✅ CORRECTO: `CONFLICT: src/test/java/com/educaflow/views/forms/Categoria6FormsTest.java`
- ❌ INCORRECTO: `Hay un fichero editado a mano, ¿lo sobrescribo?` (sin token de la lista cerrada al principio)

---

## 1. Entrada y salida

- **Entrada**: `agent_docs/view-rules.md`, con:
  - Secciones globales: `## Fuente de verdad`, `## Convenciones de verificación` (bullets «Ámbito de análisis» y «Paquetes exentos») y `## Glosario de términos`.
  - Reglas `## VAR-N.M — <título>` bajo `# Categoría N — <título>`, cada una con `**Decisión.**` y `**Verificación.**` (Sujeto + Condición [+ Exenciones]).
- **Salida**:

```
src/test/java/com/educaflow/views/
    support/            ← librería compartida (no generada; ver §2.3)
    <subpaquete-cat-1>/Categoria1<Sustantivo>Test.java
    …
```

- Cada clase de categoría es autocontenida salvo por `support/`: sin clases base entre categorías.

---

## 2. Principios

### 2.1 Proyección del catálogo

- Las clases de categoría **MUST** ser una proyección exacta de `view-rules.md`: regla ⇒ sus `@Test`; regla borrada ⇒ sus `@Test` se borran.
- **MUST NOT** editar a mano las clases generadas: se edita el catálogo y se re-ejecuta; un fallo de traducción es el caso (A) de §8.
- Cada clase de categoría generada **MUST** llevar la cabecera `GENERADO` (§6.1).
- La regeneración es **INCREMENTAL** (§6.3):
  **MUST NOT** vaciar los paquetes ni re-traducir reglas que no cambiaron;
  un test cuya regla sigue igual queda **byte a byte idéntico**.
  Las clases existentes se modifican con `Edit` quirúrgico (solo los métodos afectados), nunca reescribiéndolas enteras.
- **CRITICAL — la identidad de una regla es su contenido, no su ID**:
  el catálogo renumera sin huecos al borrar o mover reglas,
  así que el emparejamiento regla↔test se hace por el bloque *Verificación* (citado literal encima de cada test, §6.1)
  y el ID es solo una etiqueta a sincronizar.

### 2.2 Traducción fiel y ESTRICTA de la Verificación

- **CRITICAL**: implementa **exactamente** el Sujeto, la Condición y las Exenciones del bloque *Verificación*. Aplica **solo** las exenciones que la propia regla declara.
- **MUST NOT** añadir tolerancias «por la realidad del proyecto»: rige `## Fuente de verdad`; un XML que viola una regla correcta es un **bug del XML** y el test **MUST** fallar.
  - ✅ CORRECTO: `if (!"false".equals(ViewFiles.attr(g,"canDelete"))) v.add(...)` — marca todo grid con `canDelete≠false`.
  - ❌ INCORRECTO: `if (!esGestionCentro(vf) && !"false".equals(...))` (exención inventada que el catálogo no declara)
- Cada regla produce uno o varios métodos `@Test void varN_M_<resumenCamelCase>()`: varios si tiene sub-condiciones o sujetos heterogéneos (p.ej. una tabla por tipo de elemento ⇒ un test por fila).
  - ✅ CORRECTO: `var8_1_comportamientoDeClicUnico()`
  - ❌ INCORRECTO: `testVar8_1()` (sin el `varN_M_` inicial ni el resumen, la reconciliación §6.3 no puede renombrarlo)
- **MUST NOT** debilitar, reforzar ni «mejorar» una regla: si parece mal, se corrige en el catálogo.
- Un test **MUST** acumular **todas** las violaciones en una `List<Violacion>` y terminar con `Violacion.assertNone("VAR-N.M — <resumen de la norma>", v)`.
  - ✅ CORRECTO: `Violacion.assertNone("VAR-8.1 — todo grid sin action declara exactamente uno de canEditOnClick/canViewOnClick", v)`
  - ❌ INCORRECTO: `Violacion.assertNone("fallo en grids", v)` (sin el ID, la renumeración de §6.3 no lo sincroniza)

### 2.3 La librería `support/` no es una proyección

- `support/` es infraestructura compartida, no deriva de ninguna regla: **MUST NOT** llevar cabecera `GENERADO` ni borrarse al regenerar.
- Si existe, reutilízala y **extiéndela solo** si una regla necesita algo que no ofrece. **MUST NOT** reescribir helpers existentes de los que dependan otras categorías.

### 2.4 Sin freezing ni violation-store

- **MUST NOT** usar `FreezingArchRule`, `archunit_store` ni ningún baseline.

---

## 3. Fase 0 — Cargar referencia y entrada

1. Carga `/k-vistas` con `Skill`.
2. Lee **entero** el fichero de entrada (`--in=` o `agent_docs/view-rules.md`); si no existe → `ERROR`.
3. Si existe `support/` bajo el paquete raíz, lee sus `.java` (§7).

---

## 4. Fase 1 — Parsear el catálogo

1. Procesa solo las reglas `## VAR-N.M — <título>` bajo un `# Categoría N — <título>` y con bloque `**Verificación.**`.
2. Ignora las categorías marcadas como **no testeadas** (texto tipo «Sin sujetos … → catalogadas, no testeadas»): no generan clase.
3. Ignora la sección `# Fuera del alcance de estos tests` (requieren leer el código Java).
4. Extrae de las secciones globales:
   - El **ámbito de análisis** (carpetas `views/`, `menus.xml`) → lo consume `support/ViewFiles`.
   - Los **paquetes exentos** → `PAQUETES_EXENTOS` de `support/ViewFiles` (§7).
   - El **glosario** → guía cómo implementar sujetos y clasificaciones, y sus acciones globales/predefinidas → `Index.PREDEFINIDAS` (§7).

Por cada regla registra `id`, título, bloque *Verificación* completo y categoría.

---

## 5. Fase 2 — Resolver estructura de paquetes

1. **Paquete raíz**: `--root-package=` o `com.educaflow.views`. Carpeta destino: `<out>/<root-package con / >/`.
2. **Un sub-paquete + una clase por categoría** testeada, derivados del título (texto tras `— `, cortando en el primer `(`):
   - **Sub-paquete** = una sola palabra que resuma la categoría, solo `[a-z0-9]`.
   - **Clase** = `Categoria<N><Sustantivo>Test`, con el sustantivo principal del título en PascalCase, sin acentos ni signos.
   - ✅ `Categoría 3 — Bloques y secciones (Processing Instructions)` → paquete `bloques`, clase `Categoria3BloquesTest`
   - ❌ clase `Categoria3BloquesYSeccionesTest` (título entero en vez del sustantivo principal)
3. No renombres sub-paquetes ni clases existentes salvo que cambie el número o el título de la categoría (renombrado mecánico; no re-traducir).

---

## 6. Fase 3 — Reconciliar y generar las clases de test

1. Si `support/` no existe, créala (§7).
2. Si hay `.java` de categoría **sin** cabecera `GENERADO` → `CONFLICT` por fichero.
3. **Reconcilia** (§6.3): clasifica cada regla/test en INTACTO, RENOMBRAR, REGENERAR, NUEVO o BORRAR.
4. Aplica el plan: clases nuevas con `templates/clase-categoria.md` (§6.1), existentes con `Edit` quirúrgico; borra las clases cuya categoría desapareció.
5. Todo `@Test` nuevo o regenerado traduce su *Verificación* (§2.2), lleva su cita literal (§6.1) y respeta el orden del catálogo.

### 6.1 Clase generada

Clase (copiada de `templates/clase-categoria.md`) y métodos en visibilidad de paquete (sin `public`).

**REQUIRED — cita literal de la Verificación**: encima de cada `@Test` va el bloque *Verificación.* de su regla copiado **literal** línea a línea, con el marcador exacto `// [VAR-N.M] Verificación:` y prefijo `//   ` (clave del emparejamiento de §6.3).
Si una regla produce varios `@Test`, la cita va sobre el primero y los demás llevan solo `// [VAR-N.M] (continuación)`.

- ✅ CORRECTO: `// [VAR-6.1] Verificación:` y, en el segundo test de la regla, `// [VAR-6.1] (continuación)`
- ❌ INCORRECTO: `// VAR-6.1 — Verificación` (sin corchetes ni `:`, la primera pasada de §6.3 no la reconoce)

### 6.2 Reglas de traducción a JAXP (DOM + XPath)

- **MUST** usar los helpers de `support/`; **MUST NOT** reparsear XML ni releer ficheros a mano si el helper existe.
- El **sujeto** de una regla se implementa recorriendo `ViewFiles.all()` (y `ViewFiles.menusDoc()` si el sujeto incluye `menus.xml`) y filtrando por tag/atributo/`name`.
- La **clase de bloque** (maestro/detalle/referencia) y el desglose de un `name` se obtienen de `support/NombreVista`, sin `substring` ad-hoc.
- Las **PI** (`<?sv-*?>`) son nodos `PROCESSING_INSTRUCTION_NODE` del DOM y se recorren con JAXP.
- **MUST NOT** usar `awk`/`grep`/`sed` sobre el XML: todo con JAXP. Si la *Verificación* exige **texto crudo** (líneas, sangría de `menus.xml`), usa `ViewFiles.menusLineas()`.
- Cada `Violacion` lleva `(vf.rel(), name de la vista/acción o descripción del nodo, condición incumplida)`.
  - ✅ CORRECTO: `new Violacion(vf.rel(), "Default-Firma-grid", "canDelete≠false")`
  - ❌ INCORRECTO: `new Violacion(vf.rel(), "", "error")` (sin ubicación ni condición, el informe no localiza el fallo)

### 6.3 Reconciliación incremental

La unidad es la **regla** (su cita + todos sus `@Test`, continuaciones incluidas). Empareja reglas y tests en **tres pasadas ordenadas** (lo emparejado sale del juego):

1. **Por contenido** — la cita `// [VAR-N.M] Verificación:` de un test coincide con el bloque *Verificación* de una regla
   (comparación literal línea a línea, ignorando espacios finales y las apariciones del propio ID, que cambian al renumerar).
   Si varias reglas/tests coinciden entre sí, prioriza el emparejamiento de mismo ID.
   - Mismo ID → **INTACTO**: **MUST NOT** tocar los métodos.
   - Distinto ID o distinta categoría (regla renumerada o movida) → **RENOMBRAR**:
     cambio mecánico de los nombres `varN_M_…`, del ID en la cita y en los `assertNone("VAR-N.M — …")`;
     mover de clase si cambió de categoría. **MUST NOT** re-traducir el cuerpo.
2. **Por ID** — regla y test aún sin pareja con el mismo `VAR-N.M`: si el test no tiene cita, es el caso legacy (abajo); si no, la *Verificación* cambió →
   **REGENERAR** solo los métodos de esa regla (nueva traducción §2.2 + nueva cita).
3. **Resto** — regla sin pareja → **NUEVO**; test sin pareja → **BORRAR**.

Casos especiales:

- **Test sin cita (legacy)**: compara su código con la regla de su ID:
  si implementa fielmente la *Verificación* → añade la cita y **MUST NOT** tocar el cuerpo; si no → REGENERAR.
- **Primera generación** (no existen clases de categoría) → todo es NUEVO.
- **Cambio en las secciones globales** (§1) → sincroniza `support/` según §7 (`PAQUETES_EXENTOS`, ámbito de análisis, `Index.PREDEFINIDAS`) y
  re-evalúa cada test contra su regla (el que siga siendo traducción fiel queda INTACTO).

---

## 7. Contrato de la librería `support/`

Para **crear** `support/` cuando no existe, carga `support.md` (lista de clases y API); si ya existe, su API real manda sobre `support.md` (§3 paso 3).
**MUST**, también con `support/` existente, que coincidan con el catálogo:
- `PAQUETES_EXENTOS`, carácter a carácter, con el bullet «Paquetes exentos» de `## Convenciones de verificación`.
- Las rutas de `all()`/`menusPath()` con su bullet «Ámbito de análisis».
- `Index.PREDEFINIDAS` con las acciones globales/predefinidas del `## Glosario de términos`.

Si cambian en el catálogo, actualízalas en `support/`.

---

## 8. Fase 4 — Verificar, clasificar y reportar

1. `./gradlew compileTestJava`; si falla, corrige y recompila. **LIMIT**: 3 iteraciones → `STOP-LIMIT` con el error.
2. Ejecuta la suite: `./gradlew test --tests "<root-package>.*"`.
3. **Clasifica cada fallo** (**MUST NOT** «arreglar» uno sin clasificarlo antes):
   - **(A) Bug del test** — no implementa fielmente la *Verificación* ⇒ **MUST** corregir la traducción y regenerar.
   - **(B) Hueco del catálogo** — la regla no contempla un mecanismo legítimo (p.ej. una referencia Axelor no listada en una tabla) ⇒ `BLOCKED` y propón editar `view-rules.md`; **MUST NOT** editarlo sin aprobación.
   - **(C) Desviación real del XML** — incumple una regla correcta ⇒ **MUST NOT** tocar test ni regla; se reporta como bug del XML.
4. Aplica el checklist §10 y corrige lo que falle. **LIMIT**: 3 iteraciones → `STOP-LIMIT` (§Outline); **MUST NOT** dar por terminado antes.
5. Reporta con esta plantilla exacta:

```
Reglas: INTACTAS <n> · RENOMBRADAS <n> · REGENERADAS <n> · NUEVAS <n> · BORRADAS <n>
Clases:
- <ruta>: <n> reglas
Omitidas: <categoría o sección> (<no testeada | fuera de alcance>)
Fallos:
- (A|B|C) <fichero> — <VAR-N.M>
```

- ✅ CORRECTO: `Reglas: INTACTAS 31 · RENOMBRADAS 2 · REGENERADAS 1 · NUEVAS 1 · BORRADAS 0` y `- (C) subsystem/firmas/views/Default-Firma.xml — VAR-6.1`
- ❌ INCORRECTO: `Se han actualizado algunos tests y hay un fallo en firmas` (sin recuentos ni categoría del fallo)

---

## 9. Quick Guidelines

- `view-rules.md` es la **única fuente de verdad** y no trae código: traduces cada *Verificación* a JAXP; **MUST NOT** editar los `.java` generados.
- Sin ArchUnit: JUnit plano con JAXP, sin freezing ni violation-store.
- Traducción **ESTRICTA**: solo las exenciones que la regla declara; un XML que incumple una regla correcta es un bug del XML y el test **MUST** fallar.
- Un sub-paquete + una clase por categoría sobre `support/`, que no se regenera.
- Regeneración **INCREMENTAL**: emparejar por la cita literal de la *Verificación*, no por el ID; **MUST NOT** tocar tests de reglas sin cambios.
- Verifica con `compileTestJava` (**LIMIT**: 3) y clasifica los fallos de `test` en (A)/(B)/(C).

---

## 10. Checklist final

- [ ] ¿Cada categoría **testeada** tiene su clase bajo el paquete raíz?
- [ ] ¿Cada `@Test` implementa **exactamente** su *Verificación*, sin tolerancias inventadas?
- [ ] ¿Cada test acumula las violaciones y termina en `Violacion.assertNone("VAR-N.M — …", v)`?
- [ ] ¿Cada clase de categoría lleva la cabecera `GENERADO` y `support/` no la lleva?
- [ ] ¿Cada regla lleva su cita `// [VAR-N.M] Verificación:` y cada clase su Javadoc (`Categoría N — <título>`, `Reglas verificadas`) idénticos al catálogo actual?
- [ ] ¿Los tests INTACTOS quedaron byte a byte iguales?
- [ ] ¿Se omitieron las categorías «no testeadas» y la sección `# Fuera del alcance de estos tests`?
- [ ] ¿`PAQUETES_EXENTOS`, las rutas de `all()`/`menusPath()` e `Index.PREDEFINIDAS` coinciden con el catálogo (§7)?
- [ ] ¿Los nombres de sub-paquete son `[a-z0-9]` y las clases `Categoria<N><Sustantivo>Test`?
- [ ] ¿`compileTestJava` pasa y los fallos de `test` están clasificados en (A)/(B)/(C)?

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — catálogo de entrada explícito (por defecto `agent_docs/view-rules.md`).
- `--out=<ruta>` — carpeta raíz de tests (por defecto `src/test/java`).
- `--root-package=<fqn>` — paquete raíz (por defecto `com.educaflow.views`).

En uso normal no se especifican.
