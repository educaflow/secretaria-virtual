---
name: k-tipo-expediente
description: Cómo crear o modificar un tipo de expediente (una versión `v1`/`v2`… de un trámite) en `tramites/<tramite>/<vN>/`: el fichero maestro `TipoExpedienteInstance.xml` con sus **fases** y la máquina de estados (las dos primeras, `ENTRADA` y `VERIFICACION`, son comunes a todos los tipos), el modelo (`domains.xml`), y por cada fase su `PhaseEventManager`, su `StateEventValidator` y sus vistas preprocesadas; los **actos** de `tramites/actos` (lo único compartido que llaman los `trigger*`: registrar, firmar, notificar, documentos, guardas de acceso); las funciones propias del tipo en `<Code>Util`; los documentos PDF (`documentospdf/`) y las recetas de `recetas/`: las fases comunes (presentar hasta el registro de entrada, y verificar), firmar documentos (el usuario, el certificado del centro, poner a firmar a otro) y duplicar un tipo para la versión siguiente. Cárgalo siempre que crees o modifiques cualquier fichero bajo una carpeta de versión de un trámite.
---

# k-tipo-expediente

Un tipo de expediente es la implementación **versionada** de un trámite: la carpeta `tramites/<tramite>/<vN>/` con su máquina de estados, entidad, vistas, validaciones y documentos.
El trámite (`TramiteInstance.xml` padre) es de `k-tramite`.
Lo cargan `template-expediente` del pipeline SDD, `k-tramite` y quien toque una carpeta de versión.

**MUST NOT** tocar el motor (`subsystem/tramitador`) desde una tarea de un trámite (`subsystem/tramitador/CLAUDE.md`).

