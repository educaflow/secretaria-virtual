# Contrato del diseño de un tipo de expediente

Define **qué produce el diseño de un trámite y de su tipo de expediente, y cómo**: la estructura de `design/`, la estructura obligatoria del `design.md`, qué se materializa verbatim y qué se describe, el orden de los pasos, la especificación quirúrgica de las clases Java/Kotlin y el checklist.
Quién lo lee y para qué → `README.md` §3. El contrato de las vistas vive aparte, en `vistas.md`.

> **REQUIRED — coherencia con los skills técnicos.** Este contrato **resume** reglas cuya fuente de verdad son `k-tramite`, `k-tipo-expediente` (entero, con todos los ficheros que indexa su `SKILL.md`), `k-validaciones`, `k-datainit` y `k-secure-coding`. Solo el diseñador carga esos skills; los demás roles solo ven este contrato. Si se cambia algo aquí o allí, **MUST** mantenerse sincronizados.

---

## 0. REGLA DE GENERALIDAD — léela antes que nada

**CRITICAL.** Este contrato describe **el patrón**, nunca un trámite concreto: placeholders en la parte normativa, ninguna regla que solo valga para un número fijo de fases/estados/eventos/PDFs/perfiles, y todo ejemplo en un bloque `> **Ejemplo** (ilustrativo, NO normativo):` → `README.md` §0.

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

`test-unit-desc.md` lo añade el rol `test-unitarios`; el diseñador **MUST NOT** escribirlo → `README.md` §3. Los `log_*.txt` son del motor, no contenido de diseño.

### 1.1 Principio rector — materializar vs describir

| Tipo de artefacto | Qué hace el diseño | Qué hace `/sdd-implementer` |
|---|---|---|
| **XML y `.puml`** | Los **materializa verbatim**: el fichero de `design/` es el artefacto final, ya escrito y completo | Lo **copia literalmente** a su ruta destino |
| **Java (`.java`) y Kotlin (`.kt`)** | **MUST NOT** materializarlos. Se **describen con precisión quirúrgica** en `design.md` (§8, §9, §10) | Escribe el código a partir de esa descripción |

- **MUST NOT** existir ningún `.java` ni `.kt` dentro de `design/`.
- **MUST NOT** existir en `design/` ningún `i18n_es.csv` ni `i18n_ca.csv` (fallo **bloqueante**), ningún `estados.png`, ningún `States.java` ni ningún data-init de trámites/tipos: todos los genera el build.
- **MUST NOT** existir en `design/` la carpeta `documentospdf/originales/` ni ningún `.pdf` binario: un impreso oficial de partida es material aportado a mano, no producto del diseño.
- Los XML materializados **MUST** estar completos y ser válidos: sin `TODO`, sin `...`, sin placeholders sin resolver ni atributos vacíos de esqueleto (`<button name="">` es un fallo bloqueante).

### 1.2 Qué NO va en el diseño

- **MUST NOT** incluir cuerpos de método Java/Kotlin implementados (nada de `if`/`for`/`switch` dentro de un método): §9 y §10 del `design.md` son **declarativos**, listas ordenadas de acciones y de reglas.
- **EXCEPCIÓN — el DSL del validador (§10 del `design.md`) SÍ se escribe con su sintaxis literal**: nombres de reglas y **argumentos exactos**, que se implementan sin margen de interpretación.
- **MUST NOT** inventar fases, estados, eventos, campos ni documentos que la especificación no pida.
- **MUST NOT** escribir nada fuera de la carpeta de la iniciativa: todo cambio en el árbol real se describe o se materializa en `design/`, y lo aplica `/sdd-implementer`.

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

- `template:` se **copia verbatim** del frontmatter del `specification.md`, incluido el valor `external` (contrato fijo del motor → `SKILL.md` §2.2). **MUST NOT** escribirse de memoria el nombre de esta carpeta de plantillas: con un `--template-dir` externo sería un dato falso que `/sdd-implementer` heredaría.
- §3–§15 de **este contrato** definen el contenido exigido a cada sección; las referencias cruzadas de este contrato usan los **nombres** de sección del `design.md`, no su número.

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
| `tipoUsuario` | … (**MUST** ser un valor del enum `TipoUsuarioCodigo` y existir en `tiposUsuario.xml` del data-init de common, que coincide con él) |
| `unidadTramitadora` | … (**MUST** ser un valor del enum `UnidadTramitadoraCodigo` y existir en `UnidadesTramitadoras.xml` del data-init de expedientes, que coincide con él) |
| Carpeta del trámite | `src/main/java/com/educaflow/tramites/<tramite>/` |
| Carpeta de la versión | `src/main/java/com/educaflow/tramites/<tramite>/<…segmentos…>/<vN>/` |
| `<defaultTipoExpediente>` | el **nombre de la carpeta** de versión (`<vN>`), **nunca** la ruta ni el code del tipo |
| `code` / entidad del tipo | `<Entidad>` = `<Code><VN>` |
| FQN de la entidad | `com.educaflow.subsystem.expedientes.db.<Entidad>` |
| `basePackageName` | `<basePackageName>` |
| Clase `States` (generada) | `<basePackageName>.States` |
| Form plantilla | `exp-<Entidad>-Templates` |

Reglas:

- **MUST NOT** llevar el `<Code>` guiones, underscores ni espacios: es el prefijo del nombre de la entidad y de las vistas; el `snake_case` es de la **carpeta**.
- **MUST NOT** anidar un trámite dentro de otro.
- La carpeta de versión se descubre **a cualquier profundidad** (los segmentos intermedios son solo agrupación); su **nombre** MUST ser único bajo su trámite.
- **Iniciativa de MODIFICACIÓN de una versión existente** (la spec lo declara en su línea «Versión»): fila adicional `| Modificación de | <carpeta de versión existente> |` con los valores del trámite **real** (con ella el descomponedor de `/sdd-implementer` detecta la modificación — §8 y §9). La tabla **MUST** ir completa aunque el delta no cambie ningún valor; **MUST NOT** sustituirse por `*(sin cambios)*` (§8).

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
- **MUST NOT** aparecer `EXIT` en `eventos`: `TramitadorController` lo intercepta antes del `Tramitador`; es un **botón puro de UI** (`vistas.md`).
- `DELETE` **sí** se declara en `events` del estado desde el que se pueda borrar.
- La columna `perfil` **MUST** ser un valor del enum `Profile` (`CREADOR`, `TRAMITADOR`, `COLABORADOR`, `AFECTADO`, `SECRETARIO`, `DIRECTOR`, `AUDITOR`) o `—`.
- **A1 — nombres reservados. MUST NOT** nombrar un estado o evento cuyo método derivado (`onEnter<Estado>`, `trigger<Evento>`, `getForState<Estado>InEvent<Evento>`) coincida por nombre (sin firma) con un método público de `PhaseEventManager`, `StateEventValidator` o `InitialEventManager`; en particular **MUST NOT** llamarse un estado `STATE` ni un evento `INITIAL_EVENT`.
- El `title` de la fase **no es documental**: es la cabecera que el usuario ve en **todos** los formularios.

### 5.2 Tabla de transiciones — la fuente de verdad de los `updateState`

Una única tabla, con **una fila por transición**:

