---
description: Las palabras de Tramite.kt que no se entendían cambian de nombre con el dato que las guarda, en los cinco trámites, los tests, los mensajes, la documentación de cada función y el skill.
---

# Fase 7 · El lenguaje de los trámites

Al acabar, los cinco `Tramite.kt` se leen con las palabras de la tabla 5.1 de `tareas/arquitectura.md`, y quien aprende una palabra encuentra el dato con el mismo nombre.
`M/` es `src/main/java/com/educaflow/tramites/marco/`; `T/`, `src/test/java/com/educaflow/tramites/marco/`. Las reglas para todas las tareas y «la comprobación de siempre» están en [`tareas.md`](tareas.md).

**En las cuatro primeras tareas:**
- Con cada palabra cambian a la vez, con el IDE: la función o el parámetro, el dato que la guarda (primera tabla del apartado 5.3), los cinco `Tramite.kt`, los trámites de los tests (`T/prueba/Tramite.kt`, `T/prueba/Correctos.kt`, `T/GuionDeMuchos.kt`, `T/ConRenuncia.kt` y los que haya dentro de cada test) y los comentarios que la citan.
- Después, **a mano**, los mensajes de error que citan la palabra: el IDE no los toca. Se buscan como texto entre comillas en `M/`. Cada tarea trae los suyos con las líneas del commit `bbe7cd57`. En los tests que comprueban ese texto se cambia solo la palabra citada.
  Los nombres de fichero de esas citas son también los de entonces: `Solicitud.kt` es `TramiteConSolicitud.kt` (y sus tres mensajes de estados que faltan están ahora en `Guion.kt`), `Repaso.kt` es `ComprobacionDeEstados.kt`, `RepasoDeDatos.kt` se partió en `ComprobacionDeDocumentos.kt` y `ComprobacionDeCamposPedidos.kt`, `Caminos.kt` es `ComprobacionDeCamposVacios.kt`, `Fuentes.kt` es `ComprobacionDeFichaYCodigo.kt`, `Paneles.kt` es `ComprobacionDePaneles.kt` y `Campos.kt` es `CampoEnPantalla.kt`. Se busca el texto, no la línea.
- Los parámetros de los trámites de los tests que se llaman como una palabra cambian con ella, aunque el IDE no los toque porque son otra declaración. En `T/ComprobacionDelGuionTest.kt` (era `RepasoTest`), los de la clase `Cambios`: `hueco` pasa a `recuadroDeFirma` y `alRechazar`, a `siRechaza`. En `T/ServidorConOtrosGuionesTest.kt`, el de `OtroGuion`: `detras` pasa a `alFinalDelPdf`.
- **MUST NOT** cambiarse un texto que lee quien usa la aplicación, ni ninguno que salga en `recorrido.txt`: `referencia.sh comprueba` lo ve.
- Las palabras que no están en la tabla 5.1 no se tocan, aunque se vea un nombre mejor.

