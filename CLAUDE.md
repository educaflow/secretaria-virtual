# CLAUDE.md — secretaria-virtual

La secretaría virtual es un proyecto de gestión de expedientes administrativos con tramitación electrónica, firmado digital y gestión documental. Está construido sobre el framework Axelor, que proporciona una base sólida de JPA/ORM, vistas XML, seguridad y DI.

El framework Axelor se llama **AOP (Axelor Open Platform)** y su código fuente está disponible en la carpeta hermana `../axelor-open-platform` (fuera de este repositorio). Consúltalo cuando necesites entender el comportamiento interno del framework (backend Java en `axelor-core`/`axelor-web`, frontend en `axelor-front`).
Antes de investigar nada en AOP, **MUST** leer `../axelor-open-platform/CLAUDE.md` y consultar `../axelor-open-platform/preguntas/README.md`: las preguntas ya contestadas están ahí, y toda respuesta nueva sobre AOP **MUST** guardarse allí.

Las herramientas de build propias del proyecto (generadores y procesadores que el `build.gradle` invoca como tareas `JavaExec`) están en **EFBT** (EducaFlowBuildTools), en la carpeta hermana `../EducaFlowBuildTools` (fuera de este repositorio). Tras cambiar algo en EFBT hay que instalarlo con `mvn install` en esa carpeta para que el build lo recoja.

## Documentación bajo demanda (progressive disclosure)

`CLAUDE.md` solo guarda lo imprescindible; el resto de la documentación general vive en [`agent_docs/`](agent_docs/README.md) y se **carga solo cuando se necesita**.
Consulta el índice [`agent_docs/README.md`](agent_docs/README.md) y carga únicamente el documento que aplique (p. ej. el stack en [`agent_docs/tech-stack.md`](agent_docs/tech-stack.md)).

## MCP de IntelliJ

**Usa siempre el MCP de IntelliJ (`mcp__intellij-index__`) en lugar de `grep`/`find`/`Glob`/`Bash`** para buscar texto, ficheros, clases, definiciones, referencias y para renombrar/mover/borrar símbolos. Son tools sin riesgo y preautorizados: invócalos directamente, sin pedir confirmación ni anunciarlos. Las reglas de sustitución concretas, el listado completo de tools y los demás MCP del proyecto (PostgreSQL, Playwright, IDE) están en [`agent_docs/mcp.md`](agent_docs/mcp.md).

## Script del proyecto

Compila **y arranca** siempre con **`just stop build start`** (recetas del [`justfile`](justfile); `just` a secas solo lista las recetas): para la app, hace `./gradlew clean build` —compila y ejecuta los tests— y arranca la BD (Docker) y la app en segundo plano con la config privada en los puertos que dice `just info` (por defecto 8080 y 5432 para la BD; se cambian en `.env`); vuelve cuando la app responde y deja el log en `.run/back.log`. `just build` solo compila y ejecuta los tests, `just start` solo arranca, `just status` dice qué está arrancado. `just dev` es **solo para el humano** (arranca en primer plano con el log en directo y no termina): los agentes **MUST NOT** usarlo. **NO** uses `gradlew run` a mano ni `--debug-jvm`. Cómo probar tests, compilar sin arrancar, la BD, resetearla y acceder con `psql`: ver [`agent_docs/deploy.md`](agent_docs/deploy.md).
Para parar la app o liberar su puerto **MUST** usarse **`just stop`**: mata **solo** el PID que escucha en el puerto del back (`just info`), y solo si es del usuario actual y de este worktree. **MUST NOT** matar por nombre o línea de comandos (`pkill -f`, `killall`, `pgrep`) ni con `fuser -k` a pelo, porque alcanza los procesos del contenedor `/build` y los de otros worktrees.

Lo generado de un trámite con `Tramite.kt` (clases de fase, validadores, pantallas, `estados.puml` y `recorrido.txt`) **MUST NOT** editarse a mano: se cambia `Tramite.kt` y se vuelve a generar con `./gradlew -q -I src/main/java/com/educaflow/tramites/marco/tramites.gradle generaTramites -Ptipo=<mi_tramite>`; el build falla si no está al día.
En los trámites escritos a mano, y **solo** en ellos (con el marco no se usa), los esqueletos que le falten a un tipo de expediente se generan **solo** con `./gradlew -q CreateFilesTask -Ptipo=<carpeta del tipo>` (el build no los genera): detalle en el skill `k-tipo-expediente`.