| fase origen | estado origen | evento | guarda | fase destino | estado destino |
|---|---|---|---|---|---|
| `<FASE>` | `<ESTADO>` | `<EVENTO>` | `<campo>=<VALOR>` o `—` | `<FASE>` | `<ESTADO>` |

**CRITICAL — esta tabla es la fuente de verdad de los `eventContext.updateState(...)` de la sección «Especificación de los PhaseEventManagerImpl» y de las transiciones del `estados.puml`.** Las tres representaciones (tabla, `design.md` §9, `estados.puml`) **MUST** coincidir exactamente.

Reglas:

- **MUST** haber una fila por cada pareja (estado, evento) declarada, más la fila del arranque.
- **Arranque**: `fase origen`/`estado origen` = `[*]`, evento `—`, destino = el estado `inicial`.
- **`DELETE`**: `fase destino`/`estado destino` = `[*]`; el expediente se elimina y su `triggerDelete` no llama a `updateState` (§11.2).
- Una transición **puede cruzar de fase** sin nada especial (`updateState(States.<OtraFase>.<ESTADO>)`); su `onEnter` lo atiende el manager de la fase **destino**.
- Un evento **puede ramificar**: varias filas con el mismo (origen, evento) y distinta `guarda`. La guarda **MUST** ser una condición sobre **un campo** de la entidad (típicamente un enum) y **MUST** cubrir todos los valores posibles o declarar el `default` como error.
- Un evento **puede no cambiar de estado** (destino = origen, guarda `—`): es legítimo y su `trigger*` **no** llama a `updateState`.
- Un mismo evento en **varios estados** de la fase: **varias filas**, **un solo** `trigger<Evento>` y **un método de validación por estado** (asimetría deliberada, §12.1).

### 5.3 `estados.puml` materializado

**MUST** existir `design/estados.puml`, proyección fiel de §5.1 y §5.2:

- Cada fase es un **estado compuesto** `state <FASE> { ... }`.
- **CRITICAL — el alias de todo estado MUST ser `<FASE>_<ESTADO>`**: en PlantUML el identificador es global y dos estados homónimos de fases distintas se fundirían en un nodo.
- **MUST NOT** usarse un alias que no corresponda a un estado declarado: PlantUML no da error, crea un nodo nuevo en silencio.
- **MUST** aparecer **todo** estado del XML.
- **CRITICAL — exactamente una agrupación `state <FASE> { ... }` por cada fase del `TipoExpedienteInstance.xml`** (una, dos o N) y **todas** las transiciones de §5.2, ni una más ni una menos: el número de bloques y flechas lo fija la máquina de estados, no un esqueleto.
- Etiqueta de la transición: `<EVENTO>` sin guarda, `<EVENTO>[<campo>=<VALOR>]` con guarda.
- Un estado `closed` se anota `<FASE>_<ESTADO> : closed`.
- Arranque `[*] --> <FASE>_<ESTADO INICIAL>`; `DELETE` es `<FASE>_<ESTADO> -> [*] : DELETE`.

> **Ejemplo** (ilustrativo, NO normativo) de esqueleto: dos fases con un estado cada una **solo** para mostrar el alias cualificado y una transición entre fases; un tipo de **una** fase lleva **un** bloque `state`, uno de **N** lleva **N**, cada uno con tantas líneas `state "<ESTADO…>" as …` como estados declare:
>
> ```
> @startuml
> state <FASE1> {
>     state "<ESTADO1.1>" as <FASE1>_<ESTADO1.1>
>     state "<ESTADO1.2>" as <FASE1>_<ESTADO1.2>
> }
> ' … un bloque state <FASEn> { … } por cada fase restante, si el tipo tiene más de una
> state <FASEn> {
>     state "<ESTADOn.1>" as <FASEn>_<ESTADOn.1>
> }
>
> [*] --> <FASE1>_<ESTADO INICIAL>
> <FASE1>_<ESTADO1.1> -> [*] : DELETE
> <FASE1>_<ESTADO1.1> --> <FASE1>_<ESTADO1.2> : <EVENTO>
> <FASE1>_<ESTADO1.2> --> <FASEn>_<ESTADOn.1> : <EVENTO>[<campo>=<VALOR>]
> ' … una línea por cada fila de la tabla de transiciones de §5.2
>
> <FASEn>_<ESTADOn.1> : closed
> @enduml
> ```

**MUST NOT** incluirse `estados.png`: lo renderiza `GenerateDocs`, que `./run.sh` ya ejecuta.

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

- **MUST** escribirse siempre `events`, aunque sea `events=""`: omitirlo equivale en silencio a vacío.
- **MUST NOT** usarse un `<states>` suelto en la raíz: formato anterior a las fases, el parseo aborta.
- **MUST NOT** usarse `ambitoCreador`/`ambitoResponsable`/`ambitoAuditor`: hoy son inertes.
- `<acl>` es opcional y hermano de `<fases>`: los perfiles que da **solo esta versión** (§14).
- Un tag desconocido lo **ignora JAXB en silencio**: un typo aplica el default sin avisar.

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
- Si el `<help>` contiene `]]>`, el generador lanza `RuntimeException`.

---

## 6. Sección «Modelo»

### 6.1 Tabla de campos de la entidad

| nombre | tipo | ref | title | para qué sirve | quién lo rellena |
|---|---|---|---|---|---|
| `<campo>` | `string`/`integer`/`decimal`/`boolean`/`date`/`time`/`datetime`/`enum`/`many-to-one`/`one-to-many` | FQN o nombre del `ref`, o `—` | … o `—` | … | `usuario` \| `servidor` |

**CRITICAL — la columna «quién lo rellena» es normativa y decide la frontera de confianza.**

- `usuario` = lo aporta la persona desde el formulario en algún evento. **Solo estos campos pueden aparecer en un `field(...)` del validador** (§12.3).
- `servidor` = lo dicta el servidor (PDFs de un `trigger*`, resguardos de registro, calculados, snapshots). **MUST NOT** aparecer en ningún `field(...)`.
- **Motivo (CRITICAL):** el `Tramitador` construye el `AllowProperties` de cada evento **a partir de las reglas del validador**, así que declarar un campo en un `field(...)` es exactamente lo que lo hace **escribible por el cliente**: la columna es la lista de permisos.
- **MUST NOT** confiarse en `readonly`, `showIf` o `hidden` de la vista como defensa.
- **MUST NOT** listar los campos heredados de `Expediente` (`tipoExpediente`, `name`, `numeroExpediente`, `codePhase`, `namePhase`, `codeState`, `nameState`, `fechaUltimoEstado`, `abierto`, `historialEstados`, `centro`, `usuarioRegistrador`, `personaSolicitante`, `personaInteresada`) ni los de `ExpedienteResoluble` si extiende de ella (§6.3); redeclararlos en el `domains.xml` está prohibido. Sí pueden **referenciarse** desde §8, §9 y §11 del `design.md` y desde las vistas.
- Todo campo `servidor` **MUST** estar respaldado por al menos una acción de «Especificación del InitialEventManagerImpl» o «Especificación de los PhaseEventManagerImpl» que lo asigne; si ninguna lo asigna, sobra el campo o falta la acción.

> **Ejemplo** (ilustrativo, NO normativo): un campo `many-to-one` a `com.axelor.meta.db.MetaFile` que un `trigger*` rellena con el PDF que acaba de generar es `servidor`; el `MetaFile` que la persona sube desde el formulario es `usuario`.

