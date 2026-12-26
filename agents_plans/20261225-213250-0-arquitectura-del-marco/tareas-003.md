---
description: Tramite hereda de TramiteConSolicitud, que solo le da palabras y tiene un guion; el estado y el documento se separan de los bloques en los que se escriben.
---

# Fase 3 · El trámite tiene un guion

Al acabar, quien escribe un `Tramite.kt` solo hereda palabras, y el guion es un dato que no sabe con qué palabras lo han escrito.
Todo sigue en el paquete `com.educaflow.tramites.marco`.
`M/` es `src/main/java/com/educaflow/tramites/marco/`; `T/`, `src/test/java/com/educaflow/tramites/marco/`. Las reglas para todas las tareas y «la comprobación de siempre» están en [`tareas.md`](tareas.md).

La forma final de estas clases está en los apartados 6.1 a 6.3 de `tareas/arquitectura.md`. **Las palabras del lenguaje y sus parámetros conservan en esta fase el nombre de hoy** (`entrada`, `datos`, `quien =`, `hueco =`…): cambian en la fase 7.

- [✅] Renombrar GuionConSolicitud a TramiteConSolicitud
  Solo el nombre, con el IDE. El fichero `M/Solicitud.kt` pasa a llamarse `M/TramiteConSolicitud.kt`.
  Lo usan los cinco `Tramite.kt`, los tests (`T/GuionDeMuchos.kt`, `T/CaminosTest.kt`, `T/PanelesTest.kt`, `T/ServidorTest.kt`, `T/ServidorConOtrosGuionesTest.kt`, `T/prueba/Tramite.kt`, `T/prueba/Correctos.kt` y los que diga el IDE), comentarios del Marco, y en `.claude/skills/developer-create-expediente/`, `guion.md` (14, 20 y 79) y `descripcion-a-guion.md` (5).
  Hecho con la comprobación de siempre y cuando `git grep --untracked GuionConSolicitud -- ':!agents_plans' ':!.sdd'` no encuentra nada.

- [✅] Dar a Boton tres listas en vez de una Accion
  `Boton` (`M/Estado.kt:67`) recibe hoy una `Accion`, que es lo que se escribe, y copia de ella tres listas.
  - El parámetro `accion: Accion<T>` pasa a ser `preguntas: List<Pregunta<T>>`, `decisiones: List<String>` y `preparativos: List<Preparativo<T>>`. `calculaAlgo` se calcula igual, de la lista.
  - `Estado.boton(…)` le pasa las tres de la `Accion` recién escrita, copiadas con `toList()` y **después** de ejecutar el bloque, como hoy.
  - `EstadosDeFirma.anyade` (`M/EstadosDeFirma.kt:55`) le pasa tres listas vacías y deja de crear una `Accion`.
  Hecho con la comprobación de siempre y cuando `EstadosDeFirma.kt` no nombra `Accion`.

- [✅] Calcular en Guion los cinco estados de la entrada y el paquete del trámite
  Hoy `Guion` es abstracta porque los estados de la entrada los pone su única hija (`M/Solicitud.kt:16-28` del commit de partida). Final de los apartados 4.2 y 6.2 de `tareas/arquitectura.md`.
  - En `Guion`, cinco propiedades `internal`, calculadas al crearse: `estadoDeEntradaDeDatos: State`, `estadoDePresentacion: State`, `estadoDelEscaneado: State?` (`null` si no se admite papel), `estadosIniciales: List<State>` (los datos y el escaneado, en ese orden) y `estadosSinPresentar: Set<State>` (los iniciales y el de presentación).
    Se conservan los tres mensajes de los `checkNotNull` («Falta el estado ENTRADA_DATOS en la fase ENTRADA»…), con su texto.
  - `estadoInicial(expediente)` sustituye a `primero(expediente)`; `estadosIniciales`, a `primeros()`; y `estadosSinPresentar`, a `sinPresentar`. Donde hoy se escribe `primeros().drop(1)` (`M/Repaso.kt:86` y `M/Pantallas.kt:48`) se pregunta por `estadoDelEscaneado`.
  - `yaSeRegistro` y `sePresentoEnPapel` siguen siendo **una sola instancia** cada una, en `Guion`: `EnFrases` las compara con `===`.
  - `internal val paquete: String get() = javaClass.packageName` en `Guion`, que sustituye a las cuatro llamadas a `guion.javaClass.packageName`: `M/Generador.kt:16` y `:161`, `M/Tramites.kt:28` y `:48`.
  - `Guion` deja de tener miembros abstractos. Pasa de `sealed class` a `open class` hasta que se corte la herencia.
  - En los tests, los nombres.
  Lo que depende de lo que se va escribiendo (`estados`, `botones`, `preguntas`, `esperas`) **sigue siendo `by lazy` o `get()`**: calculado al crear el guion saldría vacío.
  Hecho con la comprobación de siempre.

