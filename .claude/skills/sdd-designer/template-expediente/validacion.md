# Reglas de verificación del diseño de un tipo de expediente

Define qué cuenta como fallo en el diseño: la **validación mecánica** de cada artefacto materializado (§1) y las **comprobaciones semánticas** de coherencia, cobertura y seguridad (§2).
Lo aplica el **verificador** sobre `design/`; el **corrector** lee en cada comprobación por qué es fallo y cuál es la corrección esperada.

**Contrato de salida del verificador** (lo fija el motor): sin nada que corregir responde **exactamente** `OK-CORRECTO`; si no, **solo** líneas JSONL, una por problema, con los campos `id` / `severidad` / `fichero` / `ubicacion` / `origen` / `problema` / `correccion`.
En `origen` va el identificador de la regla incumplida: el `ID` de la comprobación de §2 (p.ej. `C-E02`), la regla de vistas de `vistas.md` §4 (`X1`…`Y4`) o el identificador del spec (`VAL-…`, `RN-…`, `ESC-…`).

Regla de generalidad (placeholders de `design-contract.md` §0.1, ejemplos en bloque `> **Ejemplo** (ilustrativo, NO normativo):`) → `README.md` §0.

---

## 1. Validación mecánica

**CRITICAL — no todos los XML tienen el mismo esquema**: aplicar el mismo comando a todos produce falsos positivos masivos.
La tabla es normativa: cada familia se valida **como dice su fila y de ninguna otra forma**.

| Fichero de `design/` | Raíz | Cómo se valida |
|---|---|---|
| `domains.xml` | `<domain-models>` | **Bien formado + XSD**. Valida contra el XSD de domain-models |
| `views.xml` (raíz de la versión) | `<object-views>` | **Solo bien formado.** **MUST NOT** validarse contra `object-views.xsd` |
| `fases/<fase>/views.xml` | `<object-views>` | **Solo bien formado.** **MUST NOT** validarse contra `object-views.xsd` |
| `TramiteInstance.xml` | `<Tramite>` | **Solo bien formado** (no hay XSD publicado) |
| `TipoExpedienteInstance.xml` | `<TipoExpediente>` | **Solo bien formado** (no hay XSD publicado) |
| `documentospdf/*.xml` | `<documentoFormulario>` / `<documentoTexto>` / `<fragmento>` | **Bien formado**, y **XSD remoto solo si hay red** |
| `estados.puml` | — (no es XML) | Comprobación **sintáctica** de apertura y cierre |

**REQUIRED — los comandos los ejecuta el VERIFICADOR con `Bash`**; el motor **NUNCA** ejecuta ninguno.
**MUST NOT** sustituirse esta validación por una inspección «a ojo».

### 1.1 Bien formado — todos los XML

```bash
D=.sdd/drafts/{iniciativa}/design
find "$D" -name '*.xml' -print0 | xargs -0 -n1 xmllint --noout
```

Cada error de `xmllint` es **BLOCKING**.
**Corrección esperada:** arreglar el XML (etiqueta sin cerrar, entidad sin escapar, `&` suelto, CDATA sin cerrar).

### 1.2 `domains.xml` — bien formado **y** contra el XSD

El XSD es el local del repositorio hermano de AOP, resuelto desde la raíz del proyecto:

```bash
XSD=../axelor-open-platform/axelor-core/src/main/resources/domain-models.xsd
xmllint --noout --schema "$XSD" .sdd/drafts/{iniciativa}/design/domains.xml
```

- Salida esperada: `… validates`. Los warnings del propio XSD (`Skipping attribute use prohibition…`) **MUST NOT** reportarse como fallo.
- Sin el XSD local: validar contra la URL del `xsi:schemaLocation` del `domains.xml`; sin red tampoco: degradar a solo bien formado y **MUST NOT** reportar fallo por ello.
- Un error de validación real es **BLOCKING**. **Corrección esperada:** ajustar el elemento o atributo rechazado al esquema (tipo de campo inexistente, atributo mal escrito, orden de elementos inválido).

### 1.3 Los `views.xml` — solo bien formado

**CRITICAL — MUST NOT** validarse ningún `views.xml` de un tipo de expediente contra `object-views.xsd`: son un formato propio preprocesado (`<include-panels>`, `<footer>`, `<buttons-left>`, `<buttons-right>`, `<form state=…>`, líneas sueltas con prefijo `-`) y el corrector «arreglaría» ficheros correctos.

```bash
D=.sdd/drafts/{iniciativa}/design
xmllint --noout "$D/views.xml"
find "$D/fases" -name 'views.xml' -print0 | xargs -0 -n1 xmllint --noout
```

Sustituyen al XSD las reglas del bloque **H** de §2 y el checklist de `vistas.md` §8.

- ❌ INCORRECTO: `xmllint --noout --schema …/object-views.xsd design/fases/<fase>/views.xml` → decenas de errores espurios sobre `include-panels` y `footer`.
- ✅ CORRECTO: `xmllint --noout design/fases/<fase>/views.xml` + aplicar §2 bloque H.

### 1.4 `TramiteInstance.xml` y `TipoExpedienteInstance.xml` — solo bien formado

**MUST NOT** inventarse un esquema ni validarlos contra uno ajeno; su corrección la dan los bloques **B**, **C** y **J** de §2.
**CRITICAL**: el bloque **C** es la única red contra un tag o atributo mal escrito del `TipoExpedienteInstance.xml` (JAXB lo ignora en silencio).

### 1.5 `documentospdf/*.xml` — XSD remoto, tolerante a la falta de red

Cada documento y fragmento declara `xsi:noNamespaceSchemaLocation` con una URL remota.

```bash
D=.sdd/drafts/{iniciativa}/design
[ -d "$D/documentospdf" ] || echo "(el tipo no genera PDFs: nada que validar aquí)"
for f in "$D"/documentospdf/*.xml; do
  xmllint --noout "$f" || echo "FAIL-WELLFORMED: $f"
done
# Validación contra el XSD remoto: SOLO si hay red.
XSD_DOC=$(sed -n 's/.*noNamespaceSchemaLocation="\([^"]*\)".*/\1/p' "$D"/documentospdf/*.xml | head -1)
if [ -n "$XSD_DOC" ] && curl -sfI --max-time 10 "$XSD_DOC" >/dev/null 2>&1; then
  for f in "$D"/documentospdf/*.xml; do xmllint --noout --schema "$XSD_DOC" "$f"; done
else
  echo "SIN-RED: validacion XSD de documentospdf omitida (NO es un fallo)"
fi
```