- [✅] Cambiar las palabras del trámite, sus fases y sus estados

  | Palabra de hoy | Nueva | Dónde se guarda |
  |---|---|---|
  | `enPapel =`, `enRepresentacion =` | `admitePapel =`, `admiteRepresentacion =` | `Guion.admitePapel`, `admiteRepresentacion` |
  | `datos(…)` | `panelesDeDatos(…)` | `Guion.paneles` pasa a `panelesDeDatos` |
  | `entrada(…)` | `faseDeEntrada(…)` | |
  | `verificacion(…)` | `estadoDeVerificacion(…)` | |
  | `en(estado) { }`, **el que no lleva turno** | `masBotonesEn(estado) { }` | |
  | `mientras =` | `losDemasLeen =` | `TextosDelEstado.aLosDemas` pasa a `losDemasLeen` |
  | `ayuda =`, `aLaVista =` | no cambian | `TextosDelEstado.aQuienLeToca` pasa a `ayuda`; `aQuienLeTocaEnPapel`, a `ayudaEnPapel`; `documentoALaVista`, a `aLaVista` |
  | `nadieMasPuede =` | `puedeQuedarseAbiertoPorque =` | `EstadoDelGuion.puedeQuedarseAbiertoPorque`; `Guion.nadieMasPuedeCorregirla` pasa a `porqueLaDevueltaPuedeQuedarseAbierta` |

  `en(estado, turno = …)` conserva su nombre.
  `enPapel` y `enRepresentacion` son también parámetros de `centro.alta(…)`, una ayuda de los tests que habla de un expediente: ahí no cambian.
  Mensajes: `Guion.kt` 72, 84 y 152; `Solicitud.kt` 16; `Repaso.kt` 111 y 115; `RepasoDeDatos.kt` 165; `Fuentes.kt` 23; `Paneles.kt` 85, 94 y 127; `Campos.kt` 57.
  - Donde dicen «en(…) sin turno» (`Guion.kt` 72, 84 y 152) pasan a decir «masBotonesEn(…)».
  - `Repaso.kt:111` aconseja `en(…) { boton(…) }` sin decir que es el que no lleva turno: pasa a `masBotonesEn(…) { boton(…) }`, y su `entrada(…, nadieMasPuede = …)`, a `faseDeEntrada(…, puedeQuedarseAbiertoPorque = …)`. Su `quien =` cambia en la tarea de los botones.
  - `Repaso.kt` 39, 51 y 68 hablan del `en(…)` **con** turno, y en la 115 también lo es: ese `en` no cambia.
  Hecho con la comprobación de siempre.

- [✅] Cambiar las palabras de los documentos y las firmas

  | Palabra de hoy | Nueva | Dónde se guarda |
  |---|---|---|
  | `documentoDeEntrada`, `documentoDeSalida`, `documentoRecibido` | `documentoConRegistroDeEntrada`, `documentoConRegistroDeSalida`, `documentoDeOtroOrganismo` | `ClaseDeDocumento.ENTRADA`, `SALIDA` y `RECIBIDO` pasan a `CON_REGISTRO_DE_ENTRADA`, `CON_REGISTRO_DE_SALIDA` y `DE_OTRO_ORGANISMO`. `INTERNO` no cambia |
  | `fichero =` | `ficheroSubido =` | `Documento.ficheroSubido` |
  | `detras =`, `conDetras(…)` | `alFinalDelPdf =`, `alFinalDelPdf(…)` | `Documento.alFinalDelPdf` |
  | `hueco =` | `recuadroDeFirma =` | `Firma.recuadroDeFirma` |
  | `espera =` | `estadoDeEspera =` | `Firma.estadoDeEspera` |
  | `firmaQuienLoEmite(…)` | `firmaQuienPulsaElBoton(…)` | `Firma.DeQuienLoEmite` pasa a `EnPantalla`, y su comentario nombra la palabra que la escribe |
  | `noLoFirmaNadie(porque)` | no cambia | `Documento.sinFirma` pasa a `porqueNoLoFirmaNadie` |
  | `noSeLeManda(…)` | `noSeLeMandaAlInteresado(…)` | `Documento.sinAviso` pasa a `porqueNoSeLeMandaAlInteresado` |
  | `siLoRechazanVuelveA(…)` | no cambia | `Documento.alRechazar` pasa a `siLoRechazanVuelveA` |

  En `BloqueDeDocumento` la función `alFinalDelPdf(fichero)` y en `Documento` la propiedad se llaman igual y están en clases distintas: no chocan.
  Mensajes: `RepasoDeDatos.kt:49` («necesita una plantilla o un fichero») no cambia: ahí es una palabra corriente. Sí cambian `RepasoDeDatos.kt` 43, 50, 51, 67, 69, 78, 201 y los cuatro que dicen «hueco» (107, 108, 109 y 149), que pasan a decir «recuadro». `T/GuionesCorrectosTest.kt:37` filtra por `"hueco" in it` y cambia a la vez; en `RepasoDeDatos`, también los nombres de las funciones privadas que dicen `hueco`.
  Las plantillas de PDF no cambian: su atributo sigue siendo `campoFirma`.
  Hecho con la comprobación de siempre.

