# Contrato del diseño de un tipo de expediente

Define **qué produce el diseño de un trámite y de su tipo de expediente, y cómo**.
Quién lo lee y para qué → `README.md` §1 y §2.
El contrato de las vistas vive aparte, en `vistas.md`.

> **REQUIRED — coherencia con los skills técnicos.** Este contrato **resume** reglas cuya fuente de verdad son `k-tramite`, `k-tipo-expediente` (entero, con todos los ficheros que indexa su `SKILL.md`), `k-validaciones`, `k-datainit` y `k-secure-coding`. Si se cambia algo aquí o allí, **MUST** mantenerse sincronizados.

---

## 0. REGLA DE GENERALIDAD — léela antes que nada

**CRITICAL** → `README.md` §0 (el contrato describe el patrón, nunca un trámite concreto).

### 0.1 Placeholders

| Placeholder | Significado | Forma |
|---|---|---|
| `<tramite>` | carpeta del trámite bajo `com/educaflow/tramites/` (puede llevar segmentos de agrupación) | `snake_case` |
| `<Code>` | `<code>` del `TramiteInstance.xml` | `UpperCamelCase`, sin guiones ni underscores |
| `<vN>` | carpeta de versión (`v1`, `v2`, …), posiblemente bajo segmentos de agrupación | `v` + número |
| `<VN>` | la versión en UpperCamel (`V1`, `V2`, …) | |
| `<Entidad>` | entidad JPA y **code del tipo de expediente** | `<Code><VN>` |
| `<basePackageName>` | paquete de la carpeta de versión | lo que sigue a `/java/`, con `/`→`.` |
| `<FASE>` / `<fase>` | `name` de una fase / su carpeta | `UPPER_SNAKE_CASE` / `toLowerCase` |
| `<ESTADO>` / `<Estado>` | `name` de un estado / en UpperCamel | `UPPER_SNAKE_CASE` / `UpperCamel` |
| `<EVENTO>` / `<Evento>` | `name` de un evento / en UpperCamel | `UPPER_SNAKE_CASE` / `UpperCamel` |
| `<PERFIL>` | valor del enum `Profile`: `CREADOR`, `TRAMITADOR`, `COLABORADOR`, `AFECTADO`, `SECRETARIO`, `DIRECTOR`, `AUDITOR` | `UPPER_SNAKE_CASE` |
| `<Campo>` | campo de la entidad, en UpperCamel para el getter | |
| `<doc>` | nombre base de un documento de `documentospdf/` | `camelCase` |

---

## 1. Qué produce el diseño (estructura de salida)

El diseñador escribe en su carpeta `design_<n>/` (al ganar el torneo se renombra a `design/`) **exactamente** esta estructura:

```
design/
├── design.md                          ← índice (frontmatter type: design + template: copiada de la spec)
├── TramiteInstance.xml                ← XML materializado, listo para copiar (con su <acl>, §14)
├── TipoExpedienteInstance.xml         ← XML materializado (con su <acl> si lo lleva, §14)
├── domains.xml                        ← XML materializado
├── views.xml                          ← XML materializado (form plantilla de la raíz de la versión)
├── estados.puml                       ← materializado
├── fases/<fase>/views.xml             ← XML materializado, uno por CADA fase
├── documentospdf/<doc>.xml            ← XML materializado, uno por documento (0..N)
├── documentospdf/_<fragmento>.xml     ← XML materializado, 0..N fragmentos reutilizables
└── test-e2e-desc.md                   ← tests E2E en Given/When/Then (§15.1)
```

`test-unit-desc.md` (no lo escribe el diseñador) y los `log_*.txt` (del motor) → `README.md` §3.

### 1.1 Principio rector — materializar vs describir

| Tipo de artefacto | Qué hace el diseño | Qué hace `/sdd-implementer` |
|---|---|---|
| **XML y `.puml`** | Los **materializa verbatim**: el fichero de `design/` es el artefacto final, ya escrito y completo | Lo **copia literalmente** a su ruta destino |
| **Java (`.java`) y Kotlin (`.kt`)** | **MUST NOT** materializarlos. Se **describen con precisión quirúrgica** en §8, §9 y §10 del `design.md` | Escribe el código a partir de esa descripción |

- **MUST NOT** existir ningún `.java` ni `.kt` dentro de `design/`.
- **MUST NOT** existir en `design/` ningún `i18n_es.csv` ni `i18n_ca.csv` (fallo **bloqueante**), ningún `estados.png`, ningún `States.java` ni ningún data-init de trámites/tipos: todos los genera el build.
- **MUST NOT** existir en `design/` la carpeta `documentospdf/originales/` ni ningún `.pdf` binario.
- Los XML materializados **MUST** estar completos y ser válidos: sin `TODO`, sin `...`, sin placeholders sin resolver ni atributos vacíos de esqueleto (`<button name="">` es un fallo bloqueante).

### 1.2 Qué NO va en el diseño

- **MUST NOT** incluir cuerpos de método Java/Kotlin implementados (nada de `if`/`for`/`switch` dentro de un método): §9 y §10 del `design.md` son **declarativos**, listas ordenadas de acciones y de reglas.
- **EXCEPCIÓN — el DSL del validador (§10 del `design.md`) SÍ se escribe con su sintaxis literal**: nombres de reglas y **argumentos exactos**.
- **MUST NOT** inventar fases, estados, eventos, campos ni documentos que la especificación no pida.
- Confinamiento de escritura → `SKILL.md` §2.4.

---

## 2. Estructura obligatoria de `design.md`

**MUST** tener estas secciones, con estos títulos y **en este orden**:

```markdown
---
type: design
template: <valor copiado del specification.md>
---

# Diseño: <nombre del trámite>

## 1. Objetivo
## 2. Identidad del trámite y del tipo
## 3. Máquina de estados
## 4. Modelo
## 5. Documentos PDF
## 6. Ficheros a crear o modificar
## 7. Pasos
## 8. Especificación del InitialEventManagerImpl
## 9. Especificación de los PhaseEventManagerImpl
## 10. Especificación de los StateEventValidatorImpl
## 11. Reparto de reglas
## 12. Asignación de perfiles
## 13. Tests
## 14. Notas y supuestos
## 15. Checklist del diseñador
```

- `template:` → `SKILL.md` §2.2 (se copia verbatim de la spec).
- §3–§17 de **este contrato** definen el contenido exigido a cada sección; una referencia a una sección del `design.md` lleva su nombre o el sufijo «del `design.md`»; un §N sin sufijo es de este contrato.