- **CRITICAL — MUST NOT** fallar la verificación por falta de red: la comprobación se omite dejando constancia, y **MUST NOT** emitirse ninguna línea JSONL por ello.
- Un error de validación real (con red) es **BLOCKING**. **Corrección esperada:** ajustar el elemento rechazado al esquema del documento.
- La semántica (`colspan`, celdas por columna, `nombreCampo`, `<include href>`) la comprueba el bloque **I** de §2, no el XSD.

### 1.6 `estados.puml` — comprobación sintáctica

```bash
D=.sdd/drafts/{iniciativa}/design
head -1 "$D/estados.puml" | grep -qx '@startuml' || echo "FAIL: falta @startuml en la primera linea"
grep -qx '@enduml' "$D/estados.puml"              || echo "FAIL: falta @enduml"
```

Cualquier `FAIL` es **BLOCKING**. **Corrección esperada:** añadir la directiva que falte. El contenido lo comprueba el bloque **D** de §2.
**MUST NOT** renderizar el `.puml` ni generar el `.png` (`estados.png` no va en el diseño, → `design-contract.md` §1.1).

### 1.7 CRITICAL — nota de entorno: el *sandbox* y Gradle

- **MUST NOT** ejecutar `./gradlew`, `./run.sh`, `CreateFilesTask`, `GenerateDocs` ni ninguna tarea de build en esta fase: el build es de `/sdd-implementer`.
- Ante un error de creación de directorio en `.gradle/` o `build/` por el sandbox de `Bash` (`Cannot create directory '…/.gradle/…'`, `Failed to create parent directory '…/build/…'`) **MUST** reintentarse el **mismo comando** con `dangerouslyDisableSandbox: true` **antes de reportar nada**.
- **MUST NOT** reportarse ese error como fallo del diseño; si el reintento falla por la misma causa, se reporta como **bloqueo de entorno** en prosa, no como línea JSONL.
- **MUST NOT** cambiarse un comando ni tocarse ningún fichero para sortear el sandbox.

---

## 2. Comprobaciones semánticas

Cada comprobación declara **qué se mira**, **qué es fallo** y **cuál es la corrección esperada** (la aplica el corrector); los identificadores entre paréntesis son las reglas de la superficie normativa que materializa.

Severidad por defecto: **BLOCKING** para lo que impida arrancar, compilar o tramitar y para toda fuga de la frontera de confianza; **IMPORTANT** para incoherencias entre representaciones; **MINOR** para forma y redacción.

**CRITICAL — iniciativa de MODIFICACIÓN de una versión existente** → `validacion-modificacion.md` (cárgalo cuando el `design.md` lleve la fila «Modificación de» en «Identidad del trámite y del tipo»): cómo se reinterpretan los bloques B-M **antes** de aplicarlos.

El verificador **puede leer** (nunca escribir) estos ficheros reales del árbol, y solo estos:
- `src/main/java/com/educaflow/subsystem/security/data-init/input/AceProfileGlobal.xml` y `AceProfileTipoUsuarioTramite.xml` (misma carpeta);
- `src/main/java/com/educaflow/subsystem/common/data-init/input/tiposUsuario.xml` y `cargos.xml`;
- `src/main/resources/data-demo/input/usuarios-demo.xml` y `centros-demo.xml`;
- el `UnidadesTramitadoras.xml` del data-init de expedientes;
- en `tramites/shared/`: el `system-template-views.xml` (paneles `subsysExpedientes*`), los `common-template-views.xml` (uno por carpeta) y el `domains.xml` de `expedienteresoluble/` (base de §6.3 del contrato);
- el árbol `src/main/java/com/educaflow/tramites/` (para `Crear` vs `Modificar` y, en una modificación, el as-is de la versión modificada);
- en una modificación, además la carpeta de tests **espejo** de esa versión (`src/test/e2e/tramites/…/<vN>/`), para C-A09 y la numeración de los `T-NNN`.

### Bloque A — Estructura de `design/`

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-A01** | El inventario de `design/` frente a `design-contract.md` §1 | Falta alguno de los ficheros obligatorios (`partes-diseno.md` §5.1, cárgalo cuando apliques C-A01; en una **iniciativa de modificación** aplica el conjunto reducido de §5 del README, no §5.1), o sobra alguno que la plantilla no declara | Crear el que falta; borrar el que sobra |
| **C-A02** | Que no haya artefactos prohibidos | Existe en `design/` un `.java`, un `.kt`, un `i18n_es.csv`, un `i18n_ca.csv`, un `estados.png`, un `States.java`, un data-init generado, una carpeta `documentospdf/originales/` o un `.pdf` binario | Borrar el fichero. Si era un `.java`/`.kt`, trasladar su contenido a la sección de especificación correspondiente del `design.md` |
| **C-A03** | El frontmatter y las secciones del `design.md` | No lleva `type: design`, o su clave `template:` falta o no coincide con la del `specification.md`, o falta alguna de las 15 secciones de `design-contract.md` §2, o están en otro orden o con otro título | Añadir/corregir el frontmatter; añadir/renombrar/reordenar las secciones exactamente como §2 |
| **C-A04** | Un `fases/<fase>/views.xml` por **cada** fase declarada en el `TipoExpedienteInstance.xml` | Falta el de alguna fase, sobra el de una fase inexistente, o el nombre de la carpeta no es la fase **en minúsculas** | Crear/borrar/renombrar la carpeta y su `views.xml` |
| **C-A05** | Que los XML materializados estén **completos** | Contienen `TODO`, `...`, `FIXME`, un placeholder sin resolver (`<FASE>`, `<Entidad>`…) o un atributo de esqueleto vacío (`<button name="">`) | Resolver el valor real. Un `<button name="">` es además violación de `Y1` |
| **C-A06** | Que `test-e2e-desc.md` exista y lo haya escrito el diseñador | No existe | Crearlo según `tests-e2e.md` |
| **C-A07** | Que el diseñador **no** haya escrito `test-unit-desc.md` | Existe `test-unit-desc.md` en un diseño que aún no ha pasado por el rol `test-unitarios` | Borrarlo |
| **C-A08** | Que los ficheros del motor se ignoren en el inventario | Se reporta como sobrante o se cuestiona `decisiones.md`, `log_best.txt`, `log_critica.txt`, `log_revision.txt` o `log_revision_unit-test.txt` | No reportarlos (los declara el motor, `sdd-designer` §1.2) |
| **C-A09** | La subsección `### Tests E2E supersedidos` de `## 13. Tests` (**solo** en una iniciativa de modificación; en cualquier otra, que **no** exista) | Existe fuera de una iniciativa de modificación; existe vacía; lista un `.spec.ts` que no está en la carpeta espejo de **esta** versión o que no existe; lista uno sin ID de spec o sin motivo; o el delta invalida un test persistido de esa carpeta que **no** está listado | Borrar la subsección o la línea sobrante; añadir la línea que falta con su ruta, su ID de spec y su motivo (`design-contract.md` §15.3). Ante la duda de si un test cae, **no** listarlo |