### 6.2 Tabla de enums

Una fila por ítem:

| enum | numeric | ítem | title | value |
|---|---|---|---|---|
| `<Nombre><Entidad>` | `sí`/`—` | `<ITEM>` | … | … o `—` |

- **CRITICAL** — el `name` de todo enum propio **MUST** llevar `<Entidad>` como **sufijo**: todos los tipos comparten el paquete `com.educaflow.subsystem.expedientes.db`.
- `value` solo aplica si el enum es `numeric="true"`.

### 6.3 `domains.xml` materializado

**MUST** existir `design/domains.xml`:

- **MUST** declarar `<module name="expedientes" package="com.educaflow.subsystem.expedientes.db"/>`; **MUST NOT** cambiarse (hardcodeado en build-tools y tests).
- **CRITICAL — la entidad del tipo MUST ser la PRIMERA `<entity>` del fichero** (convenio puro, no hay marca); **MUST NOT** ponerse una auxiliar por delante.
- **MUST** ser `<entity name="<Entidad>" extends="Expediente">` **o** `extends="ExpedienteResoluble"`: `Expediente` por defecto; `ExpedienteResoluble` (base **compartida** de `src/main/java/com/educaflow/tramites/shared/expedienteresoluble/domains.xml`, que no es un tipo de expediente) cuando el trámite termina en **resolución firmada con registro de salida**.
  - Con `extends="Expediente"`, el tipo **MUST** declarar él mismo los `MetaFile` del ciclo de resolución que necesite (los de la columna «en qué campo se guarda» de §7).
  - Con `extends="ExpedienteResoluble"`, hereda sin redeclararlos los 6 `many-to-one` a `MetaFile` y los 6 `<datetime>` del ciclo de resolución (lista literal en `k-tipo-expediente/modelo.md` §1); los campos comunes de `VERIFICACION` que apliquen y todos los propios **MUST** declararlos el tipo igualmente.
  - Si alguna vista incluye un panel `expedienteresoluble.*`, la base **MUST** ser `ExpedienteResoluble` (`vistas.md` §2.3).
  - Sin el `extends`, la inyección del `<extra-code-model>` avisa pero **no detiene el build**.
- Los enums van como `<enum>` hermanos de la entidad, con el sufijo de §6.2.
- **MUST** ser `<extra-code-model>` y no `<extra-code>`: el primero inyecta en la entidad, el segundo en el `Repository`.

**Regla de obligatoriedad (CRITICAL, específica de expedientes).** **MUST NOT** usarse `required="true"` en el `domains.xml` para un campo que la persona rellena durante la tramitación: el expediente existe en BD desde el estado inicial con esos campos vacíos y un `NOT NULL` lo haría inguardable. La obligatoriedad es **por pareja (estado, evento)** y vive en el DSL del validador (`+Required()`), nunca en el modelo (§12, §13).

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
- Los fragmentos (prefijo `_`) **MUST NOT** tener constante: no generan PDF propio.
- El bloque lo **reescribe el build** en cada compilación: **MUST NOT** personalizarse más allá de las constantes de los documentos reales.

---

## 7. Sección «Documentos PDF»

Una tabla con una fila por documento generable (0..N; sin ninguno, la sección lo dice en una frase y no lleva tabla):

| fichero | constante | en qué transición se genera | en qué campo se guarda | quién lo firma | campo de firma | se registra |
|---|---|---|---|---|---|---|
| `documentospdf/<doc>.xml` | `<DOC>` | `<FASE>.<ESTADO>` + `<EVENTO>` | `<campo>` (`servidor`) | `cliente (AutoFirma__!!)` \| `servidor: DIRECTOR` \| `servidor: SECRETARIO` \| `servidor: DNI <expr>` \| `—` | `<campoFirma>` \| `—` | `entrada` \| `salida` \| `—` |

Y una lista aparte de los **fragmentos** `documentospdf/_<fragmento>.xml` con quién los incluye.

Reglas:

- **CRITICAL — la carpeta MUST llamarse `documentospdf`**; `documentos/` **MUST NOT** usarse: se resuelve pero no se escanea para el enum y el documento queda muerto sin aviso.
- Los nombres de fichero **MUST** ir en `camelCase`, sin espacios ni guiones (se convierten en la constante `UPPER_SNAKE_CASE`).
- **CRITICAL — todo documento que alguien firma MUST marcar el hueco con `campoFirma="<campoFirma>"`**: en un `<documentoFormulario>`, en el `<texto>` del recuadro de firma, que **MUST** llevar `rowSpan`; en un `<documentoTexto>`, en el `<espacio>` del hueco. Así la firma sigue a su hueco aunque el contenido lo desplace.
  - El nombre es un identificador (`[A-Za-z][A-Za-z0-9_]*`), único en el documento, y dice **quién firma**: `firmaSolicitante`, `firmaDirector`.
  - **MUST** ser el mismo en las tres piezas: el atributo `campoFirma` del XML, la columna «campo de firma» de esta tabla y el argumento de la firma (la `<action-method>` de AutoFirma, `vistas.md` §6, o la constante de `FIRMAR_SERVIDOR`, §11).
  - El elemento con `campoFirma` **MUST NOT** llevar `visible`: oculto no deja campo de firma y firmar aborta el evento.
  - Un hueco que nadie firma **MUST NOT** llevar `campoFirma`.
- **MUST NOT** convivir un `<doc>.xml` y un `<doc>.pdf` con el mismo nombre: el build aborta por ambigüedad.
- Dos tipos de documento, por raíz: `<documentoFormulario>` (rejilla de 12 columnas, bilingüe) y `<documentoTexto>` (prosa, un idioma). El diseño **MUST** decir de qué tipo es cada uno.
- `<titulo>` es **solo** del `<documentoFormulario>`; en un `<documentoTexto>` un encabezado es `<parrafo negrita="true" mayusculas="true" alineamiento="izquierda">`.
- Un fichero `_<fragmento>.xml` es un **fragmento**: raíz `<fragmento>`, sin PDF propio ni constante. Cada XSD declara **su** `<fragmento>`: un documento **MUST NOT** incluir un fragmento del otro tipo.
- `<include href="_<fragmento>.xml"/>` va **solo** como hijo directo de la raíz del documento o de un `<fragmento>`, **nunca** dentro de una `<seccion>`.
- Los `colspan` de cada `<fila>` de un `<documentoFormulario>` **MUST** sumar 12 o un múltiplo; un elemento **MUST NOT** cruzar el límite de 12. En un `<documentoTexto>`, cada `<fila>` de una `<tabla>` **MUST** llevar exactamente un hijo por columna.
- `<valenciano>` y `<castellano>` **MUST** ir como **elementos hijos**, nunca atributos. Omitir `<valenciano>` → lo traduce el build; **vacío** → solo castellano. **MUST NOT** quitarse un `<valenciano>` ya escrito para que lo retraduzca el build.
- **CRITICAL — los fallos de evaluación de las expresiones en runtime ABORTAN EL EVENTO** (`nombreCampo` y `${expresion}` se evalúan como Groovy con `{ self = el expediente, now = LocalDateTime.now() }`; una expresión que revienta o un `visible`/`check` no `Boolean` lanza `RuntimeException`). El diseño **MUST** usar solo rutas `self.*` que existan en la entidad (o en `Expediente`), y el paso de verificación final **MUST** exigir revisar el PDF generado en runtime.

