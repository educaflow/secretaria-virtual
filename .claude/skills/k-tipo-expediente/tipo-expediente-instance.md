# `TipoExpedienteInstance.xml` — el fichero maestro

Fichero mínimo real (todo lo demás se deriva, `SKILL.md` §1.1):

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<TipoExpediente>
    <fases>
        <!-- Las dos fases comunes (`SKILL.md` §1.2): idénticas en todos los tipos -->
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

- Tags opcionales antes de `<fases>`: `name`, `code` y `tramite` (sobrescriben los defaults de `SKILL.md` §1.1).
- **MUST NOT** usar `ambitoCreador`/`ambitoResponsable`/`ambitoAuditor`: el XML los acepta pero no hacen nada.
- **MUST NOT** usar un `<states>` suelto en la raíz: es el formato anterior a las fases y el build aborta.
- JAXB ignora en silencio los tags y atributos desconocidos (un typo aplica el default): revisa el XML.
- Tags y atributos admitidos (fuente de verdad: `../EducaFlowBuildTools/src/main/java/com/educaflow/common/buildtools/files/tipoexpediente/TipoExpedienteInstanceFile.java`, `Fase.java` y `State.java`, léelos en tiempo real).

Tag opcional `<acl>` (hermano de `<fases>`): perfiles que da **este** tipo en todos los centros, mismo formato que el `<acl>` de `TramiteInstance.xml` (`k-tramite` §3).

```xml
    <acl>
        <ace perfil="TRAMITADOR">
            <usuario cargo="JEFE_ESTUDIOS"/>
        </ace>
    </acl>
```

- Usa el `<acl>` del trámite cuando el perfil no dependa de la versión: el del tipo hay que repetirlo en cada versión nueva.

### 2.1 Reglas de `<fase>` y `<state>`

`<fase>`:

- `name` en `UPPER_SNAKE`, único dentro del tipo; da nombre a su carpeta (en minúsculas) y a su enum en `States` (en UpperCamelCase).
- `title` opcional, pero lo ve el usuario (`SKILL.md` §1.2): ponlo siempre.

`<state>`:

- `events` **MUST** escribirse siempre, aunque esté vacío (`events=""`): omitirlo equivale en silencio a vacío.
  Son los eventos que dispara el **usuario** con un botón.
- `systemEvents` es opcional: los **eventos de sistema**, los que dispara el propio servidor (p. ej. el aviso de firma: `recetas/firma-tarea-firma.md`, cárgala cuando otro usuario firme desde su bandeja).
  - Para todo lo demás son eventos normales: están en `States`, el test E1 exige su `trigger<Evento>` y el V1 su método del validador, que declara los campos que le pasa quien lo dispara (`rules { }` vacío si no le pasa ninguno).
  - Solo cambian los botones y los forms que se les exigen → `vistas.md` §2 y §4.
  - Un evento **MUST NOT** estar a la vez en `events` y en `systemEvents`: el build aborta.
  - Solo los dispara código del servidor, nunca una petición → `eventos-sistema.md` (cárgalo al escribir el código que los dispara); las claves de su `requestData` → `validator.md` §1.
- `profile` es opcional (estado sin dueño) y **MUST** ser una constante del enum `Profile` (`subsystem/expedientes/domains/Profile.xml`).
  Solo `CREADOR` y `TRAMITADOR` tienen significado especial (`perfiles.md`, cárgalo al usar uno de los dos); los demás solo dan el turno en el estado y eligen vista.
  - El `profile` es el de quien dispara los `events` (los botones).
    Los `systemEvents` **no** aportan perfil.
  - Un estado con `events=""` **MUST** llevar `profile=""`, tenga o no `systemEvents`: estados que solo esperan al servidor (`recetas/firma-tarea-firma.md` §3.1) y terminales (`closed="true"`).
- No existe el atributo `initial` (JAXB lo ignora): **MUST NOT** marcar ningún estado como inicial; lo fija el `InitialEventManagerImpl` → `phaseeventmanager.md` §2.1.
- `closed="true"` marca los estados terminales: el expediente queda cerrado, no borrado.
- El `name` solo tiene que ser único **dentro de su fase**; si se repite en otra fase, dale `title` distinto o en los listados se verán iguales.
- Nombres de estados y eventos: `UPPER_SNAKE` e **identificadores Java válidos** (`GUARDAR_DATOS` → `triggerGuardarDatos`).
  Un evento **MUST NOT** repetirse dentro del mismo estado (contando `events` y `systemEvents` juntos).
- **MUST NOT** llamar a un estado o evento de forma que su método pise uno de la clase base (`STATE` → `onEnterState`, `INITIAL_EVENT` → `triggerInitialEvent`): lo caza el test A1.

- ✅ CORRECTO: `<fase name="SUBSANACION_DOCUMENTOS" title="Subsanación">` → carpeta `subsanacion_documentos/`
- ❌ INCORRECTO: `<fase name="Resolucion">` (no es UPPER_SNAKE)
- ❌ INCORRECTO: `<fase name="STATES">` (su enum anidado se llamaría `States`, el nombre de la propia clase generada)
- ✅ CORRECTO: `<state name="ACEPTADO" events="" profile="" title="Aceptado" closed="true"/>`
- ❌ INCORRECTO: `<state name="ACEPTADO" profile="" closed="true"/>` (falta `events`, aunque sea vacío)
- ❌ INCORRECTO: `<state name="ACEPTADO" events="" profile="TRAMITADOR" title="Aceptado" closed="true"/>` (sin `events` no hay quien actúe: `profile` vacío)
- ✅ CORRECTO: `<state name="PENDIENTE_FIRMA_DIRECTOR" events="" systemEvents="FIRMAR,RECHAZAR_FIRMA" profile="" .../>` (estado sin botones: lo mueve el servidor)
- ❌ INCORRECTO: `<state name="PENDIENTE_FIRMA_DIRECTOR" events="" systemEvents="FIRMAR,RECHAZAR_FIRMA" profile="DIRECTOR" .../>` (los `systemEvents` no aportan perfil)
- ❌ INCORRECTO: `<state name="PENDIENTE_FIRMA_DIRECTOR" events="FIRMAR,RECHAZAR_FIRMA" .../>` cuando los dispara el servidor (Y2 exigiría un botón para cada uno)
- ❌ INCORRECTO: `<state name="PendienteFirma" .../>` (no es UPPER_SNAKE: produce métodos inesperados como `triggerPendientefirma`)

### 2.2 Del XML sale la clase `States`

Qué es `States`, quién la genera y que no se edita ni se versiona → `CLAUDE.md` §Skills (tipos de expediente); va en `<paquete base>.States`.

- `States.ENTRADA` es otra cosa: el alias de la fase (tipo `Phase`), sin estados.
- `States.INSTANCE.getState(codePhase, codeState)` resuelve el estado de un expediente (`phaseeventmanager.md` §5).
- La máquina de estados vive **solo** ahí, no en BD: cambiar el XML se propaga solo y los métodos que faltan o sobran te los dicen los tests (`tests.md`).
- Los eventos son **strings**, no un enum: la unión de `events` y `systemEvents` de cada estado.
