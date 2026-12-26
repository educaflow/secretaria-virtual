---
description: Cada clase del Marco con su nombre definitivo y en su carpeta, la pantalla y los tests con los nombres nuevos, y tres reglas de arquitectura que hacen cumplir las carpetas.
---

# Fase 5 · Las carpetas

Al acabar, el Marco tiene el árbol del apartado 2 de `tareas/arquitectura.md` y el build falla si alguien se salta las dependencias del apartado 3.
Primero se renombra, sin mover nada; después se mueve, sin cambiar nada más.
`M/` es `src/main/java/com/educaflow/tramites/marco/`; `T/`, `src/test/java/com/educaflow/tramites/marco/`. Las reglas para todas las tareas y «la comprobación de siempre» están en [`tareas.md`](tareas.md).

En esta fase se tocan muchos ficheros a la vez: se usa el IDE (`ide_refactor_rename`, `ide_move_file`), se compila después de cada nombre o de cada grupo pequeño, y al acabar se busca el nombre viejo como texto en comentarios (`[Pide]`), en XML y en mensajes.

- [✅] Poner su nombre definitivo a las clases con las que se escribe y se guarda un trámite
  Solo nombres; ningún fichero cambia de carpeta. El fichero se llama como su clase principal.

  | Hoy | Nuevo | Fichero |
  |---|---|---|
  | `Pide` | `BloqueDeCampos` | `BloqueDeCampos.kt` |
  | `Comprobable` | `CampoConReglas` | el mismo |
  | `DatosDePersona` | `BloqueDePersona` | el mismo |
  | `@Lenguaje` | `@Bloque` | el mismo |
  | `Salidas` | `BloqueDeDestino` | `BloqueDeDestino.kt` |
  | `Accion` | `BloqueDeBoton` | `BloqueDeBoton.kt` |
  | `Estado` | `EstadoDelGuion` | `EstadoDelGuion.kt` |
  | `Textos` | `TextosDelEstado` | el mismo |
  | `Preparativo` | `CalculoDelBoton` | `Boton.kt` |
  | `Pregunta` | `CampoPedido` | `CampoPedido.kt` |
  | `Comprobacion`, la regla de validación | `ReglaPropia` | el mismo |
  | `Clase` | `ClaseDeDocumento` | `Documento.kt` |
  | `EstadosDeFirma` | `EstadosQueEsperanFirma` | `EstadosQueEsperanFirma.kt` |
  | `Impreso` y la función suelta `loQueImprime(modelo, plantilla)` | `CampoImpreso` y `camposQueImprime(…)` | `PlantillaDePdf.kt` |
  | | | `Lineas.kt` pasa a `LineaEnElFichero.kt` |

  Los valores de `ClaseDeDocumento` (`ENTRADA`, `SALIDA`…) y `Firma.DeQuienLoEmite` cambian en la fase 7, con sus palabras. `Documento.loQueImprime`, en la 6.
  Hecho con la comprobación de siempre.

- [✅] Poner su nombre definitivo a las clases que comprueban, ejecutan y generan
  Igual que la anterior: solo nombres, y cada fichero como su clase.

  | Hoy | Nuevo |
  |---|---|
  | `Repaso` | `ComprobacionDeEstados` |
  | `RepasoDeDatos` | `ComprobacionDeDocumentos` |
  | `Recorrido` | `MapaDelTramite` |
  | `Pulsacion`, `Paso`, `HaceFalta` | `SalidasDelBoton`, `Salida`, `CampoNecesario` (los tres en `SalidasDelBoton.kt`) |
  | `Caminos` | `ComprobacionDeCamposVacios` (con `Momento` dentro, sin cambiar) |
  | `PanelesDeLaRaiz` | `PanelesEscritosAMano` |
  | `RepasoDePaneles` | `ComprobacionDePaneles` |
  | `RepasoDeAvisos` | `ComprobacionDeAvisos` |
  | `Fuentes` | `ComprobacionDeFichaYCodigo` |
  | `Ensayo` | `EnsayoDelCodigo` |
  | `Inventados` | `ExpedientesInventados` |
  | `Papel` | `PdfEnCurso` (en `EmisionDeDocumentos.kt`) |
  | `AvisoDeFirma` | `RespuestaDeLaBandeja` |
  | `Oficina` | `FirmasRegistroYAvisos` |
  | `LoQuePuede`, con su `enPantalla()` | `BotonesDisponibles`, con `camposDePantalla()` |
  | `Pantallas` | `PantallasDeFase` |
  | `Campos` | `CampoEnPantalla` |
  | `EnFrases` | `RecorridoEnFrases` |

  `ComprobacionDeCamposVacios` se renombra **sin tocar el algoritmo**.
  Hecho con la comprobación de siempre.

