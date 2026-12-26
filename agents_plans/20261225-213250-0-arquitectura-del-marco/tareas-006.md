---
description: Los métodos y los datos del Marco pasan a decir lo que devuelven, según la segunda tabla del apartado 5.3 de la arquitectura.
---

# Fase 6 · Los nombres por dentro

Al acabar, quien ve un método en la lista del editor sabe si contesta campos, botones, estados o un documento.
Son los nombres de la **segunda tabla del apartado 5.3** de `tareas/arquitectura.md`, repartidos en cuatro tareas; el motivo de cada uno está allí.
`M/` es `src/main/java/com/educaflow/tramites/marco/`; `T/`, `src/test/java/com/educaflow/tramites/marco/`. Las reglas para todas las tareas y «la comprobación de siempre» están en [`tareas.md`](tareas.md).

**En las cuatro:**
- Solo nombres, con `ide_refactor_rename`, compilando a menudo. Los comentarios que citan el nombre viejo, también.
- Un test que lleva en su nombre el de un método que cambia, cambia con él; lo que comprueba, no.
- **MUST NOT** renombrarse `alta`, `atiende`, `reglas` ni `recibeLaFirma`, que están en lo generado, ni `NoHaceMasDe`, `DentroDeAlMenos` y sus campos, que `RecorridoEnFrases` lee por reflexión.
- **MUST NOT** renombrarse `PhaseEventManagerImpl` ni `ReferenciaEstadoExpediente`: se guardan en la base de datos.
- Los nombres de los datos que guardan una palabra del lenguaje (`Boton.quien`, `Firma.hueco`, `Guion.enPapel`…) son de la fase 7.
- Lo privado que se lee al lado de su uso puede quedarse con `loQue…`.

- [✅] Renombrar por dentro la ejecución

  | Hoy | Nuevo |
  |---|---|
  | `EjecucionDelBoton.haz(boton)` | `ejecuta(boton)` |
  | `EjecucionDelBoton.elige`, `olvidaA` | `cambiaLaPersonaElegida`, `quitaAlAnterior` |
  | `EjecucionDelBoton.quitaLosEncargos` | `quitaLosAccesos`. `borra()`, que solo la llama, desaparece: la rama `Borra` de `acabaEn` llama a `quitaLosAccesos()`, que deja de ser privada porque también la llama `T/ServidorTest.kt:555`, donde hoy dice `.borra()` |
  | `EjecucionDelBoton.vuelveAlOrigen` | `vuelveAtras` |
  | `EmisionDeDocumentos.reparte` | `pasaALaSiguienteFirma` |
  | `avisoDeFirmaDe(espera)`, en `EmisionDeDocumentos` | `claseQueRecibeLaFirma(estado)` |
  | `HistorialDelExpediente.origenDe` | `aDondeVuelve`. `dondeSeEmitio` conserva su nombre, y siguen siendo dos |
  | `RespuestaDeLaBandeja.llega()` y `dispara(evento, datos)` | las dos, `disparaElEvento`: la primera, sin parámetros, se llama desde fuera y mira si han firmado o se han negado; la segunda sigue siendo privada |
  | `FirmasRegistroYAvisos.firmante` | `quienTieneQueFirmar` |
  | `Boton.prepara(expediente)` | `haceSusCalculos(expediente)` |

  En `T/MundoDePrueba.kt` hay que cambiar a mano `"firmante"`, que es un texto: desde la fase 1 falla si no se hace.
  El `when` de `EjecucionDelBoton.acabaEn` queda como el del apartado 7.1 de `tareas/arquitectura.md`, salvo los nombres de los destinos, que son de la tarea siguiente.
  Hecho con la comprobación de siempre.

- [✅] Renombrar por dentro los destinos y las condiciones

  | Hoy | Nuevo |
  |---|---|
  | `Destino.AlOrigen` | `VuelveAtras` |
  | `Destino.Firmado` | `FirmaRecibida` |
  | `Destino.NoPuedeSer` | `AquiNoSeLlega` |
  | `Destino.Devuelve` | `DevuelveA` |
  | `Destino.hojas()` | `destinosPosibles()` |
  | `condicion === siempre`, `!== siempre` | `condicion.esSiempre`, propiedad `internal` nueva de `Condicion` que lo pregunta por identidad, y su negación |
  | `condicion === nunca` | `condicion.esNunca`, igual |
  | `Condicion.sobre` | `deQueHabla` |
  | `Condicion.admite` | `valoresQueLaCumplen` |
  | `Condicion.todos` | `valoresPosibles` |
  | `Condicion.partes` | `condicionesUnidas` |

  `yaSeRegistro` y `sePresentoEnPapel` se siguen comparando con `===` en `RecorridoEnFrases`: no son `siempre` ni `nunca`.
  Las palabras `noPuedeSer()` y `devuelve(…)` del lenguaje no cambian todavía.
  Hecho con la comprobación de siempre.