---

## 3. Sección «Objetivo»

**Una frase**: qué permite hacer el trámite y a quién. Nada más.

---

## 4. Sección «Identidad del trámite y del tipo»

Una tabla con **exactamente** estas filas:

| Dato | Valor |
|---|---|
| `code` del trámite | `<Code>` |
| Nombre visible (`<name>`) | … |
| `tipoUsuario` | … (**MUST** ser un valor del enum `TipoUsuarioCodigo` y existir en `tiposUsuario.xml` del data-init de common) |
| `unidadTramitadora` | … (**MUST** ser un valor del enum `UnidadTramitadoraCodigo` y existir en `UnidadesTramitadoras.xml` del data-init de expedientes) |
| Carpeta del trámite | `src/main/java/com/educaflow/tramites/<tramite>/` |
| Carpeta de la versión | `src/main/java/com/educaflow/tramites/<tramite>/<…segmentos…>/<vN>/` |
| `<defaultTipoExpediente>` | el **nombre de la carpeta** de versión (`<vN>`), **nunca** la ruta ni el code del tipo |
| `code` / entidad del tipo | `<Entidad>` = `<Code><VN>` |
| FQN de la entidad | `com.educaflow.subsystem.expedientes.db.<Entidad>` |
| `basePackageName` | `<basePackageName>` |
| Clase `States` (generada) | `<basePackageName>.States` |
| Form plantilla | `exp-<Entidad>-Templates` |

Reglas:

- **MUST NOT** llevar el `<Code>` guiones, underscores ni espacios; el `snake_case` es de la **carpeta**.
- **MUST NOT** anidar un trámite dentro de otro.
- La carpeta de versión se descubre **a cualquier profundidad** (los segmentos intermedios son solo agrupación); su **nombre** MUST ser único bajo su trámite.
- **Iniciativa de MODIFICACIÓN de una versión existente** (la spec lo declara en su línea «Versión»): fila adicional `| Modificación de | <carpeta de versión existente> |` con los valores del trámite **real**.
  La tabla **MUST** ir completa aunque el delta no cambie ningún valor; **MUST NOT** sustituirse por `*(sin cambios)*` (§8).

---

## 5. Sección «Máquina de estados»

### 5.1 Una tabla por fase

Una subsección `### Fase <FASE> — <title de la fase>` por cada fase, en el **orden en que se declaran** en el `TipoExpedienteInstance.xml` (el orden se verifica), con una fila por estado:

| estado | title | perfil | eventos | inicial | closed |
|---|---|---|---|---|---|
| `<ESTADO>` | … | `<PERFIL>` o `—` | `<EVENTO>,<EVENTO>` o `—` | `sí`/`—` | `sí`/`—` |

Reglas:

- **MUST** haber **exactamente un** estado con `inicial = sí` en **todo el tipo** (no uno por fase).
- La columna `eventos` **MUST** reflejar el atributo `events` en su **orden literal**.
- **MUST NOT** aparecer `EXIT` en `eventos`: es un **botón puro de UI** (`vistas.md`).
- `DELETE` **sí** se declara en `events` del estado desde el que se pueda borrar.
- La columna `perfil` **MUST** ser un `<PERFIL>` (§0.1) o `—`.
- **A1 — nombres reservados. MUST NOT** nombrar un estado o evento cuyo método derivado (`onEnter<Estado>`, `trigger<Evento>`, `getForState<Estado>InEvent<Evento>`) coincida por nombre (sin firma) con un método público de `PhaseEventManager`, `StateEventValidator` o `InitialEventManager`; en particular **MUST NOT** llamarse un estado `STATE` ni un evento `INITIAL_EVENT`.
- El `title` de la fase **no es documental**: es la cabecera que el usuario ve en **todos** los formularios.

### 5.2 Tabla de transiciones — la fuente de verdad de los `updateState`

Una única tabla, con **una fila por transición**:

| fase origen | estado origen | evento | guarda | fase destino | estado destino |
|---|---|---|---|---|---|
| `<FASE>` | `<ESTADO>` | `<EVENTO>` | `<campo>=<VALOR>` o `—` | `<FASE>` | `<ESTADO>` |

**CRITICAL — esta tabla es la fuente de verdad de los `updateState(...)` de «Especificación de los PhaseEventManagerImpl» y de las transiciones del `estados.puml`:** las tres **MUST** coincidir exactamente.

Reglas:

- **MUST** haber una fila por cada pareja (estado, evento) declarada, más la fila del arranque.
- **Arranque**: `fase origen`/`estado origen` = `[*]`, evento `—`, destino = el estado `inicial`.
- **`DELETE`**: `fase destino`/`estado destino` = `[*]` (§11.2).
- Una transición **puede cruzar de fase** (`updateState(States.<OtraFase>.<ESTADO>)`); su `onEnter` → §11.3.
- Un evento **puede ramificar**: varias filas con el mismo (origen, evento) y distinta `guarda`; la guarda **MUST** ser una condición sobre **un campo** de la entidad (típicamente un enum) y **MUST** cubrir todos los valores posibles o declarar el `default` como error.
- Un evento **puede no cambiar de estado** (destino = origen, guarda `—`); su `trigger*` **no** llama a `updateState`.
- Un mismo evento en **varios estados** de la fase: **varias filas**, **un solo** `trigger<Evento>` y **un método de validación por estado** (§12.1).

### 5.3 `estados.puml` materializado

**MUST** existir `design/estados.puml`, proyección fiel de §5.1 y §5.2:

- Cada fase es un **estado compuesto** `state <FASE> { ... }`.
- **CRITICAL — el alias de todo estado MUST ser `<FASE>_<ESTADO>`**.
- **MUST NOT** usarse un alias que no corresponda a un estado declarado.
- **MUST** aparecer **todo** estado del XML.
- **CRITICAL — exactamente una agrupación `state <FASE> { ... }` por cada fase del `TipoExpedienteInstance.xml`** y **todas** las transiciones de §5.2, ni una más ni una menos.
- Etiqueta de la transición: `<EVENTO>` sin guarda, `<EVENTO>[<campo>=<VALOR>]` con guarda.
- Un estado `closed` se anota `<FASE>_<ESTADO> : closed`.
- Arranque `[*] --> <FASE>_<ESTADO INICIAL>`; `DELETE` es `<FASE>_<ESTADO> -> [*] : DELETE`.

→ `ejemplos/estados-puml.md` (cárgalo cuando escribas `design/estados.puml`): ejemplo ilustrativo, no normativo, del esqueleto.