- [✅] Separar de Estado lo que se escribe en BloqueDeEstado
  Fila `Estado` del apartado 4.1 de `tareas/arquitectura.md`.
  - **`M/BloqueDeEstado.kt`**: `@Lenguaje class BloqueDeEstado<T : ExpedienteResoluble> internal constructor(private val guion: Guion<T>, private val estado: Estado<T>)`, con `boton(evento, titulo, …)` y `seLePuedeCambiar(…)`, con sus comentarios. El valor por defecto de `quien` es `estado.turno`, y se sigue uniendo `estado.siempreQue` con `soloSi`.
  - `Estado` pierde esas dos funciones y la anotación `@Lenguaje`, y pasa a ser `internal`. Conserva la función que **busca** un botón por su evento.
  - Lo que recibe un bloque de estado cambia de tipo a `BloqueDeEstado<T>.() -> Unit`: `en(…)` (los dos) y `verificacion(ademas = …)`.
  - `Guion.escribe(estado)` ya no recibe los botones: quien escribe un estado lo crea, ejecuta el bloque y después lo escribe, como en el ejemplo de 6.3.
    La línea `boton("GUARDAR_DATOS").enPapel = …` de la fase de entrada (`M/Solicitud.kt:59` del commit de partida) usa la función que **busca**, que se queda en `Estado`: se escribe sobre el estado, `nuevo.boton("GUARDAR_DATOS").enPapel = …`, después de ejecutar el bloque y antes de `guion.escribe(nuevo)`.
  - Los botones de más se guardan como `Pair<State, (Estado<T>) -> Unit>`: el guion no nombra el bloque. `Guion.conMas` pone el `siempreQue` **antes** de llamar a esa función, como hoy (`M/Guion.kt:77-80`); si no, los botones de más de la entrada saldrían antes de haberse presentado la solicitud.
  - En `src/main/java/com/educaflow/tramites/alumnos/convalidacion_modulos/v1/Tramite.kt:136` (y su `import`), `Estado<Expediente>` pasa a `BloqueDeEstado<Expediente>`. En los tests, igual donde se escriba dentro de un estado.
  Hecho con la comprobación de siempre.

- [✅] Separar de Documento lo que se escribe en BloqueDeDocumento
  Fila `Documento` del apartado 4.1 y ejemplo de `alCompletarse` del 6.3 de `tareas/arquitectura.md`.
  - **`M/BloqueDeDocumento.kt`**: `@Lenguaje class BloqueDeDocumento<T : ExpedienteResoluble> internal constructor(private val guion: Guion<T>, internal val documento: Documento<T>)`, con las palabras que hoy tiene `Documento` (`M/Documento.kt:78-128`): las dos `firmaEnBandeja`, `firmaQuienLoEmite`, `firmaConCertificado`, `noLoFirmaNadie`, `noSeLeManda`, `conAnexos`, `conDetras`, `siLoRechazanVuelveA` y `alCompletarse`, con sus comentarios.
  - `Documento` pierde `@Lenguaje`, se queda con lo que es (campos, firmas, anexos…) y sigue siendo pública porque un trámite la nombra, con todos sus miembros `internal`. En vez del guion recibe el modelo, que es lo único que usa.
  - `Documento.despues` pasa a ser `internal var despues: (() -> Destino<T>)?`, y `alCompletarse` sigue siendo `by lazy { despues?.invoke() }`: un documento puede emitir otro escrito más abajo.
  - La función privada que hoy se llama `documento(…)` (`M/Guion.kt:114`) pasa a `anyadeDocumento(…)`: con el nombre de hoy, una lambda con un parámetro llamado `documento` hace caer al compilador de Kotlin 2.2.21.
  - `documentoDeEntrada`, `documentoDeSalida`, `documentoRecibido` y `documentoInterno` reciben `BloqueDeDocumento<T>.() -> Unit` y siguen devolviendo el `Documento`.
  Hecho con la comprobación de siempre.

