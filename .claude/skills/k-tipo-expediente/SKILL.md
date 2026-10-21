---
name: k-tipo-expediente
description: Cómo crear o modificar un tipo de expediente (una versión `v1`/`v2`… de un trámite) en `tramites/<tramite>/<vN>/`: el fichero maestro `TipoExpedienteInstance.xml` con sus **fases** y la máquina de estados (las dos primeras fases, `ENTRADA` y `VERIFICACION`, son comunes a todos los tipos), el modelo (`domains.xml`), y por cada fase su `PhaseEventManager`, su `StateEventValidator` y sus vistas preprocesadas; las funciones propias del tipo en `<Code>Util` (predicados para `Lambda`/`ifLambda`, guardas y mutaciones); los documentos PDF (`documentospdf/`, formato XML de definición) y las recetas de `recetas/`: las fases comunes `ENTRADA` y `VERIFICACION` (presentar un documento que acaba en el registro de entrada, de la entrada de datos al resguardo, y verificarlo), firmar documentos (el usuario al presentar, el certificado del centro, poner a firmar a otro) y duplicar un tipo para crear la versión siguiente. Cárgalo siempre que crees o modifiques cualquier fichero bajo una carpeta de versión de un trámite.
---

# k-tipo-expediente

Un tipo de expediente es la implementación **versionada** de un trámite: la carpeta `tramites/<tramite>/<vN>/` con su máquina de estados, entidad, vistas, validaciones y documentos.
El trámite en sí (el `TramiteInstance.xml` padre) es de `k-tramite`.

Este skill contiene solo lo que hace falta para escribir un tipo de expediente.
**MUST NOT** tocar el motor (`subsystem/tramitador`) desde una tarea de un trámite (`subsystem/tramitador/CLAUDE.md`).

**Convención de los ejemplos**: trámite **inventado** —code `MiTramite`, carpeta `tramites/mi_tramite/`, versión `v1/`, entidad `MiTramiteV1`— con las dos fases comunes `ENTRADA` y `VERIFICACION` (§1.2) y una tercera propia, `RESOLUCION`.
Sustituye `MiTramite` y `mi_tramite/v1` por los reales; la versión **no** tiene por qué colgar directamente del trámite (`recetas/versionado.md`).

## Ficheros de este skill

| Fichero | Cuándo leerlo |
|---------|-----------|
| `modelo.md` | El `domains.xml` del tipo (uno para todas las fases): `extends="Expediente"` o `extends="ExpedienteResoluble"` (base de `tramites/shared/expedienteresoluble/`, para trámites con resolución firmada), campos heredados y comunes, personas, enums versionados, campos `MetaFile` |
| `phaseeventmanager.md` | El `InitialEventManagerImpl` (alta) y el `PhaseEventManagerImpl` de cada fase: `trigger*`/`onEnter*`, API de `EventContext`, cómo se dispara un **evento de sistema** y el **catálogo de acciones** (PDF, registros de entrada/salida, firmas, correos…) |
| `validator.md` | El `StateEventValidatorImpl` de cada fase (Kotlin): DSL de reglas por (estado, evento), whitelist de campos y catálogo de reglas (incluidas las comunes de `ENTRADA` y `VERIFICACION`) |
| `vistas.md` | Vistas en formato **preprocesado** (NO sigue `k-vistas`): form plantilla, `<form state=...>`, `include-panels` (3 escalones), `footer`, paneles comunes de `tramites/shared`, visores de PDF |
| `documentos.md` | `documentospdf/`: los **dos tipos** de documento, lo común (fragmentos, valenciano, Groovy, `visible`/`siOculto`, `campoFirma`, idioma) y el formato **FORMULARIO** (rejilla de 12 columnas) |
| `documentotexto.md` | El formato **TEXTO** (`<documentoTexto>`): prosa en un solo idioma |
| `perfiles.md` | `CREADOR`, `TRAMITADOR` y `presentadoEnPapel`: cómo se presenta un expediente y qué implica para el estado inicial y las vistas |
| `recetas/presentacion.md` | Receta: las fases comunes `ENTRADA` y `VERIFICACION` — presentar (telemático o en papel) hasta el **registro de entrada** y verificar |
| `recetas/firma.md` | Receta: las tres formas de firmar (el usuario al presentar, el certificado del centro, poner a firmar a otro con `TareaFirma` y eventos de sistema) |
| `recetas/versionado.md` | Receta: duplicar un tipo para crear la versión siguiente, y cuándo basta con modificar la actual |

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

- `code` y `name` se pueden sobrescribir con tags opcionales del `TipoExpedienteInstance.xml` (§2); **MUST NOT** hacerlo sin motivo.
- El motor encuentra las clases por convención de nombre y la entidad por el parámetro de tipo de `InitialEventManagerImpl`: **MUST NOT** renombrar esas clases ni sus carpetas.
- Mover la carpeta de un tipo a otra ruta se corrige solo en el siguiente arranque.

### 1.2 Fases

Una fase es una agrupación de estados y de sus ficheros, copiable entera a otro tipo.