Raíces admitidas:

```xml
<documentoFormulario xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                     xsi:noNamespaceSchemaLocation="https://raw.githubusercontent.com/educaflow/EducaFlowBuildTools/master/src/main/resources/com/educaflow/common/buildtools/xml2pdf/documentoFormulario.xsd">
    <include href="_<fragmento>.xml"/>
    <seccion>
        <castellano>…</castellano>
        <fila>
            <campo nombreCampo="self.<campo>" colspan="12"><castellano>…</castellano></campo>
            <check nombreCampo="<expresión booleana>" colspan="12"><castellano>…</castellano></check>
            <texto colspan="12"><castellano>…</castellano></texto>
        </fila>
    </seccion>
</documentoFormulario>
```

```xml
<documentoTexto xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                xsi:noNamespaceSchemaLocation="https://raw.githubusercontent.com/educaflow/EducaFlowBuildTools/master/src/main/resources/com/educaflow/common/buildtools/xml2pdf/documentoTexto.xsd">
    <titulo><castellano>…</castellano></titulo>
    <parrafo negrita="true" mayusculas="true" alineamiento="izquierda"><castellano>…</castellano></parrafo>
    <parrafo><castellano>… ${self.<campo>} …</castellano></parrafo>
</documentoTexto>
```

Un fragmento es idéntico salvo que su raíz es `<fragmento>` y no lleva `<titulo>`; formato completo en `k-tipo-expediente` → `documentos.md` y `documentotexto.md`.

---

## 8. Sección «Ficheros a crear o modificar»

Una tabla con **exactamente** estas columnas y este título de sección (los usa el descomponedor de `/sdd-implementer`):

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

**Iniciativa de MODIFICACIÓN de una versión existente** (la spec lo declara en su línea «Versión»; es un delta):

- El inventario mínimo **NO aplica**: la tabla lista **SOLO** los ficheros tocados por el delta, normalmente `Modificar` (`Crear` solo lo genuinamente nuevo: una fase, un documento…).
- Cada XML `Modificar` se materializa en `design/` **completo**: el fichero real como base **más** el delta.
- Si el delta añade o cambia perfiles (§14), el fichero maestro que los lleva (`TramiteInstance.xml` o `TipoExpedienteInstance.xml`) es fila `Modificar` aunque no toque nada más de él, materializado entero con sus `<ace>` nuevos.
- **MUST NOT** listarse ni regenerarse ningún fichero que el delta no toque, y **MUST NOT** aparecer ninguna fila que cree una carpeta de versión nueva.
- En las secciones del `design.md` que el delta no cambie se escribe `*(sin cambios)*`.
- **CRITICAL — tres secciones van SIEMPRE completas: «Identidad del trámite y del tipo», «Ficheros a crear o modificar» y «Pasos». MUST NOT** escribirse `*(sin cambios)*` en ninguna: las dos últimas **son** el delta, y de la primera el descomponedor de `/sdd-implementer` deriva `<tramite>`, `<vN>`, `<Entidad>` y `<basePackageName>` (`sdd-implementer/template-expediente/decomposition.md` §1) y `/sdd-create-tests-e2e` resuelve de su fila `Carpeta de la versión` la carpeta de tests destino.
  - ✅ CORRECTO: «Máquina de estados» → `*(sin cambios)*`, y «Identidad del trámite y del tipo» → la tabla entera con valores reales, incluida su fila `| Modificación de | … |`.
  - ❌ INCORRECTO: «Identidad del trámite y del tipo» → `*(sin cambios)*` (deja al implementador sin `<Entidad>` y al generador de tests sin carpeta destino).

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
| 12 | Verificación final: `./run.sh` |

**MUST NOT** alterarse ese orden. Los pasos 7, 8 y 9 se instancian **una vez por fase**; el 11, una vez por documento (o uno que los agrupe).

**Iniciativa de MODIFICACIÓN de una versión existente** (§8): la tabla pasa a ser **solo un orden relativo**. Hay **exactamente un paso por fila** de la tabla §6, renumerados `1..N` contiguos y en su orden relativo; un paso de fichero cuya fila no esté en §6 **es un fallo**. Los dos pasos que no son de fichero:

- `CreateFilesTask` existe **si y solo si** el delta **añade fases nuevas** (§9.1); si no, **MUST NOT** aparecer (`/sdd-implementer` tampoco genera su tarea: `sdd-implementer/template-expediente/decomposition.md`, reglas de instanciación).
- El **paso final de verificación** (`./run.sh`) existe **siempre** y es el último.
- ✅ CORRECTO: un delta que solo cambia el `views.xml` de una fase y su `StateEventValidatorImpl.kt` → 3 pasos: el `.kt`, el `views.xml` y `./run.sh`.
- ❌ INCORRECTO: reproducir los 12 pasos poniendo «sin cambios» en los que el delta no toca, o meter `CreateFilesTask` en un delta que no añade fases.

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

**MUST** ser el último y **MUST** contener el comando exacto `./run.sh` y qué se comprueba:

- `BUILD SUCCESSFUL`, con los tests de `com/educaflow/tiposexpedientes` y `com/educaflow/views` en verde.
- Que se regeneró `estados.png` (`GenerateDocs` va enganchada a `build`).
- **REQUIRED — comprobación en runtime**: navegar por **todos** los estados con usuarios de los perfiles adecuados, porque los tests cubren la forma, no el comportamiento. En particular, lo que **nada** comprueba en build: `personaSolicitante`/`personaInteresada` (NPE al crear el registro de entrada, §10), las **transiciones** del `.puml`, y de las expresiones Groovy de `documentospdf/` lo que depende de los datos (relación a `null` en la cadena, patrón de fecha inválido; lo que depende de un dato opcional se protege con `visible`).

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
- **MUST NOT** usarse `InitialEventManager` en crudo: el parámetro de tipo es lo que `ExpedienteLocator.getModelClass` lee en runtime para saber cuál es la entidad.
- **MUST** declarar **exactamente un** `triggerInitialEvent(<Entidad>, InitialEventContext): void`, sin anotación.

**Contenido obligatorio de la sección**: una tabla de asignaciones **en orden**:

| # | Setter | Fuente del valor | Por qué |
|---|---|---|---|
| 1 | `set<Campo>(…)` | expresión exacta (constante, `LocalDate.now()…`, un campo de `getUsuarioRegistrador()`, un objeto construido…) | … |

**CRITICAL — el orden es normativo**: es lo que se implementa y lo que se compara.

Reglas que la sección **MUST** hacer explícitas:

- Lo que el `Tramitador` ya rellena **antes** y **MUST NOT** reasignarse: `tipoExpediente`, `centro`, `usuarioRegistrador`, `name`, `numeroExpediente`.
- Lo que hace **después** y tampoco es cosa de este método: comprobar el perfil del estado inicial, crear el `HistorialEstado` y llamar al `onEnterState`.
- **CRITICAL** — si algún `trigger*` llama a `createRegistroEntrada`, el método **MUST** dejar `personaSolicitante` y `personaInteresada` no nulos: `createRegistroEntrada` lanza **NPE** con `null` y **nada lo verifica en build**. Si el tipo no crea registros de entrada, la sección **MUST** decirlo explícitamente.
- **MUST** fijar el estado inicial con `initialEventContext.updateState(States.<Fase>.<ESTADO>)` como **última fila** (con la guarda de cada rama si depende de algo, p.ej. `presentadoEnPapel`): el XML no declara estado inicial y sin esta llamada el `Tramitador` aborta el alta.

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

