# Parte del diseño — los tests E2E

Contrato de **`design/test-e2e-desc.md`**: cómo se materializan los `ESC-NNN` de la especificación en tests Given/When/Then, la cobertura obligatoria, los datos de demo, la plantilla, la trazabilidad y el checklist.

Lo escribe el **diseñador**, **siempre** (un tipo de expediente siempre tiene una máquina de estados que recorrer); lo lee el **verificador** (`validacion.md` §2 bloque L) y el **corrector** solo si un fallo afecta a este fichero.

**CRITICAL — contrato fijo hacia abajo.**
`/sdd-implementer` lo propaga a `implementation/`, `/sdd-debug-with-test-e2e-desc` lo descompone en un `t-NNN-<slug>.desc.md` autocontenido por test y lo ejecuta contra la aplicación real, y `/sdd-create-tests-e2e` persiste como regresión los que pasan.
Por eso su forma —numeración `T-NNN`, bloque de cabecera de cada test, actores con credenciales— **MUST** respetarse al pie de la letra: cambiarla rompe los skills de aguas abajo.

Regla de generalidad (placeholders de `design-contract.md` §0.1; ejemplos en bloque `> **Ejemplo** (ilustrativo, NO normativo):`; el fichero producido sí es concreto) → `README.md` §0.

---

## 1. Qué es y qué no es

- Es una descripción en **lenguaje de negocio**: lo que una persona hace en la aplicación y lo que la aplicación responde.
- **MUST NOT** contener código Playwright, comandos `playwright-cli`, selectores CSS, XPath ni nombres de vista generados (`exp-<Entidad>-<FASE>-<ESTADO>-form`): la traducción a navegador la hace `/sdd-debug-with-test-e2e-desc`.
- **MUST NOT** contener código Java ni referencias a clases, métodos o reglas del DSL.
  Un test nombra **lo que el usuario ve**: título del botón, del panel, nombre del campo tal como aparece en el formulario, texto de la cabecera.
- Única nomenclatura técnica admitida, y **REQUIRED**: la de la máquina de estados —`<FASE>`, `<ESTADO>`, `<EVENTO>`, `<PERFIL>`—, porque es lo que hace verificable el test.

- ✅ CORRECTO: `**When** pulsa el botón «<título del botón>» (evento <EVENTO>).`
- ❌ INCORRECTO: `await page.getByRole('button', {name: '...'}).click()`; `se invoca trigger<Evento>()`; `la vista exp-<Entidad>-<FASE>-<ESTADO>-CREADOR-form muestra…`

---

## 2. Actores y datos de demo

Los tests corren contra la aplicación real con datos de demo.
El diseñador **MUST** leer `src/main/resources/data-demo/input/usuarios-demo.xml` y `centros-demo.xml` y **usar los que ya existen**, y **MUST** cuadrarlos con los perfiles de `design-contract.md` §14: los `<acl>` de los ficheros maestros que él escribe más los de security (`AceProfileGlobal.xml`, `AceProfileTipoUsuarioTramite.xml`); la demo no asigna perfiles por su cuenta.

Reglas:

- **REQUIRED — tabla de actores.** El fichero **MUST** empezar con una tabla de **todos** los actores que algún test usa para iniciar sesión: `login`, `contraseña`, tipo de usuario o cargo, centro, `<PERFIL>` y **de dónde sale** (`<acl>` del trámite, `<acl>` del tipo, o security `AceProfileGlobal`/`AceProfileTipoUsuarioTramite`).
  `/sdd-debug-with-test-e2e-desc` hace login real con esas credenciales: un actor que inicia sesión sin fila es un **fallo de cobertura**.
- **MUST** usarse logins y contraseñas que existan en `usuarios-demo.xml`; **MUST NOT** inventarse un usuario.
  Si ninguno encaja con un perfil del tipo, el diseño **MUST** declararlo en «Notas y supuestos» y **MUST** incluir la fila `Modificar` sobre el fichero de demo en la tabla de ficheros del `design.md`.
- **MUST** usarse un solo **centro** de demo, salvo que la especificación exija probar el aislamiento multicentro: entonces un actor de otro centro y un test que compruebe que **no** ve el expediente.
- Todos los actores **MUST** pertenecer al centro del expediente bajo prueba, salvo ese test de aislamiento y `admin`, que ve cualquier centro.
- **REQUIRED — juego de datos válido.** Tras la tabla de actores, **por fase** que pida datos, un juego de datos válido (campo → valor) que los tests del camino feliz reutilizan; valores concretos y coherentes con el modelo y con el validador.
- Si el tipo **firma en cliente** (AutoFirma), los tests que la ejerzan **MUST** declarar como precondición un certificado válido cuyo DNI coincide con el que `triggerInitialEvent` deja en el expediente, **MUST** advertir de que se firma en la máquina del usuario y **MUST** llevar `**Manual:** sí — <motivo>` (§4.1).
- Si el tipo requiere **ficheros adjuntos**, el juego de datos **MUST** describir el fichero (tipo y tamaño aproximado) sin ninguna ruta del sistema de ficheros.