- Son **obligatorias**: todo tipo tiene al menos una y todo estado pertenece a exactamente una.
- Cada fase tiene su subcarpeta `<vN>/<fase en minúsculas>/`.
- Las transiciones pueden cruzar fases sin ningún tratamiento especial.
- El `title` de la fase es texto de interfaz (cabecera de los forms, listados, historial); sin él se muestra el `name` humanizado (`SUBSANACION_DOCUMENTOS` → `Subsanacion documentos`).
- **CRITICAL**: mover un estado de fase le cambia el `codePhase`: los expedientes ya guardados en ese estado quedan huérfanos.

#### Las dos primeras fases son comunes a todos los tipos

**MUST**: todo tipo empieza por las mismas dos fases, `ENTRADA` («Entrada») y `VERIFICACION` («Verificación»), con los mismos estados y eventos; solo es distinto a partir de la tercera fase.
La única excepción es `tramites/prueba` (`RECEPCION`/`TRAMITACION`): **MUST NOT** tomarlo como modelo.

- Estados, eventos y destinos de las dos fases: el XML de §2, el diagrama de §2.3 y, pieza a pieza, `recetas/presentacion.md`.
- Estado inicial según `presentadoEnPapel` → `perfiles.md` §3.
- `VERIFICAR` no acepta ni rechaza, y subsanar crea otro asiento de entrada → `recetas/presentacion.md` §5.4 y §6.
- Campos comunes con nombres exactos (`pdfSolicitud`, `pdfSolicitudFirmada`, `pdfJustificanteRegistroEntrada`, `resultadoVerificacion`, `textoSubsanacion`) → `modelo.md` §4.1.

**Qué es común y qué repite cada tipo.**

- La lógica de `ENTRADA`/`VERIFICACION` (`RegistroEntradaSalidaHelper`, `FirmaExpedienteHelper`, `NotificacionesExpedienteHelper.notificarSubsanacion`) está en `tramites/shared/` y exige extender de `ExpedienteResoluble` → `recetas/presentacion.md` §1.1; sus reglas de validación van en el validador de cada tipo → `validator.md` §3.2.
- Los paneles de las dos fases están en los `common-template-views.xml` de `tramites/shared` → `vistas.md` §3.2.
- Se queda en cada tipo, porque no hay herencia ni includes entre tipos: las dos `<fase>` del XML, la declaración de los campos, los `trigger*` (finos: delegan en lo común y hacen su `updateState`, porque cada tipo solo puede nombrar su propio `States`), los `getForState…InEvent…`, y los `<form state>` con sus botones y sus acciones `exp-<Code>-…`.
- **MUST NOT** copiar a un tipo la lógica que ya está en `tramites/shared/expedienteresoluble`: CPD rompe el build si dos trámites repiten código.
- Un tipo nuevo copia de un tipo existente `entrada/` y `verificacion/` → `recetas/versionado.md` §2.2.b.

### 1.3 Contenido de la carpeta del tipo

En la **raíz de la versión**:

| Fichero | Quién lo escribe | Detalle en |
|---|---|---|
| `TipoExpedienteInstance.xml` | tú | §2 |
| `estados.puml` / `estados.png` | tú / el build | §2.3 |
| `domains.xml` | tú (esqueleto generado, §3.1) | `modelo.md` |
| `views.xml` (solo el form plantilla `exp-<Code>-Templates` y forms/grids auxiliares) | tú (esqueleto generado) | `vistas.md` |
| `InitialEventManagerImpl.java` | tú (esqueleto generado) | `phaseeventmanager.md` §2.1 |
| `<Code>Util.java` (`MiTramiteV1Util.java`) | tú; sin esqueleto | §1.7 |
| `documentospdf/` | tú | `documentos.md` |
| `i18n_es.csv` / `i18n_ca.csv` | el build — **MUST NOT** crearlos a mano | `CLAUDE.md` (i18n) |

En **cada subcarpeta de fase** (`<vN>/<fase en minúsculas>/`), los tres obligatorios en la práctica (sin ellos fallan los tests de §3.3 o el estado revienta al abrirse):

| Fichero | Detalle en |
|---|---|
| `PhaseEventManagerImpl.java` | `phaseeventmanager.md` |
| `StateEventValidatorImpl.kt` | `validator.md` |
| `views.xml` (los `<form state="...">` de sus estados) | `vistas.md` |

- `views.xml` sin ningún elemento hijo aborta el arranque → `vistas.md` §10.

### 1.4 Qué le toca a cada fase

- Estados: los suyos; el `onEnter<Estado>` vive en el `PhaseEventManagerImpl` de su fase → `phaseeventmanager.md` §7.
- Eventos: la unión, sin repetir, de los de sus estados; un evento presente en dos fases lleva un `trigger<Evento>` en cada una → `phaseeventmanager.md` §5.
- Parejas (estado, evento): las de sus estados, en su `StateEventValidatorImpl` → `validator.md` §1.
- El evento inicial no es de ninguna fase: lo atiende el único `InitialEventManagerImpl` de la raíz; un `PhaseEventManagerImpl` **MUST NOT** declarar `triggerInitialEvent` → `phaseeventmanager.md` §2.1.