`just build` (y por tanto `just stop build start`) **falla** si hay código duplicado (`cpdCheck`) o si algún método supera el umbral de CRAP (`crapCheck`), y ejecuta además `GenerateDocs` (PNG de los PlantUML) y `countLines`.
Un duplicado se arregla extrayendo el código común en su sitio, no con `// CPD-OFF`; si editas un `.puml` **MUST** regenerar su PNG.
Detalle de estas tareas en [`agent_docs/deploy.md`](agent_docs/deploy.md).

## Configuración

Las propiedades de configuración **MUST** estar en [`src/main/resources/axelor-config.properties`](src/main/resources/axelor-config.properties): búscalas y añádelas ahí.
Las **privadas** (credenciales, secretos) van en `../secretaria-virtual-private/axelor-config.<dev|pre|pro>.properties` (fuera del repo), que se pasa con `--config` y sobrescribe al anterior.
Qué declara cada entorno: [`agent_docs/deploy.md`](agent_docs/deploy.md) §«Configuración».

## Skills
Debido a que toda la aplicación está fuertemente acoplada al framework Axelor y que debes tener pocos conocimientos de Axelor se ha creado un sistema de skills para gestionar toda la parte de axelor.

Los skills se agrupan en **cinco familias por prefijo** (las reglas de autoría de cada una están en `/k-skill`):
- `k-*` → **knowledge**: conocimiento de dominio reutilizable (convenciones, patrones, vocabulario). No hacen cosas, las describen; otros skills los cargan como referencia.
- `sdd-*` → **action**: los pasos del pipeline SDD (ver [`agent_docs/sdd-workflow.md`](agent_docs/sdd-workflow.md)).
- `developer-*` → **action**: procesos que producen o revisan código real en el árbol del proyecto (`developer-code-implementer`, `developer-create-expediente`, `developer-*-reviewer`, `developer-create-*-tests`).
- `skill-*` → **action (meta)**: ayudan a otros skills de forma abstracta, sin conocimiento del dominio (`skill-orquestador-reviewer`, `skill-eval`, `skill-test`, `skill-reviewer`, `skill-compact`).
- `git-*` → **action**: operaciones sobre el repositorio Git (p.ej. `git-commit-planner`).

Qué skill usar para cada parte de Axelor (su `description` dice el resto):
- calidad del código (métodos, clases, estilo, formato, convenciones Axelor, tests, diseño) → `k-code-quality` (paraguas) y sus hermanos `k-code-quality-*`; crear o borrar uno **MUST** ir con su agente en `developer-code-reviewer/agents/`
- vistas, menús (`menus.md`) y acciones de vista (`actions.md`) → `k-vistas`
- sistemas y subsistemas, modelos (`modelos.md`) y controladores (`controladores.md`) → `k-sistemas`
- datos iniciales (`data-init`) → `k-datainit`: consúltalo siempre que un sistema/subsistema necesite datos iniciales obligatorios
- implementar `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` de la spec → `k-validaciones`
- cableado DI con Guice → `k-guice`: siempre que la construcción de un objeto no sea trivial
- seguridad (`k-seguridad`) → ⚠️ **OBSOLETO — NO USAR**: no coincide con las clases reales; para roles/permisos lee el código de `src/main/java/com/educaflow/subsystem/security/`
- codificación segura → `k-secure-coding`: **CRITICAL**, obligatorio en cualquier cambio que toque entidades, servicios o controladores
- crear un trámite, o cambiar uno que tiene `Tramite.kt` → `developer-create-expediente`
- la ficha de un trámite (`tramites/<tramite>/`, `TramiteInstance.xml`) → `k-tramite`
- cualquier fichero bajo una carpeta de versión `tramites/<tramite>/<vN>/` **sin** `Tramite.kt`: los trámites que abre el centro de oficio y los ya escritos a mano (fases, máquina de estados, `PhaseEventManager`, `StateEventValidator`, vistas, PDF, recetas) → `k-tipo-expediente`
  Un estado es la pareja `(codePhase, codeState)` y en código se nombra por su constante de la clase generada `States` (`States.Entrada.ENTRADA_DATOS`).

