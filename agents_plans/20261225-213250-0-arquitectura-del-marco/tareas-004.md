---
description: Se parten Generador, Tramites, RepasoDeDatos, Paneles y Recorrido, y cada función suelta va al fichero de quien la usa.
---

# Fase 4 · Una responsabilidad por clase

Al acabar, ninguna clase del Marco hace dos trabajos y cada fichero lleva una sola cosa, lista para mudarse a su carpeta en la fase 5.
Todo sigue en el paquete `com.educaflow.tramites.marco`.
`M/` es `src/main/java/com/educaflow/tramites/marco/`; `T/`, `src/test/java/com/educaflow/tramites/marco/`. Las reglas para todas las tareas y «la comprobación de siempre» están en [`tareas.md`](tareas.md).

El reparto sale del apartado 4.1 de `tareas/arquitectura.md`. Los números de línea son del commit `bbe7cd57`.

- [✅] Partir Generador en lo que comprueba, los ficheros que salen y el texto de las clases
  Fila de `Generador.kt` del apartado 4.1 y apartado 7.5 de `tareas/arquitectura.md`.
  - **`M/ComprobacionAlCompilar.kt`**, `internal class ComprobacionAlCompilar<T : ExpedienteResoluble>(guion: Guion<T>, carpeta: Path)`, con:
    - `fallos()`, calculados una sola vez (`by lazy`), con las mismas comprobaciones y **en el mismo orden** que `Generador.fallos()` (línea 30): `Repaso`, `Caminos`, `Fuentes`, `RepasoDePaneles`, `RepasoDeAvisos` y, solo si no hay ninguno, `Ensayo`;
    - `dudas()`: las de `Caminos` y después las de `RepasoDeAvisos`;
    - `advertencias()`: las de `Ensayo.sinEnsayar()` **solo si no hay fallos**, porque pedirlas es ejecutar el trámite, con su «sin ensayar porque consulta la aplicación: » delante; y siempre las de `RepasoDePaneles.avisos()`;
    - `quienTramita()`, que lo pregunta a `Fuentes`.
  - **`M/FicherosGenerados.kt`**, `internal class FicherosGenerados<T : ExpedienteResoluble>(guion, carpeta, comprobacion: ComprobacionAlCompilar<T>)`, con `ficheros()`, `desfasados()`, `escribe()` y las constantes `AVISO` y `ORDEN` (32-61 y 144-145). Crea su propio lector de los paneles.
  - **`M/ClasesDeFase.kt`**, con el texto de las clases (63-141) y las constantes `CONSTRUCTOR`, `RECIBE_LA_FIRMA` y `MOTOR`, privadas.
  - `Generador` se queda con el `log`, el `main` y sus ayudas (146 y 151-180). `escribeSiEstaBien` está hoy justo en 30 de CRAP: al sacarle las advertencias tiene que bajar.
  - Quien usaba `Generador.AVISO` (`M/Pantallas.kt:27`) y los tests que construían un `Generador` usan la clase nueva que tenga lo que buscan.
  Hecho con la comprobación de siempre.

- [✅] Sustituir Tramites y Generador por ComprobacionDelGuion y GeneradorDeTramites
  Filas de `Tramites.kt` y `Generador.kt` del apartado 4.1 de `tareas/arquitectura.md`.
  - **`M/ComprobacionDelGuion.kt`**: `internal object ComprobacionDelGuion` con `fallos(guion)` y `exigeQueEsteBien(guion)`, que recuerda el resultado de cada guion en el `ConcurrentHashMap` que hoy tiene `Tramites` (30); y la función suelta `internal fun exigeQueNoHayaFallos(fallos: List<String>)`, que es `Tramites.exige` (43) con su texto «Hay trámites mal escritos:…». La usan `EjecucionDelTramite.alta` y `ComprobacionAlCompilar`, en vez de `Repaso`.
  - **`M/GeneradorDeTramites.kt`**: `internal object GeneradorDeTramites`, con `todos`, `rotos`, `carpetaDe`, `exigeQueEstenBienTodos` (de `Tramites`) y el `main` con sus ayudas (de `Generador`).
  - Desaparecen `M/Tramites.kt` y `M/Generador.kt`. `enCamello` (`Generador.kt:184`) va a `M/Estado.kt`, con `Boton`.
  - **En esta misma tarea**, `M/tramites.gradle:9`: `mainClass = 'com.educaflow.tramites.marco.GeneradorDeTramites'`. El logger de la línea 17 es del paquete y no se toca. `just build` no usa ese fichero: lo comprueba `referencia.sh comprueba`, que sí lanza la orden.
  - En los tests, los nombres. `T/TramitesTest.kt` no cambia el suyo.
  Hecho con la comprobación de siempre, y ejecutando además `./gradlew -q -I src/main/java/com/educaflow/tramites/marco/tramites.gradle generaTramites -Ptipo=certificado_academico`, que acaba bien, y con `-Ptipo=noexiste`, que falla diciendo «No hay ningún Tramite.kt en un paquete que contenga…».

