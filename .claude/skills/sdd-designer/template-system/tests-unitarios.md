# Parte del diseño: tests unitarios

Quién escribe `design/test-unit-desc.md` y para qué → `README.md` §2.6.

**CRITICAL — todavía no hay código.** Las clases Java aún no existen (las crea `/sdd-implementer`): las clases y sus métodos se enumeran **desde `design.md`** (ficheros a crear/modificar, servicios, controladores, helpers y las reglas `V`/`R`/`CC` de cada método), **no** del árbol de fuentes.

---

## 1. Qué clases describir (y cuáles no)

- **MUST** describir tests para **cada clase Java con lógica** que el diseño crea o modifica: servicios (`*ServiceImpl` y sus `validate*`, reglas `R`, campos calculados `CC`), controladores (`@CallMethod`) y helpers/calculadores.
- **MUST NOT** describir tests para:
  - entidades generadas por Axelor (POJOs) sin lógica propia → declararlas «sin lógica testable» con su razón (sus getters calculados se testan en el servicio, §3);
  - reglas solo de cliente/XML (`U-`: `showIf`/`readonlyIf`/`<action-validate>`/`<action-condition>`) → **MUST** listarlas como **excluidas** (van como E2E en `test-e2e-desc.md`);
  - interfaces, enums y DTOs sin comportamiento.
- Clase que el diseño **modifica** (ya existe): **solo** los tests del comportamiento nuevo/cambiado; se puede leer el fichero real para conocer su forma.

## 2. Qué describir en cada test (y qué NO)

- **MUST NOT** escribir código Java: ni `@Test`, ni imports, ni cuerpos, ni aserciones en código. **Solo descripción.**
- Campos de cada test:
  - **Nombre** — `metodo_condicion_resultadoEsperado` (p.ej. `validateInsert_cursoNulo_lanzaValidationException`).
  - **Tipo** — `happy` | `error` | `borde`.
  - **Verifica** — la(s) regla(s) `V-`/`R-`/`CC-` que ejerce, o `—` (método sin regla, p.ej. un helper de cálculo puro).
  - **Arrange** — la entrada y **qué colaboradores se mockean y qué devuelve cada stub**.
  - **Act** — el método que se invoca.
  - **Assert** — valor de retorno, **excepción esperada + mensaje exacto** (tal cual la regla del spec) y/o **interacciones a verificar** (`verify(...)`).
- **MUST** cubrir, por método con lógica: el **camino feliz**, **una rama por cada validación/regla** (caso de fallo) y los **casos borde** (nulos, vacíos, límites numéricos —p.ej. «máx. 3 MH»—, colecciones vacías).

- ✅ CORRECTO: `validateUpdate_grupoCerrado_lanzaExcepcion` — error — Verifica `V-Nota-015`; Arrange: nota de un grupo en estado `CERRADO`, mock `grupoRepository.find(id)` → ese grupo; Act: `validateUpdate(nota)`; Assert: lanza `ValidationException` con mensaje «No se pueden modificar notas de un grupo cerrado».
- ❌ INCORRECTO: pegar `@Test void x(){ ... }` (es código), o un test sin `Arrange`/`Assert` (no es accionable).

## 3. Estrategia de mocking (stack Axelor / Guice / JPA)

- JUnit 5 con `org.junit.jupiter.api.Assertions` (`assertThrows`, `assertEquals`…) —**no** AssertJ— y Mockito con `@ExtendWith(MockitoExtension.class)` y `MockedStatic`; ya están en el proyecto, **no** se añaden dependencias. **MUST** seguir el estilo de los tests de `src/test/java/com/educaflow/...` (incluidos helpers como `JUnitHelper`).
- **Clase bajo test**: instanciada (o `@InjectMocks`) con **mocks** de sus colaboradores. **MUST NOT** tocar la base de datos real.
- **Repositorios** (`*Repository`, finders JPA) y **otros servicios**: **mock**; cada finder devuelve lo preparado en el `Arrange`.
- **Estáticos** — `SecurityUtil` (`isAdmin`, usuario/centro), `Beans.get(...)`, `ModelServiceFactory`, `I18n.get(...)`: **`Mockito.mockStatic(...)`** (try-with-resources o setup/teardown); indicar por test qué devuelve cada uno (p.ej. `SecurityUtil.isAdmin()` → `false`; usuario actual → supervisor del centro X).
- **Entidades de dominio**: `new <Entidad>()` + setters; **no** se mockean.
- **Controladores**: mockear `ActionRequest`/`ActionResponse`; describir qué devuelve `request.getContext()`/`getBean(...)` y **verificar** las interacciones sobre `response` (`setValue`, `setError`, `setFlash`, …).
- **Campos calculados `CC`** (getters transient que delegan en `Beans.get(ModelServiceFactory).resolve(...).metodo(this)`): el test va **sobre el método del servicio**; si aporta, **un** test de delegación del getter con `mockStatic(Beans)`.
- **Autorización / multi-centro**: programar el usuario actual (rol/centro) vía su estático y describir **ambas ramas** (autorizado → OK; no autorizado → excepción).

## 4. Trazabilidad y cobertura

- **MUST**: cada regla **server-side** (`V-`/`R-`/`CC-`) del diseño está cubierta por **≥1 test** (rama de fallo y, donde aplique, rama OK), y cada test la declara en `Verifica` (o `—`).
- Clases que aparecen y `U-` excluidas → §1.

## 5. Plantilla de `test-unit-desc.md`

→ `plantillas/test-unit-desc.md` (cárgalo cuando, como test-unitarios, escribas el fichero o, como corrector-test-unitarios, lo ajustes): la estructura exacta del fichero.

---

## 6. Checklist del subagente `test-unitarios`

- [ ] Clases con lógica o «sin lógica testable» con motivo; `U-` como excluidas (§1).
- [ ] Por método: feliz + rama por regla + bordes; `Arrange`/`Act`/`Assert` completos; nada de código Java (§2).
- [ ] Mocking según §3.
- [ ] Toda regla `V`/`R`/`CC` en algún `Verifica` (§4).
- [ ] Estructura según la plantilla (§5).

El subagente **MUST NOT** devolver `ESCRITO: test-unit-desc.md` si queda algún punto sin cumplir. **LIMIT**: máximo 3 iteraciones de autocorrección.

---

## 7. Verificación de coherencia con el diseño (post-generación)

→ `tests-unitarios-coherencia.md` (cárgalo cuando lances o actúes como verificador-test-unitarios o corrector-test-unitarios): comprobaciones (§7.1) y tarea del corrector (§7.2).