### Bloque B — Identidad del trámite y del tipo (T1)

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-B01** | `TramiteInstance.xml`: raíz `<Tramite>` y datos como **elementos**, no atributos | Raíz distinta, o `code`/`name`/`tipoUsuario` escritos como atributos | Reescribir con los datos como elementos hijos |
| **C-B02** | El `<code>` del trámite | Lleva guiones, underscores o espacios | Pasarlo a `UpperCamelCase` sin separadores; el `snake_case` es solo para la **carpeta** |
| **C-B03** | El `<tipoUsuario>` contra el `tiposUsuario.xml` real del data-init de common (sus códigos son los valores del enum `TipoUsuarioCodigo`), y la `<unidadTramitadora>` contra el `UnidadesTramitadoras.xml` real del data-init de expedientes (sus códigos son los valores del enum `UnidadTramitadoraCodigo`) | Alguno de los dos valores no existe allí | Sustituirlo por un código que exista, o declarar en «Notas y supuestos» que hay que darlo de alta y añadir la fila correspondiente a la tabla de ficheros |
| **C-B04 (T1)** | `<defaultTipoExpediente>` | No es el **nombre de la carpeta** de una versión que el diseño crea (p.ej. lleva la ruta completa, o el `code` del tipo) | Poner el nombre de la carpeta de versión, a secas |
| **C-B05** | El `<help>` | Contiene la secuencia `]]>` dentro del CDATA | Reescribir el texto evitando `]]>` (el generador lanza `RuntimeException`) |
| **C-B06** | La tabla «Identidad del trámite y del tipo» del `design.md` | `<Entidad>` no es `<Code><VN>`; el FQN no es `com.educaflow.subsystem.expedientes.db.<Entidad>`; el `basePackageName` no corresponde a la carpeta de versión; el form plantilla no es `exp-<Entidad>-Templates`; o alguna fila de las exigidas falta | Recalcular el valor derivado y corregir la fila |
| **C-B07** | Que el trámite no anide a otro | La carpeta del trámite cuelga de otra carpeta de trámite | Reubicar la carpeta como hermana, bajo un segmento de agrupación si hace falta |
| **C-B08 (CRITICAL)** | La fila `Modificación de` de la tabla «Identidad del trámite y del tipo» (`design-contract.md` §4), contra la línea **Versión** del `specification.md` | La spec declara una **modificación de una versión que ya existe** y la fila **falta**; o la fila está y la spec **no** declara una modificación (primera versión, o versión nueva); o la carpeta de versión que nombra **no existe** en el árbol real | Añadir la fila con la carpeta de versión real, o borrarla. **Es el interruptor de todo el modo delta** |

### Bloque C — Máquina de estados (S1–S4, A1)

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-C01** | `TipoExpedienteInstance.xml`: raíz `<TipoExpediente>` con un **único** `<fases>` | Hay un `<states>` suelto en la raíz (formato anterior a las fases), o más de un `<fases>` | Reescribir con el formato de `design-contract.md` §5.4 |
| **C-C02** | Que no se usen atributos inertes | Aparece `ambitoCreador`, `ambitoResponsable` o `ambitoAuditor` | Borrarlos |
| **C-C03** | Que no se marque el estado inicial en el XML | Algún `<state>` lleva `initial` | Quitarlo y llevar la decisión al `triggerInitialEvent` (`updateState`) |
| **C-C04** | El atributo `events` de cada `<state>` | Algún `<state>` **omite** `events` | Escribirlo siempre, aunque sea `events=""` |
| **C-C05** | `EXIT` | `EXIT` aparece en el `events` de algún estado | Quitarlo del `events`: es un botón puro de UI, interceptado antes del `Tramitador` |
| **C-C06 (S3)** | El atributo `profile` de cada `<state>` | El valor no es uno de los del enum `Profile`: `CREADOR`, `TRAMITADOR`, `COLABORADOR`, `AFECTADO`, `SECRETARIO`, `DIRECTOR`, `AUDITOR` | Sustituirlo por el valor correcto del enum |
| **C-C07 (A1)** | Los nombres derivados de estados y eventos | Algún `onEnter<Estado>`, `trigger<Evento>` o `getForState<Estado>InEvent<Evento>` coincide en **nombre** con un método público de `PhaseEventManager`, `StateEventValidator` o `InitialEventManager` (en particular un estado `STATE` o un evento `INITIAL_EVENT`) | Renombrar el estado o el evento |
| **C-C08 (S2, S3)** | Nomenclatura y unicidad | Un nombre de fase, estado o evento no está en `UPPER_SNAKE_CASE`, o dos estados de la **misma** fase se llaman igual | Renombrar. (Dos estados homónimos en **fases distintas** sí son legales) |
| **C-C09 (S1, S2, S3)** | El orden de las tablas del `design.md` frente al XML maestro | Las subsecciones de fase, las filas de estado o la lista de `events` no siguen el **orden literal** del XML | Reordenar la tabla para que refleje el XML |
| **C-C10** | La **tabla de transiciones** frente a los `events` declarados | Falta la fila del **arranque** (`[*] → estado inicial`); falta una fila por alguna pareja (estado, evento) declarada; falta la fila `DELETE → [*]` de algún estado que declare `DELETE`; o hay una fila cuya pareja no está declarada | Añadir o quitar la fila. Es la **fuente de verdad** de los `UPDATE_STATE` y del `.puml` |
| **C-C11** | Los eventos que **ramifican** | Un evento con varias filas (mismo origen, distinto destino) no declara la **guarda** de cada rama, o no cubre todos los valores posibles del discriminador, o no declara el `default` como error | Completar las guardas y el `default` |
| **C-C12** | Los eventos que **no** cambian de estado | Una fila con destino = origen sin declararlo explícitamente, o un `trigger*` que calla si llama o no a `UPDATE_STATE` | Declararlo explícitamente (`UPDATE_STATE: ninguno (permanece en <ESTADO>)`) |