### 5.4 `TipoExpedienteInstance.xml` materializado

**MUST** existir `design/TipoExpedienteInstance.xml`, con raíz `<TipoExpediente>` y un único `<fases>`:

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<TipoExpediente>
    <fases>
        <fase name="<FASE>" title="<Título de la fase>">
            <state name="<ESTADO>" events="<EVENTO>,<EVENTO>" profile="<PERFIL>" title="<Título>"/>
            <state name="<ESTADO>" events="" profile="<PERFIL>" title="<Título>" closed="true"/>
        </fase>
    </fases>
    <acl>
        <ace perfil="<PERFIL>">
            <usuario cargo="<CARGO>"/>
        </ace>
    </acl>
</TipoExpediente>
```

- **MUST** escribirse siempre `events`, aunque sea `events=""`.
- **MUST NOT** usarse un `<states>` suelto en la raíz.
- **MUST NOT** usarse `ambitoCreador`/`ambitoResponsable`/`ambitoAuditor`.
- `<acl>` es opcional y hermano de `<fases>`: los perfiles que da **solo esta versión** (§14).

### 5.5 `TramiteInstance.xml` materializado

**MUST** existir `design/TramiteInstance.xml`, con raíz `<Tramite>` y los datos como **elementos**, no atributos:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<Tramite>
    <code><Code></code>
    <name><nombre visible></name>
    <tipoUsuario><TIPO_USUARIO_TRAMITE></tipoUsuario>
    <unidadTramitadora><UNIDAD_TRAMITADORA></unidadTramitadora>
    <defaultTipoExpediente><vN></defaultTipoExpediente>
    <help><![CDATA[ ... HTML ... ]]></help>
    <acl>
        <ace perfil="<PERFIL>">
            <usuario tipoUsuario="<TIPO_USUARIO>"/>
        </ace>
    </acl>
</Tramite>
```

- `<permitidoPresentarEnRepresentacion>` es opcional (default `false`); si es `true`, la versión **MUST** pedir y validar a la persona interesada, que nace vacía.
- `<acl>` es opcional: los perfiles que da el trámite en todas sus versiones (§14).
- **MUST NOT** usarse `<publico>` (sin efecto) ni `<privado>` (no existe).
- El `<help>` **MUST NOT** contener `]]>`.

---

## 6. Sección «Modelo»

### 6.1 Tabla de campos de la entidad

| nombre | tipo | ref | title | para qué sirve | quién lo rellena |
|---|---|---|---|---|---|
| `<campo>` | `string`/`integer`/`decimal`/`boolean`/`date`/`time`/`datetime`/`enum`/`many-to-one`/`one-to-many` | FQN o nombre del `ref`, o `—` | … o `—` | … | `usuario` \| `servidor` |

**CRITICAL — la columna «quién lo rellena» es normativa y decide la frontera de confianza.**

- `usuario` = lo aporta la persona desde el formulario en algún evento: **solo estos campos pueden aparecer en un `field(...)` del validador**, salvo el campo destino de una firma en cliente (§12.4).
- `servidor` = lo dicta el servidor (PDFs de un `trigger*`, resguardos de registro, calculados, snapshots); no va en ningún `field(...)` (§12.3).
- **Motivo (CRITICAL):** declarar un campo en un `field(...)` lo hace **escribible por el cliente** (`k-secure-coding`).
- **MUST NOT** listar los campos heredados de `Expediente` (`tipoExpediente`, `name`, `numeroExpediente`, `codePhase`, `namePhase`, `codeState`, `nameState`, `fechaUltimoEstado`, `abierto`, `historialEstados`, `centro`, `usuarioRegistrador`, `personaSolicitante`, `personaInteresada`) ni los de `ExpedienteResoluble` si extiende de ella (§6.3), ni redeclararlos en el `domains.xml`.
  Sí pueden **referenciarse** desde §8, §9 y §11 del `design.md` y desde las vistas.
- Todo campo `servidor` **MUST** estar respaldado por al menos una acción de «Especificación del InitialEventManagerImpl» o «Especificación de los PhaseEventManagerImpl» que lo asigne; si ninguna lo asigna, sobra el campo o falta la acción.

> **Ejemplo** (ilustrativo, NO normativo): un campo `many-to-one` a `com.axelor.meta.db.MetaFile` que un `trigger*` rellena con el PDF que acaba de generar es `servidor`; el `MetaFile` que la persona sube desde el formulario es `usuario`.

### 6.2 Tabla de enums

Una fila por ítem:

| enum | numeric | ítem | title | value |
|---|---|---|---|---|
| `<Nombre><Entidad>` | `sí`/`—` | `<ITEM>` | … | … o `—` |

- **CRITICAL** — el `name` de todo enum propio **MUST** llevar `<Entidad>` como **sufijo** (paquete compartido).
- `value` solo aplica si el enum es `numeric="true"`.

### 6.3 `domains.xml` materializado

**MUST** existir `design/domains.xml`:

- **MUST** declarar `<module name="expedientes" package="com.educaflow.subsystem.expedientes.db"/>`; **MUST NOT** cambiarse.
- **CRITICAL — la entidad del tipo MUST ser la PRIMERA `<entity>` del fichero**; **MUST NOT** ponerse una auxiliar por delante.
- **MUST** ser `<entity name="<Entidad>" extends="Expediente">` **o** `extends="ExpedienteResoluble"`: cuál de las dos → `k-tipo-expediente/modelo.md` §1 (`ExpedienteResoluble` es la base **compartida** de `src/main/java/com/educaflow/tramites/shared/expedienteresoluble/domains.xml`, que no es un tipo de expediente).
  - Con `extends="Expediente"`, el tipo **MUST** declarar él mismo los `MetaFile` del ciclo de resolución que necesite (los de la columna «en qué campo se guarda» de §7).
  - Con `extends="ExpedienteResoluble"`, hereda sin redeclararlos los campos que lista `k-tipo-expediente/modelo.md` §1 (los `MetaFile` y `<datetime>` del ciclo de resolución y los de la verificación); el tipo declara solo los suyos propios.
  - Si alguna vista incluye un panel `expedienteresoluble.*`, la base **MUST** ser `ExpedienteResoluble` (`vistas.md` §2.3).
- Los enums van como `<enum>` hermanos de la entidad, con el sufijo de §6.2.
- **MUST** ser `<extra-code-model>` y no `<extra-code>`.