Es imperativo que siempre uses los skills correspondientes para cualquier acción relacionada con Axelor, ya que siguen una arquitectura propia de la secretaría virtual y del framework Axelor.

### Modificación de skills

Siempre que crees o modifiques un skill (cualquier `SKILL.md` en `.claude/skills/`), **MUST** consultar y aplicar el skill `/k-skill`, que define las reglas, frontmatter obligatorio, estructura y convenciones de redacción de los skills del proyecto.

## Flujo SDD (Spec-Driven Development)

El desarrollo de cualquier funcionalidad nueva se hace siguiendo el pipeline de skills `/sdd-*`, salvo los trámites, que se programan con `/developer-create-expediente`. La descripción de cada skill, su orden de ejecución y los skills auxiliares está en [`agent_docs/sdd-workflow.md`](agent_docs/sdd-workflow.md). Consúltalo siempre que vayas a trabajar con el pipeline SDD.

La carpeta `.sdd/` (specs, diseños, tareas, drafts y archive) es **material de trabajo del pipeline**, NO documentación del proyecto.
**MUST NOT** leerla ni citarla como fuente para entender qué hace el código, ni para responder preguntas, ni para diseñar o implementar cambios fuera del pipeline.
Solo la usan los skills `/sdd-*` mientras ejecutan su propio paso.
Motivo: después de programar con los `/sdd-*` se cambian cosas a mano, así que lo que hay en `.sdd/` puede no corresponderse con el código real y se queda desactualizado sin avisar.
La fuente de verdad es siempre el código, y para lo normativo `CLAUDE.md`, `agent_docs/` y los skills.

## Arquitectura

La arquitectura (paquetes de `com.educaflow`, sistemas vs subsistemas, expedientes) está en [`agent_docs/architecture.md`](agent_docs/architecture.md) y sus invariantes verificables en [`agent_docs/architecture-rules.md`](agent_docs/architecture-rules.md); **ambos MUST mantenerse coherentes**. Cárgalos solo cuando trabajes con la arquitectura.

Los expedientes son dos subsistemas hermanos: `subsystem/expedientes` (dominio) y `subsystem/tramitador` (motor de tramitación), con la dependencia `tramites → subsystem/tramitador → subsystem/expedientes` que **MUST NOT** ir al revés (regla C25).
**`subsystem/tramitador` MUST mantenerse lo más pequeño posible**: lo que necesita un expediente concreto va a su carpeta de versión; lo que comparten varios tipos, a `tramites/marco/` si es parte de cómo se escribe o se tramita un `Tramite.kt`, o a `tramites/shared/<propósito>/` si no.
Se decide **al diseñar**: antes de colocar cualquier pieza nueva en el motor lee los `CLAUDE.md` de [`subsystem/tramitador`](src/main/java/com/educaflow/subsystem/tramitador/CLAUDE.md), [`subsystem/expedientes`](src/main/java/com/educaflow/subsystem/expedientes/CLAUDE.md), [`tramites/marco`](src/main/java/com/educaflow/tramites/marco/CLAUDE.md) y [`tramites/shared`](src/main/java/com/educaflow/tramites/shared/CLAUDE.md).

## Tests de convenciones

- Arquitectura (`src/test/java/com/educaflow/architecture`) y vistas (`src/test/java/com/educaflow/views`) son **generados**: su fuente de verdad es `agent_docs/architecture-rules.md` / [`agent_docs/view-rules.md`](agent_docs/view-rules.md), y se regeneran con `/developer-create-arch-tests` / `/developer-create-view-tests`; **MUST NOT** editarse los `.java` a mano.
  `view-rules.md` **MUST** mantenerse coherente con los skills `k-vistas`.
- Tipos de expediente (`src/test/java/com/educaflow/tiposexpedientes`) y orden de los métodos (`src/test/java/com/educaflow/ordenmetodos`) se escriben **a mano**: los `.java` son la fuente de verdad y **MUST NOT** crearse un `agent_docs/*-rules.md` ni un skill generador para ellos.
  Su regla en prosa está en `k-tipo-expediente` (`tests.md`) y `k-sistemas` (`servicios.md`), que **MUST** mantenerse coherentes con ellos.