- [✅] Renombrar el controlador de las pantallas y el XML que lo llama
  - `LoQuePuedeController` pasa a `BotonesDisponiblesController` y su método `loQuePuede`, a `botonesDisponibles`. `guionDe` sigue en su fichero.
  - En `src/main/java/com/educaflow/tramites/shared/system-template-views.xml:85`, `class="com.educaflow.tramites.marco.BotonesDisponiblesController" method="botonesDisponibles"`. El nombre de la acción, `tramites-loQuePuede-action`, **no cambia**: lo nombran las 22 pantallas generadas.
  Hecho con la comprobación de siempre —`AccionDeLasPantallasTest` ve si no coinciden— y, con `just build` y `just start`, abriendo con Playwright un expediente de la anulación de matrícula (vale lanzar `npx playwright test src/test/e2e/tramites/alumnos --reporter=list`): salen los botones. Después, `just stop`.

- [✅] Renombrar los tests que llevan el nombre de una clase
  Se quedan en su carpeta y en su paquete; de dentro solo cambia el nombre de la clase y los comentarios que la citan.

  | Hoy | Nuevo |
  |---|---|
  | `RepasoTest` | `ComprobacionDelGuionTest` |
  | `CaminosTest` | `ComprobacionDeCamposVaciosTest` |
  | `GeneradorTest` | `FicherosGeneradosTest` |
  | `PanelesTest` | `ComprobacionDePanelesTest` |
  | `PantallasTest` | `PantallasDeFaseTest` |
  | `RecorridoTest` | `MapaDelTramiteTest` |

  Conservan su nombre `TramitesTest`, `ReglasTest`, `ServidorTest`, `ServidorConOtrosGuionesTest`, `PantallaDePruebaTest`, `GuionesCorrectosTest`, `AccionDeLasPantallasTest` y `LineaEnElFicheroTest`.
  Hecho con la comprobación de siempre, y cuando el número de tests del Marco no ha bajado: lo dice `referencia.sh tests` justo después de un `just build`. Sin él podría contar también los informes de las clases con el nombre viejo.

- [✅] Mover vocabulario y guion a sus carpetas
  Los paquetes nuevos son `com.educaflow.tramites.marco.vocabulario` y `com.educaflow.tramites.marco.guion`. Un fichero cada vez, con `ide_move_file`, compilando a menudo. Las funciones sueltas se importan una a una.
  - A `M/vocabulario/`: `Quien.kt`, `Condicion.kt`, `Aviso.kt`, `Reglas.kt`, `LecturaDeGetters.kt`.
  - A `M/guion/`: `Guion.kt`, `EstadoDelGuion.kt`, `Boton.kt`, `CampoPedido.kt`, `Destino.kt`, `Documento.kt`, `Firma.kt`, `EstadosQueEsperanFirma.kt`, `PlantillaDePdf.kt`, `LineaEnElFichero.kt`.
  Cambian los `import` de los cinco `Tramite.kt`, de los tests y de `src/main/java/com/educaflow/tramites/alumnos/anulacion_matricula_ciclo_formativo/v1/AnulacionMatriculaCicloFormativoV1Util.java`, que usa `ReglasDePersonas`.
  Una propiedad o función `private` a nivel de fichero no se ve desde otro: si falta alguna es que en la fase 4 se quedó en el fichero equivocado; se muda a donde se usa.
  Hecho con la comprobación de siempre, cuando `vocabulario` no importa nada de `com.educaflow.tramites.marco` fuera de sí mismo y `guion` solo importa de `vocabulario`.

