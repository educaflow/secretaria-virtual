# Parte del diseño — los tests E2E

Contrato de **`design/test-e2e-desc.md`**: los `ESC-NNN` de la especificación como tests Given/When/Then, cobertura, datos de demo, plantilla, trazabilidad y checklist.

Lo escribe el **diseñador**, **siempre**; lo lee el **verificador** (`validacion.md` §2 bloque L) y el **corrector** solo si un fallo afecta a este fichero.

**CRITICAL — contrato fijo hacia abajo.**
`/sdd-implementer` lo propaga, `/sdd-debug-with-test-e2e-desc` lo descompone en un `t-NNN-<slug>.desc.md` por test y lo ejecuta contra la app real, y `/sdd-create-tests-e2e` persiste los que pasan: su forma —numeración `T-NNN`, cabecera de cada test, actores con credenciales— **MUST** respetarse al pie de la letra.

Regla de generalidad (placeholders de `design-contract.md` §0.1; ejemplos en bloque `> **Ejemplo** (ilustrativo, NO normativo):`; el fichero producido sí es concreto) → `README.md` §0.

---

## 1. Qué es y qué no es

- Es **lenguaje de negocio**: lo que el usuario hace y lo que la app responde.
- **MUST NOT** contener código Playwright, comandos `playwright-cli`, selectores CSS, XPath ni nombres de vista generados (`exp-<Entidad>-<FASE>-<ESTADO>-form`).
- **MUST NOT** contener código Java ni referencias a clases, métodos o reglas del DSL.
  Un test nombra **lo que el usuario ve**: títulos de botón, panel y campo, texto de la cabecera.
- Única nomenclatura técnica admitida, y **REQUIRED**: la de la máquina de estados —`<FASE>`, `<ESTADO>`, `<EVENTO>`, `<PERFIL>`—, que es lo que hace verificable el test.

- ✅ CORRECTO: `**When** pulsa el botón «<título del botón>» (evento <EVENTO>).`
- ❌ INCORRECTO: `await page.getByRole('button', {name: '...'}).click()`; `se invoca trigger<Evento>()`; `la vista exp-<Entidad>-<FASE>-<ESTADO>-CREADOR-form muestra…`

---

## 2. Actores y datos de demo

El diseñador **MUST** leer `src/main/resources/data-demo/input/usuarios-demo.xml` y `centros-demo.xml`, **usar los que ya existen** y cuadrarlos con los perfiles de `design-contract.md` §14: los `<acl>` de los ficheros maestros que escribe más los de security (`AceProfileGlobal.xml`, `AceProfileTipoUsuarioTramite.xml`); la demo no asigna perfiles por su cuenta.

- **REQUIRED — tabla de actores.** El fichero **MUST** empezar con una tabla de **todos** los actores que algún test usa para iniciar sesión: `login`, `contraseña`, tipo de usuario o cargo, centro, `<PERFIL>` y **de dónde sale** (`<acl>` del trámite, `<acl>` del tipo, o security `AceProfileGlobal`/`AceProfileTipoUsuarioTramite`).
  Un actor sin fila es un **fallo de cobertura** (aguas abajo se hace login real con esas credenciales).
- **MUST** usarse logins y contraseñas que existan en `usuarios-demo.xml`; **MUST NOT** inventarse un usuario.
  Si ninguno encaja con un perfil del tipo, el diseño **MUST** declararlo en «Notas y supuestos» y **MUST** incluir la fila `Modificar` sobre el fichero de demo en la tabla de ficheros del `design.md`.
- **MUST** usarse un solo **centro** de demo, y todos los actores **MUST** ser de ese centro, salvo `admin` (ve cualquier centro) y, si la spec exige probar el aislamiento multicentro, un actor de otro centro con un test que compruebe que **no** ve el expediente.
- **REQUIRED — juego de datos válido.** Tras la tabla de actores, **por fase** que pida datos, un juego campo → valor que reutilizan los tests del camino feliz, concreto y coherente con el modelo y el validador.
- Si el tipo **firma en cliente** (AutoFirma), los tests que la ejerzan **MUST** declarar como precondición un certificado válido cuyo DNI coincide con el que `triggerInitialEvent` deja en el expediente, **MUST** advertir de que se firma en la máquina del usuario y **MUST** llevar `**Manual:** sí — <motivo>` (§4.1).
- Si el tipo requiere **ficheros adjuntos**, el juego de datos **MUST** describir el fichero (tipo y tamaño aproximado) sin ninguna ruta del sistema de ficheros.

### 2.1 Numeración de los `T-NNN` — desde el primer número libre del destino

Los `T-NNN` son de **tres dígitos**, **globales al fichero**, **sin huecos** y arrancan en el **primer libre** de la carpeta de tests de la versión (`001` si está vacía o no existe; en una **MODIFICACIÓN**, §3, ya tiene tests).