## Formato de código

En todo código XML o Java/Kotlin que se escriba o edite, **cada etiqueta/sentencia va completa en una sola línea** con todos sus atributos/parámetros, aunque quede muy larga; **MUST NOT** reformatear ficheros existentes solo para aplicarla.
Regla completa y ejemplos: skill `k-code-quality-formato`, fichero `formato.md`.

## Markdown
**MUST NOT** cortar el texto a una anchura fija (80, 100 columnas…).
En documentos densos (catálogos de reglas, specs) se corta **por frases y de forma jerárquica**:
- la etiqueta (`**Decisión.**`, `**Verificación.**`) va sola en su línea;
- 2 espacios de sangría por nivel: las cláusulas hermanas al mismo nivel, y lo que elabora tras `:` o una enumeración baja un nivel;
- en prosa normal, una frase por línea.

Al reformatear solo se cambian espacios y saltos de línea, nunca palabras, y no se toca el interior de los bloques de código.

## Usuario autenticado
Para obtener el usuario autenticado **MUST** usarse siempre `SecurityUtil.getUser()` (`com.educaflow.base.util.SecurityUtil`), que se puede mockear en los tests.
**NUNCA** se usa `AuthUtils.getUser()` de Axelor, ni en código ni en los ejemplos de los skills; la única llamada permitida es la de dentro de `SecurityUtil`.

## i18n
**MUST NOT** crear los `i18n_es.csv`/`i18n_ca.csv`: los genera el build.
Las palabras acabadas en `__!!` (`AutoFirma__!!`) no se traducen; para usarlas en código quita antes el `__!!` (`autoFirma`). Detalle: skill `k-i18n`.

## La aplicación
La aplicación de secretaría virtual va a ser usada en centros educativos para informatizarlos. La app permite que haya más de un centro educativo. Es decir que es una aplicación "multicentro" y cada centro solo puede ver su propia información.
No existe ningún «centro activo» del usuario: el antiguo `User.centroActivo` se eliminó. Las vistas «del centro» muestran los datos de todos los centros del usuario según su permiso (p. ej. donde es `SUPERVISOR`, como en «Firmas → Del centro» y «Correos → Del centro»), con la columna «centro» en el grid para filtrar; dentro de un form de centro se filtra por `__parent__`.
En los expedientes el centro es el del propio expediente, que el usuario elige al crearlo entre sus centros: `subsystem/expedientes`, `subsystem/tramitador`, `tramites` y `system/ventanilla` **MUST NOT** filtrar por los centros del usuario: operan sobre el centro del expediente elegido.

### Tipos de usuarios y cargos
Existen varios tipos de usuarios en la aplicación:
- Administrador: Puede ver cosas de cualquier centro
- Supervisor: Gestiona un centro
- Profesor
- Exprofesor
- Alumno
- Exalumno
- Externo
- Familiar

Los cargos son:
- Director
- Jefes de estudio
- Secretario
- Vicesecretario
- Administrativas
- Conserjes

El hecho de que exista el tipo de usuario administrador y que pueda ver cosas de cualquier centro hace que a veces haya que añadir una nueva "pantalla" para que el administrador pueda ver de cualquier centro.

Existe un usuario administrador con login `admin` y contraseña `admin`.

Los sistemas o subsistemas que existen o van a existir son:
- Registro de entrada/salida: Los documentos que se presentan en la aplicación y los que genera la aplicación para los usuarios
- Notificaciones: Cada una de las notificaciones que se envian a los usuarios. Por ahora las únicas notificaciones son correos electrónicos
- Firmas: Permite a los usuarios firmas documentos que se ponen a él a firmar. Es una idea similar a la aplicación de Portafirmas del gobierno de españa pero más sencilla.
- Gestión de centro: Permite configurar todo lo que necesita un centro, como los usuarios, permisos, cargos, etc.
- Carpeta ciudadana: Contiene todo lo referido a un alumno o profesor (notificaciones, registros de entrada y salida, expedientes, firmas)