### Bloque D — Diagrama `estados.puml` (D1–D3)

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-D01 (D1)** | Que exista y esté estructurado por fases | No existe, o los estados no están agrupados en `state <FASE> { … }` (un estado compuesto por fase) | Escribirlo según el esqueleto de `design-contract.md` §5.3 |
| **C-D02 (D3)** | Que **todo** estado del XML maestro aparezca | Falta algún estado, incluidos los `closed` y los que no tienen eventos | Añadir el `state "<ESTADO>" as <FASE>_<ESTADO>` que falte |
| **C-D03** | El **alias** de cada estado | Un alias que no es `<FASE>_<ESTADO>` | Renombrarlo: en PlantUML el identificador es **global** |
| **C-D04 (D2)** | Que no haya alias fantasma | Se usa en una transición o en una anotación un alias que no corresponde a ningún estado declarado | Corregir el alias: PlantUML crea un nodo nuevo en silencio |
| **C-D05** | Las **transiciones** frente a la tabla de transiciones | Falta una transición de la tabla, sobra una que no está en la tabla, o la etiqueta no coincide (`<EVENTO>` sin guarda, `<EVENTO>[<campo>=<VALOR>]` con guarda) | Sincronizar el `.puml` con la tabla. **Nada verifica esto en build** |
| **C-D06** | El arranque y el borrado | Falta `[*] --> <FASE>_<ESTADO INICIAL>`, o falta `<FASE>_<ESTADO> -> [*] : DELETE` para algún estado que declare `DELETE` | Añadir la transición |
| **C-D07** | Los estados cerrados | Un estado con `closed="true"` no está anotado `<FASE>_<ESTADO> : closed` | Añadir la anotación |

### Bloque E — Modelo (`domains.xml`, M1)

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-E01** | El `<module>` | No es exactamente `<module name="expedientes" package="com.educaflow.subsystem.expedientes.db"/>` | Restaurarlo: el paquete está **hardcodeado** |
| **C-E02 (M1)** | Que la entidad del tipo sea la **primera** `<entity>` del fichero | Hay una entidad auxiliar por delante | Moverla detrás |
| **C-E03 (M1)** | La declaración de la entidad | No es `<entity name="<Entidad>" extends="Expediente">` ni `<entity name="<Entidad>" extends="ExpedienteResoluble">` (la base compartida de los trámites con resolución firmada y registro de salida, `design-contract.md` §6.3; su `domains.xml` real está en `tramites/shared/expedienteresoluble/`) | Corregir `name` y/o el `extends` al que corresponda según el trámite |
| **C-E04** | Los campos heredados de `Expediente` —y, si la entidad extiende de `ExpedienteResoluble` (C-E03), los heredados de esta— | Alguno está **redeclarado** en el `domains.xml` del tipo | Borrar la redeclaración. (Referenciarlos desde las secciones de especificación, el validador o las vistas **sí** es legítimo) |
| **C-E05** | La obligatoriedad en el modelo | Algún campo lleva `required="true"` | Quitarlo y llevar la obligatoriedad al DSL del validador (`+Required()`) en la pareja (estado, evento) donde se pide |
| **C-E06** | El sufijo de los enums propios | Un `<enum>` cuyo `name` no acaba en `<Entidad>` | Renombrarlo |
| **C-E07** | El bloque de código inyectado | Se usa `<extra-code>` en vez de `<extra-code-model>` | Cambiarlo |
| **C-E08** | La columna «quién lo rellena» de la tabla de campos | Algún campo la tiene sin resolver, o con un valor distinto de `usuario` / `servidor` | Resolverla: es la **lista de permisos** de escritura del cliente |
| **C-E09** | Los campos `servidor` frente a las acciones descritas | Un campo `servidor` que **ninguna** acción del `triggerInitialEvent` ni de ningún `trigger*` asigna | Eliminar el campo o añadir la acción |
| **C-E10** | Los campos citados en el validador | Un `field(model::get<Campo>)` referencia un campo que **no existe** en el `domains.xml` ni entre los heredados de `Expediente` —ni de `ExpedienteResoluble`, si extiende de ella (C-E03)— | Corregir el nombre del campo, o declararlo en el modelo |
| **C-E11 (CRITICAL, frontera de confianza)** | Los campos `servidor` en el validador | Un campo clasificado como `servidor` —o `codePhase`, `codeState`, `abierto`, `centro`, `usuarioRegistrador`, un `MetaFile` generado por un `trigger*`, un resguardo de registro, un campo calculado— aparece en **algún** `field(...)` | Quitarlo del validador: darle entrada lo hace **escribible por el cliente**. **Única excepción**: el **campo destino** de una firma en cliente, que lleva `+Required()` + `+FirmaPdf(...)` y **MUST** estar documentado como tal en el `design.md` |
| **C-E12** | Los campos editables de cada vista frente al validador | Un campo editable en el form de un estado que **no** aparece en el `field(...)` del evento que se dispara desde esa vista | Añadirlo al validador: si no, el valor **se pierde en silencio** |
| **C-E13** | El `<extra-code-model>` frente a `documentospdf/` | Existe el bloque y el tipo **no** genera ningún PDF, o el tipo genera PDFs y el bloque **no** existe | Añadirlo o quitarlo. Es un si y solo si |

