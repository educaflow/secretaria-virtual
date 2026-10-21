# Parte del diseño: tests unitarios

El subagente **`test-unitarios`** (`README.md` §2.6) escribe `design/test-unit-desc.md`: la **descripción** (no el código) de los tests unitarios JUnit 5 + Mockito de las clases Java que el diseño planifica; `/sdd-implementer` genera el código a partir de ella.
Ningún otro rol lo modifica.

**CRITICAL — todavía no hay código.** Las clases Java del sistema **aún no existen** (las crea `/sdd-implementer`): las clases y sus métodos se enumeran **desde el diseño** (`design.md`: ficheros a crear/modificar, servicios, controladores y helpers, y las reglas `V`/`R`/`CC` que cada método aplica), **no** del árbol de fuentes.

---

## 1. Qué clases describir (y cuáles no)

- **MUST** describir tests para **cada clase Java con lógica** que el diseño crea o modifica: servicios (`*ServiceImpl` y sus `validate*`, reglas de negocio `R`, campos calculados `CC`), controladores (`@CallMethod`) y helpers/calculadores/clases de apoyo.
- **MUST NOT** describir tests para:
  - entidades de dominio generadas por Axelor (POJOs) sin lógica propia → declararlas «sin lógica testable» con su razón (sus getters calculados se testan en el servicio al que delegan, §3);
  - reglas que viven **solo en la capa cliente/XML** (`U-`: `showIf`/`readonlyIf`/`<action-validate>`/`<action-condition>` de cliente) → **MUST** listarlas como **excluidas** (van como E2E en `test-e2e-desc.md`);
  - interfaces, enums y DTOs sin comportamiento.
- Clase que el diseño **modifica** (ya existe en `src/main/java/...`): **solo** los tests del comportamiento nuevo/cambiado; se puede leer el fichero real para conocer su forma.

## 2. Qué describir en cada test (y qué NO)

- **MUST NOT** escribir código Java: ni `@Test`, ni imports, ni cuerpos de método, ni aserciones en código. **Solo descripción.**
- Campos de cada test:
  - **Nombre** — `metodo_condicion_resultadoEsperado` (p.ej. `validateInsert_cursoNulo_lanzaValidationException`).
  - **Tipo** — `happy` | `error` | `borde`.
  - **Verifica** — la(s) regla(s) `V-`/`R-`/`CC-` del diseño que ejerce, o `—` (método sin regla asociada, p.ej. un helper de cálculo puro).
  - **Arrange** — la entrada y **qué colaboradores se mockean y qué devuelve cada stub**.
  - **Act** — el método que se invoca.
  - **Assert** — valor de retorno, **excepción esperada + mensaje exacto** (tal cual lo define la regla del spec) y/o **interacciones a verificar** (`verify(...)`).
- **MUST** cubrir, por método con lógica: el **camino feliz**, **una rama por cada validación/regla** que aplica (caso de fallo) y los **casos borde** (nulos, vacíos, límites numéricos —p.ej. «máx. 3 MH»—, colecciones vacías).

- ✅ CORRECTO (un test descrito): `validateUpdate_grupoCerrado_lanzaExcepcion` — error — Verifica `V-Nota-015`; Arrange: nota de un grupo en estado `CERRADO`, mock `grupoRepository.find(id)` → ese grupo; Act: `validateUpdate(nota)`; Assert: lanza `ValidationException` con mensaje «No se pueden modificar notas de un grupo cerrado».
- ❌ INCORRECTO: pegar `@Test void x(){ ... }` (eso es código), o un test sin `Arrange`/`Assert` (no es accionable por el implementador).

## 3. Estrategia de mocking (stack Axelor / Guice / JPA)

