---
description: Los destinos y las firmas dejan de ejecutarse a sí mismos, Actuacion se parte en dos, y salen de Guion el historial, los permisos y la ejecución.
---

# Fase 2 · Lo que recuerda deja de ejecutar

Al acabar, ningún destino ni firma llama a quien lo ejecuta, y pulsar un botón se sigue en un solo sentido: `EjecucionDelTramite`, `EjecucionDelBoton`, `EmisionDeDocumentos`, `Oficina`.
Todo sigue en el paquete `com.educaflow.tramites.marco`: las carpetas llegan en la fase 5.
`M/` es `src/main/java/com/educaflow/tramites/marco/`; `T/`, `src/test/java/com/educaflow/tramites/marco/`. Las reglas para todas las tareas y «la comprobación de siempre» están en [`tareas.md`](tareas.md).

**Lo que no se puede cambiar de orden en toda la fase** (apartado 7.1 de `tareas/arquitectura.md`):
- guardar el borrador, ponerlo a firmar, cambiar de estado;
- guardar el documento completo, registrarlo, seguir con su `alCompletarse`;
- mirar que exista quien tiene que firmar en la bandeja **antes** de dibujar nada;
- de dónde sale la fecha de la firma: del escaneado o del propio PDF.

- [✅] Hacer los destinos con un when en Actuacion en vez de con diez cumple
  Hoy cada clase de `Destino` (`M/Destino.kt:18-83`) tiene su `cumple(actuacion)`, que llama a `Actuacion`.
  - En `M/Actuacion.kt`, función privada nueva `acabaEn(destino: Destino<T>): Unit = when (destino) { … }`, con una rama por cada una de las diez clases y **sin `else`**. Cada rama hace lo que hoy hace su `cumple`. El modelo está en el apartado 7.1 de `tareas/arquitectura.md`, pero aquí las clases conservan los nombres de hoy (`AlOrigen`, `Firmado`, `NoPuedeSer`, `Devuelve`) y `Emite` y `Firmado` siguen llamando a `emite(…)` y `recogeLaFirma(…)`, que todavía no devuelven nada.
  - `Segun` y `Si` se llaman a sí mismos con la rama que toca, y conservan los dos mensajes de `noSePuedeSeguir`: «falta por decidir %s» y «se ha llegado a algo que no estaba previsto».
  - `haz` y `completa` llaman a `acabaEn` donde hoy llaman a `cumple`.
  - Se borran `Destino.cumple` y sus diez versiones. `Destino.kt` deja de nombrar `Actuacion`.
  Hecho con la comprobación de siempre y cuando `cumple(` ya no sale en `Destino.kt` ni en `Actuacion.kt`. Ojo: `cumple` también es una palabra del lenguaje (`Comprobable.cumple`, en `Pide.kt`), y esa no se toca.

- [✅] Atender las firmas con un when en Actuacion en vez de con tres recibe
  Hoy cada clase de `Firma` (`M/Documento.kt:31-57`) tiene su `recibe(papel, documento, quedan, actuacion)`.
  - `Actuacion.reparte` (`M/Actuacion.kt:129`): donde llama a `quedan.first().recibe(…)`, un `when` sobre la firma, sin `else`: `EnBandeja` llama a `esperaLaBandeja`; `DeQuienLoEmite`, a `esperaEnPantalla`; `ConCertificado`, a `reparte` con el papel ya firmado y las que quedan.
  - Se borran los tres `recibe` y el abstracto.
  Hecho con la comprobación de siempre y cuando `Documento.kt` no nombra `Actuacion`.