- [✅] Mover comprobacion y ejecucion a sus carpetas
  - A `M/comprobacion/`: `ComprobacionDelGuion.kt`, `MapaDelTramite.kt`, `SalidasDelBoton.kt`, `ValoresPosibles.kt`.
  - A `M/comprobacion/internal/`: `ComprobacionDeEstados.kt`, `ComprobacionDeDocumentos.kt`, `ComprobacionDeCamposPedidos.kt`.
  - A `M/comprobacion/alcompilar/`: `ComprobacionAlCompilar.kt`, `PanelesEscritosAMano.kt`.
  - A `M/comprobacion/alcompilar/internal/`: `ComprobacionDeCamposVacios.kt`, `ComprobacionDePaneles.kt`, `ComprobacionDeAvisos.kt`, `ComprobacionDeFichaYCodigo.kt`, `EnsayoDelCodigo.kt`, `ExpedientesInventados.kt`.
  - A `M/ejecucion/`: `EjecucionDelTramite.kt`, `BotonesDisponibles.kt`, `HistorialDelExpediente.kt`.
  - A `M/ejecucion/internal/`: `PermisoParaPulsar.kt`, `EjecucionDelBoton.kt`, `EmisionDeDocumentos.kt`, `RespuestaDeLaBandeja.kt`, `FirmasRegistroYAvisos.kt`.
  El paquete es el de la carpeta. `internal` vale como nombre de paquete en Kotlin, sin comillas: `T/prueba/Fases.kt` ya importa así una clase del motor.
  Hecho con la comprobación de siempre, y cuando los `import` de cada carpeta cumplen la tabla del apartado 3 de `tareas/arquitectura.md`. En particular, `ejecucion` solo importa de `comprobacion` a `ComprobacionDelGuion`.

- [✅] Mover bloques y generacion a sus carpetas y dejar tres ficheros en la raíz
  - A `M/bloques/`: `BloqueDeEstado.kt`, `BloqueDeBoton.kt`, `BloqueDeDestino.kt`, `BloqueDeCampos.kt`, `BloqueDeDocumento.kt`.
  - A `M/generacion/`: `FicherosGenerados.kt`.
  - A `M/generacion/internal/`: `ClasesDeFase.kt`, `PantallasDeFase.kt`, `CampoEnPantalla.kt`, `DiagramaDeEstados.kt`, `RecorridoEnFrases.kt`.
  En `M/` quedan `TramiteConSolicitud.kt`, `BotonesDisponiblesController.kt`, `GeneradorDeTramites.kt`, `tramites.gradle` y `CLAUDE.md`.
  `convalidacion_modulos/v1/Tramite.kt` importa `BloqueDeEstado` de `bloques`.
  Hecho con la comprobación de siempre, cuando `find M -name '*.kt'` da los 52 ficheros del apartado 2 de `tareas/arquitectura.md`, cada uno donde dice, y cuando dentro de `M/` solo la raíz importa de `com.educaflow.tramites.marco.bloques` y nada importa una clase de la raíz salvo los trámites, sus clases generadas y los tests.

