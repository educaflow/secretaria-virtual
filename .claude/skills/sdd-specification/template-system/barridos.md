# Barridos de completitud (subagentes)

Esta tabla **declara** los barridos de esta plantilla; cómo los lanza el motor (etapas en orden, paralelo dentro de cada una, contrato por la columna «Contrato de salida») → `../SKILL.md` §6.4; el prompt de cada subagente → `../prompts/barrido-completitud.md`.

- **Etapa A — cobertura**: primero, porque una HU o un ESC aceptados dan material nuevo al resto.
- **Etapa B — calidad y reglas**: sobre la spec ya completada con lo aceptado en A.

| Etapa | Barrido | Una instancia por cada… | Sobre qué piensa (iteración interna del subagente) | Catálogo | Contrato de salida |
|---|---|---|---|---|---|
| A | **historias-escenarios** | toda la spec (**instancia única**) | Cruza Actores, Pantallas, acciones y estados de los `entity-*.md`, Seguridad y `VAL-`/`RUI-` contra las HU/ESC existentes: qué declarado no lo ejercita ningún escenario. Propone la HU o el ESC que falta **con sus pasos redactados** conforme a «Historias de usuario» del `README.md`. | `catalogos/catalogo-historias-escenarios.md` | historias-escenarios |
| B | **pasos-escenarios** | historia de usuario (`HU-NNN`) del índice | ESC a ESC y paso a paso: (1) **granularidad**; (2) **pasos que faltan** (inicio de sesión, preparación, valores concretos, pulsación, respuesta literal); (3) **autosuficiencia** (nada presupone estado fuera de «Recursos y datos iniciales» y los datos de demo). Propone los pasos que sustituyen o se insertan. | `catalogos/catalogo-pasos-escenario.md` | pasos-escenarios |
| B | **validaciones-restricciones** | fichero `entity-*.md` | **Primero** la obligatoriedad campo a campo de cada `AllowProperties` (→ catálogo); **después**, campo a campo × acción a acción, las cuatro tablas del catálogo. Clasifica: siempre → `RES-`; anclada a una acción → `VAL-`. Propone `condición`/`mensaje`/`actor` cuando apliquen. | `catalogos/catalogo-validaciones.md` | reglas |
| B | **reglas-negocio** | fichero `entity-*.md` | Acción a acción y transición a transición (→ `README.md` «Reglas de negocio»). Propone la `fase` y, si aplican, `estado`/`condición`. | `catalogos/catalogo-reglas-negocio.md` | reglas |
| B | **campos-calculados** | fichero `entity-*.md` | Campo a campo (→ `README.md` «Campos calculados»): un campo que nadie envía en `Input AllowProperties` pero aparece en pantallas/escenarios es candidato. Propone `momento`/`sobreescribible`/`cálculo`. | `catalogos/catalogo-campos-calculados.md` | reglas |
| B | **reglas-ui** | fichero `screen-*.md` | Vista a vista del árbol y, dentro, sus campos, paneles y botones, considerando roles y estados (→ `README.md` «Reglas de UI»). Propone el `disparador` y, si aplican, `condición`/`actor`. | `catalogos/catalogo-reglas-ui.md` | reglas |

Reglas propias de esta plantilla:

- **CRITICAL** — lo obvio cuenta igual que lo complejo → `README.md` «Lo obvio pesa tanto como lo complicado».
- Los pasos de escenario propuestos cumplen `README.md` «Historias de usuario».
- **historias-escenarios** propone HU/ESC nuevos solo para **cubrir lo ya declarado** (una pantalla sin escenario, un actor con acceso sin historia, una validación sin escenario de error…).
- Frontera entre familias → `README.md` «Reglas de UI» (**Criterio:**); ante la duda, una sola vez, en la familia de su **efecto real**.
- **Iniciativas que modifican** (línea `**Modifica:**`): sobre un fichero `**Modelo existente:** sí` / `**Pantalla existente:** sí`, candidatas **solo del delta declarado**; **MUST NOT** re-especificar comportamiento preexistente.
  Excepción: **historias-escenarios** SÍ **MUST** proponer al menos un `ESC-` de **no-regresión** por cada pantalla/flujo existente que el delta roce (p. ej. «el flujo principal de la pantalla modificada sigue funcionando con el campo nuevo vacío»).