### 1.5 La identidad de un estado: la pareja (fase, estado)

Un estado se identifica por **dos** códigos, dos columnas del expediente (`codePhase = "ENTRADA"`, `codeState = "ENTRADA_DATOS"`); el nombre solo es único dentro de su fase.

- **MUST NOT** concatenarlos ni inventar un nombre compuesto (`F_<fase>_S_<estado>` no existe).
- En código un estado se nombra **siempre** por su constante de `States` (§2.2): `States.Entrada.ENTRADA_DATOS`, nunca por sus strings.
- Los nombres de método (`onEnterEntradaDatos`, `getForStateEntradaDatosInEventPresentar`) y el `state="..."` de los forms llevan **solo** el estado: la fase la da la carpeta.
- Los textos visibles son el `title` de la fase y el del estado (o su `name` humanizado).

### 1.6 Qué hace el motor por ti

- **Al crear**: comprueba el permiso sobre el trámite y el centro (`k-tramite` §6), instancia la entidad y rellena tipo, centro, `usuarioRegistrador`, `presentadoEnPapel`, `presentadoEnRepresentacion`, personas (`modelo.md` §2.1), `name` y `numeroExpediente`; llama a `triggerInitialEvent`, que **MUST** fijar el estado inicial; añade el historial, llama al `onEnter` inicial y guarda.
- **Al disparar un evento** (botón del footer o, si es de sistema, el servidor: §2.1), en este orden: exige el `profile` del estado (el administrador tiene todos: si un evento no debe dispararlo ni él, el `trigger*` lo comprueba con una guarda de `<Code>Util`, §1.7); exige que el evento esté en `events` o `systemEvents`; copia del formulario solo los campos con reglas en el validador de esa pareja (whitelist → `validator.md` §1) y restaura las personas y `presentadoEnPapel`/`presentadoEnRepresentacion`; valida (si falla, mensajes en el footer y no guarda); llama a `trigger<Evento>(expediente, original, eventContext)`, donde `original` es el expediente antes de copiar los datos y el `trigger*` decide el destino con `eventContext.updateState(...)`; añade el historial, llama al `onEnter<Estado>` del destino (en la clase de **su** fase) y guarda; muestra la vista del nuevo estado (`vistas.md` §2).

Consecuencias:

- **CRITICAL**: una `BusinessException` en un `trigger*` descarta los cambios del expediente, pero **no** deshace lo ya creado fuera de él (registro de entrada o salida, `MetaFile`, `TareaFirma`, correo): las comprobaciones que la lanzan **MUST** ir al principio del `trigger*`, antes de crear nada.
- Un `trigger*` sin `updateState` deja el mismo estado, pero el historial gana una línea y el `onEnter` se vuelve a ejecutar.
- `EXIT` existe sin declararlo (cierra; no llega al `PhaseEventManagerImpl`); `DELETE` sí se declara en `events` y solo llama a `triggerDelete` y borra → `phaseeventmanager.md` §4, `validator.md` §5.
- `BACK` **NO** es común: se declara e implementa como cualquier evento.

### 1.7 `<Code>Util` — las funciones propias del tipo

Toda función que no es `trigger*`/`onEnter*`/`triggerInitialEvent` ni un `rules { }` es una **función estática** de una única clase `<Code>Util.java` en la raíz de la versión (`MiTramiteV1Util`), `final` y con constructor privado.

Cuándo va a `<Code>Util`:

- Si la necesita el validador (el DSL solo admite referencias a función) **y ninguna regla del catálogo cubre la comprobación** (`validator.md` §3), o si se llama desde **más de un sitio** (varios eventos, varias fases).
- **MUST NOT** si se usa en un solo sitio y es corta: se queda inline en el `trigger*`.

Tres familias:

- **Predicado** para el validador: recibe el expediente y devuelve `boolean` (`true` = válido); no lanza `BusinessException` ni conoce mensajes: el mensaje lo pone la regla `Lambda` que la usa.
- **Guarda de negocio** para un `trigger*`: recibe el expediente y el mensaje, `void`, lanza `BusinessException(I18n.get(mensaje))` si no se cumple.
- **Mutación** compartida por varios eventos o fases: recibe el expediente, `void`.

Reglas:

- **MUST NOT** crear una `ValidationRule` propia del tipo: función `boolean` + `Lambda`/`ifLambda` → `validator.md` §3.1.
- **MUST NOT** repartir las funciones en varias clases por tema: una sola `<Code>Util` por tipo, con bloques comentados si crece.
- **Validación vs assert**: `false`/`BusinessException` solo por lo que el usuario de la pantalla puede corregir; lo que nunca debería darse (falta un dato que fija el servidor) es `IllegalStateException`, sin i18n.