- FQCN: `<basePackageName>.<fase>.PhaseEventManagerImpl`; la **carpeta MUST llamarse como la fase en minúsculas** (en otra es código muerto que aparenta estar vivo).
- Supertipo: `extends PhaseEventManager<<Entidad>>` — **MUST NOT** usarse en crudo.
- Interfaces adicionales implementadas, si las hay, con su porqué y sus métodos.
- Constructor `@Inject` con el `<Entidad>Repository` y `super(<Entidad>.class)`.
- **Dependencias a inyectar** (`@Inject`), una por línea: tipo, nombre y uso. Toda dependencia usada por un `trigger*` **MUST** estar declarada aquí.
- **Constantes de clase** que necesiten los `trigger*` (típicamente `private static final String <nombre> = "<campoFirma>";`, §7).
- El `import` de `States` **MUST** ser el de la **propia versión** (`<basePackageName>.States`); **MUST NOT** referenciarse el de otro tipo o versión: compila y revienta en runtime.

### 11.2 Lista de `trigger<Evento>`

**MUST** haber **exactamente un** `trigger<Evento>` por cada evento de **la unión sin repetir de los `events` de todos los estados de la fase**, incluido `DELETE` si está declarado:

```java
@WhenEvent
public void trigger<Evento>(<Entidad> expediente, <Entidad> original, EventContext eventContext) throws BusinessException
```

- Anotado **`@WhenEvent`**, con **DOS** parámetros de entidad (el actual y el original clonado) y `EventContext`, retorno `void`.
- **MUST NOT** sobrar ningún `@WhenEvent` de un evento que no sea de **la propia fase**: va en el manager de **esa otra** fase.
- **MUST NOT** declararse `triggerInitialEvent` en un `PhaseEventManagerImpl`: el evento inicial es del tipo y allí no se llamaría nunca.
- **MUST NOT** declararse `triggerExit`: `EXIT` nunca llega al manager.

Por **cada** trigger, una **lista numerada de acciones en orden**. **CRITICAL — el ORDEN de las acciones es normativo**: es lo que se implementa y lo que se compara.

Vocabulario de acciones (uno por línea; el diseño usa esta notación, no código):

| Acción | Notación | Efecto |
|---|---|---|
| Generar PDF | `GENERAR_PDF(<DOC>)` | `expediente.getDocumentoPdf(<Entidad>.TipoDocumentoPdf.<DOC>)` |
| Firmar en servidor | `FIRMAR_SERVIDOR(cargo=<DIRECTOR\|SECRETARIO\|DNI:<expr>\|DUMMY>, campo=<constante>, [motivo=…], [mensaje=…])` | `documentoPdf.firmar(almacenClaveResolver.get<Cargo>(<centro>), new CampoFirma(<constante>)…)` |
| Materializar | `CREAR_METAFILE → <campo>` | `MetaFileHelper.createMetaFile(<documentoPdf>)` y `expediente.set<Campo>(…)` |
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
- **LIMIT: un solo `createRegistroEntrada` y un solo `createRegistroSalida` por evento**; el segundo lanza `RuntimeException("Ya existe un registro de entrada definido")`.
- El `documentoPdf` de un `create*` **MUST NOT** ser `null`; los anexos se clonan, `null` se admite como lista vacía, y cada `MetaFile` **MUST** tener `fileName` no nulo.
- Los `create*` **NO** hacen `repository.save`: se persisten por cascada al colgarlos del `HistorialEstado`.
- Un trigger **puede** no llamar a `UPDATE_STATE` (deja el expediente donde estaba) y **MUST** declararlo explícitamente: `UPDATE_STATE: ninguno (permanece en <ESTADO>)`.
- **`triggerDelete` MUST NOT** llamar a `UPDATE_STATE`: el expediente se elimina justo después y el `onEnterState` no llega a ejecutarse. Su cuerpo puede quedar **vacío**; existe porque `DELETE` está en `events`.
- El destino de cada `UPDATE_STATE` **MUST** coincidir con la tabla de transiciones (§5.2), guarda incluida.
- **MUST NOT** comprobar el trigger si el evento es disparable desde el estado actual: ya lo comprobó el `Tramitador`.
- **MUST NOT** validar datos del usuario en un trigger: eso es del validador (sección «Especificación de los StateEventValidatorImpl»).
- Al ramificar sobre el **estado actual**, el discriminador es `States.INSTANCE.getState(codePhase, codeState)` y el `switch` **solo** recibe estados de la **propia fase**; el `default` es **obligatorio** (`State` no es `sealed`).
- Los errores de negocio **MUST** lanzarse como `BusinessException`: el `Tramitador` hace `detach` y los propaga como mensajes de usuario; cualquier otra excepción se convierte en `RuntimeException`.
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

- Anotado **`@OnEnterState`**, con **UN** parámetro de entidad y `EventContext`, retorno `void`.
- **CRITICAL — el nombre lleva el estado SIN la fase**: la clase ya vive en el paquete de su fase.
- **MUST NOT** sobrar ningún `@OnEnterState` que no corresponda a un estado de la propia fase.
- El cuerpo es **normalmente vacío**. La sección **MUST** listarlos todos y marcar cada uno como `vacío` o con su lista numerada de acciones (mismo vocabulario que §11.2, salvo `UPDATE_STATE`).
- **El `onEnter` lo atiende el manager de la fase del estado al que se LLEGA**, que puede ser distinta de la del evento.

### 11.4 Lista de cobertura de la fase

Al final de cada `### Fase <FASE>`, una lista explícita para que el verificador la cuadre:

- Eventos de la fase (unión de los `events` de sus estados) y su `trigger*`.
- Estados de la fase y su `onEnter*`.
- **MUST NOT** factorizarse ningún `trigger*`/`onEnter*` en una superclase compartida entre fases o versiones: el dispatcher usa `getDeclaredMethods()` y un método heredado **no cuenta** ni en runtime ni en los tests. La lógica común se declara en cada fase delegando en un helper o servicio.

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
- Anotado **`@BeanValidationRulesForStateAndEvent`**, con **cero parámetros**, devolviendo `BeanValidationRules`.
- **CRITICAL — se recorre estado a estado**: un mismo evento en tres estados son **tres métodos**, mientras que en el `PhaseEventManagerImpl` es **un único** trigger. Olvidar la asimetría revienta en runtime con `"No se ha encontrado el método: …"`.
- **MUST NOT** sobrar ningún método anotado cuya pareja no esté declarada en la propia fase.
- `getForState<Estado>InEventDelete` **MUST NOT** escribirse: el `Tramitador` se salta la validación para `DELETE`.
- **MUST NOT** devolverse `null` (el `Tramitador` lanza): un evento sin validaciones **MUST** declararse como `rules { }` vacío.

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

Catálogo de reglas disponibles (paquete `com.educaflow.base.infrastructure.validation.rules`), con la forma de sus argumentos:

