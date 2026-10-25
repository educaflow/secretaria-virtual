---
name: developer-create-arch-tests
description: >-
  Genera y mantiene al día las clases de test JUnit 5 + ArchUnit que verifican el catálogo de reglas de arquitectura `agent_docs/architecture-rules.md` (decisiones estilo ADR: cada regla `C<N>` con Decisión, Verificación —sujeto, condición, exenciones, mensaje— y Cumplimiento, SIN código ArchUnit), organizadas en sub-paquetes por categoría bajo un único paquete raíz `com.educaflow.architecture` en `src/test/java`.
  El paquete generado es una PROYECCIÓN del markdown: nunca se editan los `.java` a mano y la regeneración solo toca los tests cuya regla cambió.
  Úsalo cuando se añade, cambia, borra o renumera una regla de `architecture-rules.md`, cuando se pide regenerar o sincronizar los tests de arquitectura / ArchUnit, o cuando hay que cambiar un test de `com.educaflow.architecture`.
allowed-tools: Read, Write, Edit, Bash, Skill
---

# developer-create-arch-tests

Asumes el rol de **generador de tests de arquitectura**: transformas el catálogo declarativo `agent_docs/architecture-rules.md` en clases de test JUnit 5 + ArchUnit dentro de `src/test/java`, una por categoría bajo un único paquete raíz.
El catálogo **no trae código** y es la **única fuente de verdad** sobre *qué* se verifica: tú solo decides *cómo* expresar cada bloque *Verificación* en la API de ArchUnit (`/k-archunit`), sin inventar reglas.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `templates/clase-test.md` | Plantilla literal de la clase de test generada | Al crear una clase de categoría nueva, Fase 3 §6.1 |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos opcionales: los overrides de rutas del Apéndice A.

---

## Outline

1. **Cargar** `/k-archunit`, el catálogo y comprobar `archunit-junit5` (Fase 0).
2. **Parsear** el catálogo (Fase 1).
3. **Resolver** paquetes y clases (Fase 2).
4. **Reconciliar y generar**: emparejar reglas↔tests por contenido y tocar solo lo que cambió (Fase 3).
5. **Verificar** que compila y reportar (Fase 4).

**STOP conditions**:

- No existe el fichero de entrada → `ERROR: no existe <fichero>`.
- El catálogo no contiene **ninguna** regla `### C<N> — …` con bloque `**Verificación.**` bajo un encabezado `# Categoría` → `ERROR: entrada no válida`.
- El paquete raíz ya contiene `.java` **sin** la cabecera `GENERADO` (editados a mano) → `CONFLICT: <ruta>` y pregunta antes de sobrescribir.
- La dependencia `archunit-junit5` no está en `build.gradle` y el usuario no autoriza añadirla → `BLOCKED: falta archunit-junit5 en build.gradle`.
- `./gradlew compileTestJava` sigue fallando tras 3 iteraciones → `STOP-LIMIT: 3 iteraciones de compilación — <error>`.
- El checklist §9 sigue fallando tras 3 iteraciones → `STOP-LIMIT: 3 iteraciones del checklist — <ítems pendientes>`.
- Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».

---

## 1. Entrada y salida

### 1.1 Entrada

- `agent_docs/architecture-rules.md` — catálogo estilo ADR, sin código (formato en §4).

### 1.2 Salida

```
src/test/java/com/educaflow/architecture/
    <subpaquete-categoria-1>/<Titulo1>Test.java
    <subpaquete-categoria-2>/<Titulo2>Test.java
    …
```

### 1.3 Clases autocontenidas

- Cada clase es **autocontenida**: sus propios imports, sus helpers privados y, **solo si alguna de sus reglas la usa**, su propia constante `PAQUETES_EXENTOS`; sin clases base compartidas.
- La cadena fluida de ArchUnit puede ir en varias líneas: está exenta de la regla de una sentencia por línea de `CLAUDE.md`.

---

## 2. Principios

### 2.1 Proyección del catálogo

- El paquete raíz generado **MUST** ser una proyección exacta de `architecture-rules.md`: una regla ⇒ sus `@ArchTest`; una regla borrada ⇒ su `@ArchTest` se borra al reconciliar.
- **MUST NOT** editar a mano los `.java` generados: se edita el catálogo y se re-ejecuta `/developer-create-arch-tests`.
- Cada fichero generado **MUST** llevar la cabecera `GENERADO` (§6.1).
- La regeneración es **INCREMENTAL** (§6.4):
  **MUST NOT** vaciar el paquete ni re-traducir reglas que no cambiaron;
  un test INTACTO queda **byte a byte idéntico**, salvo el `freeze(...)` si solo cambió su Cumplimiento.
  Las clases existentes se modifican con `Edit` quirúrgico (solo campos, helpers, `PAQUETES_EXENTOS` e imports afectados y, si cambian las Convenciones, `@AnalyzeClasses`), nunca reescribiéndolas enteras.