- [✅] Partir RepasoDeDatos en documentos y campos
  Se corta por el rótulo «Campos» de `M/RepasoDeDatos.kt:152-154`: las dos mitades solo comparten `guion`.
  - `RepasoDeDatos` se queda con los documentos (29-150) y las constantes `EN_BRUTO` y `UN_ANYO`.
  - **`M/ComprobacionDeCamposPedidos.kt`**, `internal class`, con lo que hay desde el rótulo y las constantes `DE_UN_DIA_FIJO` y `DE_DEVOLUCION`.
  - `Repaso.fallos()` (`M/Repaso.kt:11`) deja de llamar a `RepasoDeDatos`: las tres partes las suma `ComprobacionDelGuion.fallos`, en el orden de hoy (`Repaso`, documentos, campos) y con el `distinct()` sobre el total.
  - En los tests, **todas** las llamadas a `Repaso(x).fallos()` pasan a `ComprobacionDelGuion.fallos(x)`: `T/CaminosTest.kt:214`, `T/GuionesCorrectosTest.kt:35`, `T/PantallaDePruebaTest.kt:34` y `T/RepasoTest.kt:74` y `:221`. Los que esperan una lista vacía seguirían en verde sin cambiarlos, pero ya no mirarían ni los documentos ni los campos.
  Hecho con la comprobación de siempre.

- [✅] Separar el diagrama de Recorrido y los valores posibles de Condicion
  Dos cortes que no comparten nada:
  - **`M/DiagramaDeEstados.kt`**, `internal class`, con `diagrama()` y sus ayudas (`M/Recorrido.kt:63-90`). Recibe el guion y el `Recorrido`. La usa `FicherosGenerados`.
  - **`M/ValoresPosibles.kt`**, con `Sabido`, `posibles`, `asegura`, `descarta` y `aseguraAlguna` (`M/Condicion.kt:86-105`). Solo las usan la comprobación y el recorrido en frases.
  Hecho con la comprobación de siempre.

- [✅] Partir Paneles en lo que lee los paneles y lo que los comprueba
  - **`M/RepasoDePaneles.kt`**, con la clase `RepasoDePaneles` (`M/Paneles.kt:74` en adelante). Las dos funciones privadas del fichero que miran un `Element` (`seVeSiempre` y `antepasados`, 70 y 72) quedan en el fichero de quien las usa; si las usan los dos, `internal` en el de los paneles.
  - `M/Paneles.kt` se queda con `PanelesDeLaRaiz` y pasa a llamarse `M/PanelesDeLaRaiz.kt`. Recibe `orientacion` (`M/Campos.kt:61`) como función suelta `internal`: la usan `Campos` y la comprobación.
  - `falloDelEnumerado` (`M/Campos.kt:64`) va a `RepasoDePaneles`, `internal`, porque la llama un test: `T/GeneradorTest.kt:31-37` la pide ahora a `RepasoDePaneles(<el guion>, PanelesDeLaRaiz(<un views.xml que no existe>))`, con las mismas tres comprobaciones. Usa `Mapper.of(guion.modelo)`, y con ella dentro se borra `RepasoDePaneles.campos` (`M/Paneles.kt:77`, `Campos(guion)`), que solo servía para llamarla: si se quedara, la comprobación dependería de la generación y en la fase 5 fallaría la regla C30.
  Hecho con la comprobación de siempre.