### Bloque F — Clases descritas (I1, I2, E0–E5, H1, R1)

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-F01 (I1)** | El `InitialEventManagerImpl` | No se describe, se describe más de uno, o se ubica en una **subcarpeta de fase** en vez de en la raíz de la versión | Describir exactamente uno, en `<basePackageName>.InitialEventManagerImpl` |
| **C-F02 (I1, M1)** | Su parametrización | Se declara `InitialEventManager` **en crudo**, o parametrizado con otra entidad | Parametrizarlo con `<Entidad>` (lo lee `ExpedienteLocator.getModelClass`) |
| **C-F03 (I2)** | Su método | No hay exactamente un `triggerInitialEvent(<Entidad>, InitialEventContext): void`, o se le pone anotación | Dejar exactamente ese método, sin anotación |
| **C-F04** | Lo que el `Tramitador` ya rellena y el estado inicial | El `triggerInitialEvent` reasigna `tipoExpediente`, `centro`, `usuarioRegistrador`, `name` o `numeroExpediente`, o **no** fija el estado inicial con `updateState` (en todas sus ramas) | Quitar esas asignaciones (el `Tramitador` las hace antes) y fijar el estado inicial |
| **C-F05 (CRITICAL)** | La precondición del registro de entrada | Algún `trigger*` llama a `REGISTRO_ENTRADA` y el `triggerInitialEvent` **no** deja `personaSolicitante` y `personaInteresada` no nulos | Añadir las asignaciones (NPE, y **nada lo verifica en build**) |
| **C-F06** | La declaración explícita cuando no aplica | El tipo no crea registros de entrada, y la sección **no lo dice** | Añadir la frase que declara que C-F05 no aplica |
| **C-F07 (E0, H1)** | La ubicación de cada `PhaseEventManagerImpl` | El paquete no es `<basePackageName>.<fase>` con la fase **en minúsculas** | Corregirlo |
| **C-F08 (E1)** | Los `trigger<Evento>` de cada fase | Falta el de algún evento de la **unión sin repetir** de los `events` de los estados de esa fase (incluido `DELETE`), o su firma no es `@WhenEvent public void trigger<Evento>(<Entidad>, <Entidad>, EventContext)` con **DOS** parámetros de entidad | Añadir el método o corregir la firma |
| **C-F09 (E2)** | Los `trigger*` sobrantes | Se describe un `trigger<Evento>` cuyo evento **no** es de esa fase | Quitarlo: va en el manager de **su** fase |
| **C-F10 (E5)** | Métodos prohibidos en un `PhaseEventManagerImpl` | Se describe un `triggerInitialEvent` o un `triggerExit` | Quitarlos |
| **C-F11 (E3)** | Los `onEnter<Estado>` | Falta el de algún estado de la fase —**incluidos los sin eventos y los `closed`**—, o su firma no es `@OnEnterState public void onEnter<Estado>(<Entidad>, EventContext)` con **UN** parámetro de entidad, o el nombre lleva la fase dentro | Añadir el método o corregir el nombre/firma: el estado va **sin** la fase |
| **C-F12 (E4)** | Los `onEnter*` sobrantes | Se describe un `onEnter<Estado>` de un estado que no es de esa fase | Quitarlo |
| **C-F13** | La lista de acciones de cada `trigger*` | No es una lista **numerada y ordenada** con el vocabulario de `design-contract.md` §11.2, o contiene código real (`if`, `for`, `switch` implementados) | Reescribirla como lista de acciones. El **orden es normativo** |
| **C-F14** | Los `UPDATE_STATE` frente a la tabla de transiciones | El destino de un `UPDATE_STATE` no coincide con la fila correspondiente de la tabla, guarda incluida | Sincronizar con la tabla |
| **C-F15** | `triggerDelete` | Llama a `UPDATE_STATE` | Quitarlo. Su cuerpo puede quedar vacío |
| **C-F16 (LIMIT)** | Los registros por evento | Un mismo evento declara **dos** `REGISTRO_ENTRADA` o **dos** `REGISTRO_SALIDA` | Dejar uno de cada |
| **C-F17** | Los argumentos de los registros | El documento principal puede ser `null`, o un `MetaFile` de la lista de anexos puede no tener `fileName` | Garantizar en la lista de acciones que el documento se ha generado antes y que los anexos son válidos |
| **C-F18 (R1)** | El `import` de `States` | Se referencia el `States` de otro tipo o de otra versión | Usar `<basePackageName>.States` de la **propia** versión |
| **C-F19** | La factorización | Algún `trigger*`, `onEnter*` o método del validador se declara en una **superclase compartida** entre fases o versiones | Declararlo en cada fase, delegando en un helper o servicio (el dispatcher usa `getDeclaredMethods()`) |
| **C-F20** | Las dependencias | Una acción `SERVICIO(...)` o una firma en servidor usa un colaborador que **no** está en la lista de `@Inject` de esa fase, o falta la constante `String` con el nombre del campo de firma de un `FIRMAR_SERVIDOR`, o este firma con un `Rectangulo` de coordenadas | Declarar la dependencia o la constante en la cabecera de la fase |
| **C-F21** | Separación de responsabilidades | Un `trigger*` **valida datos del usuario**, o comprueba si el evento es disparable desde el estado actual, o usa `System.out` | Mover la validación al validador; quitar la comprobación (ya la hizo el `Tramitador`); usar logger slf4j |
| **C-F22** | Los errores de negocio | Se describe lanzar una excepción que no es `BusinessException` para un error de negocio | Usar `BusinessException` |
| **C-F23** | El `switch` sobre el estado actual | Se ramifica sobre el estado actual sin obtenerlo con `States.INSTANCE.getState(codePhase, codeState)`, se incluyen estados de **otra** fase, o falta el `default` | Corregirlo. El `default` es **obligatorio** |

