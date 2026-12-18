# Deploy y entorno de desarrollo — secretaría virtual

Cómo compilar, probar, arrancar la app y gestionar la base de datos en el entorno **host**
(`/home/logongas/Documentos/desarrollo/educaflow/secretaria-virtual`).

> **CRITICAL — contenedor Docker `/build`: NO tocar.** Existe **otra** instancia de la app
> corriendo en un contenedor Docker con el repo montado en `/build/secretaria-virtual` (es del
> usuario). **MUST NOT** pararla, matar sus procesos ni interferir con ella. Tu gestión (arrancar
> con `just`, parar la app) se limita **solo** a la instancia host de **este** worktree.
> Para parar la app usa **siempre** `just stop` (ver [Parar la app](#parar-la-app)): mata **solo** el PID
> que escucha en el puerto del back (el de `just info`), y solo si es tuyo y de este worktree.
> **MUST NOT** matar por nombre o línea de comandos (`pkill -f`, `killall`, `kill $(pgrep …)`):
> el patrón coincide con los procesos del contenedor `/build`, con los de otros worktrees y hasta con
> el propio shell que lanza el comando. Tampoco `fuser -k`/`lsof … | xargs kill` a pelo: matan lo
> que haya en el puerto sin mirar de quién es.

## Compilar y arrancar la app

- La app se gestiona con las recetas del [`justfile`](../justfile) de la raíz (siempre `just`, nunca a mano; `just` a secas solo lista las recetas).
  Cada receta solo llama a su script `scripts/<receta>.sh` (lo común está en `scripts/lib/comun.sh`), que necesita las variables que exporta el `justfile`:
  - `just stop build start`: para la app, compila **y ejecuta los tests** (`./gradlew clean build`) y la arranca.
    Si el build falla, **NO** arranca la app.
  - `just build`: solo compila y ejecuta los tests, sin arrancar.
  - `just start`: arranca la BD (contenedor Docker) y la app **en segundo plano** (`./gradlew --no-daemon run` con `--config ../secretaria-virtual-private/axelor-config.dev.properties`, log en `.run/back.log`) y **vuelve cuando la app responde** en `http://localhost:8080` (o falla enseñando el final del log).
    Sin `build` previo no ejecuta los tests.
  - `just dev`: **solo para el humano**. Hace `stop build` y arranca la app **en primer plano** (`./gradlew run … | tee .run/back.log`): el log sale en directo por la consola desde el principio y se sale con Ctrl-C, que para la app. **No termina**: los agentes **MUST NOT** lanzarlo, usan `just stop build start`/`just start`.
  - `just stop`: ver [Parar la app](#parar-la-app).
  - `just status`: JSON con las URL de los servicios y si están arrancados.
  - Los tests tienen seis recetas `test-<offline|online>-<fast|slow|long-running>`: `offline` no necesita la app arrancada, `online` sí (no la arrancan, fallan si no responde); `fast` es lo que se lanza a menudo, `slow` tarda más y `long-running` es una ejecución larga y aleatoria.
    - `just test-offline-fast`: `./gradlew test cpdCheck crapCheck` (tests JUnit con JaCoCo y las comprobaciones de código duplicado y CRAP, sin recompilar todo el build).
    - `just test-offline-slow`: `./gradlew pitest` (tests de mutación con PIT).
    - `just test-offline-long-running` (`scripts/test-offline-long-running.sh`): tests de propiedades con [jqwik](https://jqwik.net/), la tarea `./gradlew jqwikTest`.
      Ejecuta solo las clases con `@Tag("jqwik")` (en `src/test/java/com/educaflow/propiedades`), que `test` excluye.
      Hace 100000 intentos por propiedad (variable de entorno `TRIES` para cambiarlo: `TRIES=1000 just test-offline-long-running`).
      Si una propiedad falla, jqwik guarda la semilla en `build/jqwik-database` y la repite en la siguiente ejecución.
      Después lanza `./gradlew pitest -PpitestJqwik`: la misma tarea `pitest` pero ejecutando las propiedades (`includedGroups = ['jqwik']`) para ver si matan mutantes de las clases que prueban (`targetClasses` en `build.gradle`: hay que añadir ahí cada clase que gane propiedades).
      PIT usa 1000 intentos por propiedad (`PIT_TRIES` para cambiarlo) y deja el informe en `build/reports/pitestJqwik/index.html`.
    - `just test-online-fast`: solo el smoke test de Playwright (`src/test/e2e/smoke-test-desarrollador`).
    - `just test-online-slow`: todo el E2E de Playwright (`src/test/e2e`).
    - `just test-online-long-running` (`scripts/test-online-long-running.sh`): exploración automática del flujo completo con [Bombadil](https://antithesishq.github.io/bombadil/).
      Hace 30 vueltas de 3 minutos (variables de entorno `VUELTAS` y `MINUTOS` para cambiarlo, y `ROLES` para limitar los usuarios: `ROLES=alumno VUELTAS=1 MINUTOS=1 just test-online-long-running`).
      En cada vuelta elige al azar uno de los 5 usuarios de Mislata (`alumno1`, `administrativo1`, `secretario`, `director`, `profesor1`) y lanza `scripts/bombadil-usuario.sh` con su spec `src/test/bombadil/spec-<rol>.ts` (el alumno crea y presenta una anulación de matrícula, el administrativo la verifica y resuelve, el secretario y el director la firman, el profesor crea una justificación de falta; helpers compartidos en `comun.ts`).
      Sigue tras una vuelta con violaciones y sale con 1 si hubo alguna; log de cada vuelta en `.run/bombadil/`.
  - `scripts/bombadil-usuario.sh <minutos> <seguir> <usuario> <contraseña> [spec]` (capa baja, sin receta de `just`: la llama `test-online-long-running.sh`, que le pasa `no` y los datos del usuario): una sola exploración con Bombadil entrando con ese usuario (con contraseña) o con uno de `usuarios-demo.xml` al azar si no se indica (`src/test/bombadil/login-cookies.mjs` saca la sesión; `admin`, `sincertificado*` y `autofirma` se descartan, regla de `src/test/bombadil/usuarios-demo.mjs`, compartida con la spec, que con la sesión cerrada también entra con uno al azar) y con la spec indicada (por defecto `src/test/bombadil/spec.ts`: acciones por defecto sin «Cerrar sesión», clics en DIV/SPAN de Axelor y espera mientras la SPA carga).
    Las specs de Bombadil están en `src/test/bombadil/`.
    Con `seguir=no` para en la primera violación; con `si` sigue hasta el límite de tiempo, pero para al pasar de 10 (`max_violaciones` del `justfile`).
    Log en `.run/bombadil-<spec>.log`, traza en `.run/bombadil-<spec>-trace.bin`.
    Necesita las variables que exporta `just`, así que solo se lanza a través de `just test-online-long-running`.
- Puertos por defecto: app **8080**, BD **5432** (contenedor `educaflow-db-<puerto>`, `postgres:12.22`, usuario/contraseña/BD `educaflow`).
  Para cambiarlos se crea un `.env` en la raíz (ignorado por git; plantilla en [`.env.example`](../.env.example)) con `BACK_PORT` y `DB_PORT`.
  `just` lo carga (`set dotenv-load`), pasa `--port` a la app y le sobrescribe `db.default.url` con `AXELOR_CONFIG_DB_DEFAULT_URL`.
  **La fuente de verdad de URLs y credenciales es `just info`** (`just status` añade si están arrancados): `playwright.config.ts` (`baseURL`) y `.mcp.json` (MCP de PostgreSQL) lo ejecutan en vez de calcular los puertos; **MUST NOT** leer `BACK_PORT`/`DB_PORT` ni escribir un puerto a mano fuera del `justfile`.
  No hay puertos por worktree: para trabajar en paralelo en otro checkout se usa el sandbox (`claude-sandbox/`), que tiene su propia BD y publica la app en el 8081.
- **NO** invoques `gradlew run` a mano ni añadas `--debug-jvm`: ese flag suspende la JVM esperando
  un depurador, así que la app nunca llega a responder; no usarlo para arrancar de forma desatendida.
- Si solo necesitas **compilar sin arrancar**: `./gradlew clean build --info`.
- Compilar solo el código (sin tests): `./gradlew compileJava` (o `compileTestJava` para los tests).
- **MUST** hacer siempre `clean` antes de `build` (`./gradlew clean build`): sin `clean` el build falla.

## Parar la app

La **única** forma de parar la app (o de liberar su puerto antes de arrancarla) es **`just stop`**.
Mata **solo** el proceso que **escucha en el puerto del back** (el de `just info`), y **solo** si es del usuario actual y su directorio de trabajo es este worktree, espera a que el puerto quede libre y para el contenedor de la BD.
Si el puerto lo ocupa otra cosa (otro usuario, el contenedor `/build`, otro worktree, otro programa), **MUST NOT** tocarla: `just stop` falla diciendo qué PID es y se informa y se para ahí.
Al morir la JVM de Tomcat, el `gradlew run` que la lanzó termina solo: no hay que matarlo aparte.

- Manda `SIGTERM` (`kill` sin `-9`) para que Tomcat cierre limpio; si a los 60 s no ha soltado el puerto, `just stop` falla y se decide, no se escala a `-9` por inercia.
- `just start` lanza la app desacoplada (`setsid nohup`), así que parar con `TaskStop` la tarea que lanzó `just` **no** para la app: se para siempre con `just stop`.

## Probar los tests

- `./gradlew clean build` compila Y ejecuta los tests JUnit (es lo que hace `just build`).
- Solo los tests, sin arrancar: `./gradlew test`.
- Las recetas `just test-offline-*` y `just test-online-*` (lista en [Compilar y arrancar la app](#compilar-y-arrancar-la-app)) lanzan cada tipo de test; las `online` necesitan la app ya arrancada.
- Un test o clase concretos: `./gradlew test --tests 'com.educaflow.architecture.*'` (patrón por FQN).
- Resultados (fuente de verdad):
  - Informe HTML: `build/reports/tests/test/index.html`.
  - XML por test: `build/test-results/test/*.xml` (cada `<testcase>` con `<failure>`/`<error>` es un fallo).

### Mutation testing (PIT)

- Mide la **calidad** de los tests unitarios con [PIT](https://pitest.org/): introduce cambios pequeños
  en el bytecode (mutantes: invertir un `if`, devolver `null`, quitar una llamada…) y comprueba si algún
  test falla. Un mutante que sobrevive es código cuyo comportamiento ningún test está comprobando.
- **No** forma parte de `build` ni de `just stop build start` (es lento): se lanza a mano con `just test-offline-slow` (`./gradlew pitest`).
- Informe HTML: `build/reports/pitest/index.html` (XML en `build/reports/pitest/mutations.xml`).
- Solo muta el código escrito a mano (excluye lo generado: `*.db.*`, `States`, numeradores) y solo ejecuta
  los tests unitarios de `base`, `system` y `subsystem`; los de `architecture`, `views` y
  `tiposexpedientes` comprueban estructura/XML y no matan mutantes. La configuración está en el bloque
  `pitest { }` de `build.gradle`.
- Las métricas que importan: **Test strength** (mutantes matados entre los que algún test cubre: lo bueno que
  es el test que hay) y **Mutations with no coverage** (código sin ningún test unitario que lo toque).

### Análisis estático (Error Prone)

- [Error Prone](https://errorprone.info/) detecta errores de programación habituales **dentro de javac**, en cada compilación.
  Va enganchado a `compileJava` y `compileTestJava`, así que `./gradlew build` y `just build` ya lo pasan: no hay ninguna tarea aparte que lanzar.
- Cada aviso lleva el nombre del check entre corchetes (`warning: [JavaTimeDefaultTimeZone] ...`) y un enlace a su documentación.
  Si una compilación falla con un mensaje de esa forma, el fallo viene de Error Prone, no de javac.
- Los checks de severidad **ERROR rompen la compilación**; los **WARNING solo avisan** por consola.
  No genera informe: los avisos salen en la salida de la compilación.
  Como Gradle no recompila lo que está al día, para volver a verlos todos hay que forzar la recompilación (`./gradlew compileJava compileTestJava --rerun-tasks`).
- Que un WARNING no rompa la compilación no lo hace opcional: **un build limpio es un build sin warnings de Error Prone**.
  Cada `warning: [Check]` en un fichero de `src/` **MUST** corregirse en el código, en el mismo cambio que lo produjo, siguiendo la sugerencia del check (suele traer un `Did you mean …`).
  Solo se deja sin corregir un falso positivo justificado, y entonces se silencia como dice el punto siguiente.
- Solo analiza **Java**: el código Kotlin no pasa por él, y el código generado (`build/src-gen`, `build/src-gen-states`) está excluido a propósito.
- Un falso positivo se silencia **en el sitio concreto** con `@SuppressWarnings("NombreDelCheck")`, nunca desactivando el check para todo el proyecto.
  La configuración (plugin `net.ltgt.errorprone`, versión fija de `error_prone_core`, exclusiones) está en `build.gradle`.
- Excepción deliberada: `UnusedVariable` está **desactivado** para todo el proyecto.
  Hay muchos campos declarados y sin usar todavía (`logger`, `repository` inyectado, servicios) que están ahí a propósito como plantilla del idioma con que se obtienen, y el check no permite distinguir campos de locales o parámetros.
  **MUST NOT** borrar esos campos como limpieza.

### Métrica CRAP (`crapCheck`)

- El build tiene un paso más, `crapCheck`, que calcula el CRAP de cada método: `CRAP = CC² × (1 − cobertura)³ + CC`.
  La complejidad ciclomática (CC) y la cobertura salen de JaCoCo (`jacocoTestReport`) con los tests unitarios; el código generado (`*.db.*`, `States`) no se mide.
- Va enganchado a `check`, así que `./gradlew build` y `just build` ya lo pasan: **si algún método supera la constante `crapUmbral` del `build.gradle`, el build falla y `just stop build start` no arranca la app**, aunque compile y pasen todos los tests.
  Se lanza suelto con `./gradlew -q crapCheck`.
- El error lista cada método infractor como `ruta:línea` con su CRAP, CC y cobertura.
  Los informes quedan siempre en `build/reports/crap/crap.csv` (todos los métodos) y `build/reports/crap/crap.md` (resumen).
- Se arregla añadiendo tests unitarios al método o troceándolo para bajar su CC (con cobertura total `CRAP = CC`, así que si la CC ya supera el umbral los tests no bastan).
  El skill `developer-reduce-crap` automatiza ese trabajo.

### Código duplicado (`cpdCheck`)

- La tarea `./gradlew -q cpdCheck` (CPD de PMD, embebido) detecta el código duplicado en el Java y el Kotlin de `src/main/java`.
- Va enganchada a `check`, así que **`just build` falla si hay duplicados**: el error lista cada uno como `ruta:líneas` y el detalle con los fragmentos está en `build/reports/cpd/cpd.md`.
- No cuenta lo repetido entre versiones (`vN`) del mismo trámite, que se copian a propósito.
- Un duplicado se arregla **extrayendo el código común** en su sitio (lo compartido por trámites va a `tramites/actos`, `tramites/operaciones` o `tramites/shared`, no al motor → `CLAUDE.md` §«Arquitectura»).
  Los comentarios `// CPD-OFF` … `// CPD-ON` son solo para una duplicación deliberada (cuándo → `k-code-quality-estructura/metodos.md`).

### Diagramas PlantUML (`GenerateDocs`)

- La tarea `./gradlew -q GenerateDocs` recorre `src/` y genera un `<nombre>.png` junto a cada `<nombre>.puml` / `<nombre>.plantuml`.
- No hace falta invocar el jar de PlantUML a mano: la dependencia `net.sourceforge.plantuml:plantuml` está en el `buildscript` y la tarea la usa embebida.
- Va enganchada a `build` con `finalizedBy`, así que **`just build` ya la ejecuta**; lánzala suelta solo cuando toques un `.puml` y no quieras compilar entero.
- Es incremental por fecha: omite el PNG que sea más reciente que su fuente, así que **si editas un `.puml` MUST regenerar el PNG** (queda desincronizado si no).

### Líneas del proyecto (`countLines`)

- La tarea `./gradlew -q countLines` muestra las líneas del proyecto al acabar el build (va enganchada a `build` con `finalizedBy`, así que **`just build` ya la ejecuta**).
- Da, para `src/main`, `src/test` y el total, las líneas de código (Java, Kotlin y TypeScript de los E2E), de XML y la suma, sin contar blancos ni comentarios.
- Las cuenta [`cloc`](https://github.com/AlDanial/cloc), que es una devDependency de npm: hace falta `npm install`, y si no está la tarea avisa sin romper el build.
- También muestra las líneas no en blanco y los ficheros de los skills, los agentes, todos los `CLAUDE.md` y `agent_docs`, y otra tabla con los de cada skill.

## Base de datos

- PostgreSQL **12.22**. Conexión por defecto (en `src/main/resources/axelor-config.properties`,
  `db.default.*`): `jdbc:postgresql://localhost:5432/educaflow`, usuario `educaflow`, contraseña `educaflow`.
- El esquema lo gestiona Axelor automáticamente (`db.default.ddl = update`), pero **además** `DataBaseStartup.startup()`
  ejecuta **Flyway** en cada arranque, sobre `classpath:com/educaflow/secretariavirtual/startup/database`. Hoy esa
  carpeta está vacía, así que no hay ninguna migración que aplicar; si necesitas una, ése es su sitio.
- En cada arranque `DataBaseStartup.truncateTables()` vacía con `TRUNCATE ... CASCADE` las tablas `meta_*` y `auth_*` (salvo `auth_user`, `auth_group`, `meta_file`, `meta_sequence` y `meta_filter`) y las cuatro `security_ace_profile_*` que se cargan desde XML, para que los metadatos se regeneren limpios.
  Los usuarios **no** se borran.
  El `CASCADE` arrastra a toda tabla con una FK hacia una truncada, excluida o no: que ninguna entidad excluida apunte a una tabla truncada lo comprueba `TablasExcluidasDelTruncadoTest`.

### La BD (Docker)

`just start` la gestiona: contenedor `educaflow-db-<puerto de la BD>` (`postgres:12.22`, usuario/contraseña/BD `educaflow`); el puerto, la URL y las credenciales son los de `just info` (`services.db`).
No se crea con `--rm`: un contenedor parado (p. ej. tras reiniciar la máquina o tras `just stop`) se rearranca con `docker start` conservando los datos.

- **Por defecto no se reinicia**: si ya existe se arranca tal cual y los datos se conservan.
- **Para vaciarla** (Axelor recrea el esquema con `ddl = update` y recarga los datos demo): `just stop && docker rm educaflow-db-<puerto de la BD>`, y `just start`.
  **No lo hagas por defecto**: borra los datos que el agente haya creado para probar.
- Los adjuntos, temporales y logs de la app van donde diga `axelor-config.properties` (`/opt/secretariavirtual/data`).

### Acceder con el CLI de PostgreSQL (`psql`)

El puerto y las credenciales salen de `just info` (`services.db`), no se escriben a mano:

- Desde el host:

  ```bash
  psql "$(just info | jq -r '.services.db as $d | $d.url | sub("^jdbc:postgresql://"; "postgresql://\($d.user):\($d.password)@")')"
  ```

- Desde dentro del contenedor:

  ```bash
  docker exec -it educaflow-db-<puerto de la BD> psql -U educaflow -d educaflow
  ```

- Para consultas puntuales de **solo lectura** desde el asistente, está el MCP de PostgreSQL
  (`mcp__postgres__query`); ver [`mcp.md`](mcp.md).

## Configuración

Las propiedades van en `src/main/resources/axelor-config.properties` (`db.default.*`, `mail.*`,
`quartz.*`, etc.). Las propiedades **privadas** (credenciales reales, secretos) van en el fichero
externo `../secretaria-virtual-private/axelor-config.dev.properties`, que se pasa con `--config` al
arrancar y **sobrescribe** los valores del primero.

### Propiedades que declara cada entorno

La configuración privada tiene un fichero por entorno: `axelor-config.dev.properties` (desarrollo, el que usa `just start`), `axelor-config.pre.properties` (preproducción) y `axelor-config.pro.properties` (producción).
Cada uno declara **explícitamente** estas tres propiedades, también producción aunque coincida con el valor de `axelor-config.properties` (las dos primeras son `entornoCriptografico.almacenCertificadosConfiables.path` y `.pathListaCRLs`):

| Fichero | `…path` | `…pathListaCRLs` | `data.import.demo-data` |
|---|---|---|---|
| `axelor-config.dev.properties` | `firma/demo/almacen/truststore-demo.jks` | `firma/demo/almacen/crls-demo.xml` | `true` |
| `axelor-config.pre.properties` | `firma/demo/almacen/truststore-demo.jks` | `firma/demo/almacen/crls-demo.xml` | `true` |
| `axelor-config.pro.properties` | `firma/AlmacenCertificadosConfiables/truststore.jks` | `firma/AlmacenCertificadosConfiables/crl/crls.xml` | `false` |

- `axelor-config.properties` deja los valores seguros (los de producción), por si un entorno olvida declararlas.
  Si falta `data.import.demo-data`, AOP la toma como `false` (no carga la demo); aun así se declara explícitamente para no depender del valor por defecto de la versión de AOP.
- El almacén de demo está todo en `firma/demo/almacen/` y no toca nada de `firma/AlmacenCertificadosConfiables/` (`src/main/resources/firma/demo/README.txt`).
  `truststore-demo.jks` es el almacén oficial más la CA FALSA de demo, con la que están emitidos los certificados de los usuarios de demo, y `crls-demo.xml` lista las CRL oficiales (con ruta relativa a `firma/AlmacenCertificadosConfiables/crl/`, sin copiarlas) más la CRL de esa CA: sin ella la validación rechaza los certificados de demo, que no tienen OCSP ni CRLDP.
  Así en desarrollo y preproducción se puede probar también con certificados reales.
  `firma/demo/crear_truststore_demo.sh` hay que relanzarlo a mano cada vez que se regenere `truststore.jks` o `crls.xml`.
  Van siempre juntos y solo se admiten en un entorno con `data.import.demo-data = true`, y nunca en producción: lo comprueba el test `ConfiguracionEntornosTest`, que lee estos tres ficheros (si no está la carpeta `../secretaria-virtual-private`, esa parte se omite) y que `axelor-config.properties` deja los valores seguros.
- Si falla cualquier cosa al inicializar el entorno criptográfico (`CriptografiaStartup`), la aplicación **no arranca**.
- Los datos de demo (`data-demo`) solo se cargan al **instalar** el módulo: en una BD ya instalada, un cambio en `data-demo` no entra al rearrancar y hay que resetearla (ver «Resetear desde cero»).

### Cifrado de campos (`encryption.password`)

- Los campos del modelo con `encrypted="true"` (p. ej. `CertificadoDigital.password` y `DispositivoCriptografico.pin`) solo se cifran en la BD si está definida `encryption.password`; sin ella se guardan en claro.
- `encryption.password` **MUST** definirse en la config privada, nunca en `axelor-config.properties`, y es obligatoria en producción.
- Al definirla por primera vez, las filas ya guardadas siguen en claro hasta cifrarlas con la migración `database encrypt` del CLI `axelor` de AOP, que se genera con `./gradlew installDist`:

  ```bash
  ./gradlew installDist
  build/install/secretaria-virtual/bin/axelor -c <config privada> database encrypt
  ```

- Para cambiar la clave, la anterior se pone en `encryption.old-password` (y `encryption.old-algorithm` si cambia el algoritmo), se lanza la misma migración y después se quita `encryption.old-password` de la config.
- Conviene lanzarla con la app parada, porque reescribe las columnas cifradas de todas las entidades.