- **CRITICAL — la identidad de una regla es su contenido, NO su ID**:
  el ID cambia al renumerar o mover reglas, así que el emparejamiento regla↔test se hace por el bloque *Verificación* citado literal encima de cada test (§6.1), y el ID es solo una etiqueta a sincronizar.

### 2.2 Traducción fiel de la Verificación

- Cada regla produce un campo `@ArchTest static final ArchRule c<N>_<resumenCamelCase>` — o varios, si la propia regla define sub-comprobaciones (p.ej. `C15a`/`C15b` ⇒ dos campos `c15a_…`/`c15b_…`).
  - ✅ `c9_controladorNoAccedeARepositorio`
  - ❌ `controladorNoAccedeARepositorio` (sin prefijo `c<N>_`)
- **MUST** implementar exactamente el sujeto, la condición y las exenciones del bloque *Verificación*.
  **MUST NOT** debilitar, reforzar ni "mejorar" una regla: si parece mal, se corrige en el catálogo, no aquí.
- **CRITICAL — estabilidad del freezing**: el *Mensaje* se usa **literal** (`.because(...)`, o `.as(...)` cuando la regla lo indica).
  La descripción resultante es la clave de la violation store (`src/test/resources/archunit_store`): cambiar lógica o texto re-baseliza sus violaciones.
- Si la *Verificación* indica que la regla se cumple en vacío (sujeto sin elementos), **MUST** generar la regla de forma que no falle por vacuidad (`allowEmptyShould`).
- Las exenciones "como origen y destino" de las reglas de slices/ciclos **MUST** ignorar la dependencia cuando el paquete exento aparece en **cualquiera** de los dos lados.

---

## 3. Fase 0 — Cargar contrato y entrada

1. Carga `/k-archunit` con `Skill`.
2. Lee el fichero de entrada (`--in=` o `agent_docs/architecture-rules.md`); si no existe → `ERROR`.
3. Si `build.gradle` no tiene `com.tngtech.archunit:archunit-junit5`, pregunta al usuario si añadirla (`testImplementation`, última versión estable); si no autoriza → `BLOCKED`.

---

## 4. Fase 1 — Parsear el catálogo

**Contrato de parseo** — solo se generan tests de lo que cumple TODAS estas condiciones:

1. **MUST** procesar únicamente las reglas `### C<N> — <título>` que estén bajo un encabezado `# Categoría N — <título>` y tengan bloque `**Verificación.**`.
2. **MUST** ignorar por completo las secciones `# Reglas genéricas deliberadamente NO incluidas` y `# Fuera del alcance de ArchUnit`.
3. **MUST** ignorar los identificadores marcados como **retirados** (p.ej. «`C6` está retirado»): no generan test ni cuentan como hueco de numeración.
4. Extrae una sola vez, de `## Convenciones de verificación`:
   - El **ámbito de análisis** (paquete base, exclusión de tests) → `@AnalyzeClasses`.
   - Los **paquetes exentos** → constante `PAQUETES_EXENTOS`.

Por cada regla incluida, registra: `id`, título, bloque *Verificación* completo, categoría y **Cumplimiento** (`✅` / `⚠️` / `❌ INCUMPLE`).

---

## 5. Fase 2 — Resolver estructura de paquetes

1. **Paquete raíz**: `--root-package=` o `com.educaflow.architecture`.
   Carpeta destino: `<out>/<root-package con / >/`.
2. **Un sub-paquete + una clase por categoría**.
   Deriva ambos del título de la categoría (texto tras `— ` y antes del primer `(` si lo hay):
   - **Sub-paquete** = título en minúsculas, sin acentos, solo `[a-z0-9]` (se eliminan espacios y signos).
   - **Clase** = título en PascalCase (sin acentos ni signos) + `Test`.
3. Ejemplos:
   - ✅ `Categoría 2 — Estructura interna (Controller → Service → Repository)` → paquete `estructurainterna`, clase `EstructuraInternaTest`
   - ❌ paquete `dependencias-entre-capas` o `DependenciasEntreCapas` (el sub-paquete es solo `[a-z0-9]`)

---

## 6. Fase 3 — Reconciliar y generar las clases de test

1. Si hay `.java` **sin** cabecera `GENERADO` bajo el paquete raíz → `CONFLICT` por fichero.
2. **Reconcilia** (§6.4): clasifica cada regla/test en INTACTO, RENOMBRAR, REGENERAR, NUEVO o BORRAR.
3. Aplica el plan: crea las clases de categorías nuevas (§6.1), modifica las existentes (§2.1) y borra las de categorías desaparecidas.
4. Todo campo `@ArchTest` nuevo o regenerado traduce su *Verificación* (§2.2), lleva su cita literal (§6.1), respeta el orden del catálogo y se envuelve en `freeze(...)` si es `❌ INCUMPLE` (§6.3).