- [✅] Renombrar por dentro el guion

  | Hoy | Nuevo |
  |---|---|
  | `Guion.emisores(documento)` | `estadosQueLoEmiten(documento)` |
  | `EstadoDelGuion.losQueEmiten(documento)` | `botonesQueLoEmiten(documento)`. `quienesLoEmiten` no cambia |
  | `EstadoDelGuion.deAlguien()` | `botonesQuePulsaAlguien()` |
  | `EstadoDelGuion.boton(evento)`, la que busca | `botonDelEvento(evento)` |
  | `Boton.loQueFirmaEnPantalla` | `documentoQueFirmaEnPantalla` |
  | `Boton.puede` | `campoDePantalla` |
  | `Boton.enPapel: Pair<String, String>?` | dos propiedades, `tituloEnPapel: String?` y `confirmaEnPapel: String?`. Las dos se escriben a la vez, en la fase de entrada |
  | `boton.quien == null`, `!= null` | `boton.loDisparaElSistema`, propiedad nueva, y su negación |
  | `Documento.lasQueTocan(expediente)` | `firmasQueHacenFalta(expediente)` |
  | `Documento.loQueImprime` | `camposQueImprime` |
  | `Guion.loQueEscribe(persona)` | `camposQueSoloRellena(persona)` |
  | `Guion.olvidaLoDevueltoA(quien, expediente)` | `borraElMotivoDeLaDevolucion(quien, expediente)` |
  | `Devolucion.loQueSeOlvida` | `camposQueSeVacian` |
  | `CampoPedido.esObligatorio()` | `esObligatorioSiSePide()` |
  | `CampoPedido.hayQueRellenarloSiempre()` | `esObligatorioSinCondiciones()` |
  | `CampoPedido.seHace` | `sePideSi`. `CalculoDelBoton.seHace` no cambia: un cálculo sí se hace |
  | `Guion.preguntas`, `Boton.preguntas` | `camposPedidos`. También las variables y parámetros que se llaman `pregunta` o `preguntas` |
  | `Guion.esperas` | `estadosDeEspera` |
  | `Guion.esEnPapel(expediente)` | `vaEnPapel(expediente)` |
  | `Guion.usa(destino)` | `marcaUsado(destino)` |
  | `Guion.sueltos` | `destinosSinUsar` |
  | `Guion.malPuestos` | `erroresAlEscribirlo` |

  **`loDisparaElSistema` no sirve en dos sitios**, y ahí se sigue comparando con `null`: `MapaDelTramite.salidasDeLaOficina` y `ComprobacionDeCamposVacios.sigue`. Usan el valor justo detrás y con la propiedad el compilador no sabe que no es nulo. **MUST NOT** arreglarse con `!!`.
  En `ComprobacionDeAvisos` hay una función privada que ya se llama `camposQueImprime()` y contesta los nombres de los campos: si choca con la propiedad, se queda la propiedad y la función pasa a `nombresQueImprime()`.
  Las líneas del apartado 5.3 sobre `primero`, `primeros` y `sinPresentar` se hicieron ya en la fase 3.
  Hecho con la comprobación de siempre.