**Regla de obligatoriedad (CRITICAL, específica de expedientes).** **MUST NOT** usarse `required="true"` en el `domains.xml` para un campo que la persona rellena durante la tramitación: el expediente existe en BD desde el estado inicial con esos campos vacíos.
La obligatoriedad es **por pareja (estado, evento)** y vive en el DSL del validador (`+Required()`), nunca en el modelo (§12, §13).

- ✅ CORRECTO: `<string name="<campo>"/>` en el modelo + `field(model::get<Campo>) { +Required() }` en la pareja (estado, evento) donde se pide.
- ❌ INCORRECTO: `<string name="<campo>" required="true"/>` (rompe el alta del expediente y los estados intermedios).

**Bloque `<extra-code-model>`.** Si el tipo genera **al menos un** PDF, el `domains.xml` **MUST** llevar este bloque, con **una constante por cada `documentospdf/<doc>.xml`** (nombre base en `UPPER_SNAKE_CASE`) y su ruta de recurso absoluta:

```xml
<extra-code-model>
<![CDATA[

    public enum TipoDocumentoPdf {
        <DOC>("/com/educaflow/tramites/<tramite>/<…>/<vN>/documentospdf/<doc>.xml");

        private final String fileName;

        // Constructor privado del enum
        TipoDocumentoPdf(String fileName) {
            this.fileName = fileName;
        }

        // Getter
        public String getFileName() {
            return fileName;
        }
    }


    public com.educaflow.base.infrastructure.pdf.DocumentoPdf getDocumentoPdf(TipoDocumentoPdf tipoDocumentoPdf) {
        return com.educaflow.subsystem.expedientes.util.ExpedienteDocumentoPdfUtil.getDocumentoPdf(this, tipoDocumentoPdf.getFileName());
    }

]]>
</extra-code-model>
```

- Con **cero** PDFs, **MUST NOT** llevar el bloque.
- Los fragmentos (prefijo `_`) **MUST NOT** tener constante.
- **MUST NOT** personalizarse más allá de las constantes de los documentos reales.

---

## 7. Sección «Documentos PDF»

Sin ningún documento PDF, la sección lo dice en una frase y no lleva tabla. Con alguno → `documentos-pdf.md` (cárgalo cuando el tipo genere al menos un documento PDF): la tabla, sus reglas y las raíces XML.

---

## 8. Sección «Ficheros a crear o modificar»

Una tabla con **exactamente** estas columnas y este título de sección:

| Fichero | Acción | Skill | Descripción |
|---------|--------|-------|-------------|

Reglas:

- **MUST** haber **una fila por cada fichero real del árbol** que la implementación crea o modifica, ni una de más ni una de menos; rutas **relativas a la raíz del proyecto**.
- **MUST NOT** aparecer ningún `i18n_*.csv`, `estados.png`, `States.java`, data-init generado ni fichero bajo `build/`.
- `Acción` es `Crear` o `Modificar`. Un `Crear` cuyo destino ya exista en el árbol es **erróneo**: es `Modificar`, y el XML del diseño **MUST** ser el fichero real como base **más** el delta.
- `Skill` nombra el skill que gobierna ese fichero.
- `Descripción`: para un XML, **de qué fichero de `design/` se copia**; para un `.java`/`.kt`, **qué sección de `design.md` lo especifica**.

Inventario mínimo (rutas relativas a `src/main/java/com/educaflow/tramites/`):

| Fichero | Acción | Skill |
|---|---|---|
| `<tramite>/TramiteInstance.xml` | Crear | `k-tramite` |
| `<tramite>/…/<vN>/TipoExpedienteInstance.xml` | Crear | `k-tipo-expediente` |
| `<tramite>/…/<vN>/domains.xml` | Crear | `k-tipo-expediente` |
| `<tramite>/…/<vN>/InitialEventManagerImpl.java` | Crear | `k-tipo-expediente` |
| `<tramite>/…/<vN>/views.xml` | Crear | `k-tipo-expediente` |
| `<tramite>/…/<vN>/estados.puml` | Crear | `k-tipo-expediente` |
| `<tramite>/…/<vN>/<fase>/PhaseEventManagerImpl.java` | Crear | `k-tipo-expediente` |
| `<tramite>/…/<vN>/<fase>/StateEventValidatorImpl.kt` | Crear | `k-tipo-expediente`, `k-secure-coding` |
| `<tramite>/…/<vN>/<fase>/views.xml` | Crear | `k-tipo-expediente` |
| `<tramite>/…/<vN>/documentospdf/<doc>.xml` | Crear | `k-tipo-expediente` |

Las tres filas de fase se repiten **por cada fase**; la de `documentospdf`, **por cada documento y fragmento** (sin PDFs, no existen).

**Iniciativa de MODIFICACIÓN de una versión existente** → `modificacion.md` «Ficheros y secciones» (cárgalo cuando la iniciativa sea de MODIFICACIÓN): la tabla lista solo el delta y qué secciones van siempre completas.

---

## 9. Sección «Pasos»

Una subsección `### Paso N — <fichero o grupo>` por cada fila (o grupo homogéneo de filas) de la tabla anterior, **en el orden obligatorio de creación**:

| Paso | Contenido |
|---|---|
| 1 | `TramiteInstance.xml` |
| 2 | `TipoExpedienteInstance.xml` **completo** (todas las fases, todos los estados, todos los `events`) |
| 3 | **Ejecutar `CreateFilesTask`** (§9.1) |
| 4 | `domains.xml` |
| 5 | `views.xml` de la raíz de la versión |
| 6 | `InitialEventManagerImpl.java` |
| 7 | `<fase>/PhaseEventManagerImpl.java` — uno por fase |
| 8 | `<fase>/StateEventValidatorImpl.kt` — uno por fase |
| 9 | `<fase>/views.xml` — uno por fase |
| 10 | `estados.puml` |
| 11 | `documentospdf/*.xml` (si los hay) |
| 12 | Verificación final: `just stop build start` |

**MUST NOT** alterarse ese orden. Los pasos 7, 8 y 9 se instancian **una vez por fase**; el 11, una vez por documento (o uno que los agrupe).

**Iniciativa de MODIFICACIÓN de una versión existente** → `modificacion.md` «Pasos» (cárgalo cuando la iniciativa sea de MODIFICACIÓN): un paso por fila del delta.

### 9.1 Paso 3 — CreateFilesTask (CRITICAL)

**MUST** existir un paso dedicado **exactamente** en esa posición (tras el `TipoExpedienteInstance.xml`, antes de rellenar nada) —**salvo** en una modificación que no añade ninguna fase, donde **MUST NOT** existir (§9)—, con este cuerpo:

