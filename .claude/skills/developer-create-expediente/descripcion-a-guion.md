# Lo que dice la descripción y cómo se escribe

| La descripción dice | Se escribe |
|---|---|
| lo solicita, lo pide | `TramiteConSolicitud` y `faseDeEntrada(…)` |
| solo por la web / también en papel | `admitePapel = false` / `true` |
| solo para sí mismo / por un hijo, por otra persona | `admiteRepresentacion = false` / `true`, y lo mismo en la ficha |
| lo abre el centro sin que nadie lo pida, de oficio | no se escribe así: `limites.md` |
| secretaría comprueba: correcta o a subsanar | `estadoDeVerificacion(…) { … }`, que es de `Quien.UNIDAD_TRAMITADORA` |
| la comprueba otro (jefatura en un trámite de alumnos, el secretario…) | `estadoDeVerificacion(…, turno = Quien.JEFATURA_ESTUDIOS) { … }`, con su `profile` en el XML |
| la misma comprobación con más salidas (inadmitir…) | `en(…)` con un `pideYDecide` y `pideSubsanar(…)` en su rama |
| el centro emite, resuelve, notifica, certifica | `documentoConRegistroDeSalida` |
| el interesado presenta, aporta, alega, desiste por escrito | `documentoConRegistroDeEntrada` |
| informe, propuesta, acta que se queda dentro | `documentoInterno` |
| lo firma el director (cuando le llegue; lo prepara otro) | `firmaEnBandeja(CargoCodigo.DIRECTOR, …)` |
| lo firma el propio profesor al emitirlo; el alumno firma | `firmaQuienPulsaElBoton(…)` |
| lo firma el director al resolver, en el momento | con su propio certificado, `firmaQuienPulsaElBoton(…)`; con el que el centro guarda de él, `firmaConCertificado(CargoCodigo.DIRECTOR, …)` |
| lo firman el secretario y después el director | dos `firma…` seguidas, en ese orden, cada una con su recuadro y su estado |
| si pasa de 600 €, lo firma también… | `soloSi = cuando("pasa de 600 €") { it.importe > … }` en esa firma |
| elige qué profesor informa, y solo él | `persona(…, tipo = TipoUsuarioCodigo.PROFESOR)`, `elige(…)` y `turno =` esa persona |
| lo devuelve para que lo corrija, explicando qué | `devuelveA(ESTADO, motivo = …)` |
| lo resuelve o lo comprueba jefatura de estudios | `turno = Quien.JEFATURA_ESTUDIOS` si es de alumnos; `Quien.UNIDAD_TRAMITADORA` si es de profesores (`ficha-y-estados.md`) |
| se recibe la respuesta de otro organismo | `documentoDeOtroOrganismo(…)` |
| se le avisa (sin documento) | `vaA(ESTADO, avisando = Aviso(asunto, texto))`; explicándole el motivo, `Aviso(asunto, texto, motivo = Expediente::getMotivo)` |
| se avisa a la jefatura, al secretario… | `Aviso(asunto, texto, paraElCargo = CargoCodigo.JEFE_ESTUDIOS)`: su turno no les manda ningún correo. Solo admite cargos: «avisar a secretaría» con `CargoCodigo.SECRETARIO` le llega al secretario y no a los administrativos, que lo ven en sus pendientes. Dilo |
| puede desistir, y lo firma | `puedeDesistir(desistimiento, ESTADO, ESTADO…)` |
| puede desistir con solo pulsarlo | un `boton("DESISTIR", …, loPulsa = Quien.SOLICITANTE) { cierraSinDocumento(…) }` en cada estado; si se admite papel, otro para la oficina (`estados-y-botones.md`) |
| obligatorio salvo que… | `obligatorio = cuandoNo(…)`: se puede rellenar siempre |
| si es X, indique… | `soloSi(cuando(…)) { campo(…) }`: si no es X, **se vacía** |
| optativo | `obligatorio = nunca` |
| al menos una de estas casillas | `.cumple(…)` en la última (`que-se-pide.md`) |
| no puede ser igual (mayor, anterior…) que otro dato | `NotEqualTo(Expediente::getOtro)`, `LessThan(…)`… en el segundo campo |
| cualquier otra comprobación de un campo | `.cumple("mensaje") { … }` (`que-se-pide.md`) |
| en los últimos siete días; con diez días de antelación | `NoHaceMasDe(dias = 7)`; `DentroDeAlMenos(dias = 10)`. Son días naturales. En un paso de la oficina cuentan desde hoy; solo cuentan desde la primera presentación cuando se corrige algo devuelto (`que-se-pide.md`) |
| si no contesta o no corrige, se cierra | un botón de la oficina en ese estado (`estados-y-botones.md`) |
| si el director se niega a firmar, decide jefatura | `siLoRechazanVuelveA(ESTADO)` en el documento (`documentos.md`) |
| tiene diez días para… | nada lo hace solo: `limites.md` |

Lo que la descripción no diga (quién firma, si se registra, qué pasa si se niegan) **no lo inventes en silencio**: elige lo más prudente y dilo en tu respuesta.