### Bloque G — Validador (V1, V2)

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-G01 (V1)** | La cobertura por **pareja (estado, evento)** | Falta un `getForState<Estado>InEvent<Evento>` para alguna pareja declarada en la fase, salvo las de `DELETE` | Añadir el método |
| **C-G02 (V1)** | La asimetría estado a estado | Un mismo evento declarado en varios estados se resuelve con **un solo** método de validación | Escribir **un método por estado** (mientras que en el `PhaseEventManagerImpl` es **un único** trigger) |
| **C-G03 (V2)** | Los métodos sobrantes | Hay un método anotado cuya pareja **no** está declarada en la propia fase | Quitarlo |
| **C-G04** | `DELETE` | Se describe un `getForState<Estado>InEventDelete` | Quitarlo |
| **C-G05** | La firma de los métodos | No son `@BeanValidationRulesForStateAndEvent`, con **cero** parámetros, devolviendo `BeanValidationRules` | Corregir la firma |
| **C-G06** | Los métodos sin reglas | Un método que devolvería `null`, o cuya ausencia de reglas no se declara | Declarar explícitamente `rules { }` vacío |
| **C-G07** | Los argumentos del DSL | Una regla con el argumento en prosa (`«el rango del año»`) en vez del valor literal, o una regla que no existe en el catálogo de `design-contract.md` §12.2 | Escribir el argumento exacto; sustituir la regla inventada por una del catálogo |
| **C-G08** | Los `import` de enums | Un `ifValueIn(...)` usa un enum propio sin declarar su `import` | Declararlo |
| **C-G09** | La tabla de cobertura por fase | Falta, o no cuadra con los métodos descritos (incluida la fila `DELETE → ninguno (exento)`) | Regenerar la tabla a partir de los `events` declarados |
| **C-G10** | Lógica de negocio en el validador | El validador transiciona, genera PDF, registra o asigna campos | Mover esa lógica al `trigger*` correspondiente |

### Bloque H — Vistas (X1–X3, Y1–Y4)

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-H01** | El checklist de `vistas.md` §8 y las reglas duras de `vistas.md` §4 | Cualquier punto incumplido | Aplicar la regla concreta que `vistas.md` declara. En `origen` va su ID (`X1`…`Y4`) |
| **C-H02 (X1)** | El form **genérico** de cada estado | Falta el `<form state="<ESTADO>">` **sin `profile`** de algún estado de la fase, incluidos los `closed` y los sin eventos | Añadirlo, en solo lectura y con botón `EXIT` |
| **C-H03 (X2)** | El form **con perfil** | Falta el `<form state="<ESTADO>" profile="<PERFIL>">` en un estado que tiene `profile` **y** al menos un evento | Añadirlo |
| **C-H04 (X3)** | Duplicados | Dos forms de la misma fase con el mismo `(state, profile)` | Fusionarlos |
| **C-H05 (Y1)** | El `name` de cada botón | No es un evento declarado en **ese** estado, ni `DELETE`, ni `EXIT`; o es `<button name="">` | Poner el evento correcto |
| **C-H06 (Y2)** | La cobertura de eventos por botón | Un evento declarado en un `<state>` sin botón en **ninguno** de los forms de ese estado (unión genérico + perfil) | Añadir el botón |
| **C-H07 (Y3)** | El `onClick` | No incluye `subsysTramitador-event-action`, o una cadena `serial:` no **termina** en ella | Corregir el `onClick` |
| **C-H08** | El `state` de cada form | Lleva la fase dentro del atributo, o nombra un estado que **no** es de esa fase | Poner solo el nombre del estado; la fase la deduce el preprocesador del nombre de la carpeta |
| **C-H09** | El `profile` de cada form | No pertenece a la **unión de perfiles del tipo** (los que usa algún estado del XML maestro) | Corregirlo (el build falla) |
| **C-H10** | Los paneles referenciados en un `<include-panels>` | Un panel citado que **no existe** en ninguno de los tres escalones de `vistas.md` §2.3: ni en el form plantilla del diseño, ni —si el nombre empieza por `subsysExpedientes`— en el `system-template-views.xml` real de `tramites/shared/`, ni —si es punteado— en el `common-template-views.xml` real de la carpeta que indica, ni —si es simple— en el `common-template-views.xml` de la raíz de `tramites/shared/` (ficheros reales que el verificador **MUST** leer), ni es la cabecera `subsysExpedientes-template-header-panel`; o un panel punteado de una carpeta de `tramites/shared/` cuyos campos son de una entidad base de la que la entidad del diseño no hereda (p. ej. `expedienteresoluble.*` sin `extends="ExpedienteResoluble"`) | Declarar el panel en el form plantilla, o corregir el nombre (y su carpeta, si es punteado); en el caso de la entidad base, cambiar el `extends` o usar un panel propio |
| **C-H11** | Paneles muertos y repetidos | Un panel del form plantilla que **ninguna** fase incluye; o un panel repetido dentro del mismo `<include-panels>` | Borrar el panel muerto; dejar una sola línea por panel |
| **C-H12 (CRITICAL)** | Ficheros de vistas vacíos | Algún `views.xml` sin ningún elemento hijo de `<object-views>`, o con todos sus forms comentados | Rellenarlo, o eliminar el fichero entero. **Un `<object-views>` vacío tumba el arranque y el build NO lo detecta** |
| **C-H13** | El form plantilla | Hay cero o más de un `<form name="exp-<Entidad>-Templates">` en el `views.xml` de la raíz; su `<Entidad>` no es la del **propio** tipo; o aparece un `<form state=…>` en la raíz, o el form plantilla dentro de una fase | Corregirlo |
| **C-H14** | La cabecera | Se usa `includeHeader` en vez de `header` | Cambiarlo (se ignora en silencio) |
| **C-H15** | El footer | Un botón de `<buttons-left>`/`<buttons-right>` no lleva `colSpan="3"`; la suma de los `colSpan` de los botones de un footer pasa de 12 (más de 4 botones); o un bloque sin botones se omite en vez de escribirse `<buttons-left/>` | Poner `colSpan="3"` y no pasar de 4 botones; escribir el bloque vacío |
| **C-H16** | El resumen estructural del `design.md` | Falta la tabla `(estado, perfil) → paneles → botones` de alguna fase, o no coincide con el XML materializado | Regenerar el resumen desde el XML |
| **C-H17** | Convenciones que **no** aplican | Se ha aplicado a estas vistas una regla `VAR-` de `agent_docs/view-rules.md`, una convención de `k-vistas` **distinta del procedimiento ASCII Layout de `forms.md`** (que sí aplica a los paneles, `vistas.md` §2.7), el patrón `buttons-panel`/`btnSave`/`btnDelete`, una PI `sv-*` o `remote-validation*`; o se ha materializado un `menus.xml` | Quitarlo. Un tipo de expediente **no** declara menús propios |
| **C-H18** | La firma en cliente en la vista | Falta alguna de sus **tres** piezas (par de campos en el modelo, `<action-method>` + botón `serial:` en el `views.xml` de **su** fase, `FirmaPdf` en el validador), o la llamada no lleva los **4 argumentos** en orden, o el `method` no va entre comillas simples | Completar la pieza que falte según `vistas.md` §6 |
| **C-H19** | El visor de PDF embebido | El `depends` del `<viewer>` no es el nombre de un campo `MetaFile` **real** de la entidad | Corregirlo. (El `name` del campo dummy sí es libre) |
| **C-H20** | Auditoría de layout (ASCII Layout) de **cada `<panel>`** del form plantilla, de cada gemelo `-readonly` y de los forms de las entidades hija (`vistas.md` §2.7), siguiendo la «Dirección de auditoría» de `k-vistas/auditoria-ascii-layout.md` (el verificador **MUST** leerlo antes): (1) **reconstruye el ASCII Layout** de cada panel a partir de los `colSpan`/`colOffset` reales del XML, un dibujo por estado si hay `showIf`; (2) le pasa el «Checklist de maquetación» de `forms.md`; (3) **imagina el render** de cada estado; (4) comprueba que coincide con el ASCII Layout declarado en el `design.md` | Una fila que no suma 12 (salvo un campo sin ningún relacionado), un campo solo con hueco injustificado, un `colSpan` inflado, campos relacionados en filas distintas, bordes desalineados, un condicional suelto envuelto en un **panel anidado propio** en vez de ir al borde de su fila con el `showIf` en el campo, un ASCII Layout declarado que **no coincide** con el XML, o un panel no trivial **sin** ASCII Layout en el `design.md`. **Coincidir no es cumplir**: una nota en prosa que «explique» el hueco **no exime**. **MUST NOT** validarse «a ojo» leyendo `colSpan` sueltos sin reconstruir el dibujo. El `<footer>` queda **fuera** (C-H15) | Remaquetar el panel según `forms.md` y actualizar su ASCII Layout en el `design.md`. En `origen` va la regla del checklist incumplida y en `problema` el ASCII Layout reconstruido como evidencia |