```
./gradlew -q CreateFilesTask -Ptipo=src/main/java/com/educaflow/tramites/<tramite>/<…>/<vN>
```

El paso **MUST** declarar además:

- Que la tarea **lee** el `TipoExpedienteInstance.xml`, así que el paso 2 tiene que estar **completo** antes: cada `<fase>` produce su subcarpeta.
- Qué crea: en la raíz de la versión `domains.xml`, `views.xml` e `InitialEventManagerImpl.java`; en **cada** `<fase>/`, `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt` y `views.xml`.
- Que la verificación es una línea `CREADO <ruta>` por cada uno de esos ficheros.
- Que es **idempotente y nunca pisa lo ya escrito**.
- **MUST NOT** usarse `-Pfase` (acota a una fase y no genera los ficheros de la raíz); si alguna vez se usara, **MUST** ir junto con `-Ptipo`.
- **MUST NOT** engancharse al build: compilar no debe escribir en `src/main/java`.

### 9.2 Pasos de ficheros XML y `.puml`

El cuerpo del paso es, literalmente, de esta forma:

> El fichero está materializado en `design/<x>`. **Cópialo literalmente** a `<ruta destino en el árbol>`, **sobrescribiendo** el esqueleto que dejó `CreateFilesTask` si lo hay. **MUST NOT** modificarlo, reescribirlo ni regenerarlo.

Más una **verificación** concreta: el fichero existe, el `diff` con el del diseño es vacío y, en los `views.xml` de fase, ningún `<button name="">` quedó sin rellenar.

### 9.3 Pasos de ficheros Java/Kotlin

El cuerpo del paso **MUST**:

1. Nombrar el fichero destino y el FQCN de la clase.
2. Apuntar, con el título exacto de la sección, a su especificación quirúrgica: `## 8. Especificación del InitialEventManagerImpl`, `## 9. …` o `## 10. …`.
3. Declarar el supertipo/interfaz y el parámetro de tipo.
4. Declarar la verificación: compila; un método por cada elemento de la lista de cobertura de §11.4 y de la tabla de §12.1 **de este contrato**; y, para el `InitialEventManagerImpl`, cada asignación de la tabla de §10.

**MUST NOT** duplicar la especificación en el paso: una sola fuente de verdad en §8/§9/§10 del `design.md`.

> **REQUIRED para `/sdd-implementer`:** toda tarea que materialice un `.java` o un `.kt` **MUST** leer el `design.md` **entero** (secciones 8, 9 y 10 incluidas), no solo su `## Paso N`.

### 9.4 Paso 12 — verificación final

**MUST** ser el último y **MUST** contener el comando exacto `just stop build start` y qué se comprueba:

- `BUILD SUCCESSFUL`, con los tests de `com/educaflow/tiposexpedientes` y `com/educaflow/views` en verde.
- Que se regeneró `estados.png`.
- **REQUIRED — comprobación en runtime** de lo que el build no ve (los tests cubren la forma, no el comportamiento):
  - navegar por **todos** los estados con usuarios de los perfiles adecuados, siguiendo las transiciones del `.puml`;
  - que `personaSolicitante`/`personaInteresada` quedan rellenas;
  - que las expresiones Groovy de los PDFs se evalúan; lo que en `documentospdf/` depende de un dato opcional se protege con `visible`.

---

## 10. Sección «Especificación del InitialEventManagerImpl»

Fichero: `<vN>/InitialEventManagerImpl.java`, **en la raíz de la carpeta de versión, NUNCA en una subcarpeta de fase**.

**MUST** declarar:

```java
package <basePackageName>;

public class InitialEventManagerImpl implements InitialEventManager<<Entidad>> {
    @Override
    public void triggerInitialEvent(<Entidad> expediente, InitialEventContext initialEventContext) throws BusinessException { … }
}
```

- **MUST** existir **exactamente uno por tipo**, con FQCN `<basePackageName>.InitialEventManagerImpl`.
- **MUST NOT** usarse `InitialEventManager` en crudo.
- **MUST** declarar **exactamente un** `triggerInitialEvent(<Entidad>, InitialEventContext): void`, sin anotación.

**Contenido obligatorio de la sección**: una tabla de asignaciones **en orden**:

| # | Setter | Fuente del valor | Por qué |
|---|---|---|---|
| 1 | `set<Campo>(…)` | expresión exacta (constante, `LocalDate.now()…`, un campo de `getUsuarioRegistrador()`, un objeto construido…) | … |

**CRITICAL — el orden es normativo.**

Reglas que la sección **MUST** hacer explícitas:

- Lo que el `Tramitador` ya rellena **antes** y **MUST NOT** reasignarse: `tipoExpediente`, `centro`, `usuarioRegistrador`, `name`, `numeroExpediente`.
- Lo que hace **después** y tampoco es cosa de este método: comprobar el perfil del estado inicial, crear el `HistorialEstado` y llamar al `onEnterState`.
- **CRITICAL** — si algún `trigger*` llama a `createRegistroEntrada`, el método **MUST** dejar `personaSolicitante` y `personaInteresada` no nulos (con `null` lanza NPE y nada lo verifica en build).
  Si el tipo no crea registros de entrada, la sección **MUST** decirlo explícitamente.
- **MUST** fijar el estado inicial con `initialEventContext.updateState(States.<Fase>.<ESTADO>)` como **última fila** (con la guarda de cada rama si depende de algo, p.ej. `presentadoEnPapel`).

Dependencias a inyectar (`@Inject`), si las hay: lista con tipo y para qué se usa; si no hay ninguna, decirlo.

---

## 11. Sección «Especificación de los PhaseEventManagerImpl»

Una subsección `### Fase <FASE>` **por cada fase**, con esta forma:

```java
package <basePackageName>.<fase>;

public class PhaseEventManagerImpl extends PhaseEventManager<<Entidad>> {
    @Inject
    public PhaseEventManagerImpl(<Entidad>Repository repository) {
        super(<Entidad>.class);
        this.repository = repository;
    }
}
```

### 11.1 Cabecera de la fase

**MUST** declarar:

- FQCN: `<basePackageName>.<fase>.PhaseEventManagerImpl`; la **carpeta MUST llamarse como la fase en minúsculas**.
- Supertipo: `extends PhaseEventManager<<Entidad>>` — **MUST NOT** usarse en crudo.
- Interfaces adicionales implementadas, si las hay, con su porqué y sus métodos.
- Constructor `@Inject` con el `<Entidad>Repository` y `super(<Entidad>.class)`.
- **Dependencias a inyectar** (`@Inject`), una por línea: tipo, nombre y uso. Toda dependencia usada por un `trigger*` **MUST** estar declarada aquí.
- **Constantes de clase** que necesiten los `trigger*` (típicamente `private static final String <nombre> = "<campoFirma>";`, §7).
- El `import` de `States` **MUST** ser el de la **propia versión** (`<basePackageName>.States`); **MUST NOT** referenciarse el de otro tipo o versión.