### 6.1 Plantilla de clase generada

Al crear la clase de una categoría nueva, carga `templates/clase-test.md` y cópiala rellenando sus marcadores `<…>`.

Clase y campos `@ArchTest` en visibilidad de paquete (sin `public`).

**REQUIRED — cita literal de la Verificación**: encima de cada campo `@ArchTest` va el bloque *Verificación.* de su regla citado **literal**, línea a línea, con el marcador exacto `// [C<N>] Verificación:` y prefijo `//   `; es la clave del emparejamiento (§6.4).

✅ CORRECTO:

```java
// [C9] Verificación:
//   <líneas del bloque Verificación de C9, copiadas literales del catálogo>
@ArchTest
static final ArchRule c9_controladorNoAccedeARepositorio = …;
```

Una regla con sub-comprobaciones lleva la cita completa solo encima de su primer campo; cada campo siguiente lleva, en lugar de la cita, `// [C<N>] (continuación)` (más `// frozen:` si es `❌ INCUMPLE`, §6.3). ✅ CORRECTO:

```java
// [C15] Verificación:
//   <bloque Verificación completo de C15>
@ArchTest
static final ArchRule c15a_… = …;

// [C15] (continuación)
@ArchTest
static final ArchRule c15b_… = …;
```

❌ `// C9 Verificación:` u otra variante (§6.4 solo reconoce el marcador exacto).
❌ Repetir `// [C15] Verificación:` sobre `c15b_` (§6.4 lo tomaría por otro test).

### 6.2 Cumplimiento: qué hacer con cada marca

| Cumplimiento | Acción al generar |
|---|---|
| `✅` | Generar tal cual. |
| `⚠️` | Generar tal cual **y** listarla en el reporte como "puede fallar". |
| `❌ INCUMPLE` | Envolver en `FreezingArchRule.freeze(...)` (§6.3). |

### 6.3 Envolver una regla en `freeze`

Para una regla `❌ INCUMPLE`:

- ✅ CORRECTO (`// frozen:` entre la cita y `@ArchTest`):
  ```java
  // [C9] Verificación:
  //   <líneas del bloque Verificación de C9>
  // frozen: incumplimiento conocido (ver "Cumplimiento" en architecture-rules.md)
  @ArchTest
  static final ArchRule c9_controladorNoAccedeARepositorio =
      FreezingArchRule.freeze(
          noClasses()
              .that().resideInAPackage("..controller..")
                  .and().resideOutsideOfPackages(PAQUETES_EXENTOS)
              .should().dependOnClassesThat().resideInAPackage("..db.repo..")
              .because("…"));
  ```
- En una regla con sub-comprobaciones, `// frozen:` va en **cada** campo, entre su `// [C<N>] (continuación)` y `@ArchTest`.
- ❌ INCORRECTO: dejarla sin `freeze` (rompe el build) o cambiar su lógica para que "pase" (el incumplimiento es un bug del código, no de la regla).

### 6.4 Reconciliación incremental

Empareja las reglas del catálogo con los tests existentes en **tres pasadas ordenadas** (cada elemento emparejado sale del juego).
Los campos de una regla con sub-comprobaciones (el de la cita y sus `(continuación)`) son **un solo test**: se emparejan, renombran, regeneran o borran juntos.
Un helper privado (y `PAQUETES_EXENTOS`) sigue a los tests que lo usan: se crea con el primero, se mueve con ellos y se borra cuando ya ningún campo lo usa.

1. **Por contenido** — la cita `// [C<N>] Verificación:` de un test coincide con el bloque *Verificación* de una regla
   (comparación literal línea a línea, ignorando espacios finales y las apariciones del propio ID, que cambian al renumerar).
   Si hay varias coincidencias, prioriza la de mismo ID.
   - Mismo ID y misma categoría → **INTACTO**: **MUST NOT** tocar el campo; si solo cambió su marca `❌ INCUMPLE`, solo se añade o quita `freeze(...)` con su `// frozen:` (§6.3).
   - Distinto ID o distinta categoría (regla renumerada o movida) → **RENOMBRAR**:
     cambio mecánico del nombre del campo, del ID de la cita, del *Mensaje* si contiene el ID y del `freeze(...)` si cambió su marca (§6.3);
     mover de clase si cambió de categoría. **MUST NOT** re-traducir la expresión ArchUnit.
2. **Por ID** — regla y test aún sin pareja con el mismo `C<N>`: la *Verificación* cambió →
   **REGENERAR** solo ese campo (nueva traducción §2.2 + nueva cita).