### Bloque I — Documentos PDF (condicional)

Solo si el tipo genera al menos un documento; si no, el fallo es el inverso: que exista `documentospdf/` o el `<extra-code-model>` (**C-E13**).

→ `validacion-documentospdf.md` (cárgalo cuando el tipo genere al menos un documento PDF: exista `design/documentospdf/` o la tabla «Documentos PDF» tenga filas): comprobaciones C-I01…C-I11.

### Bloque J — Permisos

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-J01 (REQUIRED)** | El perfil del **estado inicial** | Ningún origen de los que cuentan al **crear** lo da: ni el `<acl>` del `TramiteInstance.xml`, ni el del `TipoExpedienteInstance.xml` de la versión **activa** (`defaultTipoExpediente`), ni `AceProfileGlobal.xml`/`AceProfileTipoUsuarioTramite.xml` de security para el `tipoUsuario` del trámite | Añadir el `<ace>`, preferentemente en el `<acl>` del trámite |
| **C-J02** | La cobertura de perfiles | Un perfil que usa algún estado del tipo **no** tiene actor en ningún origen de `design-contract.md` §14.1 (contar con `AceProfileCentro` o `AceProfileExpediente` no vale) | Asignarlo |
| **C-J03** | El formato del `<ace>` | Falta `perfil` o no es una constante del enum `Profile`; falta el `<usuario>` o no lleva **exactamente uno** de `tipoUsuario`/`cargo`; el valor no existe en `tiposUsuario.xml`/`cargos.xml` (sus códigos son los valores de los enums `TipoUsuarioCodigo`/`CargoCodigo`); o lleva `<tramite>` o `<tipoExpediente>` | Corregirlo según `design-contract.md` §14.3 |
| **C-J04** | Dónde se declaran los perfiles | Hay perfiles fuera del `<acl>` de `design/TramiteInstance.xml` o de `design/TipoExpedienteInstance.xml` (otro fichero del diseño, un data-init, o un cambio en `AceProfileGlobal.xml`/`AceProfileTipoUsuarioTramite.xml` de security) | Moverlos al `<acl>` del fichero maestro. Los ficheros de security **MUST NOT** tocarse desde un trámite |
| **C-J05** | Los duplicados | Un `<ace>` repite un perfil que el mismo actor ya tiene por `AceProfileGlobal.xml` o por `AceProfileTipoUsuarioTramite.xml` para el `tipoUsuario` del trámite | Quitarlo. Severidad **MINOR** |
| **C-J06** | Los perfiles posteriores | Van en el `<acl>` del tipo sin motivo donde valdría el del trámite | **SHOULD** preferirse el del trámite. Severidad **MINOR** |
| **C-J07 (CRITICAL)** | El permiso de la entidad | El diseño escribe a mano una `<permission name="<Entidad>.all">`, en `auth-expedientes.xml` o en cualquier otro `auth-*.xml` | Quitarla: la genera el build. El agujero que deja (→ `CLAUDE.md` §PENDIENTE) **MUST NOT** taparse aquí, tampoco con un `ModelService` deny-all de expedientes |