### 11.2 Lista de `trigger<Evento>`

**MUST** haber **exactamente un** `trigger<Evento>` por cada evento de **la unión sin repetir de los `events` de todos los estados de la fase**, incluido `DELETE` si está declarado:

```java
@WhenEvent
public void trigger<Evento>(<Entidad> expediente, <Entidad> original, EventContext eventContext) throws BusinessException
```

- **DOS** parámetros de entidad: el actual y el original clonado.
- **MUST NOT** sobrar ningún `@WhenEvent` de un evento que no sea de **la propia fase**.
- **MUST NOT** declararse `triggerInitialEvent` en un `PhaseEventManagerImpl`.
- **MUST NOT** declararse `triggerExit` (§5.1).

Por **cada** trigger, una **lista numerada de acciones en orden**. **CRITICAL — el ORDEN de las acciones es normativo.**

Vocabulario de acciones (uno por línea; el diseño usa esta notación, no código):

| Acción | Notación | Efecto |
|---|---|---|
| Generar PDF | `GENERAR_PDF(<DOC>)` | `expediente.getDocumentoPdf(<Entidad>.TipoDocumentoPdf.<DOC>)` |
| Firmar en servidor | `FIRMAR_SERVIDOR(cargo=<DIRECTOR\|SECRETARIO\|DNI:<expr>\|DUMMY>, campo=<constante>, [motivo=…], [mensaje=…])` | `documentoPdf.firmar(certificadoDigitalService.getByCentroCargo(<centro>, CargoCodigo.<CARGO>), new CampoFirma(<constante>)…)` |
| Materializar | `CREAR_METAFILE → <campo>` | `documentosActos.generarSolicitud(expediente, <documentoPdf>)` o `documentosActos.generarResolucion(expediente, <documentoPdf>)`, según el campo (`DocumentosActos` pone `pdf<X>` y su `fechaHoraPdf<X>`) |
| Registro de entrada | `REGISTRO_ENTRADA(documento=<campo>, anexos=[<campo>,…]) → <campo>` | `eventContext.createRegistroEntrada(…)`; el `<campo>` destino recibe `registro.getDocumentoResguardoPresentacion()` |
| Registro de salida | `REGISTRO_SALIDA(documento=<campo>, anexos=[<campo>,…]) → <campo>` | `eventContext.createRegistroSalida(…)`; el `<campo>` destino recibe `registro.getDocumento()` |
| Limpiar campos | `LIMPIAR(<campo>, <campo>)` | `expediente.set<Campo>(null)` para cada uno |
| Asignar | `ASIGNAR(<campo> = <expresión>)` | asignación de un campo `servidor` |
| Transición | `UPDATE_STATE(States.<Fase>.<ESTADO>)` | `eventContext.updateState(...)` |
| Transición ramificada | `UPDATE_STATE segun <campo>: <VALOR> → States.<Fase>.<ESTADO>; …; default → error` | `switch` sobre el discriminador |
| Error de negocio | `ERROR_NEGOCIO(<condición>, <qué transmite el mensaje>)` | `throw new BusinessException(...)` |
| Llamada a otro subsistema | `SERVICIO(<tipo>.<método>(…))` | dependencia inyectada declarada en §11.1 |

Reglas de los triggers:

- El `campo` de `FIRMAR_SERVIDOR` es una constante `String` de la fase con el `campoFirma` del documento (§7). **MUST NOT** firmarse en un `Rectangulo` de coordenadas un documento generado de `documentospdf/`.
- **LIMIT: un solo `createRegistroEntrada` y un solo `createRegistroSalida` por evento.**
- El `documentoPdf` de un `create*` **MUST NOT** ser `null`; los anexos se clonan, `null` se admite como lista vacía, y cada `MetaFile` **MUST** tener `fileName` no nulo.
- Los `create*` **NO** hacen `repository.save` (persisten por cascada).
- Un trigger **puede** no llamar a `UPDATE_STATE` y **MUST** declararlo explícitamente: `UPDATE_STATE: ninguno (permanece en <ESTADO>)`.
- **`triggerDelete` MUST NOT** llamar a `UPDATE_STATE`; su cuerpo puede quedar **vacío**.
- El destino de cada `UPDATE_STATE` **MUST** coincidir con la tabla de transiciones (§5.2), guarda incluida.
- **MUST NOT** comprobar el trigger si el evento es disparable desde el estado actual.
- **MUST NOT** validar datos del usuario en un trigger: eso es del validador (§12).
- Al ramificar sobre el **estado actual**, el discriminador es `States.INSTANCE.getState(codePhase, codeState)` y el `switch` **solo** recibe estados de la **propia fase**; el `default` es **obligatorio**.
- Los errores de negocio **MUST** lanzarse como `BusinessException`.
- **MUST NOT** usarse `System.out`: logger slf4j.

> **Ejemplo** (ilustrativo, NO normativo): un trigger que genera un PDF, lo firma con el cargo del centro, lo registra de salida y ramifica:
>
> 1. `GENERAR_PDF(INFORME)`
> 2. `FIRMAR_SERVIDOR(cargo=DIRECTOR, campo=CAMPO_FIRMA_INFORME)`
> 3. `CREAR_METAFILE → pdfTemporal`
> 4. `REGISTRO_SALIDA(documento=pdfTemporal, anexos=[adjuntoAportado]) → pdfInforme`
> 5. `UPDATE_STATE segun sentidoDecision: APROBAR → States.Revision.APROBADO; DENEGAR → States.Revision.DENEGADO; default → error`
>
> (`INFORME`, `sentidoDecision`, `Revision`, `APROBADO`… son nombres **inventados** para el ejemplo.)

### 11.3 Lista de `onEnter<Estado>`

**MUST** haber **exactamente un** `onEnter<Estado>` por cada estado de la fase, **incluidos los estados sin eventos y los `closed`**:

```java
@OnEnterState
public void onEnter<Estado>(<Entidad> expediente, EventContext eventContext)
```