> **Ejemplo** (ilustrativo, NO normativo) de fila de la tabla de actores, con nombres inventados:
>
> | Login | Contraseña | Tipo / Cargo | Centro | Perfil | Origen del perfil |
> |---|---|---|---|---|---|
> | `ejemplo1@centro-x.es` | `clave-demo` | tipo de usuario `EJEMPLO_TIPO` | `CENTRO-X` | `CREADOR` | `<acl>` del trámite |

### 2.1 Numeración de los `T-NNN` — desde el primer número libre del destino

Los `T-NNN` son de **tres dígitos**, **globales al fichero** y **sin huecos**; de dónde arrancan depende de la carpeta de tests de la versión:

- **Carpeta vacía o inexistente** (trámite nuevo, versión nueva): empiezan en `001`.
- **Carpeta con tests persistidos** (iniciativa de **MODIFICACIÓN**, §3): empiezan en el **primer `T-NNN` libre** de esa carpeta.

**CRITICAL — aquí es el único punto del pipeline donde se puede evitar el choque; no vale renumerar después.**
Motivo: los `T-NNN` viajan intactos al nombre de fichero de los tests persistidos (`t-NNN-<slug>.desc.md` / `.spec.ts`), que varias iniciativas comparten sobre la misma versión, y ni `/sdd-debug-with-test-e2e-desc` (copia verbatim) ni `/sdd-create-tests-e2e` (tiene prohibido renumerar) pueden reasignarlos.

La carpeta de tests de la versión es su **espejo**: la ruta de la fila `Carpeta de la versión` del `design.md` con el prefijo `src/main/java/com/educaflow/` sustituido por `src/test/e2e/`.
El diseñador **MUST** listarla (nunca escribirla) antes de numerar:

```bash
ls src/test/e2e/tramites/…/<vN>/t-*.desc.md 2>/dev/null
```

Primer libre = el siguiente al mayor `NNN` que aparezca; si no hay ninguno, `001`.
**MUST NOT** rellenarse un hueco dejado por un test retirado: el bloque de esta iniciativa arranca por encima de **todos** los existentes y es contiguo.

- ✅ CORRECTO: la carpeta tiene `t-001…t-012`; el delta describe 3 tests → `T-013`, `T-014`, `T-015`.
- ❌ INCORRECTO: la carpeta tiene `t-001…t-012` y el delta numera `T-001`, `T-002`, `T-003` (choca con tres ficheros ya persistidos de otra iniciativa).

---

## 3. Cobertura obligatoria

Se mide contra **dos** fuentes, ambas obligatorias: la especificación (los `ESC-NNN`) y el propio diseño (tabla de transiciones y tablas de estados).

**CRITICAL — iniciativa de MODIFICACIÓN** (el `design.md` lleva la fila «Modificación de» en «Identidad del trámite y del tipo»; README §4.2 y §5): §3.1, §3.2 y §3.3 se miden **solo sobre el delta**, no sobre la máquina de estados entera.

- **Universo a cubrir**: transiciones, estados, perfiles y parejas (estado, evento) que el delta **añade o cambia**, más lo que el delta **rompería si estuviera mal** (estados de origen y destino de cada transición tocada y las pantallas modificadas).
- Si «Máquina de estados» del `design.md` dice `*(sin cambios)*`, la tabla de transiciones de referencia es la del **as-is** (el `TipoExpedienteInstance.xml` real de la versión modificada) y de ella **solo** se cubre lo que el delta toca.
- **MUST NOT** describirse tests de transiciones, estados o validaciones que el delta no toca: re-probar lo intacto es re-especificarlo, y la spec ya lo excluyó.
- **REQUIRED — no-regresión.** **MUST** haber al menos un test por cada **camino existente que el delta atraviesa** (el flujo principal que pasa por un estado o pantalla modificados, ejercitado como antes del cambio).
- §3.4 se aplica **igual**: la spec de una modificación ya es un delta, así que cubrir sus escenarios es cubrir el delta.

### 3.1 Un test por **transición** y por **perfil**