**CRITICAL — aquí es el único punto del pipeline donde se puede evitar el choque; no vale renumerar después.**
Motivo: los `T-NNN` viajan intactos al nombre de los tests persistidos (`t-NNN-<slug>.desc.md` / `.spec.ts`) y aguas abajo nadie los reasigna.

La carpeta de tests de la versión es su **espejo**: la ruta de la fila `Carpeta de la versión` del `design.md` con el prefijo `src/main/java/com/educaflow/` sustituido por `src/test/e2e/`.
El diseñador **MUST** listarla (nunca escribirla) antes de numerar:

```bash
ls src/test/e2e/tramites/…/<vN>/t-*.desc.md 2>/dev/null
```

Primer libre = el siguiente al mayor `NNN`.
**MUST NOT** rellenarse un hueco de un test retirado: el bloque arranca por encima de **todos** los existentes y es contiguo.

- ✅ CORRECTO: la carpeta tiene `t-001…t-012`; el delta describe 3 tests → `T-013`, `T-014`, `T-015`.
- ❌ INCORRECTO: misma carpeta y el delta numera `T-001`, `T-002`, `T-003` (choca con ficheros ya persistidos).

---

## 3. Cobertura obligatoria

Se mide contra **dos** fuentes, ambas obligatorias: la especificación (los `ESC-NNN`) y el propio diseño (tabla de transiciones y tablas de estados).

**CRITICAL — iniciativa de MODIFICACIÓN** (el `design.md` lleva la fila «Modificación de» en «Identidad del trámite y del tipo»; `contexto-proyecto.md` §4.2 y `partes-diseno.md`, cárgalos cuando la iniciativa sea de MODIFICACIÓN): §3.1, §3.2 y §3.3 se miden **solo sobre el delta**, no sobre la máquina de estados entera.

- **Universo a cubrir**: transiciones, estados, perfiles y parejas (estado, evento) que el delta **añade o cambia**, más lo que el delta **rompería si estuviera mal** (estados de origen y destino de cada transición tocada y las pantallas modificadas).
- Si «Máquina de estados» del `design.md` dice `*(sin cambios)*`, la tabla de transiciones de referencia es la del **as-is** (el `TipoExpedienteInstance.xml` real de la versión modificada) y de ella **solo** se cubre lo que el delta toca.
- **MUST NOT** describirse tests de transiciones, estados o validaciones que el delta no toca.
- **REQUIRED — no-regresión.** **MUST** haber al menos un test por cada **camino existente que el delta atraviesa** (el flujo principal que pasa por un estado o pantalla modificados, ejercitado como antes del cambio).
- §3.4 se aplica **igual**: la spec de una modificación ya es un delta, así que cubrir sus escenarios es cubrir el delta.

### 3.1 Un test por **transición** y por **perfil**

- **MUST** haber al menos un test por **cada fila de la tabla de transiciones** de «Máquina de estados» del `design.md`, **incluidas** la del arranque (`[*] → estado inicial`) y las de `DELETE` (`<ESTADO> → [*]`).
- Un evento que **ramifica** produce **un test por rama**: una fila de la tabla por guarda, un test por fila.
- **CRITICAL — y por perfil.** Si una misma transición la puede disparar **más de un perfil** (el estado tiene botón para ese evento en los forms de varios `<PERFIL>`), **MUST** haber **un test por cada perfil**.
- Cada test **MUST** nombrar `<PERFIL>` y login, `<FASE>`/`<ESTADO>` de partida, `<EVENTO>` **y el título de su botón**, los datos que introduce y `<FASE>`/`<ESTADO>` de llegada.
- Un evento que **no cambia de estado** también necesita test: el Then comprueba que **sigue** en el mismo estado y qué ha cambiado (PDF generado, campo asignado).

### 3.2 Todos los estados, incluidos los `closed`

- **MUST** mencionarse **todos** los estados del tipo: uno al que no llega ninguna transición probada queda sin cobertura.
- Cada estado `closed` **MUST** tener su test de llegada **y** comprobar que su **vista genérica** se abre en **solo lectura**, solo con el botón de salir y sin eventos.
- **MUST** haber al menos un test de la **vista genérica de solo lectura** de los estados **abiertos** con `profile`: se entra por una **bandeja cuyo perfil no es el del estado** (no hay form para ese perfil), se ve todo en solo lectura, solo el botón de salir, y el expediente no cambia de estado (red de seguridad `X1`, `vistas.md` §4).
  **CRITICAL — se describe por BANDEJA, no por usuario** (la vista la elige el perfil del `action-view` de la bandeja, no los de quien mira): el `Given` **MUST** decir **por qué bandeja se entra**.
  - ❌ INCORRECTO: «un usuario sin el perfil abre el expediente»: ese mismo usuario, entrando por la bandeja del perfil del estado, vería la vista completa **con** sus botones.

