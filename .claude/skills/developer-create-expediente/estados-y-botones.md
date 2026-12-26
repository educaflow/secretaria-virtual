# Los estados y los botones del guion

`en(ESTADO, turno, ayuda, losDemasLeen, aLaVista) { boton("EVENTO", "Título", confirma, loPulsa, soloSi, tituloDelPanel) { … } }`

- `ayuda` lo lee quien tiene el turno; `losDemasLeen`, los demás; `aLaVista` es el documento que se ve entero (los otros se descargan).
- `confirma` es la pregunta antes de lo que no tiene vuelta atrás. `loPulsa`, si ese botón no es de quien tiene el turno. `soloSi`, si a veces no se puede: si no se cumple, ni se ve ni se admite, y se mira con lo ya guardado, no con lo que se está tecleando. `tituloDelPanel` titula el recuadro de lo que pide, si el título del botón no sirve («Siguiente»).
- **De todo estado tiene que poder sacar el expediente la oficina**, aunque quien tiene el turno no haga nunca nada: un botón suyo (`VENCER_PLAZO`, seguir sin el informe, cerrar) o, si es una persona elegida, `sePuedeReasignar()`, que elige a otra (evento `REASIGNAR`; lo pulsa la unidad tramitadora si no dices otro `loPulsa`). El generador para si falta. «La oficina» es cualquier `Quien` menos `SOLICITANTE`; una persona elegida no cuenta. Si de verdad se acepta, `en(…, puedeQuedarseAbiertoPorque = "por qué")`: no cambia lo que hace el trámite, lo lee quien revisa el recorrido.
- **También de la solicitud que se devuelve y nadie corrige**: el generador pide ese botón en los estados de `ENTRADA`, o que digas en el guion por qué no lo hay, `faseDeEntrada(…, puedeQuedarseAbiertoPorque = "por qué")`. Si la descripción no dice cómo se cierra, pon el botón y dilo en tu respuesta.
- Cada uno ve los botones que puede pulsar y ninguno más, aunque tenga varios cargos.
- **Botones de más en un estado que pone el marco**: `masBotonesEn(ESTADO) { boton(…, loPulsa = …) { … } }`, sin turno. Vale para los de `ENTRADA`, `PENDIENTE_VERIFICACION` y los que esperan una `firmaQuienPulsaElBoton`; en los de `firmaEnBandeja`, no. En los de `ENTRADA` solo salen cuando la solicitud se ha devuelto para corregirla: con ellos se cierra la que nadie corrige y se deja que se retire. En el XML, el evento y `profile=""`:

```kotlin
listOf(States.Entrada.ENTRADA_DATOS, States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO, States.Entrada.PENDIENTE_PRESENTACION).forEach { devuelta ->
    masBotonesEn(devuelta) {
        boton("DAR_POR_DESISTIDA", "Cerrar sin corregir", confirma = "La solicitud se devolvió para corregirla y no se ha corregido: el expediente se cerrará", loPulsa = Quien.UNIDAD_TRAMITADORA) {
            cierraSinDocumento(States.Resolucion.DESISTIDA, "no ha corregido la solicitud", avisando = Aviso("Se ha cerrado su solicitud", "Su solicitud se le devolvió para que la corrigiera y no lo ha hecho, así que se ha cerrado."))
        }
    }
}
```

- **En papel, el solicitante es para la aplicación quien registró la solicitud en la oficina**, y un botón de `Quien.SOLICITANTE` solo le sale a él: ni a sus compañeros ni al interesado, que no tiene acceso. Si el interesado puede renunciar o desistir, el botón de firmarlo es solo para la web, `soloSi = cuandoNo(ExpedienteResoluble::getPresentadoEnPapel)`, y se añade otro con el que la unidad tramitadora registra de entrada el escrito que ha traído firmado. Es otro documento, sin plantilla ni firma, con sus campos `pdfRenunciaPapel` y `pdfRenunciaPapelRegistrado` además del que se adjunta:

```kotlin
val renunciaEnPapel = documentoConRegistroDeEntrada(Expediente::getPdfRenunciaPapel, "la renuncia en papel", ficheroSubido = Expediente::getEscritoRenuncia) {
    noLoFirmaNadie("el interesado ya la ha firmado en el papel")
    alCompletarse { vaA(States.Cierre.RENUNCIADA) }
}

boton("RENUNCIAR_EN_PAPEL", "Ha renunciado por escrito", confirma = "Se registrará la renuncia y el expediente se cerrará", loPulsa = Quien.UNIDAD_TRAMITADORA, soloSi = cuando(ExpedienteResoluble::getPresentadoEnPapel)) {
    pide { adjunto(Expediente::getEscritoRenuncia) }
    emite(renunciaEnPapel)
}
```

  Si basta con decirlo, sin firmar nada, no hace falta documento: el botón de la web lleva `soloSi = cuandoNo(ExpedienteResoluble::getPresentadoEnPapel)`, y el de la oficina, esto:

```kotlin
boton("ANULAR_EN_PAPEL", "Ha pedido anularla en el centro", confirma = "Hágalo solo si el interesado lo ha pedido. El expediente se cerrará", loPulsa = Quien.UNIDAD_TRAMITADORA, soloSi = cuando(ExpedienteResoluble::getPresentadoEnPapel)) {
    cierraSinDocumento(States.Cierre.ANULADA, "lo ha pedido en el centro y no hace falta que firme nada", avisando = Aviso("Se ha anulado su solicitud", "Se ha anulado su solicitud, como pidió en el centro."))
}
```