- ✅ CORRECTO: `public static boolean sinOtraSolicitudEnCurso(MiTramiteV1 expediente)` en `MiTramiteV1Util` + `+Lambda(util::sinOtraSolicitudEnCurso, "Ya tiene una solicitud en curso")` en el validador.
- ✅ CORRECTO: `MiTramiteV1Util.exigeSerElCreador(expediente, "Solo puede modificar sus propias solicitudes")` como primera línea de un `trigger*`.
- ❌ INCORRECTO: `ControlDeAcceso.java` + `DevolucionDelDirector.java` en la carpeta de la versión (varias clases de utilidad: todo va en `MiTramiteV1Util`).
- ❌ INCORRECTO: `return false` cuando `cursoAcademico` es nulo (lo fija el servidor al crear el expediente: es un assert → `IllegalStateException`).

### 1.8 Lo compartido entre tipos: `tramites/shared`

`tramites/shared` guarda lo que usan varios tipos; no es un trámite ni un tipo: no tiene `TramiteInstance.xml` ni `TipoExpedienteInstance.xml`.

- En la raíz:
  - `system-template-views.xml`: paneles globales del subsistema (`subsysExpedientes-*`: cabecera, footer, notas, historial); los pone el preprocesador solo (`vistas.md` §3–§4).
  - `common-template-views.xml`: paneles comunes que se incluyen con nombre simple (`vistas.md` §3).
- Las subcarpetas **no tienen estructura fija**: se agrupa por propósito y cada una lleva solo lo que necesite:
  - un `common-template-views.xml` con paneles, incluidos con nombre punteado `<carpeta>.<panel>` (`vistas.md` §3);
  - un `domains.xml` con una **entidad base** de la que heredan los tipos (mismo `<module>` que `Expediente`, `modelo.md` §1);
  - el código Java/Kotlin común que trabaja con esos paneles y esa entidad (qué puede entrar: `tramites/shared/CLAUDE.md`).
- Si los paneles de una subcarpeta usan campos de una entidad base, el tipo que los incluya **MUST** heredar de ella; `expedienteresoluble.*` solo con `extends="ExpedienteResoluble"`, `firma/` para cualquier tipo → `vistas.md` §3 y §3.2.
- Las subcarpetas actuales se ven listando `tramites/shared`.

---

## 2. `TipoExpedienteInstance.xml` — el fichero maestro

Fichero mínimo real (todo lo demás se deriva, §1.1):

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<TipoExpediente>
    <fases>
        <!-- Las dos fases comunes (§1.2): idénticas en todos los tipos -->
        <fase name="ENTRADA" title="Entrada">
            <state name="PENDIENTE_DOCUMENTO_ESCANEADO" events="DELETE,CONTINUAR"          profile="TRAMITADOR" title="Pendiente de adjuntar la solicitud en papel escaneada" />
            <state name="ENTRADA_DATOS"                 events="DELETE,BACK,GUARDAR_DATOS" profile="CREADOR"    title="Entrada de datos"                                      />
            <state name="PENDIENTE_PRESENTACION"        events="BACK,PRESENTAR"            profile="CREADOR"    title="Pendiente de presentación"                             />
        </fase>
        <fase name="VERIFICACION" title="Verificación">
            <state name="PENDIENTE_VERIFICACION"        events="VERIFICAR"                 profile="TRAMITADOR" title="Pendiente de verificación"                             />
        </fase>
        <!-- A partir de aquí, lo propio del tipo -->
        <fase name="RESOLUCION" title="Resolución">
            <state name="PENDIENTE_RESOLUCION"          events="RESOLVER"                  profile="TRAMITADOR" title="Pendiente de resolución"                               />
            <state name="ACEPTADO"                      events=""                          profile=""           title="Aceptado"   closed="true"                              />
            <state name="RECHAZADO"                     events=""                          profile=""           title="Rechazado"  closed="true"                              />
        </fase>
    </fases>
</TipoExpediente>
```

- Tags opcionales antes de `<fases>`: `name`, `code` y `tramite` (sobrescriben los defaults de §1.1).
- **MUST NOT** usar `ambitoCreador`/`ambitoResponsable`/`ambitoAuditor`: el XML los acepta pero no hacen nada.
- **MUST NOT** usar un `<states>` suelto en la raíz: es el formato anterior a las fases y el build aborta.
- JAXB ignora en silencio los tags y atributos desconocidos: un typo en un tag opcional no da error, aplica el default; revisa el XML.

Tag opcional `<acl>` (hermano de `<fases>`): perfiles que da **este** tipo en todos los centros, mismo formato que el `<acl>` de `TramiteInstance.xml` (`k-tramite` §3).

```xml
    <acl>
        <ace perfil="TRAMITADOR">
            <usuario cargo="JEFE_ESTUDIOS"/>
        </ace>
    </acl>