- [✅] Cambiar las palabras de los botones

  | Palabra de hoy | Nueva | Dónde se guarda |
  |---|---|---|
  | `quien =`, en `boton(…)` y en el de cambiar a la persona | `loPulsa =` | `Boton.quien` pasa a `loPulsa` |
  | `panel =` | `tituloDelPanel =` | `Boton.panel` pasa a `tituloDelPanel` |
  | `seLePuedeCambiar(…)` | `sePuedeReasignar(…)` | |
  | `prepara { }` | no cambia | `Boton.preparativos` pasa a `calculos`, también en `BloqueDeBoton` |
  | `decide(…)` | `pideYDecide(…)` | |

  En el Marco, `quien` como parámetro de una función que habla de una persona (`turnoDe`, `devolucionesA(quien)`…) no cambia: solo el del botón.
  Mensajes: `Guion.kt` 86 («quien = …»); `Repaso.kt` 111 (también dice `quien =`) y 114; y los que diga la búsqueda de `decide(`.
  Hecho con la comprobación de siempre.

- [✅] Cambiar las palabras de los destinos, las comprobaciones de un campo y los avisos

  | Palabra de hoy | Nueva | Dónde se guarda |
  |---|---|---|
  | `devuelve(estado, porque =)` | `devuelveA(estado, motivo =)` | `Destino.DevuelveA.porque` pasa a `motivo` |
  | `pideSubsanar(porque)` | `pideSubsanar(motivo)` | |
  | `noPuedeSer()` | `aquiNoSeLlega()` | |
  | `.concuerda("…") { valor, expediente -> }` | `.cumple("…") { valor, expediente -> }` | |
  | `Aviso(…, con =, a =)` | `Aviso(…, motivo =, paraElCargo =)` | `Aviso.a` pasa a `paraElCargo` |
  | | | `Devolucion.porque`, el campo, pasa a `motivo`; el **nombre** de ese campo, que hoy se llama `motivo` en `Aviso` y en `Devolucion`, pasa a `campoDelMotivo` |

  En `Aviso` y en `Devolucion`, primero se renombra `motivo` a `campoDelMotivo` y después lo otro a `motivo`: al revés se mezclarían los dos.
  `cumple` queda con dos formas, con el expediente y sin él. El compilador del proyecto las distingue por los parámetros de la lambda; si en algún sitio hubiera una lambda sin parámetros escritos que fuera de las de dos, se le escriben.
  `cierraSinDocumento(…, porque =)` y `noLoFirmaNadie(porque =)` **no cambian**: `porque` es una explicación para quien revisa, y `motivo`, un campo que escribe una persona y lee otra.
  Mensajes: `Repaso.kt` 38; `RepasoDeDatos.kt` 188, 208 y 214; `Caminos.kt` 188, los dos, y con ellos la función privada que los escribe, `noPuedeSer(paso)` (187, y su llamada en la 89), que pasa a `aquiNoSeLlega(…)`; `Reglas.kt` 46; y los de `Fuentes.kt` que citen `concuerda`. `T/GuionesCorrectosTest.kt:79` comprueba `"noPuedeSer()"`.
  Hecho con la comprobación de siempre.