- **No se escriben**: los estados de firma, los de `ENTRADA`, ni el aviso a quien le llega el turno.
- **Los avisos** (el resguardo, la notificación, el turno, `avisando`) van a quien **presentó** la solicitud. Si la presentó en nombre de otro, a ese otro no le llega nada. A una persona elegida, solo el de su turno.
- **En papel los avisos llegan al interesado, o a su representante si la presentó él, y ninguno de los dos puede abrir el expediente.** No escribas «lea el motivo en la secretaría virtual» ni «conteste en el expediente»: pon en el correo lo que tenga que saber y dile dónde contestar en papel, «o, si lo pidió en papel, en la secretaría del centro».
- **A la oficina (también a la jefatura y a los cargos) no le llega ningún correo cuando le toca**: lo ve en sus pendientes. No escribas en un texto que se la ha avisado. Si tiene que recibirlo, `Aviso(…, paraElCargo = CargoCodigo.JEFE_ESTUDIOS)`, que se manda a todos los que tengan ese cargo en el centro. El número y el nombre del expediente los pone el marco al final; si ninguno tiene correo ni teléfono, queda en las notas.
- `Aviso("asunto", "texto", motivo = Expediente::getMotivo, paraElCargo = cargo)`: detrás del texto, que es fijo, va lo que se haya escrito en ese campo. Hacia fuera solo puede ser un texto que se pida en ese mismo botón, para él, o que ya vea en otro sitio (un documento que se le manda, un panel, un `final`); si no lo ve en ninguno, el generador para. **No distingue de quién es lo que hay escrito**: si ese campo también lo rellena otra persona, o lo imprime un informe interno, genera con un `OJO`, y comprobarlo es cosa tuya.
- **Varios datos en un aviso.** `motivo` admite un solo campo de texto. Declara uno en `domains.xml` (`large="true"` si puede pasar de 255 letras) y compón el texto en el `prepara` del botón: `prepara { it.resumen = "${it.cursoGrupo}, desde el ${it.fechaDesde}" }`. Saldrá en `CAMPOS QUE NO PIDE NINGÚN BOTÓN`: es lo esperado. Si el aviso es para quien presentó la solicitud, tiene que verlo también en otro sitio, como cualquier otro campo.
- **Cada destino lleva un solo `Aviso`**, a quien presentó la solicitud o a un cargo. Para llegar a los dos en el mismo paso, uno tiene que ser de los que manda el marco: con un `documentoConRegistroDeSalida`, el interesado recibe el documento y el `avisando` de su `alCompletarse` va al cargo. Si no hay documento, elige a quién y dilo en tu respuesta.
- `final(ESTADO, "texto", aLaVista = documento, Expediente::getMotivo…)` dice lo que se lee en un final.

Dentro de un botón, en este orden (y también dentro de la rama de un `pideYDecide`):

| | |
|---|---|
| `pide { … }` | lo que se rellena. **Lo que no se pide, el servidor no lo acepta** |
| `prepara { it.campo = … }` | un cálculo propio. Se ejecuta antes de dibujar el PDF, firmar o registrar. Dentro de una rama de `pideYDecide` o de `segun`, solo si se va por ella; `si(…)` no tiene ramas donde ponerlo |
| un destino, **el último y uno solo** | tabla siguiente |

| Destino | |
|---|---|
| `emite(documento)` | lo dibuja y le hace todo su recorrido: firmas, registro, aviso y su `alCompletarse`. Si espera una firma, lo demás sigue cuando llega |
| `vaA(ESTADO, avisando = Aviso("asunto", "texto"))` | pasa a ese estado. A un final solo se puede ir así si antes se ha completado un documento que no sea interno, como en su `alCompletarse` |
| `devuelveA(ESTADO, motivo = getter)` | para que se rehaga: el marco le manda el motivo (si es de la oficina, lo deja en las notas), sin escribir ningún `Aviso`, lo ve y se borra cuando lo atiende. Es un campo solo para eso, distinto de los que se piden en ese estado |
| `pideSubsanar(getter)` | lo mismo, a la solicitud: vuelve a los datos o, en papel, al escaneado. Un `devuelveA(States.Entrada.ENTRADA_DATOS, …)` escrito a mano se lo saltaría. En `estadoDeVerificacion` ya está puesto |
| `cierraSinDocumento(FINAL, "por qué", avisando = Aviso(…))` | la única manera de cerrar sin emitir nada. Sin `avisando`, **no se entera nadie** |
| `pideYDecide(getter) { when (it) { … } }` | pide ese enum y da un destino por valor. Lo que se pida dentro de una rama solo se pide en ella |
| `segun(getter) { when (it) { … } }` | lo mismo con un enum ya pedido; el normal en `alCompletarse` |
| `si(condición, destino, destino)` | sin llaves: `si(cuando(Expediente::getEsBecario), emite(carta), vaA(States.Pago.PENDIENTE_PAGO))` |
| `aquiNoSeLlega()` | la rama de un `segun` a la que no se llega. Si es seguro que se llega, el generador para; si no lo puede saber, `OJO` |

Los `when`, **sin `else`**: así, si falta un valor, no compila.