### 3.3 Validaciones fallidas

- **MUST** haber al menos un test de **validación fallida** por **cada pareja (estado, evento) con reglas** en el validador (campo obligatorio vacío o valor inválido); su Then **MUST** comprobar el mensaje de error **y** que el expediente **sigue** en el estado de partida.
- Una pareja con muchas reglas cabe en **un solo test** con variantes (campo y motivo) en el `And`; las que la spec distinga como `ESC-NNN` de error **MUST** ir en tests separados.
- Las parejas con validador `rules { }` vacío y el evento `DELETE` (exento de validación) **MUST NOT** tener test de validación fallida.

### 3.4 Trazabilidad con la especificación

- **MUST NOT** quedar ningún `ESC-NNN` sin aparecer en el `Origen ESC` de al menos un test; la relación es n:m (un escenario con ramas da un test por rama).
- Un test de una transición que **ningún** escenario describe lleva `Origen ESC: —` y es legítimo (§3.1 exige más que la spec).

---

## 4. Plantilla de `design/test-e2e-desc.md`

El diseñador escribe un fichero con **esta estructura exacta**; los `<…>` se sustituyen por los valores reales del trámite diseñado.

```markdown
# Tests E2E — <nombre visible del trámite> (`<Entidad>`)

Tests en lenguaje de negocio, Given/When/Then, materializados a partir de los escenarios (`ESC-NNN`) de la especificación y de la tabla de transiciones del diseño. **Sin código Playwright y sin selectores.**

## Actores

| Login | Contraseña | Tipo / Cargo | Centro | Perfil | Origen del perfil |
|---|---|---|---|---|---|
| <login> | <contraseña> | <tipo de usuario o cargo> | <centro> | <PERFIL> | `<acl>` del trámite \| `<acl>` del tipo \| security `AceProfileGlobal` \| security `AceProfileTipoUsuarioTramite` |

## Datos de demo

Estado previo del que parten **todos** los tests: la carga de demo (`data.import.demo-data = true`) con sus centros, usuarios y perfiles, más el trámite publicado en el árbol de trámites del centro. Ningún test puede presuponer más estado que este.

### Juego de datos válido — fase `<FASE>`

| campo | valor |
|---|---|
| `<campo>` | `<valor concreto>` |

(una subsección por fase que pida datos al usuario)

## Cobertura de transiciones

| # | fase origen | estado origen | evento | guarda | fase destino | estado destino | perfil | test |
|---|---|---|---|---|---|---|---|---|
| 1 | `[*]` | `[*]` | — | — | `<FASE>` | `<ESTADO INICIAL>` | `<PERFIL>` | T-001 |
| 2 | `<FASE>` | `<ESTADO>` | `<EVENTO>` | `<campo>=<VALOR>` | `<FASE>` | `<ESTADO>` | `<PERFIL>` | T-002 |
| … | | | | | | | | |

Tests de validación fallida: <lista de T-NNN>.
Tests de vistas genéricas de solo lectura: <lista de T-NNN>.
Tests **manuales** (no automatizables, §4.1): <lista de T-NNN, o «ninguno»>.

---

## T-001 — <nombre corto y descriptivo>

**Origen ESC:** ESC-001 (o `—`)
**Perfil:** `<PERFIL>` (login `<login>`)
**Desde:** `<FASE>` / `<ESTADO>` (o `[*]` en el arranque)
**Evento:** `<EVENTO>` — botón «<título del botón>» (o `—` en el arranque)
**Hasta:** `<FASE>` / `<ESTADO>` (o `[*]` en un `DELETE`)
**Tipo:** happy | error | solo-lectura
**Manual:** no (o `sí — <motivo>` si algún paso no es automatizable, §4.1)

- **Given** <situación de partida: quién es el usuario, qué perfil tiene, dónde está el expediente y qué ve>.
- **When** <la acción concreta: qué datos introduce y qué botón pulsa>.
- **Then** <el resultado observable principal: a qué fase y estado llega, qué muestra la cabecera>.
- **And** <lo demás que debe comprobarse: qué documento se ha generado, qué registro se ha creado, qué paneles y botones ofrece la nueva pantalla>.

---

## T-002 — <nombre corto y descriptivo>

…
```

Reglas de forma:

- Numeración `T-NNN` → §2.1.
- La cabecera de cada test lleva **los siete campos** (`Origen ESC`, `Perfil`, `Desde`, `Evento`, `Hasta`, `Tipo`, `Manual`), uno por línea y siempre en ese orden; un campo que no aplica se escribe `—` y **MUST NOT** omitirse la línea; `Manual` nunca es `—` (`no` o `sí — <motivo>`).
- Los pasos van en `Given` / `When` / `Then` / `And` o en `Dado` / `Cuando` / `Entonces` / `Y`, **un solo idioma en todo el fichero**.
- Cada test es **autosuficiente**: su `Given` describe entero el punto de partida y cómo se llega a él, sin depender de otro test.
- Los títulos de botones, paneles y campos van **entre comillas angulares** y **MUST** coincidir literalmente con los `title` de los `views.xml` y del `domains.xml` del diseño.

### 4.1 El campo `Manual` — tests que necesitan una persona

Declara si el test se ejecuta **entero** sin intervención humana; **MUST** escribirse siempre.

- `Manual: no` — caso normal: todo el test es pilotable en el navegador.
- `Manual: sí — <motivo>` — algún paso exige **algo que no vive en el navegador**: hoy, la **firma en cliente con AutoFirma** (aplicación de escritorio + certificado en la máquina de quien firma).
- **MUST NOT** marcarse `sí` porque el test sea largo o su locator difícil: es solo para lo que **ninguna** automatización puede hacer.
- El `<motivo>` **MUST** ser concreto y nombrar el paso (es la instrucción para quien lo ejecute a mano).
- Un test manual **cuenta igual** para la cobertura de §3: su `Then` comprueba la fase y el estado de llegada.
- **MUST** acotarse: si la transición **anterior** a la firma se prueba sin firmar, va en su propio test `Manual: no` y el manual cubre solo el tramo con certificado.

Aguas abajo (no es del diseñador): `/sdd-debug-with-test-e2e-desc` los marca `- [-]` y los salta; `/sdd-create-tests-e2e` los persiste con el tag `@manual`, excluido por defecto.

> **Ejemplo** (ilustrativo, NO normativo): `**Manual:** sí — el paso «Firmar» abre AutoFirma__!! y exige el certificado del interesado en su máquina.`

---

## 5. Checklist de los tests E2E

El diseñador lo aplica antes de dar el diseño por terminado; el verificador lo reaplica.

**Actores y datos** (§2)

- [ ] ¿Tabla de **actores** al inicio, con sus seis columnas, para **cada** usuario que inicia sesión, todos existentes en `usuarios-demo.xml` (o con su alta en «Notas y supuestos» y en la tabla de ficheros)?
- [ ] ¿Perfiles cuadrados con los `<acl>` del diseño y security, y el del estado inicial de un origen que cuenta al crear (`<acl>` del trámite, de la versión activa o security)?
- [ ] ¿Juego de datos válido por cada fase que pide datos, coherente con el validador?

**Cobertura** (§3)

- [ ] **MODIFICACIÓN:** ¿lo siguiente hasta validación fallida medido **solo sobre el delta**, con un test de **no-regresión** por camino existente atravesado?
- [ ] ¿Un test por **cada fila** de la tabla de transiciones (arranque, `DELETE` y cada rama con su guarda) y **por perfil** si la disparan varios?
- [ ] ¿Se mencionan **todos** los estados, y cada `closed` tiene su test de vista genérica en solo lectura con solo el botón de salir?
- [ ] ¿Al menos un test de vista genérica de solo lectura de un estado abierto con `profile`, cuyo `Given` dice **por qué bandeja** se entra (§3.2)?
- [ ] ¿Un test de **validación fallida** por pareja (estado, evento) con reglas, y **ninguno** para `rules { }` vacío ni `DELETE`?
- [ ] ¿Cada `ESC-NNN` aparece en el `Origen ESC` de al menos un test?

**Forma** (§2.1, §4, §4.1)

- [ ] ¿`T-NNN` de tres dígitos, global, sin huecos, desde el **primer libre de la carpeta espejo** (`001` solo si no tiene ningún `t-*.desc.md`)?
- [ ] ¿Cada test lleva los **siete** campos de cabecera, en orden, sin omitir línea?
- [ ] ¿`Manual` es `no` o `sí — <motivo concreto>` (nunca `—`), `sí` **exactamente** en los tests con un paso no automatizable, y los `sí` cuadran con la línea «Tests manuales»?
- [ ] ¿Cada test es autosuficiente, con su `Given` entero?
- [ ] ¿Cada `Then` comprueba **fase y estado de llegada** (camino feliz) o el mensaje **y** que **no** ha transicionado (validación fallida)?
- [ ] ¿Los títulos de botones, paneles y campos coinciden literalmente con los del diseño?
- [ ] ¿Ningún selector, comando de navegador, nombre de vista generado, clase Java ni regla del DSL?
- [ ] ¿«Cobertura de transiciones» cuadra fila a fila con la del `design.md` (modificación: el delta, as-is si `*(sin cambios)*`) y cada fila cita un `T-NNN` existente?