- **UN** solo parámetro de entidad.
- **CRITICAL — el nombre lleva el estado SIN la fase.**
- **MUST NOT** sobrar ningún `@OnEnterState` que no corresponda a un estado de la propia fase.
- La sección **MUST** listarlos todos y marcar cada uno como `vacío` o con su lista numerada de acciones (mismo vocabulario que §11.2, salvo `UPDATE_STATE`).
- **El `onEnter` lo atiende el manager de la fase del estado al que se LLEGA**, que puede ser distinta de la del evento.

### 11.4 Lista de cobertura de la fase

Al final de cada `### Fase <FASE>`, una lista explícita:

- Eventos de la fase (unión de los `events` de sus estados) y su `trigger*`.
- Estados de la fase y su `onEnter*`.
- **MUST NOT** factorizarse ningún `trigger*`/`onEnter*` en una superclase compartida entre fases o versiones (un método heredado no cuenta); la lógica común se declara en cada fase delegando en un helper o servicio.

---

## 12. Sección «Especificación de los StateEventValidatorImpl»

Una subsección `### Fase <FASE>` **por cada fase**:

```kotlin
package <basePackageName>.<fase>

import com.educaflow.subsystem.expedientes.db.<Entidad> as model

class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForState<Estado>InEvent<Evento>(): BeanValidationRules {
        return rules {
            field(model::get<Campo>) {
                +Required()
            }
        }
    }
}
```

### 12.1 Cobertura

**MUST** haber **exactamente un** método por cada **pareja (estado, evento)** declarada en la fase, **salvo las del evento `DELETE`**:

- Nombre: `getForState<Estado>InEvent<Evento>` (estado **sin** la fase).
- Anotado **`@BeanValidationRulesForStateAndEvent`**, con **cero parámetros**.
- **CRITICAL — se recorre estado a estado**: un mismo evento en tres estados son **tres métodos**, mientras que en el `PhaseEventManagerImpl` es **un único** trigger.
- **MUST NOT** sobrar ningún método anotado cuya pareja no esté declarada en la propia fase.
- `getForState<Estado>InEventDelete` **MUST NOT** escribirse.
- **MUST NOT** devolverse `null`: un evento sin validaciones **MUST** declararse como `rules { }` vacío.

**MUST** incluirse, por fase, una **tabla de cobertura**:

| estado | evento | método | ¿reglas? |
|---|---|---|---|
| `<ESTADO>` | `<EVENTO>` | `getForState<Estado>InEvent<Evento>` | sí / `rules { }` vacío |
| `<ESTADO>` | `DELETE` | **ninguno** (exento) | — |

### 12.2 Contenido de cada método

Por cada método, la lista **ordenada** de `field(...)` y, dentro de cada uno, las reglas del DSL **con sus argumentos literales**, con la sintaxis real:

```kotlin
field(model::get<Campo>) {
    +Required()
    +Pattern("<regex literal>")
}
field(model::get<Campo>) {
    +ifValueIn(model::get<CampoDiscriminador>, listOf(<Enum><Entidad>.<VALOR>, <Enum><Entidad>.<VALOR>)) {
        +Required()
        +GreaterThan(model::get<OtroCampo>)
    }
}
```

Catálogo de reglas disponibles y sus argumentos → `k-tipo-expediente/validator.md` §3; `Lambda`/`ifLambda` **solo** si ninguna genérica cubre la comprobación (`validator.md` §3.1).

- Los argumentos **MUST** ir literales y resueltos.
- **MUST** elegir la regla genérica cuando exista; el `mensaje` de la `VAL-` de la spec **no** justifica una `Lambda`. Con una genérica, el mensaje que ve el usuario es el fijo de esa regla («Es requerido», «La fecha debe ser hoy o en el pasado»…): el diseño lo anota junto a la regla y el `test-e2e-desc.md` espera **ese** mensaje, no el de la spec.
- El diseño **MUST** declarar los `import` de los enums propios usados en un `ifValueIn`.

### 12.3 Frontera de confianza (CRITICAL)

**El validador no es solo un validador: es la lista de campos que el cliente puede dictar en ese evento.**

- **MUST NOT** aparecer en ningún `field(...)` un campo clasificado `servidor` en §6.1, salvo el campo destino de una firma en cliente (§12.4) — ni `codePhase`, `codeState`, `abierto`, `centro`, `usuarioRegistrador`, ni ningún `MetaFile` que genere un `trigger*`, ni ningún resguardo de registro, ni ningún campo calculado.
- Cada campo editable en la vista de un estado **MUST** aparecer en el `field(...)` del evento que se dispara desde esa vista: si no, **no se copia** y el valor se pierde en silencio.
- **MUST NOT** confiarse en `readonly`/`showIf`/`hidden` de la vista como defensa.
- **CRITICAL** — esta puerta **NO** protege el endpoint REST automático `POST /ws/rest/<FQN>` (→ `k-secure-coding` §1): son **dos puertas distintas**.
  **MUST NOT** darse por protegida una entidad de expediente porque su tramitación valide por evento, y **MUST NOT** introducirse un `ModelService` deny-all de expedientes como parche puntual.
- **MUST NOT** ponerse lógica de negocio (transiciones, generación de PDF) en el validador.

### 12.4 Firma en cliente — la pieza del validador

Si un documento se firma en cliente (AutoFirma), el par de campos `MetaFile` (`<campoOrigen>`, `<campoDestino>`) se valida **en el campo destino**:

```kotlin
field(model::get<CampoDestino>) {
    +Required()
    +FirmaPdf(model::get<CampoOrigen>)
}
```

Las otras dos piezas del patrón (par de campos del `domains.xml` y botón de la vista) → `vistas.md` §6.

---

## 13. Sección «Reparto de reglas»

**MUST** declarar en qué capa vive cada tipo de regla y **MUST** incluir esta tabla:

| Tipo de regla | Capa | Cómo se escribe |
|---|---|---|
| Tipo, longitud máxima de columna, referencia, enumerado | **modelo XML** (`domains.xml`) | atributos de `<string>`/`<integer>`/`<enum>`/`<many-to-one>` |
| Obligatoriedad de un campo **en un evento** | **DSL del validador** | `+Required()` en la pareja (estado, evento) |
| Formato, rango, longitud, comparación entre campos, tipo/tamaño de fichero, firma | **DSL del validador** | `Pattern`, `MinValue`/`MaxValue`, `MinLength`/`MaxLength`, `GreaterThan`, `FileType`/`FileMaxSize`, `FirmaPdf` |
| Obligatoriedad **condicional** (depende del valor de otro campo) | **DSL del validador** | `ifValueIn(...) { +Required() }` |
| Qué campos puede dictar el cliente en un evento | **DSL del validador** | el conjunto de `field(...)` de esa pareja (§12.3) |
| Efectos: generar PDF, firmar, registrar, transicionar, limpiar, calcular | **`trigger*`** del `PhaseEventManagerImpl` | lista de acciones de §11.2 |
| Inicialización del expediente | **`triggerInitialEvent`** | §10 |
| Mostrar/ocultar/deshabilitar, ayudas, confirmaciones | **vista** | `showIf`/`hideIf`/`readonly`, `<help>`, `prompt` — **solo UX, NUNCA defensa** |