- **MUST** haber al menos un test por **cada fila de la tabla de transiciones** de «Máquina de estados» del `design.md`, **incluidas** la del arranque (`[*] → estado inicial`) y las de `DELETE` (`<ESTADO> → [*]`).
- Un evento que **ramifica** produce **un test por rama**: una fila de la tabla por guarda, un test por fila.
- **CRITICAL — y por perfil.** Si una misma transición la puede disparar **más de un perfil** (el estado tiene botón para ese evento en los forms de varios `<PERFIL>`), **MUST** haber **un test por cada perfil**: son dos caminos de autorización distintos.
- Cada test **MUST** nombrar: el `<PERFIL>` con el que actúa el usuario y su login, la `<FASE>` y el `<ESTADO>` de partida, el `<EVENTO>` **y el título del botón que lo dispara**, los datos que introduce, y la `<FASE>`/`<ESTADO>` de llegada.
- Un evento que **no cambia de estado** también necesita test: el Then comprueba que el expediente **sigue** en el mismo estado y qué ha cambiado (un PDF generado, un campo asignado).

### 3.2 Todos los estados, incluidos los `closed`

- **MUST** mencionarse **todos** los estados del tipo: un estado al que no llega ninguna transición probada es un estado sin cobertura.
- Cada estado `closed` **MUST** tener su test de llegada **y** la comprobación de que su **vista genérica** se abre en **solo lectura**, con el único botón de salida y sin ningún evento disponible.
- **MUST** haber al menos un test de la **vista genérica de solo lectura** de los estados **abiertos** con `profile`: se entra por una **bandeja cuyo perfil no es el del estado** (no hay form para ese perfil), se ve todo en solo lectura, solo el botón de salir, y el expediente no cambia de estado (red de seguridad `X1`, `vistas.md` §4).
  **CRITICAL — se describe por BANDEJA, no por usuario**: la vista la elige el perfil que fija el `action-view` de la bandeja de entrada, no los perfiles de quien mira (el perfil real se comprueba después, al disparar el evento), así que el `Given` **MUST** decir **por qué bandeja se entra**.
  - ❌ INCORRECTO: «un usuario sin el perfil abre el expediente»: ese mismo usuario, entrando por la bandeja del perfil del estado, vería la vista completa **con** sus botones.

### 3.3 Validaciones fallidas

- **MUST** haber al menos un test de **validación fallida** por **cada pareja (estado, evento) con reglas** en el validador: el usuario deja vacío un campo obligatorio o mete un valor inválido, y el sistema **no transiciona**.
- Su Then **MUST** comprobar dos cosas: que se muestra el mensaje de error **y** que el expediente **sigue** en el estado de partida.
- Una pareja con muchas reglas puede resolverse en **un solo test** con una lista de variantes en el `And`, cada una con el campo y el motivo; las reglas que la spec distinga como `ESC-NNN` de error **MUST** ir en tests separados.
- Las parejas con validador `rules { }` vacío y el evento `DELETE` (exento de validación) **MUST NOT** tener test de validación fallida.

### 3.4 Trazabilidad con la especificación

- **MUST** haber al menos un test por cada `ESC-NNN`: cada uno aparece en el campo `Origen ESC` de **al menos un** test.
- Un escenario con ramas condicionales puede dar **varios** tests (uno por rama); un test puede materializar **varios** escenarios.
- Un test que cubre una transición que **ningún** escenario describe lleva `Origen ESC: —` y es legítimo (§3.1 es más exigente que la spec); **MUST NOT** quedar ningún `ESC-NNN` sin test.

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

- Numeración `T-NNN` → §2.1; es lo que `/sdd-debug-with-test-e2e-desc` usa para nombrar cada `t-NNN-<slug>.desc.md`.
- La cabecera de cada test lleva **los siete campos** (`Origen ESC`, `Perfil`, `Desde`, `Evento`, `Hasta`, `Tipo`, `Manual`), uno por línea y siempre en ese orden; un campo que no aplica se escribe `—` y **MUST NOT** omitirse la línea; `Manual` nunca es `—` (`no` o `sí — <motivo>`).
- Los pasos van en `Given` / `When` / `Then` / `And` o en `Dado` / `Cuando` / `Entonces` / `Y`, **un solo idioma en todo el fichero**.
- Cada test es **autosuficiente**: su `Given` describe entero el punto de partida y cómo se llega a él, sin depender de otro test.
- Los títulos de botones, paneles y campos van **entre comillas angulares** y **MUST** coincidir literalmente con los `title` de los `views.xml` y del `domains.xml` del diseño.

### 4.1 El campo `Manual` — tests que necesitan una persona

Declara si el test se puede ejecutar **entero** sin intervención humana; decide qué pasa con el test aguas abajo, así que **MUST** escribirse siempre y con criterio.