- [✅] Escribir en cada palabra lo que no dice su nombre
  Es la tabla del apartado 5.2 de `tareas/arquitectura.md`: lo que falta por decir de `emite`, `faseDeEntrada`, `estadoDeVerificacion`, `pideSubsanar`, `siLoRechazanVuelveA`, `rechaza`, `puedeQuedarseAbiertoPorque`, `devuelveA`, `vaA`, `segun`, `pideYDecide`, `firmaQuienPulsaElBoton`, `soloSi`, `conAnexos`, `alFinalDelPdf` y `panelesDeDatos`.
  - Va en el KDoc de la propia función, que es donde lo enseña el editor, junto a lo que ya dice, sin repetirlo.
  - `soloSi` se explica en los tres sitios en los que se escribe: `boton`, las firmas y `pide { soloSi(…) { } }`; en cada uno, lo suyo.
  - En `vaA` se corrige lo que hoy no es verdad («que no puede ser un final»).
  - En `TramiteConSolicitud`, la regla de **qué se ejecuta cuándo** del apartado 1 (la frase destacada y la excepción de `segun` y `pideYDecide`).
  - En `Destino`, la lista de los seis sitios que hay que tocar para **añadir una manera de acabar** (apartado 7.6), con cuáles señala el compilador.
  - En `ComprobacionDeCamposVacios`, un ejemplo pequeño de cómo razona: dos estados, un campo que se pide con condición y qué contesta en cada caso. Lo que hoy dice de esto `M/CLAUDE.md`, «Cómo razona `Caminos`», sirve de base.
  Solo comentarios: ni una línea de código.
  Hecho con la comprobación de siempre.

- [✅] Poner al día el skill que enseña a escribir trámites
  `.claude/skills/developer-create-expediente/`, entero y con `agents/`: `SKILL.md`, `guion.md`, `ficha-y-estados.md` (31, `enRepresentacion`), `estados-y-botones.md`, `que-se-pide.md`, `documentos.md`, `personas-y-desistir.md`, `descripcion-a-guion.md`, `comprobaciones.md`, `pantallas.md`, `campos-y-pdf.md` (141, «hueco»), `limites.md`, `mantenimiento.md` y `agents/comparador.md`.
  - Todas las palabras de la tabla 5.1 de `tareas/arquitectura.md`, en los ejemplos, en las tablas y en las frases.
  - El ejemplo de `guion.md` es `certificado_academico/v1/Tramite.kt` tal como ha quedado.
  - Lo que falta por decir de cada palabra (5.2), donde el skill la presenta, si no lo dice ya; con las palabras del skill y sin alargarlo.
  - La regla de qué se ejecuta cuándo (apartado 1), donde el skill explica cómo se escribe un guion.
  - Los nombres de fuera del lenguaje que cite (`TramitesTest` se llama igual).
  Se sigue `k-skill` (`/k-skill`), y se pasa `python3 .claude/skills/skill-reviewer/scripts/checks.py .claude/skills/developer-create-expediente`.
  También, por el mismo motivo: `.claude/skills/k-tramite/SKILL.md:69` (`enRepresentacion`) y `src/main/java/com/educaflow/tramites/shared/CLAUDE.md:10` (`datos("solicitanteinteresada.persona-interesada")`).
  Hecho cuando `checks.py` no da ningún fallo, y cuando un `Tramite.kt` copiado del ejemplo del skill compila: se comprueba comparando el ejemplo, sin contar comentarios, con el del certificado académico.

- [✅] Comprobar que la fase 7 funciona
  La comprobación de fase de `tareas.md`, con el número 7.
  Además:
  - `agents_plans/20261225-213250-0-arquitectura-del-marco/tareas/nombres-viejos.sh`. En esta fase todavía puede señalar `M/CLAUDE.md`, `tramites/shared/CLAUDE.md:50`, `agent_docs/` y los skills `k-*`, que son de la 8; en ficheros `.kt` y en `developer-create-expediente`, nada que sea un nombre del Marco. Si señala ahí otra cosa (una variable o una frase en la que la palabra quiere decir algo distinto), no se cambia y se dice en el resultado de la tarea.
  - Repasar la primera tabla del 5.3 y la 5.1 del anexo fila a fila.
  - Con la aplicación arrancada (`just start`), `npx playwright test src/test/e2e/smoke-test-desarrollador src/test/e2e/tramites --reporter=list`: lo mismo que `.run/marco-referencia/e2e.txt`. Después, `just stop`.
  Los ficheros cambiados son los de `M/`, los cinco `Tramite.kt`, los tests de `T/`, el skill `developer-create-expediente`, `k-tramite/SKILL.md` y `tramites/shared/CLAUDE.md`.