**Convención de los ejemplos**: trámite **inventado** —code `MiTramite`, carpeta `tramites/mi_tramite/`, versión `v1/`, entidad `MiTramiteV1`— con las dos fases comunes `ENTRADA` y `VERIFICACION` (§1.2) y una tercera propia, `RESOLUCION`.
La versión no tiene por qué colgar del trámite (`recetas/versionado.md`).

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `tipo-expediente-instance.md` | `TipoExpedienteInstance.xml`: XML mínimo, tags, `<acl>`, `<fase>`/`<state>`, clase `States` | Al escribir o modificar el `TipoExpedienteInstance.xml` |
| `modelo.md` | `domains.xml`: `extends`, campos heredados y comunes, personas, enums versionados, `MetaFile` | Al escribir o tocar el `domains.xml` |
| `motor.md` | Qué hace el motor al crear y al disparar un evento, y sus consecuencias (`BusinessException`, `EXIT`/`DELETE`/`BACK`) | Al escribir un `trigger*`, `onEnter*` o `triggerInitialEvent` |
| `code-util.md` | `<Code>Util`: cuándo, predicado/guarda/mutación, validación vs assert | Al crear una función fuera de `trigger*`/`onEnter*`/`rules { }` |
| `phaseeventmanager.md` | `InitialEventManagerImpl` y `PhaseEventManagerImpl`: `trigger*`/`onEnter*`, `EventContext` | Al escribir el alta o los `trigger*`/`onEnter*` de una fase |
| `eventos-sistema.md` | Cómo dispara el servidor un **evento de sistema** | Si el tipo declara `systemEvents` o se dispara un evento desde un callback |
| `actos.md` | Los **actos** y los **pasos del expediente** de `tramites/actos/`: las tres familias, catálogo, lista blanca de imports (E6), qué queda en el tipo y qué hacer si falta una pieza | Al escribir cualquier `trigger*` o si falla E6 |
| `acciones-evento.md` | Acciones de un evento (PDF, registros, firmas, avisos), cada una con su acto | Cuando un `trigger*` haga una de esas acciones |
| `validator.md` | `StateEventValidatorImpl` (Kotlin): DSL por (estado, evento), whitelist, catálogo de reglas | Al escribir el validador de una fase |
| `validator-fases-comunes.md` | Reglas del validador de `ENTRADA` y `VERIFICACION` | Al escribir el validador de `entrada/` o `verificacion/` |
| `vistas.md` | Vistas **preprocesadas** (NO sigue `k-vistas`): form plantilla, `<form state>`, `include-panels`, `footer` | Al escribir cualquier `views.xml` del tipo |
| `vistas-personas.md` | Paneles de persona solicitante e interesada, `<editor>` de `personaInteresada` | Cuando un form muestre o pida datos de una persona |
| `vistas-fases-comunes.md` | Paneles comunes de `ENTRADA` y `VERIFICACION` | Al escribir los forms de `entrada/` o `verificacion/` |
| `vistas-visor-pdf.md` | Paneles de los PDF de `ExpedienteResoluble` y visor de un PDF propio | Cuando un form muestre o descargue un PDF |
| `documentos.md` | `documentospdf/`: tipos de documento, lo común, formato **FORMULARIO** | Al crear o tocar un documento de `documentospdf/` |
| `documentos-fragmentos.md` | Fragmentos `_*.xml` + `<include>` | Con más de un documento, o al usar o crear un fragmento |
| `documentos-campo-firma.md` | El hueco de la firma (`campoFirma`) | Cuando un documento lleve hueco de firma |
| `documentos-test-p1.md` | Test P1 de las expresiones Groovy | Cuando falle P1 o una expresión dependa de los datos |
| `documentotexto.md` | Formato **TEXTO** (`<documentoTexto>`), prosa en un idioma | Al escribir un documento en prosa |
| `examples/documentotexto-certificado.md` | Un `<documentoTexto>` completo | Al escribir un `<documentoTexto>` nuevo y necesitar un ejemplo entero |
| `perfiles.md` | `CREADOR`, `TRAMITADOR`, `presentadoEnPapel`: estado inicial y vistas | Al decidir el `profile` de un estado o form, o el estado inicial |
| `recetas/presentacion.md` | Fases comunes: presentar hasta el **registro de entrada** y verificar | Al implementar o tocar las fases comunes |
| `recetas/presentacion-papel.md` | Camino en papel de `ENTRADA` | Al tocar lo que solo recorre el expediente en papel |
| `recetas/firma.md` | Las tres formas de firmar y dónde cae la firma | Cuando un documento del tipo se firme |
| `recetas/firma-usuario.md` | El usuario firma al presentar | Cuando el usuario firme al presentar |
| `recetas/firma-tarea-firma.md` | Poner un documento a firmar a otro (`TareaFirma`) | Cuando otro usuario firme desde su bandeja, o al mover carpetas con firmas en marcha |
| `recetas/versionado.md` | Duplicar un tipo para `v(N+1)` o modificar el actual | Antes de modificar un tipo existente o al crear `v(N+1)` |
| `recetas/copiar-fase.md` | Copiar una fase a otro tipo | Al copiar una fase, incluidas las comunes de un tipo nuevo |
| `recetas/tipo-nuevo.md` | Checklist de un tipo nuevo | Al crear un tipo nuevo, no al modificar uno |
| `estados-puml.md` | Reglas y ejemplo del `estados.puml` | Al escribir o tocar el `estados.puml` |
| `fallos-build-runtime.md` | Qué falla en build, en tests y en runtime | Cuando falle el build o un test, y antes de dar un tipo por terminado |
| `tests.md` | Qué exige cada test de `tiposexpedientes` | Cuando falle uno o haya que saber qué exige |

---

## 1. Conceptos clave

### 1.1 Todo se deriva de la carpeta de versión

**CRITICAL**: la carpeta `tramites/<tramite>/<vN>/` determina la identidad completa del tipo.
Con el `TramiteInstance.xml` padre (`code=MiTramite`, `name=Mi trámite`) y la carpeta `v1`:

| Derivado | Regla | Ejemplo |
|---|---|---|
| `code` del tipo | code del trámite + versión en mayúsculas | `MiTramiteV1` |
| `name` del tipo | name del trámite + " " + versión | `Mi trámite V1` |
| Entidad JPA | = `code` | `MiTramiteV1` |
| Paquete base | la ruta tras `/java/` | `com.educaflow.tramites.mi_tramite.v1` |
| Paquete de una fase | el `name` de la fase en **minúsculas**, bajo el paquete base | `ENTRADA` → `<paquete base>.entrada` |
| Clases de la fase | nombres **fijos**: `PhaseEventManagerImpl`, `StateEventValidatorImpl` | — |
| Clases del tipo | nombres **fijos** en el paquete base: `InitialEventManagerImpl`, `States` (generada) | — |

- `code` y `name` se sobrescriben con tags opcionales del `TipoExpedienteInstance.xml` (`tipo-expediente-instance.md`); **MUST NOT** hacerlo sin motivo.
- El motor encuentra las clases por nombre y la entidad por el parámetro de tipo de `InitialEventManagerImpl`: **MUST NOT** renombrar esas clases ni sus carpetas.

### 1.2 Fases

Una fase es una agrupación de estados y de sus ficheros, copiable entera a otro tipo.

- **LIMIT**: ≥1 fase por tipo; exactamente 1 fase por estado (**MUST**).
- Cada fase tiene su subcarpeta `<vN>/<fase en minúsculas>/`.
- Las transiciones pueden cruzar fases sin ningún tratamiento especial.
- Los textos visibles son el `title` de la fase y del estado; sin él, el `name` humanizado.
- **CRITICAL**: mover un estado de fase le cambia el `codePhase`: los expedientes guardados en ese estado quedan huérfanos.

#### Las dos primeras fases son comunes a todos los tipos

**MUST**: todo tipo empieza por `ENTRADA` («Entrada») y `VERIFICACION` («Verificación»), con los mismos estados y eventos; solo difiere desde la tercera fase.
La única excepción es `tramites/prueba` (`RECEPCION`/`TRAMITACION`): **MUST NOT** tomarlo como modelo.

- Estados, eventos y destinos: `tipo-expediente-instance.md`, `estados-puml.md` y, pieza a pieza, `recetas/presentacion.md`; lo del papel, `recetas/presentacion-papel.md`.
- Estado inicial según `presentadoEnPapel` → `perfiles.md` §3.
- `VERIFICAR` no acepta ni rechaza, y subsanar crea otro asiento de entrada → `recetas/presentacion.md` §5.4 y §6.
- Campos comunes con nombres exactos (`pdfSolicitud`, `pdfSolicitudFirmada`, `pdfJustificanteRegistroEntrada`, `resultadoVerificacion`, `textoSubsanacion`) → `modelo.md` §4.1.

**Qué es común y qué repite cada tipo.**

- Mecánica común (los actos de `tramites/actos/`; casi todos reciben `ExpedienteResoluble`, `actos.md` §2) → `actos.md` y `recetas/presentacion.md` §1.1; sus reglas de validación, en el validador de cada tipo → `validator-fases-comunes.md`.
- Paneles comunes → `vistas-fases-comunes.md`.
- Se queda en cada tipo (sin herencia ni includes entre tipos):
  - las dos `<fase>` del XML;
  - la declaración de sus campos propios (los comunes se heredan de `ExpedienteResoluble`, `modelo.md` §1);
  - los `trigger*`, finos: delegan en los actos (`actos.md`) y hacen su `updateState` (cada tipo solo nombra su `States`);
  - los `getForState…InEvent…`;
  - los `<form state>` con sus botones y sus acciones `exp-<Code>-…`.
- **MUST NOT** copiar a un tipo la mecánica de un acto (→ `actos.md`, `recetas/presentacion.md` §1.1): CPD rompe el build si dos trámites repiten código.
- Un tipo nuevo copia `entrada/` y `verificacion/` de uno existente → `recetas/copiar-fase.md`.

### 1.3 Contenido de la carpeta del tipo

En la **raíz de la versión**:

| Fichero | Quién lo escribe | Cárgalo al escribirlo |
|---|---|---|
| `TipoExpedienteInstance.xml` | tú | `tipo-expediente-instance.md` |
| `estados.puml` / `estados.png` | tú / el build | `estados-puml.md` |
| `domains.xml` | tú (esqueleto generado, §3.1) | `modelo.md` |
| `views.xml` (solo el form plantilla `exp-<Code>-Templates` y forms/grids auxiliares) | tú (esqueleto generado) | `vistas.md` |
| `InitialEventManagerImpl.java` | tú (esqueleto generado) | `phaseeventmanager.md` §2.1 |
| `<Code>Util.java` (`MiTramiteV1Util.java`) | tú; sin esqueleto | `code-util.md` |
| `documentospdf/` | tú | `documentos.md` |
| `i18n_es.csv` / `i18n_ca.csv` | el build — **MUST NOT** crearlos a mano | `CLAUDE.md` (i18n) |

En **cada subcarpeta de fase**, obligatorios en la práctica (sin ellos fallan los tests o el estado revienta al abrirse):

| Fichero | Cárgalo al escribirlo |
|---|---|
| `PhaseEventManagerImpl.java` | `phaseeventmanager.md` |
| `StateEventValidatorImpl.kt` | `validator.md` |
| `views.xml` (los `<form state="...">` de sus estados) | `vistas.md` |

- `views.xml` sin ningún elemento hijo aborta el arranque → `vistas.md` §10.
- Documento en prosa → `documentotexto.md`; si necesitas un `<documentoTexto>` entero → `examples/documentotexto-certificado.md`.
- Más de un documento, o usar o crear un fragmento → `documentos-fragmentos.md`.
- Documento con hueco de firma → `documentos-campo-firma.md`.
- Form que muestra o pide datos de una persona → `vistas-personas.md`.
- Form que muestra o descarga un PDF → `vistas-visor-pdf.md`.
- Documento que se firma → `recetas/firma.md`; si firma el usuario al presentar → `recetas/firma-usuario.md`; si firma otro usuario desde su bandeja, o al mover carpetas con firmas en marcha → `recetas/firma-tarea-firma.md`.

### 1.4 Qué le toca a cada fase

- Estados: los suyos; el `onEnter<Estado>` vive en el `PhaseEventManagerImpl` de su fase → `phaseeventmanager.md` §8.
- Eventos: la unión sin repetir de los de sus estados; evento en varias fases → `phaseeventmanager.md` §5.
- Parejas (estado, evento): las de sus estados, en su `StateEventValidatorImpl` → `validator.md`.
- El evento inicial lo atiende el único `InitialEventManagerImpl` de la raíz → `phaseeventmanager.md` §2.1.

### 1.5 La identidad de un estado: la pareja (fase, estado)

La pareja `(codePhase, codeState)`, sin nombre compuesto, y su constante `States.<Fase>.<ESTADO>` → `CLAUDE.md` §Skills (tipos de expediente).

- En código, **nunca** por sus strings (`tipo-expediente-instance.md` §2.2).
- Los nombres de método (`onEnterEntradaDatos`) y el `state="..."` de los forms llevan **solo** el estado: la fase la da la carpeta.
  ✅ `onEnterEntradaDatos` / ❌ `onEnterEntradaEntradaDatos` (lleva la fase: fallan E3 y E4).

### 1.6 Qué hace el motor por ti

→ `motor.md` (también para saber en qué orden actúa).
De lo compartido, los `trigger*` solo llaman a los actos → `actos.md`.
Acciones de un `trigger*` (PDF, registros, firmas, avisos) → `acciones-evento.md`; evento de sistema → `eventos-sistema.md`.

### 1.7 `<Code>Util` — las funciones propias del tipo

→ `code-util.md`.

### 1.8 Lo compartido entre tipos: `tramites/actos`, `tramites/operaciones` y `tramites/shared`

Tres carpetas de `tramites/` guardan lo que usan varios tipos; ninguna tiene `TipoExpedienteInstance.xml`.