- Convenciones ya en uso: JUnit 5 (Jupiter) con `org.junit.jupiter.api.Assertions` (`assertThrows`, `assertEquals`…) —**no** AssertJ— y Mockito con `@ExtendWith(MockitoExtension.class)` y `MockedStatic` para los estáticos; ya están en el proyecto, **no** hace falta añadir dependencias. **MUST** seguir el estilo de los tests existentes en `src/test/java/com/educaflow/...` (incluidos helpers como `JUnitHelper`).
- **Clase bajo test**: instanciada (o `@InjectMocks`) con **mocks** de sus colaboradores. **MUST NOT** tocar la base de datos real.
- **Repositorios** (`*Repository`, finders JPA) y **otros servicios**: **mock**; cada finder devuelve el objeto/lista preparado en el `Arrange`.
- **Estáticos del stack** — `SecurityUtil` (`isAdmin`, usuario/centro), `Beans.get(...)`, `ModelServiceFactory`, `I18n.get(...)`: **`Mockito.mockStatic(...)`** (try-with-resources o setup/teardown); indicar por test qué devuelve cada uno (p.ej. `SecurityUtil.isAdmin()` → `false`; usuario actual → supervisor del centro X).
- **Entidades de dominio**: `new <Entidad>()` + setters; **no** se mockean.
- **Controladores**: mockear `ActionRequest`/`ActionResponse`; describir qué devuelve `request.getContext()`/`getBean(...)` y **verificar** las interacciones sobre `response` (`setValue`, `setError`, `setFlash`, …).
- **Campos calculados `CC`** (getters transient que delegan en `Beans.get(ModelServiceFactory).resolve(...).metodo(this)`): el test va **sobre el método del servicio** que calcula; si aporta, **un** test de delegación del getter con `mockStatic(Beans)`.
- **Autorización / multi-centro**: programar el usuario actual (rol/centro) vía el estático correspondiente y describir **ambas ramas** (autorizado → OK; no autorizado → excepción).

## 4. Trazabilidad y cobertura

- **MUST**: cada regla **server-side** (`V-`/`R-`/`CC-`) del diseño está cubierta por **≥1 test** (rama de fallo y, donde aplique, rama OK), y cada test la declara en `Verifica` (o `—`).
- Qué clases aparecen (todas las de lógica; las omitidas, «sin lógica testable» con su razón) y qué `U-` van como excluidas → §1.

## 5. Plantilla de `test-unit-desc.md`

El subagente escribe un fichero con esta estructura exacta:

```markdown
# Tests unitarios

Descripción de los tests unitarios (JUnit 5 + Mockito) por clase y método para el diseño. **Solo descripción, sin código**: `/sdd-implementer` genera el código a partir de aquí. Las reglas que viven solo en la capa cliente/XML (`U-`) no se testean aquí (van como E2E en `test-e2e-desc.md`).

## Convenciones
- JUnit 5 (Jupiter) + Mockito (`MockitoExtension`). Estáticos del stack con `Mockito.mockStatic`.
- Nombres de test: `metodo_condicion_resultadoEsperado`.

---

## Clase: `<FQN de la clase>`  —  <servicio | controlador | helper>

**Responsabilidad:** <qué hace, según el diseño>
**Colaboradores a mockear:** <repositorios, otros servicios, SecurityUtil (estático), Beans/ModelServiceFactory, I18n, ActionRequest/ActionResponse…>
**Origen diseño:** <métodos y reglas V/R/CC de design.md que cubren estos tests>

### Método: `<firma del método>`

- **`<nombre_test>`** — Tipo: happy|error|borde. Verifica: `V-…`/`R-…`/`CC-…` (o `—`).
  - **Arrange:** <entrada; mocks programados y qué devuelven>.
  - **Act:** <invocación>.
  - **Assert:** <retorno esperado / excepción + mensaje exacto / verify(...)>.
- **`<otro_test>`** — …

(repite por cada método público con lógica)

---

## Clase: `<FQN>` — sin lógica testable
**Motivo:** <p.ej. POJO de dominio generado por Axelor; sin métodos con lógica>.

---

## Cobertura
- Clases con lógica descritas: <N>.
- Clases omitidas (sin lógica): <lista>.
- Reglas server-side cubiertas (`V`/`R`/`CC`): <lista>.
- Reglas solo-cliente excluidas (E2E en test-e2e-desc.md): <lista de `U-`>.
```