- [✅] Reunir la lectura de los getters en un fichero
  **`M/LecturaDeGetters.kt`**, con las funciones sueltas que dicen algo de un `Expediente::getX`: `tipoJava`, `getter`, `esUnaCasilla`, `esUnTextoCorto` y `LETRAS_QUE_CABEN` (`M/Pide.kt:174-182`) y `nombreDelCampo` (`M/Condicion.kt:108`). Se mudan sin cambiarlas.
  Hecho con la comprobación de siempre.

- [✅] Llevar a Oficina los datos con los que se escribe a cada quién
  `Quien.datos` (`M/Quien.kt:24` y `:85`) y `User.copiaSusDatosEn` (`:120`) solo sirven para mandar un correo: filas de `Quien.kt` del apartado 4.1 de `tareas/arquitectura.md`.
  - En `M/Oficina.kt`, función privada que, dado el `Quien` y el expediente, devuelve la `Persona`: si es una `PersonaElegida`, los de quien está elegido, con el mismo `noSePuedeSeguir(expediente, "falta por elegir %s", enFrase)` si falta; si no, `expediente.personaSolicitante`.
  - `noSePuedeSeguir` (`M/Reglas.kt:41`) va al final de `Oficina.kt`, `internal`: la usan las tres clases que se llaman en cadena, y así ninguna llama hacia arriba.
  - `Quien` pierde `datos`.
  Hecho con la comprobación de siempre.

- [✅] Dejar una sola cosa en cada fichero
  Solo se muda código de un fichero a otro dentro de `M/`; no cambia ningún nombre ni ninguna línea de dentro.

  | Fichero | Qué recibe |
  |---|---|
  | `Boton.kt` (nuevo) | De `Estado.kt`, `Boton`, `ExpedienteResoluble.vacia` y `enCamello`; de `Destino.kt`, `Preparativo`; de `EstadosDeFirma.kt`, `FIRMAR`, `RECHAZAR_FIRMA`, `BACK` y `RETOMAR`; de `LoQuePuedeController.kt`, `LE_TOCA` y `ES_DEL_CENTRO` |
  | `Pregunta.kt` (nuevo) | De `Pide.kt`, `Pregunta`; de `Reglas.kt`, `RequeridoAunqueSeaCero` y `Comprobacion` |
  | `Firma.kt` (nuevo) | De `Documento.kt`, `Firma` |
  | `Aviso.kt` (nuevo) | De `Destino.kt`, `Aviso` |
  | `Salidas.kt` y `Accion.kt` (nuevos) | De `Destino.kt`, cada una la clase de su nombre |
  | `LoQuePuede.kt` (nuevo) | De `LoQuePuedeController.kt`, `LoQuePuede` |
  | `Reglas.kt` | De `Pide.kt`, `PDF` y `PDF_O_FOTO` |
  | `Lineas.kt` | De `Ensayo.kt`, `enUnaLinea` y `causas` (153-160), que también usa `GeneradorDeTramites`; `causas` pasa a `internal` si la sigue usando `Ensayo` |

  `Quien.kt`, `Condicion.kt`, `Destino.kt`, `Documento.kt`, `Estado.kt`, `EstadosDeFirma.kt` y `Pide.kt` se quedan con lo que les queda.
  Un `import` de un trámite o de un test a una función suelta no cambia, porque el paquete es el mismo.
  Hecho con la comprobación de siempre.

- [✅] Comprobar que la fase 4 funciona
  La comprobación de fase de `tareas.md`, con el número 4.
  Además, `ls M/*.kt` se corresponde con la segunda columna de las tablas de 4.1 de `tareas/arquitectura.md`, fichero a fichero, contando con que muchos conservan todavía su nombre viejo: tiene que haber 52.
  Los ficheros cambiados son los de `M/` y tests de `T/`; ningún `Tramite.kt`.