| Familia | Reglas |
|---|---|
| Obligatoriedad | `Required()` |
| Texto | `Pattern("<regex>")`, `MinLength(<n>)`, `MaxLength(<n>)`, `NoAllUpperCase()` |
| Rango (cualquier `Comparable`: enteros, fechas, horas) | `MinValue(<expr>)`, `MaxValue(<expr>)` |
| Comparables | `GreaterThan(model::get<Campo>)` y equivalentes |
| Fecha/hora, listas | las de `DateTimeRules` (`Past`, `PastOrToday`, `Future`, `FutureOrToday`), `ListRules` |
| Ficheros | `FileType(listOf("<mime>", …))`, `FileMaxSize(<n>, SizeUnit.<UNIDAD>)` |
| PDF / firma | `FirmaPdf(model::get<CampoOriginal>)` |
| Condicional | `ifValueIn(model::get<Campo>, listOf(<VALORES>)) { … }` |
| Propias del tipo | `Lambda(util::<f>, "<mensaje>")`, `ifLambda(util::<f>) { … }` — **solo** si ninguna genérica cubre la comprobación (`k-tipo-expediente/validator.md` §3) |

- Los argumentos **MUST** ir literales y resueltos: nada de `«el rango del año»`, sino la expresión exacta.
- **MUST** elegir la regla genérica cuando exista; el `mensaje` de la `VAL-` de la spec **no** justifica una `Lambda`. Con una genérica, el mensaje que ve el usuario es el fijo de esa regla («Es requerido», «La fecha debe ser hoy o en el pasado»…): el diseño lo anota junto a la regla y el `test-e2e-desc.md` espera **ese** mensaje, no el de la spec.
- El diseño **MUST** declarar los `import` de los enums propios usados en un `ifValueIn`.

### 12.3 Frontera de confianza (CRITICAL)

**El validador no es solo un validador: es la lista de campos que el cliente puede dictar en ese evento.**

- **MUST NOT** aparecer en ningún `field(...)` un campo clasificado `servidor` en §6.1 — ni `codePhase`, `codeState`, `abierto`, `centro`, `usuarioRegistrador`, ni ningún `MetaFile` que genere un `trigger*`, ni ningún resguardo de registro, ni ningún campo calculado: darles entrada los hace **escribibles por el cliente**.
- Cada campo editable en la vista de un estado **MUST** aparecer en el `field(...)` del evento que se dispara desde esa vista: si no, **no se copia** y el valor se pierde en silencio.
- **MUST NOT** confiarse en `readonly`/`showIf`/`hidden` de la vista (§6.1).
- **CRITICAL** — esta puerta **NO** protege el endpoint REST automático `POST /ws/rest/<FQN>`, que Axelor publica para toda entidad sin pasar por el `Tramitador`: son **dos puertas distintas**. **MUST NOT** darse por protegida una entidad de expediente porque su tramitación valide por evento, y **MUST NOT** introducirse un `ModelService` deny-all de expedientes como parche puntual: se retiró a propósito.
- **MUST NOT** ponerse lógica de negocio (transiciones, generación de PDF) en el validador.

### 12.4 Firma en cliente — la pieza del validador

Si un documento se firma en cliente (AutoFirma), el par de campos `MetaFile` (`<campoOrigen>`, `<campoDestino>`) se valida **en el campo destino**:

```kotlin
field(model::get<CampoDestino>) {
    +Required()
    +FirmaPdf(model::get<CampoOrigen>)
}
```

`FirmaPdf` comprueba en el servidor: exactamente una firma nueva, certificado confiable, no sello de tiempo, texto plano idéntico al original y DNI del certificado coincidente. Las otras dos piezas del patrón (par de campos del `domains.xml` y botón de la vista) → `vistas.md` §6.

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

Reglas duras:

- **MUST NOT** usarse `required="true"` en el `domains.xml` de un tipo de expediente (§6.3).
- **MUST NOT** validarse datos de usuario en un `trigger*`.
- **MUST NOT** ponerse lógica de negocio en el validador.
- **MUST NOT** escribirse la inicialización del expediente en un `PhaseEventManagerImpl`.
- **MUST NOT** tratarse una regla de vista como validación: si debe impedir algo, su sitio es el validador.

La sección **MUST** listar, además, cada regla funcional de la especificación con la capa a la que se lleva; una regla que el diseño descarta **MUST** aparecer con su justificación.

---

## 14. Sección «Asignación de perfiles»

Los perfiles de un usuario salen de las tablas `AceProfile*` (fuente de verdad: `src/main/java/com/educaflow/subsystem/security/CLAUDE.md`). El diseño solo escribe en dos, a través del `<acl>` de los ficheros maestros que ya materializa:

| Origen | Tabla | Alcance | Quién lo escribe |
|---|---|---|---|
| `<acl>` de `TramiteInstance.xml` | `AceProfileTramite` | el trámite, **todas** sus versiones | el diseño |
| `<acl>` de `TipoExpedienteInstance.xml` | `AceProfileTipoExpediente` | **solo** esa versión; hay que repetirlo en cada versión nueva | el diseño |
| data-init de security: `AceProfileGlobal.xml` | `AceProfileGlobal` | todos los trámites | **nadie** desde un trámite (ya existe) |
| data-init de security: `AceProfileTipoUsuarioTramite.xml` | `AceProfileTipoUsuarioTramite` | los trámites del mismo `tipoUsuario` | **nadie** desde un trámite (ya existe) |

### 14.1 Tabla

| perfil | actor | tipo de actor | origen |
|---|---|---|---|
| `<PERFIL>` | `<CODE>` | `TipoUsuario` \| `Cargo` | `<acl>` del trámite \| `<acl>` del tipo \| security `AceProfileGlobal` \| security `AceProfileTipoUsuarioTramite` |

Una fila por cada perfil que use algún estado del tipo, **incluidas** las que ya da security (con su origen), para que se vea quién alcanza cada estado.

### 14.2 Reglas

- **Crear un expediente** exige el perfil del estado **inicial** sobre el trámite, calculado con Global + TipoUsuarioTramite + `<acl>` del trámite + `AceProfileCentro` + `<acl>` de la versión **activa** (`defaultTipoExpediente`); **SHOULD** preferirse el `<acl>` del trámite porque sobrevive a las versiones.
- **Actuar sobre un expediente** usa Global + TipoUsuarioTramite + `<acl>` del trámite + `AceProfileCentro` + `<acl>` del **tipo del propio expediente** + `AceProfileExpediente`, **sin** el `CREADOR` de esas tablas (salvo `AceProfileExpediente`): un `<ace perfil="CREADOR">` da derecho a crear, nunca a actuar en los estados de `CREADOR` de expedientes ajenos.
- Los perfiles de los estados **posteriores** **SHOULD** ir también en el `<acl>` del trámite; el del tipo solo cuando el perfil dependa de la versión.
- **MUST** quedar asignado a alguien, desde un origen de §14.1, **todo** perfil que use algún estado (un perfil sin actor deja el estado inalcanzable). **MUST NOT** contarse con `AceProfileCentro` ni `AceProfileExpediente`: se rellenan en runtime y el diseño no los controla.
- El diseñador **MUST** leer `src/main/java/com/educaflow/subsystem/security/data-init/input/AceProfileGlobal.xml` y `AceProfileTipoUsuarioTramite.xml` y **MUST NOT** repetir en un `<acl>` un perfil que el mismo actor ya tiene por ahí para el `tipoUsuario` del trámite.
- **MUST NOT** modificarse esos dos ficheros de security: son compartidos por todos los trámites.
- `auth-expedientes.xml` ya concede lectura sobre `Expediente`/`Tramite`/`TipoExpediente` **condicionada por las tablas `AceProfile*`**: sin ningún perfil el usuario no ve el trámite ni sus expedientes.
- La `<permission name="<Entidad>.all">` del tipo la genera el build en el `auth-<Code>.xml` de su data-init (grupos `admins` y `users`): el diseño **MUST NOT** escribirla en ningún `auth-*.xml`. Se genera `create/read/write/remove` **sin `condition`**, agujero conocido documentado en `CLAUDE.md`, y el diseño **MUST NOT** intentar taparlo por su cuenta.