---

## 6. Checklist del subagente `test-unitarios`

- [ ] ¿Cada clase Java con lógica tiene su sección, o está declarada «sin lógica testable» con motivo? (§1)
- [ ] ¿Cada método público con lógica tiene camino feliz + una rama por validación/regla + casos borde? (§2)
- [ ] ¿Cada regla server-side `V`/`R`/`CC` del diseño está en algún `Verifica`? (§4)
- [ ] ¿Las reglas solo-cliente `U-` están listadas como excluidas? (§1)
- [ ] ¿Cada test indica `Arrange` (mocks + qué devuelven), `Act` y `Assert` (mensaje exacto si es excepción)? (§2)
- [ ] ¿El mocking respeta §3?
- [ ] ¿NO hay nada de código Java (ni `@Test`, ni imports, ni cuerpos)? (§2)
- [ ] ¿La estructura sigue la plantilla §5?

El subagente **MUST NOT** devolver `ESCRITO: test-unit-desc.md` si queda algún punto sin cumplir. **LIMIT**: máximo 3 iteraciones de autocorrección.

---

## 7. Verificación de coherencia con el diseño (post-generación)

Tras escribir `test-unit-desc.md`, el skill lanza un bucle aparte con **`verificador-test-unitarios`** (busca incoherencias entre `test-unit-desc.md` y el diseño) y **`corrector-test-unitarios`** (las corrige).
La **fuente de verdad** es el diseño (`design.md`): si un test no cuadra con el diseño, se corrige el **test**, nunca el diseño.

### 7.1 Comprobaciones del `verificador-test-unitarios`

- **Clase existe:** cada `## Clase: <FQN>` de `test-unit-desc.md` **MUST** corresponder a una clase Java que el diseño **crea o modifica** (en el inventario de `design.md`). Una clase descrita que el diseño no define → incoherencia `BLOCKING`.
- **Método existe:** cada `### Método: <firma>` **MUST** existir en esa clase según el diseño (nombre y, si el diseño la fija, firma compatible). Un método inexistente o que no pertenece a la clase → `BLOCKING`.
- **Regla existe:** cada `Verifica: V-…/R-…/CC-…` **MUST** referenciar una regla que el diseño define para ese método/clase. Una regla inventada o mal asignada → `IMPORTANT`.
- **Cobertura cuadra:** la sección «Cobertura» **MUST** ser veraz respecto al diseño: las clases con lógica declaradas coinciden con las del diseño, las omitidas «sin lógica testable» realmente no la tienen, y las reglas server-side listadas como cubiertas tienen ≥1 test. Discrepancias → `IMPORTANT`.
- **Reglas solo-cliente:** las `U-` **MUST** aparecer como excluidas, no como tests JUnit. Una `U-` testeada como unitaria → `IMPORTANT`.
- **Sin invención:** **MUST NOT** haber clases, métodos ni reglas en `test-unit-desc.md` que no estén en el diseño. Cualquier elemento inventado → `BLOCKING`.
- **Estructura y forma:** la estructura sigue la plantilla §5 y **no** hay código Java (ni `@Test`, ni imports, ni cuerpos). Desvíos → `MINOR`/`IMPORTANT` según gravedad.

### 7.2 Tarea del `corrector-test-unitarios`

- Aplica **en sitio** sobre `design/test-unit-desc.md` cada incoherencia reportada (eliminar/reasignar la clase/método/regla inexistente, corregir la cobertura, mover la `U-` a excluidas…), ajustándose a la plantilla §5.
- **MUST NOT** modificar `design.md` ni ningún otro fichero del diseño: la fuente de verdad es el diseño.
- **MUST NOT** introducir clases/métodos/reglas nuevos que no estén en el diseño.

El contrato de salida (token `OK-CORRECTO` o líneas JSONL `id`/`severidad`/`fichero`/`ubicacion`/`origen`/`problema`/`correccion`) y el bucle (LIMIT 10) los fija el skill `sdd-designer`.