Lo que esta plantilla fija del contrato de los subagentes (`../prompts/barrido-completitud.md`):

- **Perfil del rol**: analista funcional experto en sistemas de gestión con modelos, pantallas de mantenimiento maestro-detalle y permisos por centro.
- **Tipos** del contrato `reglas`: `RES` | `VAL` | `RN` | `CC` | `RUI`.
- **`elemento`**: `entidad: <Entidad> — campo: <campo>`, `entidad: <Entidad> — acción: <Acción> — campo: <campo>` (si la regla no toca ningún campo se omite `— campo: <campo>`) o `pantalla: <pantalla> — vista: <vista>` (con `<pantalla>` y `<vista>` como en el ID `RUI-`).
- **Atributos** por tipo: `condición`, `mensaje`, `actor` (`RES`, `VAL`); `fase`, `estado`, `condición` (`RN`); `momento`, `sobreescribible`, `cálculo` (`CC`); `disparador`, `condición`, `actor` (`RUI`).
- **Datos de prueba** de los pasos: solo los usuarios y centros de demo y `admin` / `admin` → `README.md` «Historias de usuario».

Ejemplos de candidatas:

- ✅ CORRECTO (regla): `{"id":"C-001","tipo":"VAL","elemento":"entidad: Correo — acción: Crear — campo: para","regla":"La dirección del «para» tiene formato de correo válido","atributos":{"mensaje":"El «para» debe tener el formato usuario@dominio.com"},"origen_catalogo":"El campo A debe cumplir el formato F","motivo":"El campo «para» es una dirección de correo y ningún VAL- valida su formato"}`
- ✅ CORRECTO (escenario que falta): `{"id":"C-001","tipo":"ESC","pertenece_a":"HU-003","titulo":"El supervisor no ve los correos de otro centro","pasos":["El administrador inicia sesión con usuario «admin» y contraseña «admin».","Abre la pantalla de administración de correos.","Pulsa «Nuevo correo».","Rellena el destinatario con el DNI «95591733F», el «para» con «alumno1@mislata.es», el asunto «Aviso Batoi» y el cuerpo «texto», y elige el centro «CIPFP Batoi».","Pulsa «Guardar».","Cierra sesión.","El supervisor «supervisor1@mislata.es» inicia sesión con contraseña «demo1234».","Abre la pantalla de correos de su centro.","El sistema no muestra el correo «Aviso Batoi»."],"origen_catalogo":"Alcance multicentro","motivo":"Seguridad declara alcance por centro para el Supervisor pero ningún escenario lo prueba"}`
- ✅ CORRECTO (estado que el escenario no crea): `{"id":"C-001","escenario":"ESC-004","problema":"depende_del_estado","ubicacion":"paso 2","propuesta":["El administrador abre la pantalla de administración de correos.","Pulsa «Nuevo correo».","Rellena el destinatario con el DNI «95591733F», el «para» con «destino-invalido@example.com», el asunto «Aviso» y el cuerpo «texto», y elige el centro «CIPFP Mislata».","Pulsa «Guardar».","El sistema intenta el envío, falla y el correo queda en estado FAIL."],"origen_catalogo":"Dependencias del estado de la base de datos","motivo":"El paso 2 abre un correo en FAIL que nadie ha creado dentro del escenario"}`
- ❌ INCORRECTO: `{"tipo":"VAL","elemento":"acción: Crear — campo: para",…}` (falta la entidad: se agruparía con el campo homónimo de otra entidad), `{"tipo":"VAL","regla":"validar en validateInsert…"}` (vocabulario técnico), pasos con el usuario `pepe@test.com` (cuenta inventada, no es de los datos de demo).