- `tramites/actos/`: el vocabulario cerrado de los `trigger*` (actos de negocio, pasos de `DocumentosExpediente` y el adaptador del callback de firma); lo único compartido que llama un tipo, en el orden que su trámite necesite → `actos.md`.
- `tramites/operaciones/`: el pegamento de bajo nivel de los actos; un tipo **MUST NOT** llamarlo ni importarlo → `actos.md` §5.
- `tramites/shared/`: **solo** modelo (entidades base), paneles y Java de las vistas y del DSL del validador (`FirmaClienteController`, `FirmaServidorRules.kt`…), sin helpers de lógica.
  - En la raíz:
    - `system-template-views.xml`: paneles `subsysExpedientes-*` (cabecera, footer, notas, historial); los pone el preprocesador solo (`vistas.md` §3–§4).
    - `common-template-views.xml`: paneles comunes que se incluyen con nombre simple (`vistas.md` §3).
  - Las subcarpetas **no tienen estructura fija**: por propósito, cada una con lo que necesite:
    - un `common-template-views.xml` con paneles, incluidos con nombre punteado `<carpeta>.<panel>` (`vistas.md` §3);
    - un `domains.xml` con una **entidad base** de la que heredan los tipos (mismo `<module>` que `Expediente`, `modelo.md` §1);
    - el Java de esos paneles y esa entidad (qué puede entrar: `tramites/shared/CLAUDE.md`).
- Incluir paneles con campos de una entidad base exige heredar de ella (`firma/` vale para cualquier tipo) → `vistas.md` §3 y §3.2.

---

## 2. `TipoExpedienteInstance.xml` — el fichero maestro
→ `tipo-expediente-instance.md` (§2.1 y §2.2: `<fase>`/`<state>` y `States`); `estados.puml` → `estados-puml.md`.

---

## 3. Generar, compilar y comprobar

### 3.1 Esqueletos — se generan a mano, NO al compilar

- ✅ CORRECTO: `./gradlew -q CreateFilesTask -Ptipo=src/main/java/com/educaflow/tramites/<tramite>/<vN>`
- ❌ INCORRECTO: `./gradlew build` para generar los esqueletos (compilar no los genera)

- Qué crea, `-Ptipo`, `-Pfase` e idempotencia → comentarios de la tarea `CreateFilesTask` de `build.gradle` (léelos en tiempo real); rellena los forms vacíos → `vistas.md` §2.
- **CRITICAL**: compilar **no** genera los esqueletos; sin lanzarla, el build falla con `No se encontró el fichero en el directorio: …/<vN>/domains.xml`.

### 3.2–3.4 Qué hace fallar el build, los tests y qué no comprueba nada (falla en runtime)

→ `fallos-build-runtime.md`; qué exige cada test → `tests.md`; si falla P1 de un documento → `documentos-test-p1.md`.

---

## 4. Checklist: crear un tipo de expediente nuevo

→ `recetas/tipo-nuevo.md`.

Para **modificar** un tipo existente, decide antes si el cambio es compatible con los expedientes abiertos o hace falta versión nueva → `recetas/versionado.md` §4.

Para **añadir una fase**: añade su `<fase>` moviendo a ella sus `<state>`, relanza `CreateFilesTask` y mueve a la nueva carpeta los métodos y forms de esos estados (CRITICAL de §1.2).

---

## Quick Guidelines

- Todo se deriva de la carpeta de versión; nombres de clase fijos (§1.1).
- `ENTRADA` y `VERIFICACION` iguales en todos los tipos: se copian; mecánica en los actos de `tramites/actos`, paneles en `tramites/shared` (§1.2).
- Estado = pareja (fase, estado); en código `States.<Fase>.<ESTADO>` (§1.5).
- `events` obligatorio aunque vacío; `systemEvents` sin botón; sin `initial` (`tipo-expediente-instance.md` §2.1).
- Las `BusinessException` de un `trigger*` van al principio (`motor.md`).
- Funciones propias en una única `<Code>Util` (`code-util.md`).
- **MUST NOT** crear `i18n_*.csv` ni editar `States`, `estados.png` ni el `<extra-code-model>` (`modelo.md` §1).