```

- **SHOULD** usarse el `<acl>` del trámite cuando el perfil no dependa de la versión: el del tipo hay que repetirlo en cada versión nueva.

### 2.1 Reglas de `<fase>` y `<state>`

`<fase>`:

- `name` en `UPPER_SNAKE`, único dentro del tipo; da nombre a su carpeta (en minúsculas) y a su enum en `States` (en UpperCamelCase).
- `title` opcional, pero lo ve el usuario (§1.2): ponlo siempre.

`<state>`:

- `events` **MUST** escribirse siempre, aunque esté vacío (`events=""`): omitirlo equivale en silencio a vacío. Son los eventos que dispara el **usuario** con un botón.
- `systemEvents` es opcional: los **eventos de sistema** del estado, los que dispara el propio servidor (p. ej. el aviso de que alguien ha firmado en su bandeja, `recetas/firma.md` §3).
  - Para todo lo demás son eventos normales: están en `States`, el test E1 exige su `trigger<Evento>` y el V1 su método del validador, que declara los campos que le pasa quien lo dispara (`rules { }` vacío si no le pasa ninguno).
  - Solo cambian los botones: el test Y2 **no** les exige botón y el Y1 se lo **prohíbe**; el X2 no exige el form del perfil a un estado que solo tiene eventos de sistema.
  - Un evento **MUST NOT** estar a la vez en `events` y en `systemEvents`: el build aborta.
  - No se pueden disparar con una petición (`TramitadorController` los rechaza); solo los dispara código del servidor, que hace de controlador y manda los datos en el `requestData` → `phaseeventmanager.md` §5.1; esas claves se declaran `Required` en el validador → `validator.md` §1.
- `profile` es opcional (estado sin dueño) y **MUST** ser una constante del enum `Profile` (`subsystem/expedientes/domains/Profile.xml`). Solo `CREADOR` y `TRAMITADOR` tienen significado especial (`perfiles.md`); los demás solo dan el turno en el estado y eligen vista.
  - El `profile` es el de quien dispara los `events` (los botones). Los `systemEvents` **no** aportan perfil.
  - Un estado con `events=""` **MUST** llevar `profile=""`, tenga o no `systemEvents`: estados que solo esperan al servidor (`recetas/firma.md` §3.1) y terminales (`closed="true"`).
- No existe el atributo `initial` (JAXB lo ignora): **MUST NOT** marcar ningún estado como inicial; lo fija el `InitialEventManagerImpl` → `phaseeventmanager.md` §2.1.
- `closed="true"` marca los estados terminales: el expediente queda cerrado, no borrado.
- El `name` solo tiene que ser único **dentro de su fase**; si se repite en otra fase, dale `title` distinto o en los listados se verán iguales.
- Nombres de estados y eventos: `UPPER_SNAKE` e **identificadores Java válidos** (`GUARDAR_DATOS` → `triggerGuardarDatos`). Un evento **MUST NOT** repetirse dentro del mismo estado (contando `events` y `systemEvents` juntos).
- **MUST NOT** llamar a un estado o evento de forma que su método pise uno de la clase base (`STATE` → `onEnterState`, `INITIAL_EVENT` → `triggerInitialEvent`): lo caza el test A1.

- ✅ CORRECTO: `<fase name="SUBSANACION_DOCUMENTOS" title="Subsanación">` → carpeta `subsanacion_documentos/`
- ❌ INCORRECTO: `<fase name="Resolucion">` (no es UPPER_SNAKE)
- ❌ INCORRECTO: `<fase name="STATES">` (su enum anidado se llamaría `States`, el nombre de la propia clase generada)
- ✅ CORRECTO: `<state name="ACEPTADO" events="" profile="" title="Aceptado" closed="true"/>`
- ❌ INCORRECTO: `<state name="ACEPTADO" profile="" closed="true"/>` (falta `events`, aunque sea vacío)
- ❌ INCORRECTO: `<state name="ACEPTADO" events="" profile="TRAMITADOR" title="Aceptado" closed="true"/>` (sin `events` no hay quien actúe: `profile` vacío)
- ✅ CORRECTO: `<state name="PENDIENTE_FIRMA_DIRECTOR" events="" systemEvents="FIRMAR,RECHAZAR_FIRMA" profile="" .../>` (estado sin botones: lo mueve el servidor)
- ❌ INCORRECTO: `<state name="PENDIENTE_FIRMA_DIRECTOR" events="" systemEvents="FIRMAR,RECHAZAR_FIRMA" profile="DIRECTOR" .../>` (los `systemEvents` no aportan perfil)
- ❌ INCORRECTO: `<state name="PENDIENTE_FIRMA_DIRECTOR" events="FIRMAR,RECHAZAR_FIRMA" .../>` cuando los dispara el servidor (Y2 exigiría un botón para cada uno, y el botón dejaría la transición en manos del usuario)
- ❌ INCORRECTO: `events="FIRMAR" systemEvents="FIRMAR"` (un evento o lleva botón o no lo lleva)
- ❌ INCORRECTO: `<state name="PendienteFirma" .../>` (no es UPPER_SNAKE: produce métodos inesperados como `triggerPendientefirma`)

### 2.2 Del XML sale la clase `States`

El build genera de cada `TipoExpedienteInstance.xml` la clase `<paquete base>.States` (en `build/`). **MUST NOT** editarla ni versionarla.

- Un **enum por fase**, con el nombre de la fase en UpperCamelCase: `States.Entrada.ENTRADA_DATOS`.
- `States.ENTRADA` es otra cosa: el alias de la fase (tipo `Phase`), sin estados.
- `States.INSTANCE.getState(codePhase, codeState)` resuelve el estado de un expediente (`phaseeventmanager.md` §5).
- La máquina de estados vive **solo** ahí, no en BD: cambiar el XML se propaga solo y los métodos que faltan o sobran te los dicen los tests (§3.3).
- Los eventos son **strings**, no un enum: la unión de `events` y `systemEvents` de cada estado.

### 2.3 `estados.puml`

Dibuja la máquina antes de escribir el XML. **MUST** existir en la raíz de la versión (test D1): es el único sitio donde se ve la máquina entera, porque el destino de cada evento está en el código. El build renderiza el `.png`.

- Los estados de cada fase van **anidados en un estado compuesto** que representa la fase.
- **MUST** declarar cada estado con el alias `<FASE>_<ESTADO>` y usar el alias en las transiciones: en PlantUML el identificador es global y dos estados con el mismo nombre en fases distintas se fundirían.
- Inicial: `[*] --> <FASE>_<INICIAL>`, uno por cada estado en que pueda nacer el expediente, con guarda si depende de algo (`: [presentadoEnPapel=true]`).
- Transición: `A --> B : EVENTO`, con guarda si es condicional (`RESOLVER[tipoResolucion=ACEPTAR]`). Los eventos de sistema se dibujan igual; di en una `note` que los dispara el servidor.
- **MUST NOT** marcar los terminales con `--> [*]`: se anotan `<alias> : closed`. `[*]` como destino significa borrado (`DELETE`).
- Los estados que nombra el diagrama **MUST** ser exactamente los del XML (tests D2/D3).

```plantuml
state ENTRADA {
    state "PENDIENTE_DOCUMENTO_ESCANEADO" as ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO
    state "ENTRADA_DATOS" as ENTRADA_ENTRADA_DATOS
    state "PENDIENTE_PRESENTACION" as ENTRADA_PENDIENTE_PRESENTACION
}
state VERIFICACION {
    state "PENDIENTE_VERIFICACION" as VERIFICACION_PENDIENTE_VERIFICACION
}
state RESOLUCION {
    state "PENDIENTE_RESOLUCION" as RESOLUCION_PENDIENTE_RESOLUCION
    state "ACEPTADO" as RESOLUCION_ACEPTADO
}
' Las dos fases comunes: este bloque es igual en todos los tipos
[*] --> ENTRADA_ENTRADA_DATOS : [presentadoEnPapel=false]
[*] --> ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO : [presentadoEnPapel=true]
ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO -> [*] : DELETE
ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO --> ENTRADA_ENTRADA_DATOS : CONTINUAR
ENTRADA_ENTRADA_DATOS -> [*] : DELETE
ENTRADA_ENTRADA_DATOS --> ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO : BACK[presentadoEnPapel=true]
ENTRADA_ENTRADA_DATOS --> ENTRADA_PENDIENTE_PRESENTACION : GUARDAR_DATOS[presentadoEnPapel=false]
ENTRADA_ENTRADA_DATOS --> VERIFICACION_PENDIENTE_VERIFICACION : GUARDAR_DATOS[presentadoEnPapel=true]
ENTRADA_PENDIENTE_PRESENTACION --> ENTRADA_ENTRADA_DATOS : BACK
ENTRADA_PENDIENTE_PRESENTACION --> VERIFICACION_PENDIENTE_VERIFICACION : PRESENTAR
VERIFICACION_PENDIENTE_VERIFICACION --> RESOLUCION_PENDIENTE_RESOLUCION : VERIFICAR[resultadoVerificacion=CORRECTO]
VERIFICACION_PENDIENTE_VERIFICACION --> ENTRADA_ENTRADA_DATOS : VERIFICAR[resultadoVerificacion=SUBSANAR, presentadoEnPapel=false]
VERIFICACION_PENDIENTE_VERIFICACION --> ENTRADA_PENDIENTE_DOCUMENTO_ESCANEADO : VERIFICAR[resultadoVerificacion=SUBSANAR, presentadoEnPapel=true]
' Lo propio del tipo
RESOLUCION_PENDIENTE_RESOLUCION --> RESOLUCION_ACEPTADO : RESOLVER[tipoResolucion=ACEPTAR]
RESOLUCION_ACEPTADO : closed
```

- ❌ INCORRECTO: `state ENTRADA_DATOS` y `[*] --> ENTRADA_DATOS` (sin alias: colisiona con el mismo estado de otra fase)
- ❌ INCORRECTO: `RESOLUCION_ACEPTADO --> [*]` (un terminal no es un borrado; se anota `: closed`)

---

## 3. Generar, compilar y comprobar

### 3.1 Esqueletos — se generan a mano, NO al compilar

```bash
./gradlew -q CreateFilesTask -Ptipo=src/main/java/com/educaflow/tramites/<tramite>/<vN>
```

- Crea lo que falte: en la raíz `domains.xml`, `views.xml` e `InitialEventManagerImpl.java`; en cada fase `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt` y `views.xml`, con los métodos y forms requeridos vacíos. Imprime `CREADO <ruta>` por fichero.
- Es idempotente: nunca pisa lo ya escrito. Para **añadir una fase** basta con relanzarla.
- `-Pfase=<FASE>` acota a una fase (sin los ficheros de la raíz) y **MUST** ir junto con `-Ptipo`.
- **CRITICAL**: compilar **no** genera los esqueletos; sin lanzarla, el build falla con `No se encontró el fichero en el directorio: …/<vN>/domains.xml`.
- Los esqueletos generan dos forms idénticos por estado; tienes que rellenarlos tú (`vistas.md` §2).

### 3.2 Lo que hace fallar el build

- `TipoExpedienteInstance.xml` mal formado o que incumple §2.1 (nombres, perfiles inexistentes, `<states>` antiguo…).
- `domains.xml` sin `<entity name="<code>">` (`modelo.md` §1).
- Vistas (`vistas.md` §10): un panel de `<include-panels>` que no existe, un form de estado en una carpeta que no es de una fase o con un estado de otra fase, sin form plantilla `exp-<Code>-Templates` (o con el `<Code>` de otro tipo), un `profile` que no usa ningún estado del tipo.
- i18n: un texto nuevo que apertium no traduce de forma fiable (se arregla con `__!!` o escribiendo el valenciano a mano).
- Documentos de `documentospdf/` que no validan contra su XSD (`documentos.md`).

### 3.3 Lo que hace fallar los tests (`./gradlew test`, y por tanto `./run.sh`)

Los tests de `src/test/java/com/educaflow/tiposexpedientes` comprueban, **fase a fase**, que lo escrito a mano concuerda con el `TipoExpedienteInstance.xml` y el `domains.xml`.
El mensaje de fallo dice qué tipo, fase, estado o evento falla y trae el código del método o del form que falta, listo para pegar.

| Regla | Qué exige |
|---|---|
| E0–E5 | Por fase: existe `PhaseEventManagerImpl`, con **exactamente un** `trigger<Evento>` por evento de la fase (de usuario o de sistema) y **un** `onEnter<Estado>` por estado de la fase; ninguno de más; ningún `triggerInitialEvent` (`phaseeventmanager.md` §7) |
| I1–I2 | Por tipo: existe `InitialEventManagerImpl` en la raíz con su `triggerInitialEvent` |
| V0–V2 | Por fase: existe `StateEventValidatorImpl`, con **un** `getForState<Estado>InEvent<Evento>` por cada pareja de la fase (eventos de sistema incluidos) salvo las de `DELETE`; ninguno de más (`validator.md` §5) |
| M1 | El `InitialEventManagerImpl` y todos los `PhaseEventManagerImpl` usan como entidad la **primera** `<entity>` del `domains.xml` |
| M2 | La entidad no declara campos que se llamen como los de `Persona` (`modelo.md` §2.1) |
| S1–S4 | La clase `States` concuerda con el XML |
| A1 | Ningún nombre de estado o evento genera un método que pise uno de la clase base |
| R1 | Ninguna clase usa el `States` de **otro** tipo (típico al duplicar una versión: compila, pero falla en runtime) |
| H1 | No queda un `PhaseEventManagerImpl`/`StateEventValidatorImpl` en una carpeta que ya no es de ninguna fase |
| X1–X3 | Cada estado tiene su form genérico (X1) y, si tiene `profile` y **eventos de usuario**, el de su perfil (X2: los de `systemEvents` no cuentan); no hay dos forms con el mismo `(state, profile)` (X3) (`vistas.md` §2) |
| Y1–Y4 | Cada botón del footer es un evento **de usuario** del estado (`events`) o uno común: un evento de `systemEvents` **MUST NOT** tener botón (Y1); cada evento de `events` tiene botón, y a los de `systemEvents` no se les exige (Y2); todos usan `subsysTramitador-event-action` (Y3); todos llevan `colSpan="3"` (Y4, `vistas.md` §4) |
| W1–W3 | Los `<field>` de tipo enumerado editables (sin `readonly="true"` propio ni de un ancestro, y cuyo panel se incluye alguna vez sin `-`) de los forms llevan `widget="RadioSelect"` (W2) y todo `RadioSelect` de un enumerado va con `x-direction` `horizontal` hasta 4 valores y `vertical` con 5 o más (W3) (`vistas.md` §6.3) |
| D1–D3 | Existe `estados.puml` y dibuja exactamente los estados del XML (§2.3) |
| P1 | Toda expresión Groovy de `documentospdf/` compila contra la entidad (`documentos.md` §2.8) |

- Solo cuentan los métodos **declarados en la propia clase** de la fase: **MUST NOT** heredarlos de una superclase común.
- Al añadir, quitar o renombrar estados o eventos en el XML, ejecuta los tests y aplica lo que digan.

### 3.4 Lo que NO comprueba nada (falla en runtime)

- Que el `triggerInitialEvent` fije el estado inicial: si no, el alta revienta al crear el primer expediente.
- Que el `triggerInitialEvent` rellene los campos propios del tipo: el fallo aparece después, donde se usan.
- Que el validador pida los datos del interesado cuando el trámite admite representación o papel: si no, el registro de entrada sale sin interesado (`modelo.md` §2.1).
- Lo que en una expresión Groovy de un documento depende de los **datos** (una relación nula en mitad de una cadena): aborta el evento (`documentos.md` §2.8).
- Que el nombre de campo de firma que usan el `trigger*` y la `<action-method>` de AutoFirma sea un `campoFirma` del documento que se firma: si no existe, firmar aborta el evento (`documentos.md` §2.10).
- Que el tipo empiece por las dos fases comunes con sus estados y eventos (§1.2), y que declare los campos comunes con sus nombres exactos: un panel común sobre un campo que el tipo no declara pinta campos vacíos.
- Que las claves del `requestData` de un evento de sistema sean campos de la entidad con reglas en su validador (§2.1): la que no lo es se ignora en silencio.
- Que lo que pinta cada form tenga sentido: hay que navegar por todos los estados con los usuarios de cada perfil.

---

## 4. Checklist: crear un tipo de expediente nuevo

1. **Trámite**: asegúrate de que existe `tramites/<tramite>/TramiteInstance.xml` (`k-tramite`); si es la primera versión, sin `<defaultTipoExpediente>` aún.
2. **Carpeta**: crea `tramites/<tramite>/v1/` con `estados.puml` (§2.3) y `TipoExpedienteInstance.xml` (§2), los dos con las fases comunes `ENTRADA` y `VERIFICACION` tal cual (§1.2) y, detrás, las fases propias del tipo.
3. **Fases comunes**: copia de un tipo existente las carpetas `entrada/` y `verificacion/` y sustituye el `<Code>` y el paquete (`recetas/versionado.md` §2.2.b). Después adapta lo que es del tipo (`recetas/presentacion.md`).
4. **Esqueletos**: `./gradlew -q CreateFilesTask -Ptipo=src/main/java/com/educaflow/tramites/<tramite>/v1` (§3.1). No pisa las fases copiadas: genera la raíz y las fases propias.
5. **Modelo**: añade los campos a `domains.xml`, sin los cinco comunes, que hereda de `ExpedienteResoluble` (§1.2) → `modelo.md`.
6. **Documentos**: crea `documentospdf/` → `documentos.md` (y `documentotexto.md` si es en prosa). Con más de un documento, **MUST** extraer cada sección idéntica a un fragmento `_<contenido>.xml`.
7. **Evento inicial y fases**: rellena el `triggerInitialEvent` y, en cada fase, sus `trigger<Evento>` y `onEnter<Estado>` → `phaseeventmanager.md`. Lo compartido, en `<Code>Util` (§1.7).
8. **Validadores**: rellena las `rules { }` de cada pareja (estado, evento) → `validator.md`.
9. **Vistas**: paneles en el form plantilla de la raíz (los de las fases comunes ya están en los `common-template-views.xml` de `tramites/shared`, `vistas.md` §3.2) y un `<form state=...>` por estado y perfil en el `views.xml` de su fase → `vistas.md`.
10. **Permisos**: el perfil de cada estado (`CREADOR`, `TRAMITADOR`…) **MUST** estar asignado a alguien (`k-tramite` §6).
11. **Activa** la versión en el `TramiteInstance.xml` (`<defaultTipoExpediente>v1</defaultTipoExpediente>`) y compila y arranca con `./run.sh`.
12. **Prueba** navegando por **todos** los estados con usuarios de cada perfil (menú Expedientes → Trámites) (§3.4).

Para **modificar** un tipo que ya existe, primero decide si el cambio es compatible con los expedientes abiertos o si hace falta una versión nueva (`recetas/versionado.md` §1).

Para **añadir una fase** a un tipo que ya existe: añade su `<fase>` al XML moviendo a ella sus `<state>`, relanza `CreateFilesTask` y mueve a la nueva carpeta los métodos y forms de esos estados (y recuerda el CRITICAL de §1.2).

---

## Quick Guidelines

- Todo se deriva de la carpeta `tramites/<tramite>/<vN>/` (§1.1); nombres de clase fijos: **MUST NOT** renombrarlos.
- Las dos primeras fases, `ENTRADA` y `VERIFICACION`, son las mismas en todos los tipos (§1.2): se copian de un tipo existente; su lógica y sus paneles están en `tramites/shared`.
- Un estado = la pareja (fase, estado); en código siempre `States.<Fase>.<ESTADO>` (§1.5).
- `events` obligatorio aunque vacío; `systemEvents` sin botón; sin `initial` (§2.1).
- Las `BusinessException` de un `trigger*` van al principio (§1.6).
- Funciones propias en una única `<Code>Util` (§1.7).
- Flujo: XML + `estados.puml` → copiar las fases comunes → `CreateFilesTask` → modelo, documentos, fases, validadores y vistas → tests → activar versión → probar todos los estados (§4).
- **MUST NOT** crear `i18n_*.csv` a mano ni editar `States`, `estados.png` ni el `<extra-code-model>` (`modelo.md` §1).