- [✅] Renombrar por dentro lo que comprueba y lo que genera

  | Hoy | Nuevo |
  |---|---|
  | `ExpedientesInventados.loQueHace(calculo)` | `efectosDe(calculo)` |
  | `Efecto.SIEMPRE`, `A_VECES` | `LO_RELLENA_SIEMPRE`, `LO_RELLENA_A_VECES` |
  | `ComprobacionDeCamposVacios.vacios`, `sinTocar` | `camposQuePuedenFaltar`, `camposQueFaltan` |
  | `MapaDelTramite.alcanzables`, `quePuedenAcabar` | `estadosAlcanzables`, `estadosQuePuedenAcabar` |
  | `MapaDelTramite.salidasDeLaOficina(estado)` | `botonesConLosQueLaOficinaLoSaca(estado)` |
  | `Salida.desde`, `hasta`, `ultimo`, `completados` | `estadoDePartida`, `estadoDeLlegada`, `ultimoDestino`, `documentosCompletados` |
  | `SalidasDelBoton.pasos(…)`, `MapaDelTramite.pasos`, y las variables y parámetros `paso` de tipo `Salida` | `salidas(…)`, `salidas`, `salida`. La función privada `MapaDelTramite.salidas(estado, …)` pasa a `salidasDe(estado, …)` |
  | `FicherosGenerados.AVISO` | `CABECERA_DE_LO_GENERADO`. **El texto no cambia** |
  | `GeneradorDeTramites.exigeQueEstenBienTodos` | `exigeQueTodoEsteAlDia` |
  | `ComprobacionDePaneles.avisos()`, `EnsayoDelCodigo.sinEnsayar()` | `advertencias()` en las dos; salen por `ComprobacionAlCompilar.advertencias()`, que no cambia |

  Y las funciones privadas que devuelven mensajes de error dejan de llamarse como lo que miran:
  - en `ComprobacionDeEstados`: `destinos()`, `estados()`, `eventos(estado)`, `turnos()`, `atascos()` y `persona(persona)` pasan a `fallosDeLosDestinos()`, `fallosDeLosEstados()`, `fallosDeLosEventos(estado)`, `fallosDeLosTurnos()`, `fallosDeLosAtascos()` y `fallosDeLaPersona(persona)`;
  - en `ComprobacionDeDocumentos`: `documentos()`, `documento(documento)`, `mismoCampo()`, `firmas(…)`, `circuito(…)`, `emisor(…)`, `emisorDeSuClase(…)`, `firmantesPosibles(…)`, `firmantesDeEncadenado(…)`, `plantilla(…)` y `huecos(…)`, igual: `fallosDe…` y lo que miran (`fallosDeLasFirmas`, `fallosDelCircuito`, `fallosDeQuienLoEmite`…);
  - en `ComprobacionDeCamposPedidos`: `campos()`, `campo(…)` y `devoluciones(…)`, igual;
  - en `ComprobacionDeFichaYCodigo`: `representacion()`, `acl()` y `codigo()`, igual;
  - una que ya dice que es un fallo (`falloDelFinal`, `sinTipo`, `noExisten`) se queda.

  Los tres resultados se llaman siempre igual: `fallos` paran, `dudas` salen con `OJO` en `recorrido.txt` y `advertencias` se escriben en la consola al generar.
  Hecho con la comprobación de siempre.

- [✅] Hacer que el compilador avise si a EnsayoDelCodigo le falta un destino
  En `M/comprobacion/alcompilar/internal/EnsayoDelCodigo.kt`, la función `sigue` tiene un `when (destino)` con `else -> Unit` (era `Ensayo.kt:109-117`). Quitar el `else` y nombrar juntos los destinos que no hacen nada, con `-> Unit`: apartado 7.6 de `tareas/arquitectura.md`, «Añadir una manera de acabar».
  El `when` tiene que ser exhaustivo **como sentencia**: Kotlin 2.2 lo exige sobre una clase sellada. Comprobarlo quitando un momento una rama y viendo que no compila.
  Los `else` de `RecorridoEnFrases` y de `ComprobacionDeEstados` se quedan.
  Hecho con la comprobación de siempre.

- [✅] Comprobar que la fase 6 funciona
  La comprobación de fase de `tareas.md`, con el número 6.
  Además, repasar fila a fila la segunda tabla del apartado 5.3 de `tareas/arquitectura.md`: cada nombre de «Nuevo» existe en `M/` (salvo `Destino.cumple`, que ya no existe, y los de la fase 7) y ninguno de los de «Hoy» queda **como nombre de lo que dice su fila**, tampoco en comentarios: `git grep --untracked -nw <nombre> -- 'src/main/java/com/educaflow/tramites/marco/*.kt' 'src/test/java/com/educaflow/tramites/marco/*.kt'`.
  Muchos son palabras corrientes o nombran además otra cosa que no cambia (`elige` y `prepara` son del lenguaje, `todos` está en `GeneradorDeTramites`, `haz` en `CentroDePrueba`…): se mira cada sitio que salga, y esos se quedan.
  Los ficheros cambiados son los de `M/` y tests de `T/`; ningún `Tramite.kt` ni nada del skill.