3. **Resto** — regla sin pareja → **NUEVO**; test sin pareja → **BORRAR**.

Casos especiales:

- **Test sin cita (legacy)**: compara su código con la regla de su ID; si implementa fielmente la *Verificación* → añade la cita y **MUST NOT** tocar el cuerpo; si no → REGENERAR.
- **Primera generación** (no existe el paquete raíz) → todo es NUEVO.
- **Cambio en `## Convenciones de verificación`** (ámbito o paquetes exentos): invalida **todos** los tests →
  actualiza `@AnalyzeClasses` y `PAQUETES_EXENTOS` (en las clases que la usan) y re-evalúa cada test contra su regla (el que siga siendo fiel queda INTACTO).
- **Freezing**: cambia la descripción de una regla frozen al REGENERARLA, o al RENOMBRARLA si su *Mensaje* contiene el ID; quitarle el `freeze(...)` o BORRAR un test frozen abandona su entrada.
  En todos esos casos pueden quedar entradas huérfanas en `archunit_store` → **MUST** listar esas reglas en el reporte (§7).

---

## 7. Fase 4 — Verificar y reportar

1. `./gradlew compileTestJava`; si falla, corrige y recompila (**LIMIT**: 3 iteraciones → `STOP-LIMIT` con el error).
2. Aplica el checklist §9; **MUST NOT** dar por terminado con puntos sin cumplir, salvo al agotar su **LIMIT**.
3. Reporta con esta plantilla:
   ```text
   Reconciliación: INTACTAS <n> · RENOMBRADAS <n> · REGENERADAS <n> · NUEVAS <n> · BORRADAS <n>
   Clases: <ruta> (<n> reglas), …
   Ignoradas (retiradas / sin Verificación): <C<N>, …>
   Frozen (❌): <C<N>, …> · Pueden fallar (⚠️): <C<N>, …>
   Violation store afectada (§6.4 Freezing): <C<N>, …>
   ```
   ✅ `Violation store afectada (§6.4 Freezing): C9`
   ❌ Omitir `Violation store afectada` habiendo reglas en el caso §6.4 Freezing (quedan entradas huérfanas sin avisar).

Ejecutar las reglas (`./gradlew test`) es cosa del build normal, no de este skill.

---

## 8. Quick Guidelines

- El catálogo es la **única fuente de verdad**; **MUST NOT** editar a mano los `.java`.
- Traducción **fiel**, *Mensaje* literal; `freeze(...)` solo en las `❌ INCUMPLE`.
- Un paquete raíz, un sub-paquete + una clase autocontenida por categoría.
- Regeneración **INCREMENTAL** por la cita literal de la *Verificación*, no por el ID; **MUST NOT** tocar los tests INTACTOS (salvedad del `freeze`, §6.4).
- Excluye `NO incluidas` / `Fuera del alcance` y los identificadores retirados.
- Verifica con `./gradlew compileTestJava` (**LIMIT**: 3 iteraciones).

---

## 9. Checklist final

- [ ] ¿Cada categoría tiene su clase bajo el paquete raíz, y no queda clase ni `@ArchTest` sin su categoría o regla?
- [ ] ¿Cada `@ArchTest` implementa **exactamente** su *Verificación*, con el *Mensaje* literal?
- [ ] ¿Cada fichero generado lleva la cabecera `GENERADO`, y solo los helpers y la `PAQUETES_EXENTOS` que usan sus campos?
- [ ] ¿El primer campo de cada regla lleva su cita `// [C<N>] Verificación:` idéntica al catálogo, y los siguientes `// [C<N>] (continuación)`?
- [ ] ¿Los tests INTACTOS quedaron byte a byte iguales, salvo el `freeze(...)` de un cambio de Cumplimiento?
- [ ] ¿Las reglas `❌ INCUMPLE` están envueltas en `FreezingArchRule.freeze(...)` y solo esas, y el reporte lista la Violation store afectada (§6.4)?
- [ ] ¿Se excluyeron las secciones `NO incluidas` / `Fuera del alcance` y los identificadores retirados?
- [ ] ¿Los nombres de sub-paquete son `[a-z0-9]` y las clases PascalCase + `Test`?
- [ ] ¿`./gradlew compileTestJava` pasa?

**LIMIT**: 3 iteraciones de corrección → `STOP-LIMIT: 3 iteraciones del checklist — <ítems pendientes>`.

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — catálogo de entrada explícito (por defecto `agent_docs/architecture-rules.md`).
- `--out=<ruta>` — carpeta raíz de tests (por defecto `src/test/java`).
- `--root-package=<fqn>` — paquete raíz (por defecto `com.educaflow.architecture`).

En uso normal no se especifican.