Reglas duras: las de §6.3 (`required`), §11.2 (validar en trigger) y §12.3 (lógica en el validador, vista como defensa); y **MUST NOT** escribirse la inicialización del expediente en un `PhaseEventManagerImpl`.

La sección **MUST** listar, además, cada regla funcional de la especificación con la capa a la que se lleva; una regla que el diseño descarta **MUST** aparecer con su justificación.

---

## 14. Sección «Asignación de perfiles»

Cálculo de los perfiles (tablas `AceProfile*`) → `src/main/java/com/educaflow/subsystem/security/CLAUDE.md`.
El diseño solo escribe en dos, por el `<acl>` de los ficheros maestros que ya materializa:
- `<acl>` de `TramiteInstance.xml` (`AceProfileTramite`): el trámite, **todas** sus versiones.
- `<acl>` de `TipoExpedienteInstance.xml` (`AceProfileTipoExpediente`): **solo** esa versión; hay que repetirlo en cada versión nueva.
- `AceProfileGlobal` y `AceProfileTipoUsuarioTramite` (data-init de security) no los escribe **nadie** desde un trámite.

### 14.1 Tabla

| perfil | actor | tipo de actor | origen |
|---|---|---|---|
| `<PERFIL>` | `<CODE>` | `TipoUsuario` \| `Cargo` | `<acl>` del trámite \| `<acl>` del tipo \| security `AceProfileGlobal` \| security `AceProfileTipoUsuarioTramite` |

Una fila por cada perfil que use algún estado del tipo, **incluidas** las que ya da security (con su origen), para que se vea quién alcanza cada estado.

### 14.2 Reglas

- Para el perfil del estado **inicial** (crear) **SHOULD** preferirse el `<acl>` del trámite: sobrevive a las versiones.
- Un `<ace perfil="CREADOR">` da derecho a crear, nunca a actuar en los estados de `CREADOR` de expedientes ajenos.
- Los perfiles de los estados **posteriores** **SHOULD** ir también en el `<acl>` del trámite; el del tipo solo cuando el perfil dependa de la versión.
- **MUST** quedar asignado a alguien, desde un origen de §14.1, **todo** perfil que use algún estado (un perfil sin actor deja el estado inalcanzable). **MUST NOT** contarse con `AceProfileCentro` ni `AceProfileExpediente`: se rellenan en runtime.
- El diseñador **MUST** leer `src/main/java/com/educaflow/subsystem/security/data-init/input/AceProfileGlobal.xml` y `AceProfileTipoUsuarioTramite.xml` y **MUST NOT** repetir en un `<acl>` un perfil que el mismo actor ya tiene por ahí para el `tipoUsuario` del trámite.
- **MUST NOT** modificarse esos dos ficheros de security.
- La `<permission name="<Entidad>.all">` del tipo la genera el build (agujero sin `condition`): el diseño **MUST NOT** escribirla en ningún `auth-*.xml` ni intentar taparlo por su cuenta.

### 14.3 Formato del `<ace>`

Va en el `<acl>` de `design/TramiteInstance.xml` (§5.5) o de `design/TipoExpedienteInstance.xml` (§5.4); ningún otro fichero del diseño lleva perfiles.

- **MUST** llevar el atributo `perfil` (constante del enum `Profile`, `subsystem/expedientes/domains/Profile.xml`) y un hijo `<usuario>` con **exactamente uno** de `tipoUsuario` (`TipoUsuario.codigo`, de `subsystem/common/data-init/input/tiposUsuario.xml`) o `cargo` (`Cargo.code`: valor del enum `CargoCodigo`, que coincide con `subsystem/common/data-init/input/cargos.xml`). 
- **MUST NOT** llevar `<tramite>` ni `<tipoExpediente>`.
- Un cargo **sí** puede darse en el `<acl>` del trámite.
- ✅ CORRECTO: `<ace perfil="<PERFIL>"><usuario cargo="<CARGO>"/></ace>`
- ❌ INCORRECTO: `<ace perfil="<PERFIL>" cargo="<CARGO>"/>` (formato antiguo, sin `<usuario>`)
- ❌ INCORRECTO: `<ace perfil="<PERFIL>"><usuario cargo="<CARGO>" tipoUsuario="<TIPO_USUARIO>"/></ace>` (dos actores)
- ❌ INCORRECTO: `<ace perfil="<PERFIL>"><usuario tipoUsuario="<TIPO_USUARIO>"/><tramite code="<Code>"/></ace>` (el trámite es implícito, sobra)

---

## 15. Sección «Tests»

### 15.1 `design/test-e2e-desc.md` — lo escribe el diseñador

**MUST** existir (Given/When/Then); contenido obligatorio → `tests-e2e.md` §3.

### 15.2 `design/test-unit-desc.md` — lo escribe el rol `test-unitarios`

**CRITICAL** — no se proponen tests nuevos en `tiposexpedientes/` ni unitarios de las tres clases → `tests-unitarios.md` §1.

### 15.3 Tests E2E supersedidos — **solo** en una iniciativa de MODIFICACIÓN

→ `tests-supersedidos.md` (cárgalo cuando la iniciativa sea de MODIFICACIÓN de una versión existente): cuándo y cómo se escribe la subsección `### Tests E2E supersedidos`.

La sección `## 13. Tests` del `design.md` **MUST** referenciar ambos ficheros y, en una modificación que invalide tests, llevar además la subsección de §15.3.

---

## 16. Sección «Notas y supuestos»

Decisiones tomadas ante ambigüedades de la especificación: cada supuesto en una línea, con qué se asumió y por qué; si además es una decisión `D<k>` de `decisiones.md`, la línea la cita.

---

## 17. Sección «Checklist del diseñador»

→ `checklist-disenador.md` (cárgalo cuando, como diseñador, apliques la autocorrección final y escribas la sección `## 15. Checklist del diseñador` del `design.md`): la lista, qué hacer con lo residual y cómo se reproduce.