- [✅] Llevar las palabras de Guion a TramiteConSolicitud
  Fila «99-160» del apartado 4.2 de `tareas/arquitectura.md`. `TramiteConSolicitud` todavía hereda de `Guion`: aquí solo se mudan funciones.
  - Van a `M/TramiteConSolicitud.kt`: las cuatro `documento…`, `persona`, `datos`, `alCrear`, `rechaza`, los dos `en` y `final`, con sus comentarios, y también `alta`, `atiende`, `reglas` y `recibeLaFirma`.
  - `Guion` ofrece, `internal`, lo que ellas necesitan para apuntar: `anyadeBotonesEn(estado, botones)`, `escribe(estado)`, `escribeElFinal(estado)` y las listas que ya tiene. `Guion.alCrear`, que hoy es una variable privada, pasa a `internal`.
  - `escribeElFinal(estado)` apunta en `escritos` **sin avisar** si ya estaba, como hace hoy `final` (`M/Guion.kt:159`). `final` **MUST NOT** usar `escribe(estado)`, que es quien dice «está escrito dos veces»: un final repetido empezaría a dar un fallo que hoy no da.
  - Las palabras siguen siendo `protected`; lo que llaman las clases generadas sigue siendo público y con su `@Throws`.
  - En los tests, donde se llamaba a esas funciones con un `Guion`:
    - `T/MundoDePrueba.kt:146`, `guion.atiende(…)` pasa a `EjecucionDelTramite(guion).atiende(…)`, con los mismos parámetros;
    - `enCurso` (`T/prueba/Fases.kt:19`) y el parámetro `guion` de `T/CentroDePrueba.kt:89` pasan a ser `TramiteConSolicitud<Ayuda>`. Con eso compilan los usos de `Fases.kt` y los dos `PhaseEventManagerImpl.kt` de `T/prueba/informe` y `T/prueba/resolucion`, que no cambian.
  Hecho con la comprobación de siempre y cuando `Guion.kt` no contiene `BloqueDe`, `Accion` ni `Salidas`.