### 14.3 Formato del `<ace>`

Va en el `<acl>` de `design/TramiteInstance.xml` (§5.5) o de `design/TipoExpedienteInstance.xml` (§5.4); ningún otro fichero del diseño lleva perfiles.

- **MUST** llevar el atributo `perfil` (constante del enum `Profile`, `subsystem/expedientes/domains/Profile.xml`) y un hijo `<usuario>` con **exactamente uno** de `tipoUsuario` (`TipoUsuario.codigo`, de `subsystem/common/data-init/input/tiposUsuario.xml`) o `cargo` (`Cargo.code`: valor del enum `CargoCodigo`, que coincide con `subsystem/common/data-init/input/cargos.xml`). Sin `<usuario>`, o con los dos atributos o ninguno, el build aborta.
- **MUST NOT** llevar `<tramite>` ni `<tipoExpediente>`: son los del propio fichero.
- Un cargo **sí** puede darse en el `<acl>` del trámite.
- ✅ CORRECTO: `<ace perfil="<PERFIL>"><usuario cargo="<CARGO>"/></ace>`
- ❌ INCORRECTO: `<ace perfil="<PERFIL>" cargo="<CARGO>"/>` (formato antiguo, sin `<usuario>`: el build aborta)
- ❌ INCORRECTO: `<ace perfil="<PERFIL>"><usuario cargo="<CARGO>" tipoUsuario="<TIPO_USUARIO>"/></ace>` (dos actores: el build aborta)
- ❌ INCORRECTO: `<ace perfil="<PERFIL>"><usuario tipoUsuario="<TIPO_USUARIO>"/><tramite code="<Code>"/></ace>` (el trámite es implícito, sobra)

---

## 15. Sección «Tests»

### 15.1 `design/test-e2e-desc.md` — lo escribe el diseñador

**MUST** existir: tests E2E en lenguaje de negocio, Given/When/Then. Su contenido obligatorio (un test por cada transición de §5.2, arranque y `DELETE` incluidos; qué nombra cada test; todos los estados, incluidos los `closed` con su vista genérica en solo lectura; un test de validación fallida por pareja con reglas; sin código Playwright ni selectores) → `tests-e2e.md` §3.

### 15.2 `design/test-unit-desc.md` — lo escribe el rol `test-unitarios`

**CRITICAL** — los invariantes de forma de un tipo de expediente ya los cubren tests genéricos escritos a mano en `src/test/java/com/educaflow/tiposexpedientes/`, que recorren todos los tipos del árbol: en esta plantilla no se proponen tests nuevos ahí ni tests unitarios de `PhaseEventManagerImpl`/`StateEventValidatorImpl`/`InitialEventManagerImpl`, y `test-unit-desc.md` es la **declaración de cobertura** más la constatación de que no se añade ningún test (salvo lógica pura aislable fuera de esas tres clases) → `tests-unitarios.md` §1.

### 15.3 Tests E2E supersedidos — **solo** en una iniciativa de MODIFICACIÓN

**CRITICAL — este apartado solo aplica a una iniciativa de MODIFICACIÓN de una versión existente** (la fila «Modificación de» de «Identidad del trámite y del tipo»): una versión nueva vive en su propia carpeta de código y de tests y nunca invalida los de la anterior; una modificación **in situ** sí puede dejar sin pasar un `.spec.ts` persistido **de esa misma versión** aunque el código sea correcto.

Cuando eso ocurra, el `design.md` **MUST** llevar, dentro de `## 13. Tests`, una subsección `### Tests E2E supersedidos` con **una línea por test invalidado**, cada una con:

- La **ruta** del `.spec.ts`, bajo la carpeta de tests **espejo de la versión que se modifica** (`src/test/e2e/tramites/…/<vN>/`).
- El **identificador de la especificación** (`ESC-NNN`, `VAL-NNN`, `RUI-NNN`…) del delta que lo invalida.
- Una frase con **qué** del test dejó de ser cierto.

Reglas:

- La subsección existe **si y solo si** hay al menos un test invalidado; **MUST NOT** escribirse vacía ni en una iniciativa que no sea de modificación.
- **MUST NOT** listarse un test que el delta **no** invalida: retirarlo ocultaría una regresión real. Ante la duda, **no** se lista.
- **MUST NOT** listarse un test de otra versión ni de otro trámite.
- El diseñador puede leer (nunca escribir) los `.desc.md` y `.spec.ts` de esa carpeta espejo → `tests-e2e.md` §2.1.

`/sdd-create-tests-e2e` lee esta subsección en su **puerta de regresión**: lo que no esté aquí y salga rojo **para** el pipeline.

Ejemplo del bloque:

```markdown
### Tests E2E supersedidos

- `src/test/e2e/tramites/mi_tramite/v1/t-004-rechazo-sin-motivo.spec.ts` — invalidado por `VAL-012`: el motivo del rechazo pasa a ser obligatorio, así que el test ya no puede rechazar sin motivo.
```

La sección `## 13. Tests` del `design.md` **MUST** referenciar ambos ficheros y, en una modificación que invalide tests, llevar además la subsección de §15.3.

---

## 16. Sección «Notas y supuestos»

Decisiones tomadas ante ambigüedades de la especificación, para el juez y el verificador: cada supuesto en una línea, con qué se asumió y por qué.

---

## 17. Sección «Checklist del diseñador»

El diseñador la aplica y **corrige antes de terminar**. **MUST NOT** dar el diseño por terminado con algún punto sin cumplir. **LIMIT: 5 pasadas de autocorrección**; lo que siga sin cumplir se anota en «Notas y supuestos» en vez de seguir iterando.

La sección `## 15. Checklist del diseñador` del `design.md` **MUST** reproducir esta lista con sus checkbox marcados.

**Estructura y materialización**

- [ ] ¿Existen todos los ficheros de §1 y **ninguno más**? ¿Ni un `.java`, ni un `.kt`, ni un `i18n_*.csv`, ni un `estados.png`, ni un `.pdf` dentro de `design/`?
- [ ] ¿Hay un `design/fases/<fase>/views.xml` por **cada** fase declarada, con la fase en minúsculas?
- [ ] ¿Hay un `design/documentospdf/<doc>.xml` por cada documento y un `_<fragmento>.xml` por cada fragmento, y ninguno de más?
- [ ] ¿Todos los XML materializados están **completos**, sin `TODO`, sin `...`, sin `<button name="">`?
- [ ] ¿El `design.md` tiene el frontmatter `type: design` con la clave `template:` copiada de la spec, y las 15 secciones de §2, con esos títulos y en ese orden?
- [ ] **Iniciativa de MODIFICACIÓN:** ¿«Identidad del trámite y del tipo», «Ficheros a crear o modificar» y «Pasos» van **completas**, sin `*(sin cambios)*` (§8)?
- [ ] ¿La fila `| Modificación de | … |` está **si y solo si** la línea **Versión** de la spec declara una modificación de una versión existente, y nombra una carpeta de versión que **existe** en el árbol (§4)? Es el interruptor de todo el modo delta: si falta, el diseño se comporta como greenfield y regenera encima de una versión con expedientes vivos.