### Bloque K — Ficheros y pasos

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-K01** | La tabla «Ficheros a crear o modificar» | Falta la fila de algún fichero real que la implementación crea o modifica, o sobra una | Añadir/quitar la fila: una por fichero real |
| **C-K02** | Ficheros generados en la tabla | Aparece un `i18n_*.csv`, un `estados.png`, un `States.java`, un data-init generado o algo bajo `build/` | Quitar la fila |
| **C-K03** | El fichero maestro de los perfiles | El diseño añade o cambia `<ace>` y el `TramiteInstance.xml`/`TipoExpedienteInstance.xml` que los lleva no tiene fila en la tabla, o su `design/` no es el fichero completo (en un fichero que ya existe: el real como base **más** los `<ace>` nuevos) | Añadir la fila (`Modificar` si el fichero ya existe) y materializar el fichero completo |
| **C-K04** | `Crear` vs `Modificar` | Una fila `Crear` cuyo destino **ya existe** en el árbol real, o una `Modificar` cuyo destino **no existe** (el verificador **MUST** comprobarlo) | Cambiar la acción. Si pasa a `Modificar`, el XML del diseño **MUST** ser el fichero real como base **más** el delta |
| **C-K05** | Las columnas `Skill` y `Descripción` | Vacías, o la `Descripción` de un XML no dice de qué fichero de `design/` se copia, o la de un `.java`/`.kt` no apunta a su sección de especificación | Rellenarlas |
| **C-K06 (CRITICAL)** | El paso de `CreateFilesTask` (en una **iniciativa de modificación**, solo si el delta añade fases nuevas; si no, que **no** exista) | No existe, no está **exactamente** en la posición 3 (después del `TipoExpedienteInstance.xml` completo, antes de rellenar nada), o su comando no es el exacto con `-Ptipo=<ruta de la carpeta de versión>`. En una modificación sin fases nuevas: que el paso exista | Colocarlo en su sitio con el comando exacto; o borrarlo si el delta no añade fases |
| **C-K07** | `-Pfase` | El paso usa `-Pfase` | Quitarlo |
| **C-K08** | Lo que declara el paso 3 | No dice qué crea exactamente (raíz: `domains.xml`, `views.xml`, `InitialEventManagerImpl.java`; por fase: `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt`, `views.xml`), que es idempotente, o que la verificación es una línea `CREADO` por fichero | Completar el paso |
| **C-K09** | El orden de los pasos (en una **iniciativa de modificación**, el orden **relativo** de las filas de la tabla §6 del `design.md`: un paso por fila, renumerados sin huecos, `./run.sh` el último) | No sigue el orden obligatorio de `design-contract.md` §9, o hay un paso sin fila en la tabla §6 del `design.md` | Reordenar; borrar el paso sobrante |
| **C-K10** | Los pasos de XML | No dicen «cópialo literalmente» con origen (`design/<x>`) y destino, o no declaran su verificación | Reescribir el paso con esa forma |
| **C-K11** | Los pasos de Java/Kotlin | Duplican la especificación en vez de apuntar a la sección (`## 8. …`, `## 9. …`, `## 10. …`) por su título exacto | Sustituir la copia por la referencia |
| **C-K12** | El paso final | No es el último, no lleva el comando exacto `./run.sh`, o no declara la **comprobación en runtime** de lo que el build no ve (`personaSolicitante`/`personaInteresada`, las transiciones del `.puml`, las expresiones Groovy de los PDFs) | Completarlo |

### Bloque L — Cobertura de la especificación

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-L01** | El «Reparto de reglas» | Una regla funcional de la spec (`VAL-`, `RN-`, `RUI-`, `CC-`) que no aparece con la capa a la que se lleva | Añadir su fila con la capa, o listarla como descartada **con justificación** |
| **C-L02** | La capa asignada a cada regla | Una regla que debe **impedir** algo se lleva solo a la vista (`showIf`/`readonly`), o una obligatoriedad se lleva al `domains.xml` | Reubicarla en el validador. Las reglas de vista son **solo UX, NUNCA defensa** |
| **C-L03** | Los escenarios de la spec | Un escenario sin test en `test-e2e-desc.md` | Añadir el test (ver `tests-e2e.md`) |
| **C-L04** | Lo inventado | El diseño declara una fase, un estado, un evento, un campo, un perfil o un documento que la especificación **no** pide y que no está justificado en «Notas y supuestos» | Quitarlo, o justificarlo como supuesto |
| **C-L05** | Las guías de diseño | Existe `design-guidelines.md` y el diseño incumple alguna de sus indicaciones | Aplicar la guía, con la ubicación de la fuga |
| **C-L06** | «Notas y supuestos» | Una ambigüedad de la spec resuelta por el diseñador sin dejar constancia | Añadir el supuesto, en una línea, con qué se asumió y por qué |

### Bloque M — Prohibiciones transversales

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-M01** | Código implementado en el `design.md` | Hay cuerpos de método Java/Kotlin reales (un `if`, un `for`, un `switch` implementado dentro de un método) | Sustituirlos por la lista declarativa de acciones o de reglas. **Única excepción**: el DSL del validador, que **sí** se escribe con su sintaxis literal |
| **C-M02** | Escritura fuera de la carpeta | El diseño ha modificado algún fichero del árbol real | Revertirlo y **describir** el cambio dentro del diseño para que lo aplique `/sdd-implementer` |
| **C-M03** | Cambios fuera de la carpeta no documentados | El diseño necesita un cambio en el árbol real (una propiedad de configuración, un dato maestro nuevo, una clase existente a modificar) y no lo describe | Añadir su fila a la tabla de ficheros y su paso |
| **C-M04** | El resumen de vistas | El `design.md` vuelca XML de vistas inline en vez de un resumen estructural | Dejar el XML en su fichero y el resumen en el `design.md` |
| **C-M05** | El checklist | La sección «Checklist del diseñador» del `design.md` no reproduce la lista de `checklist-disenador.md` (cárgalo cuando apliques C-M05) con sus checkbox, o marca como cumplido algo que no lo está | Regenerar el checklist con el estado real |