- `Manual: no` — caso normal: todo el test es pilotable en el navegador.
- `Manual: sí — <motivo>` — algún paso exige **algo que no vive en el navegador**: hoy, la **firma en cliente con AutoFirma** (aplicación de escritorio + certificado en la máquina de quien firma).

Reglas:

- **MUST NOT** marcarse `sí` porque el test sea largo, tenga muchos tramos o su locator sea difícil: eso es trabajo del ejecutor; la marca es para lo que **ninguna** automatización puede hacer.
- El `<motivo>` **MUST** ser concreto y nombrar el paso: es la instrucción para quien ejecute el test a mano.
- Un test manual **cuenta igual** para la cobertura de §3: su `Then` comprueba la fase y el estado de llegada.
- **MUST** acotarse el alcance: si la transición **anterior** a la firma se puede probar sin firmar, va en su propio test `Manual: no`, y el manual cubre solo el tramo que necesita el certificado.

Aguas abajo (el diseñador no lo gestiona, pero lo declara): `/sdd-debug-with-test-e2e-desc` escribe esos tests como `- [-]` en su índice y los salta; `/sdd-create-tests-e2e` los persiste como `.spec.ts` con el tag `@manual`, que la suite **excluye por defecto** (también en CI/CD).

> **Ejemplo** (ilustrativo, NO normativo): `**Manual:** sí — el paso «Firmar» abre AutoFirma__!! y exige el certificado del interesado en su máquina.`

---

## 5. Checklist de los tests E2E

El diseñador lo aplica antes de dar el diseño por terminado; el verificador lo reaplica.

**Actores y datos** (§2)

- [ ] ¿Tabla de **actores** al inicio, con sus seis columnas, para **cada** usuario que inicia sesión?
- [ ] ¿Todos los logins y contraseñas existen en `usuarios-demo.xml` (o su alta consta en «Notas y supuestos» y en la tabla de ficheros)?
- [ ] ¿Los perfiles cuadran con los `<acl>` del diseño y con security, y el del estado inicial sale de un origen que cuenta al crear (`<acl>` del trámite, de la versión activa o security)?
- [ ] ¿Juego de datos válido por cada fase que pide datos, coherente con el validador?

**Cobertura** (§3)

- [ ] **MODIFICACIÓN:** ¿los ítems siguientes hasta validación fallida se han medido **solo sobre el delta**, con un test de **no-regresión** por cada camino existente que el delta atraviesa?
- [ ] ¿Un test por **cada fila** de la tabla de transiciones, arranque y `DELETE` incluidos?
- [ ] ¿Un test por cada rama de un evento ramificado, con su guarda?
- [ ] ¿Un test **por perfil** en cada transición que disparan **varios perfiles**?
- [ ] ¿Se mencionan **todos** los estados, incluidos los `closed` y los sin eventos?
- [ ] ¿Cada `closed` tiene su test de vista genérica en solo lectura, con el único botón de salir?
- [ ] ¿Al menos un test de vista genérica de solo lectura de un estado abierto con `profile`, cuyo `Given` dice **por qué bandeja** se entra (§3.2)?
- [ ] ¿Un test de **validación fallida** por pareja (estado, evento) con reglas, y **ninguno** para `rules { }` vacío ni `DELETE`?
- [ ] ¿Cada `ESC-NNN` aparece en el `Origen ESC` de al menos un test?

**Forma** (§2.1, §4, §4.1)

- [ ] ¿`T-NNN` de tres dígitos, global, sin huecos, desde el **primer libre de la carpeta espejo** (`001` solo si no tiene ningún `t-*.desc.md`)?
- [ ] ¿Cada test lleva los **siete** campos de cabecera, en orden, sin omitir línea?
- [ ] ¿`Manual` es `no` o `sí — <motivo>` (nunca `—`), en `sí` **exactamente** en los tests con un paso no automatizable, con motivo concreto?
- [ ] ¿Los `Manual: sí` figuran en la línea «Tests manuales» de la cobertura y cuadran con las cabeceras?
- [ ] ¿Cada test es autosuficiente, con su `Given` entero?
- [ ] ¿Cada `Then` de camino feliz comprueba **fase y estado de llegada**?
- [ ] ¿Cada `Then` de validación fallida comprueba el mensaje **y** que **no** ha transicionado?
- [ ] ¿Los títulos de botones, paneles y campos coinciden literalmente con los del diseño?
- [ ] ¿Ningún selector, comando de navegador, nombre de vista generado, clase Java ni regla del DSL?
- [ ] ¿La tabla «Cobertura de transiciones» cuadra fila a fila con la del `design.md` (en modificación: con el delta, as-is donde diga `*(sin cambios)*`), y cada fila referencia un `T-NNN` que existe?