- [✅] Partir Actuacion en EjecucionDelBoton y EmisionDeDocumentos
  Es la fila de `Actuacion.kt` del apartado 4.1 y los puntos 6 a 8 del 7.1 de `tareas/arquitectura.md`. Se corta por sus dos rótulos, «De estado» y «De documentos».
  - **`M/EjecucionDelBoton.kt`**, `internal class`: `haz`, `elige`, `olvidaA`, `acabaEn` y todo lo del rótulo «De estado». Es la única que cambia el expediente de estado. Recibe también `Guion.loHaEmitidoSinFirmar` (`M/Guion.kt:237`), que solo usa ella.
  - **`M/EmisionDeDocumentos.kt`**, `internal class`: lo del rótulo «De documentos», la clase `Papel` (de `M/Documento.kt`), `Documento.dibuja` con sus tres ayudas (`elFichero`, `conLoDeDetras`, `pdfDe`), `Documento.descarta` y `Guion.avisoDeFirmaDe` (`M/Guion.kt:322`). `Documento.ficheroQueNecesita` se queda en `Documento`.
    - `Documento.campo`, que hoy es privado, pasa a `internal`: lo necesita `dibuja`.
    - `descarta` es una función suelta, `internal fun <T : ExpedienteResoluble> Documento<T>.descarta(expediente: T)`, y no un método privado de la clase: también la usa `EjecucionDelBoton` (hoy `Actuacion:43` y `:63`).
  - `Documento.losAnexosDe` va a `M/Oficina.kt`, privada, que es quien la usa.
  - `EmisionDeDocumentos` **no conoce a `EjecucionDelBoton`** ni cambia de estado: contesta a dónde tiene que ir el expediente. Por eso dos funciones cambian de nombre y de resultado: `emite` pasa a `emiteYDiceAdondeVa(documento): Destino<T>` y `recogeLaFirma`, a `recogeLaFirmaYDiceAdondeVa(documento, firma): Destino<T>`. `reparte`, `completa`, `esperaLaBandeja` y `esperaEnPantalla` devuelven también un `Destino<T>`: las dos esperas, `Destino.VaA(espera, null)` después de guardar el borrador y, en la bandeja, de ponerlo a firmar; `completa`, su `alCompletarse` después de guardarlo y registrarlo.
  - En `acabaEn`, las ramas de `Emite` y `Firmado` son `acabaEn(emision.emiteYDiceAdondeVa(…))` y `acabaEn(emision.recogeLaFirmaYDiceAdondeVa(…))`.
  - `M/Actuacion.kt` desaparece, y quien la creaba crea `EjecucionDelBoton` con los mismos parámetros: `Guion.atiende` y `T/ServidorTest.kt:555`, que llama a su `borra()`.
  El resto de los métodos conserva su nombre hasta la fase 6.
  Hecho con la comprobación de siempre, cuando `git grep --untracked -nw Actuacion -- 'src/**/*.kt'` no encuentra nada (`M/CLAUDE.md` la nombra hasta la fase 8) y cuando `EmisionDeDocumentos.kt` no contiene `updateState` ni `EjecucionDelBoton`.

- [✅] Sacar de Guion el historial del expediente
  Fila «256-266 y 289-319» del apartado 4.2 y apartado 7.2 de `tareas/arquitectura.md`.
  - **`M/HistorialDelExpediente.kt`**, `internal class HistorialDelExpediente<T : ExpedienteResoluble>(private val guion: Guion<T>)`, con lo que hoy hay en `M/Guion.kt`: `origenDe`, `dondeSeEmitio` (deja de ser privada), `elUltimoDe`, `quienPulso` (deja de ser privada), `historial`, `fechaDePresentacion`, `dondeSePrepara`, `primeraVezQueSalioDe` y `esDe`.
  - `origenDe` y `dondeSeEmitio` son **dos preguntas distintas** y **MUST NOT** juntarse: la primera respeta `siLoRechazanVuelveA`; la segunda dice de dónde salió de verdad.
  - Quien las llamaba en `guion` crea el historial con ese guion: `EjecucionDelBoton`, `M/Pide.kt:80` y `:89`, y `Guion` donde todavía le haga falta.
  - En los tests, `T/ReglasTest.kt:81` pasa a `HistorialDelExpediente(GuionDeMuchos).fechaDePresentacion(solicitud)`.
  Hecho con la comprobación de siempre.

