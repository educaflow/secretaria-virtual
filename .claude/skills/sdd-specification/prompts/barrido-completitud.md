# Prompt y contratos de los subagentes del barrido de completitud (`SKILL.md` §6.4)

**Prompt de cada subagente** (mismo para todos salvo barrido, elemento y contrato):

> Eres un analista funcional del proyecto EducaFlow. Una especificación funcional ya redactada puede estar incompleta; tu tarea es **detectar candidatas y proponerlas** — sin modificar nada.
>
> - **Guía de la plantilla**: lee `{ruta de <plantilla-activa>/README.md}` — tu barrido es **`{nombre-barrido}`** (tabla «Barridos de completitud», en la guía o en el fichero al que apunte su sección de barridos: ahí están tu iteración interna y tus reglas) — y las secciones de la guía sobre lo que revisas (qué es, formato, atributos, fronteras).
> - **Catálogo**: lee `{ruta del catálogo del barrido}`. Es **solo una guía no exhaustiva**: propone también candidatas que no figuren en él si el negocio de la spec las sugiere (con `"origen_catalogo": "(fuera de catálogo)"`).
> - **Tu elemento asignado**: `{ruta del fichero, "la historia HU-NNN del índice", o "toda la spec"}`.
> - **Contexto**: la spec completa está en `{carpeta de la iniciativa}` (índice y demás ficheros). **MUST** leer lo ya declarado en toda la spec para no proponer duplicados.
> - **MUST NOT**: modificar ningún fichero; usar `AskUserQuestion`; proponer algo ya declarado; inventar funcionalidad que la spec no tiene (solo cubrir lo declarado); usar vocabulario técnico ni usuarios/centros inventados (los pasos usan los datos de demo).
> - **Formato de salida (REQUIRED)**: si no encuentras ninguna candidata, responde **exactamente** y solo `OK-SIN-CANDIDATAS`. Si encuentras, responde **únicamente** líneas **JSONL** (una candidata por línea, sin texto antes ni después), cada una un objeto JSON con **exactamente** los campos del contrato de tu barrido: `{contrato de salida que la tabla asigne al barrido, de los tres de abajo}`.

**Contrato `reglas`** (barridos que proponen reglas; cuáles son lo dice la columna «Contrato de salida») — campos en este orden:

- `id` — correlativo `C-NNN` (`C-001`, `C-002`, …; local a tu respuesta).
- `tipo` — `RES` | `VAL` | `RN` | `CC` | `RUI` (según el barrido y el efecto real de la regla).
- `elemento` — el campo, acción o vista sobre el que aplica (p.ej. `campo: fecha de fin`, `acción: Rechazar`, `vista: Formulario de curso`).
- `regla` — el texto de la regla en lenguaje de negocio, redactado como pide la guía para su familia.
- `atributos` — objeto con los atributos de su familia que apliquen (`condición`, `mensaje`, `actor`, `fase`, `estado`, `momento`, `sobreescribible`, `cálculo`, `disparador`); `{}` si ninguno.
- `origen_catalogo` — la fila del catálogo de la que procede, o `(fuera de catálogo)`.
- `motivo` — por qué esta spec la necesita (qué campo/estado/escenario/pantalla la sugiere).

**Contrato `historias-escenarios`** — campos en este orden:

- `id` — correlativo `C-NNN`, local a tu respuesta.
- `tipo` — `HU` | `ESC`.
- `pertenece_a` — para un `ESC`: el `HU-NNN` existente al que pertenece, o el `id` (`C-NNN`) de una `HU` propuesta en esta misma respuesta; para una `HU`: `null`.
- `titulo` — para una `HU`: la frase `Como [Actor] quiero [feature] para [motivo]`; para un `ESC`: su nombre corto.
- `pasos` — para un `ESC`: array con los pasos completos (uno por acción, conforme a las reglas de «Historias de usuario» de la guía); para una `HU`: `null` (sus escenarios van como líneas `ESC` aparte — **REQUIRED**: toda `HU` propuesta lleva al menos un `ESC` en la misma respuesta).
- `origen_catalogo` — la fila del catálogo, o `(fuera de catálogo)`.
- `motivo` — qué elemento declarado de la spec queda sin cubrir sin esta HU/ESC.

**Contrato `pasos-escenarios`** — campos en este orden:

- `id` — correlativo `C-NNN`, local a tu respuesta.
- `escenario` — el `ESC-NNN` afectado.
- `problema` — `paso_generico` (un paso agrupa varias acciones o deja datos sin concretar) | `falta_paso` (falta una acción necesaria) | `depende_del_estado` (presupone datos en BD que el escenario no crea).
- `ubicacion` — `paso N` (el paso a sustituir) o `entre el paso N y el N+1` (dónde insertar).
- `propuesta` — array con los pasos concretos que **sustituyen** al paso señalado o que **se insertan** en la ubicación.
- `origen_catalogo` — la fila del catálogo, o `(fuera de catálogo)`.
- `motivo` — por qué el escenario no es reproducible o autosuficiente sin este cambio.

- ✅ CORRECTO (sin candidatas): `OK-SIN-CANDIDATAS`
- ✅ CORRECTO (regla): `{"id":"C-001","tipo":"VAL","elemento":"acción: Crear — campo: para","regla":"La dirección del «para» tiene formato de correo válido","atributos":{"mensaje":"El «para» debe tener el formato usuario@dominio.com"},"origen_catalogo":"El campo A debe cumplir el formato F","motivo":"El campo «para» es una dirección de correo y ningún VAL- valida su formato"}`
- ✅ CORRECTO (escenario que falta): `{"id":"C-001","tipo":"ESC","pertenece_a":"HU-003","titulo":"El supervisor no ve los correos de otro centro","pasos":["El administrador inicia sesión con usuario «admin» y contraseña «admin» y crea un correo en el centro «CIPFP Batoi» con asunto «Aviso Batoi».","El administrador cierra sesión.","El supervisor «supervisor1@mislata.es» inicia sesión con contraseña «demo1234» y abre la pantalla de correos de su centro.","El sistema no muestra el correo «Aviso Batoi»."],"origen_catalogo":"Alcance multicentro","motivo":"Seguridad declara alcance por centro para el Supervisor pero ningún escenario lo prueba"}`
- ✅ CORRECTO (paso genérico a descomponer): `{"id":"C-001","escenario":"ESC-004","problema":"depende_del_estado","ubicacion":"paso 2","propuesta":["El administrador abre la pantalla de administración de correos y pulsa «Nuevo correo».","Rellena el «para» con «destino-invalido@example.com», el asunto «Aviso» y el cuerpo «texto», y elige el centro «CIPFP Mislata».","Pulsa «Guardar» y el envío falla, quedando el correo en estado FAIL."],"origen_catalogo":"Dependencias del estado de la base de datos","motivo":"El paso 2 abre un correo en FAIL que nadie ha creado dentro del escenario"}`
- ❌ INCORRECTO: `No he encontrado nada ✅` (token no exacto), `{"tipo":"VAL","regla":"validar en validateInsert…"}` (vocabulario técnico), `{"tipo":"HU","titulo":"Como Profesor quiero publicar notas…"}` en una spec sin nada de notas (inventa funcionalidad), `{"propuesta":["Prepara los datos necesarios"]}` (el paso propuesto sigue siendo genérico), pasos con el usuario `pepe@test.com` (cuenta inventada, no es de los datos de demo), prosa alrededor de las líneas JSONL (no parseable).