- [✅] Añadir las reglas C30, C31 y C32 al catálogo de arquitectura
  En `agent_docs/architecture-rules.md`, con el mismo formato que las demás (Contexto, Decisión, Verificación con sujeto, condición, exenciones y mensaje, y Cumplimiento), en la categoría de C24 a C27. La última regla de hoy es la C29. El contenido está en el apartado 2 de `tareas/arquitectura.md` («Qué es público y qué lo hace cumplir») y, para la C30, en la tabla del 3.
  - **C30 — Las carpetas del Marco solo se usan en un sentido.** Una condición por cada fila de la tabla del apartado 3; a una carpeta `internal` solo se entra desde la que la contiene; y nada de lo que corre en la aplicación llega a `comprobacion.alcompilar` ni a `generacion`.
  - **C31 — Un trámite solo usa del Marco lo que es suyo.** Las clases de `com.educaflow.tramites..`, sin `marco` ni `shared`, solo dependen de la raíz, de `bloques`, de `vocabulario`, y de `guion.Documento` y `guion.Destino`; y no usan nada que en Kotlin sea `internal`, con las **tres** señales del apartado 2 escritas en la condición, y lo que se le escapa, dicho en la propia regla.
  - **C32 — El Marco no conoce ningún trámite, y `tramites/shared` no conoce el Marco.** Hoy lo primero es solo una frase de `agent_docs/architecture.md:79`.
  Las tres declaran, como la C26 y la C27, que **no** se les aplica la exención global de `..tramites..`; y que si no encuentran ninguna clase la regla falla (sin `allowEmptyShould(true)`), como dice la C28.
  Cumplimiento: ✅ CUMPLE las tres.
  En las convenciones de verificación (línea 22), la frase de los paquetes exentos sigue diciendo que quedan fuera «salvo las que digan expresamente que se les aplican». En `agent_docs/architecture.md:79`, añadir que lo comprueba la C32, y citar la C30 y la C31.
  Hecho cuando las tres están escritas y no contradicen ninguna otra.

- [✅] Generar los tests de las tres reglas y verlas fallar una vez
  1. Lanzar el skill `/developer-create-arch-tests`, que genera los tests a partir del catálogo. **MUST NOT** editarse a mano nada de `src/test/java/com/educaflow/architecture`: si un test sale mal, se cambia el texto de la regla y se vuelve a generar.
  2. `./gradlew test --tests 'com.educaflow.architecture.*'` en verde. Si alguna de las tres falla, mirar primero si es una dependencia que se quedó mal al mover: se arregla el código, no la regla. **MUST NOT** quedar ninguna de las tres congelada en `src/test/resources/archunit_store`.
  3. Ver cada una en rojo, con una infracción metida a mano y quitada después:
     - C30: un `import` y un uso de una clase de `generacion` en una de `ejecucion`;
     - C31, tres veces, en un `Tramite.kt`: un miembro `internal` de una clase del Marco (`guion`), una función suelta `internal` (`alReves`) y una clase `internal` (`Destino.VaA(…)`);
     - C32, dos: un uso de un `Tramite` en una clase del Marco, y uno de una clase del Marco en una de `tramites/shared`.
  Antes de meter cada infracción se copia el fichero a una carpeta de `mktemp -d`; al quitarla se compara con `cmp`, que tiene que decir que son iguales. No sirve `git diff`, que no enseña los ficheros movidos.
  Hecho cuando las seis se han visto en rojo, se han quitado y `com.educaflow.architecture.*` está en verde. En el resultado de la tarea, decir una por una qué mensaje dio.

- [✅] Poner al día los import del skill y lo que hay en cada paquete
  En `.claude/skills/developer-create-expediente/guion.md`: los `import` del ejemplo (líneas 13 a 17), que tienen que ser los de `certificado_academico/v1/Tramite.kt`, y la lista de lo que hay en el paquete (línea 79), que pasa a decir de qué paquete sale cada nombre: la raíz, `bloques` o `vocabulario`. Buscar en el resto del skill si algún otro fragmento de código lleva `import com.educaflow.tramites.marco.`.
  La ruta de `tramites.gradle` y la orden de generar no cambian.
  Leer antes el skill `k-skill`.
  Hecho cuando `checks.py` (`python3 .claude/skills/skill-reviewer/scripts/checks.py .claude/skills/developer-create-expediente`) no da ningún fallo nuevo y cada `import` del skill existe en el código.

- [✅] Comprobar que la fase 5 funciona
  La comprobación de fase de `tareas.md`, con el número 5.
  Además, con la aplicación arrancada (`just start`), `npx playwright test src/test/e2e/smoke-test-desarrollador src/test/e2e/tramites --reporter=list`: lo mismo que dice `.run/marco-referencia/e2e.txt` de esos tests. Después, `just stop`.
  Los ficheros cambiados son los de `M/`, los cinco `Tramite.kt`, `AnulacionMatriculaCicloFormativoV1Util.java`, `system-template-views.xml`, los tests de `T/`, los de `src/test/java/com/educaflow/architecture`, los dos documentos de arquitectura y el skill.