- [✅] Sacar a PermisoParaPulsar quién puede pulsar y si todavía vale
  Es la única guarda del Marco: la usan pulsar un botón y decidir cuáles se enseñan.
  - **`M/PermisoParaPulsar.kt`**, `internal class PermisoParaPulsar<T : ExpedienteResoluble>(private val guion: Guion<T>)`, con dos funciones y sus ayudas privadas:
    - `exige(boton, expediente, original)`: junta `Guion.exigeQuePueda` (`M/Guion.kt:202`), `exigeSerQuienLoEmitio` (`:282`) y `Boton.exigeQueSePueda` con `exigeElMomento` (`M/Estado.kt:98-107`). En el mismo orden: quién es, el momento contra el expediente **original**, y quien lo emitió.
    - `exigeQueSigaValiendo(boton, expediente)`: si el botón firma algo en pantalla, vuelve a comprobar el botón que lo emitió. Junta `Guion:193`, `elQueLoEmitio` (`:208`) y `Boton.exigeQueSigaValiendo` (`M/Estado.kt:110-116`), que vuelve a mirar el momento, esta vez contra el **expediente**, y las reglas.
  - Donde se usaba `Guion.rechaza` se escribe `throw BusinessException(I18n.get("…"))`, con el texto **idéntico**: es la clave de la traducción.
  - La usan `Guion.atiende` y `LoQuePuede` (`M/LoQuePuedeController.kt:38`). Esas funciones desaparecen de `Guion` y de `Boton`.
  Hecho con la comprobación de siempre.

- [✅] Sacar de Guion la ejecución del trámite a EjecucionDelTramite
  Es la puerta de la ejecución: apartados 6.2, 7.1 y 7.4 de `tareas/arquitectura.md`.
  - **`M/EjecucionDelTramite.kt`**, `internal class EjecucionDelTramite<T : ExpedienteResoluble>(private val guion: Guion<T>)`, con `alta`, `empieza`, `atiende`, `reglas`, `recibeLaFirma` y las ayudas privadas `exigeQueSePuedaEmpezarAsi` y `estado(fase, estado)`, tal como están en `M/Guion.kt:166-215`.
  - Los dos `rechaza(…)` de `exigeQueSePuedaEmpezarAsi` pasan a `throw BusinessException(I18n.get("…"))`, con el texto idéntico.
  - Se conserva el `finally` de `atiende` que borra `claveCertificado`, y los `@Throws(BusinessException::class)`.
  - `Guion` se queda con `alta`, `atiende`, `reglas` y `recibeLaFirma`, públicas, de una línea, con sus `@Throws`, que llaman a `EjecucionDelTramite(this)`: las llaman las clases generadas. `empieza` desaparece de `Guion`.
  - `ponLosValoresIniciales` se queda en `Guion`: también la usan `Caminos` y `Ensayo`.
  - En los tests, `T/prueba/Fases.kt:22` y `T/ServidorTest.kt`, donde se llama a `empieza`, pasan a `EjecucionDelTramite(<el trámite>).empieza(contexto)`.
  Hecho con la comprobación de siempre.

- [✅] Comprobar que la fase 2 funciona
  La comprobación de fase de `tareas.md`, con el número 2.
  Además, leer seguidos `EjecucionDelTramite.atiende`, `EjecucionDelBoton` y `EmisionDeDocumentos` y compararlos con `git show bbe7cd57:src/main/java/com/educaflow/tramites/marco/Actuacion.kt` y con las líneas 166-215 de su `Guion.kt`: los cuatro órdenes del principio de esta fase tienen que ser los mismos.
  Los únicos ficheros cambiados son los de `M/` y, de `T/`, `ServidorTest.kt`, `ReglasTest.kt`, `prueba/Fases.kt` y los que haya exigido el compilador, que se dicen en el resultado.