**Máquina de estados**

- [ ] ¿Ningún `<state>` lleva `initial`, y el `triggerInitialEvent` fija el estado inicial con `updateState` en todas sus ramas?
- [ ] ¿Todo `<state>` lleva escrito su `events`, aunque sea `events=""`?
- [ ] ¿`EXIT` **no** aparece en ningún `events`?
- [ ] ¿Todo `profile` de un estado es un valor del enum `Profile`?
- [ ] ¿Ningún nombre de estado ni de evento produce un método que pise la API base (`STATE`, `INITIAL_EVENT`…)?
- [ ] ¿La tabla de transiciones tiene una fila por cada pareja (estado, evento) declarada, más el arranque, más las de `DELETE` hacia `[*]`?
- [ ] ¿Todo evento ramificado declara sus guardas y su `default`?

**Diagrama**

- [ ] ¿El `estados.puml` dibuja **todos** los estados, cada uno con alias `<FASE>_<ESTADO>`, agrupados por fase como estado compuesto?
- [ ] ¿No hay ningún alias que no corresponda a un estado declarado?
- [ ] ¿Cada transición del `.puml` coincide con una fila de la tabla de transiciones, guarda incluida? ¿Y cada `closed` está anotado?

**Modelo**

- [ ] ¿La entidad es la **primera** `<entity>` del `domains.xml`, con `name="<Entidad>"` y `extends="Expediente"` **o** `extends="ExpedienteResoluble"` según el trámite (§6.3)?
- [ ] ¿El `<module>` es `expedientes` / `com.educaflow.subsystem.expedientes.db`?
- [ ] ¿Ningún campo heredado de `Expediente` —ni de `ExpedienteResoluble`, si extiende de ella (§6.3)— está redeclarado?
- [ ] ¿Todo enum propio lleva `<Entidad>` como sufijo?
- [ ] ¿Ningún campo lleva `required="true"`?
- [ ] ¿Todo campo de la tabla de §6.1 tiene su columna «quién lo rellena» resuelta a `usuario` o `servidor`?
- [ ] ¿Todo campo `servidor` está asignado por alguna acción de las secciones «Especificación del InitialEventManagerImpl» o «Especificación de los PhaseEventManagerImpl» del `design.md`?
- [ ] ¿El `<extra-code-model>` existe si y solo si hay documentos PDF, con una constante por documento y su ruta de recurso correcta?

**Clases**

- [ ] ¿El `InitialEventManagerImpl` está en la **raíz** de la versión, parametrizado con la entidad, con exactamente un `triggerInitialEvent`, y sin reasignar lo que ya rellena el `Tramitador`?
- [ ] Si hay `createRegistroEntrada`, ¿deja `personaSolicitante` y `personaInteresada` no nulos?
- [ ] Por cada fase: ¿un `trigger<Evento>` por cada evento de la **unión** de los `events` de sus estados, y ninguno de más?
- [ ] Por cada fase: ¿un `onEnter<Estado>` por **cada** estado, incluidos los sin eventos y los `closed`, y ninguno de más?
- [ ] ¿Ningún `PhaseEventManagerImpl` declara `triggerInitialEvent` ni `triggerExit`?
- [ ] ¿Cada `trigger*` tiene su lista **numerada** de acciones, y el `UPDATE_STATE` de cada una coincide con la tabla de transiciones?
- [ ] ¿`triggerDelete` (si existe) **no** llama a `UPDATE_STATE`?
- [ ] ¿Cada fase declara sus `@Inject`, sus constantes y el `import` de `States` de **su propia** versión?
- [ ] ¿Ningún `trigger*`/`onEnter*` se factoriza en una superclase compartida?

**Validador**

- [ ] Por cada fase: ¿un `getForState<Estado>InEvent<Evento>` por **cada pareja** (estado, evento) **salvo `DELETE`**, y ninguno de más?
- [ ] ¿Cada método tiene sus `field(...)` con las reglas y **argumentos literales**, o un `rules { }` vacío declarado explícitamente?
- [ ] ¿Ningún `field(...)` menciona un campo `servidor`?
- [ ] ¿Todo campo editable en la vista de un estado aparece en el `field(...)` del evento que se dispara desde esa vista?
- [ ] ¿Los enums usados en `ifValueIn` tienen su `import` declarado?

**Vistas**

- [ ] ¿El diseño pasa el **checklist de vistas** de `vistas.md` §8?

**Permisos y pasos**

- [ ] ¿El perfil del estado inicial lo da el `<acl>` del trámite, el de la versión activa o security (preferentemente el del trámite)?
- [ ] ¿Todo perfil usado por algún estado tiene actor desde un origen de §14.1, sin contar con `AceProfileCentro` ni `AceProfileExpediente`?
- [ ] ¿Cada `<ace>` lleva `perfil` y un `<usuario>` con exactamente uno de `tipoUsuario`/`cargo`, sin repetir lo que ya dan `AceProfileGlobal.xml`/`AceProfileTipoUsuarioTramite.xml` y sin tocar esos ficheros?
- [ ] ¿La tabla «Ficheros a crear o modificar» lista **todos** los ficheros reales y ninguno generado? (En una iniciativa de modificación: ¿solo los ficheros tocados por el delta, con el fichero maestro como `Modificar` si el delta añade perfiles? — §8)
- [ ] ¿Los pasos siguen el orden obligatorio de §9, con el paso de **`CreateFilesTask` en la posición 3** y su comando exacto?
- [ ] **Iniciativa de MODIFICACIÓN:** ¿hay **exactamente un paso de fichero por fila** de la tabla §6, en su orden relativo y renumerados sin huecos, sin `CreateFilesTask` salvo que el delta añada fases nuevas, y con `./run.sh` como último paso (§9)?
- [ ] ¿Cada paso de un XML dice «cópialo literalmente» con origen y destino, y cada paso de un `.java`/`.kt` apunta a su sección de especificación sin duplicarla?
- [ ] ¿El paso final lleva `./run.sh` y la comprobación en runtime de los agujeros que el build no ve?

**Tests**

- [ ] ¿`design/test-e2e-desc.md` existe, menciona **cada estado** y **cada transición**, y no lleva código ni selectores?
- [ ] **Iniciativa de MODIFICACIÓN:** ¿los `T-NNN` de `test-e2e-desc.md` empiezan en el **primer número libre** de la carpeta espejo de la versión, no en `001` (`tests-e2e.md` §2)?
- [ ] **Iniciativa de MODIFICACIÓN:** ¿está la subsección `### Tests E2E supersedidos` dentro de `## 13. Tests` con **cada** test que el delta invalida a propósito —y **solo** esos, todos de la carpeta espejo de esta misma versión, cada uno con su ID de spec y su motivo— o ausente porque no invalida ninguno (§15.3)?