- [✅] Cortar la herencia y dar a cada trámite su guion
  `TramiteConSolicitud` deja de heredar de `Guion` y lo **tiene**: apartado 6.3 y filas de 9.1 sobre `packageName` y sobre los subtipos de `Guion`, en `tareas/arquitectura.md`.
  - `abstract class TramiteConSolicitud<T : ExpedienteResoluble>(modelo, states, enPapel, enRepresentacion)` con `internal val guion: Guion<T> = Guion(javaClass.packageName, modelo, states, enPapel, enRepresentacion)`, lo primero de la clase.
  - `internal class Guion<T : ExpedienteResoluble>(val paquete: String, val modelo: Class<T>, val states: TipoExpedienteStates, val enPapel: Boolean, val enRepresentacion: Boolean)`: ni abstracta ni abierta. `paquete` es ya un parámetro.
  - `alta`, `atiende`, `reglas` y `recibeLaFirma` llaman a `EjecucionDelTramite(guion)`.
  - Dentro del bloque de la fase de entrada se escribe `this@TramiteConSolicitud.guion`: `guion` a secas sería el del bloque de dentro y no compila.
  - `M/Tramites.kt:13-15`: busca los subtipos de `TramiteConSolicitud`, convierte cada `objectInstance` a `TramiteConSolicitud<*>` y se queda con su `guion`. Si buscara los de `Guion` encontraría cero trámites.
  - `Guion.de(expediente)` (`M/Guion.kt:327`) pasa a `M/LoQuePuedeController.kt` como función suelta, `internal fun <T : ExpedienteResoluble> guionDe(expediente: T): Guion<T>`, que convierte a `TramiteConSolicitud<T>` y devuelve su `guion`. La conversión de hoy compilaría y fallaría al abrir una pantalla.
  - En los tests, donde se pasaba un trámite como si fuera un `Guion`, se pasa su `.guion`: `T/GuionDeMuchos.kt`, `T/ConRenuncia.kt`, `T/CentroDePrueba.kt`, `T/CaminosTest.kt`, `T/RepasoTest.kt`, `T/PanelesTest.kt`, `T/ReglasTest.kt`, `T/GuionesCorrectosTest.kt`, `T/RecorridoTest.kt`, `T/PantallasTest.kt`, `T/GeneradorTest.kt`, `T/ServidorTest.kt`, `T/PantallaDePruebaTest.kt`, `T/ServidorConOtrosGuionesTest.kt` y `T/prueba/Fases.kt`. `PantallasTest:39` compara con `guionDe(…)`. `EjecucionDelTramite(enCurso.guion).empieza(contexto)` en `Fases.kt`. `CentroDePrueba` da `guion.guion` a `LoQuePuede` (434, 440 y 445). En `GuionesCorrectosTest:33`, lo que se guarda en `UnEstado.guion` (`T/prueba/Correctos.kt:451`, que sigue siendo un `Guion<*>?`) es `guion.guion`.
  Hecho con la comprobación de siempre; `TramitesTest`, que cuenta los `Tramite.kt`, y `PantallasTest`, que busca el guion de un expediente, son los que ven si falta algo. Además, `git grep --untracked -n 'javaClass.packageName' -- src/main/java/com/educaflow/tramites/marco` encuentra tres: el de `TramiteConSolicitud`, el de `guionDe` y el de `avisoDeFirmaDe`, en `EmisionDeDocumentos.kt`. Los dos últimos son el paquete de `States`, no el del trámite, y **MUST NOT** cambiarse por `guion.paquete`: los trámites sueltos de los tests están en otro paquete que sus estados, y no se encontraría la clase que recibe la firma.

- [✅] Poner al día el skill con lo que ha cambiado en esta fase
  En `.claude/skills/developer-create-expediente/`, buscar cada sitio que nombre una clase que ha cambiado aquí: `Estado<…>` como tipo (ahora `BloqueDeEstado<…>`), `Documento<…>.() ->` (ahora `BloqueDeDocumento<…>.() ->`), o que diga que un trámite **es** o **hereda de** un guion.
  La lista de lo que hay en el paquete (`guion.md:79`) tiene que nombrar `TramiteConSolicitud` y, si nombra `Estado`, `BloqueDeEstado`. Las palabras del lenguaje no se tocan todavía.
  Antes de editarlo, leer el skill `k-skill`.
  Hecho cuando el ejemplo de `guion.md` se corresponde palabra por palabra con lo que compila en `src/main/java/com/educaflow/tramites/alumnos/certificado_academico/v1/Tramite.kt`, y `python3 .claude/skills/skill-reviewer/scripts/checks.py .claude/skills/developer-create-expediente` no da ningún fallo que no diera antes.

- [✅] Comprobar que la fase 3 funciona
  La comprobación de fase de `tareas.md`, con el número 3.
  Además, la aplicación arrancada, porque es la fase que cambia cómo se encuentra un trámite: `just start`, `npx playwright test src/test/e2e/smoke-test-desarrollador src/test/e2e/tramites --reporter=list` y `just stop`. Tiene que dar lo mismo que dice `.run/marco-referencia/e2e.txt` de esos tests.
  Los ficheros cambiados son los de `M/`, los cinco `Tramite.kt`, tests de `T/` y el skill `developer-create-expediente`.
