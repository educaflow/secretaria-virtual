# Los documentos del guion

`documentoConRegistroDeEntrada | documentoConRegistroDeSalida | documentoInterno(getter, "el nombre", plantilla) { … }`. El nombre va con artículo: sale en frases. En vez de plantilla, `ficheroSubido = getter` si lo ha subido alguien (no en los internos).
`documentoDeOtroOrganismo(getter, "el nombre") { alCompletarse { … } }` es el que llega ya firmado de otro organismo: el getter es el del fichero que alguien sube, no lleva campos `pdf…`, no se registra y se le dice al interesado que puede verlo. Si hay que registrarlo de entrada, se hace fuera: dilo.

| Dentro | |
|---|---|
| `firmaEnBandeja(cargo o persona, recuadroDeFirma, estadoDeEspera, soloSi)` | espera en ese estado; si se niega, vuelve solo a donde se emitió y el motivo queda en las notas. Con un cargo tiene que haber en el centro **una** persona que lo tenga: con dos jefes de estudios no se sabe a cuál y falla |
| `firmaQuienPulsaElBoton(recuadroDeFirma, estadoDeEspera, evento)` | con su certificado y en la pantalla siguiente **la misma persona** que ha pulsado el botón que lo emite, aunque haya otra con su cargo. Es la primera, y en los que se registran de entrada, la única. El `estadoDeEspera` lleva `events="BACK,<evento>"`, y si firma alguien de fuera de la oficina, `events="BACK,<evento>,RETOMAR"` y `profile=""`: con `RETOMAR` la oficina sigue sin esperarle |
| `firmaConCertificado(cargo, recuadroDeFirma, soloSi)` | en el acto y sin espera, con el certificado del cargo que guarda el centro, pulse quien pulse el botón |
| `soloSi` en una firma | si no se cumple, esa firma no hace falta y se pasa a la siguiente; alguna tiene que quedar |
| `noLoFirmaNadie("por qué")` | si no hay ninguna de las anteriores |
| `alCompletarse { destino }` | **siempre**: a dónde se va cuando está firmado, registrado y avisado. Solo un destino: ahí no hay `pide` ni `prepara` |
| `siLoRechazanVuelveA(ESTADO)` | si un firmante se niega en su bandeja y no tiene que volver a donde se emitió, sino a quien decide qué hacer. Vale también para «Atrás» y `RETOMAR` en la firma en pantalla. Con él, quien aprueba puede emitir en el acto, sin un paso de «enviar a la firma». Es obligatorio en el documento que emite otro al completarse, si alguien lo firma en su bandeja. El estado se escribe con `en(…)`: no puede ser uno que espera una firma |
| `conAnexos(getter…)`, `alFinalDelPdf(getter)` | ficheros aparte que se registran con él / va dentro del mismo PDF y se firma con él (en papel, como un anexo más). Lo que se sube se escribe dos veces, aquí y en `pide` |
| `noSeLeMandaAlInteresado("por qué")` | de salida o de otro organismo, pero no va dirigido al interesado |

Cargos: `DIRECTOR`, `VICEDIRECTOR`, `SECRETARIO`, `VICESECRETARIO`, `JEFE_ESTUDIOS`. Un tutor o un jefe de departamento no son cargos de la aplicación: son una `persona` que alguien elige.

La solicitud se escribe con `faseDeEntrada(plantilla, anexos = listOf(…), alFinalDelPdf = getter, pide = { … }, alPresentarla = { destino })`, que devuelve el documento y pone la fase `ENTRADA` entera: datos, firma o escaneado, registro y borrado. Ahí se vuelve también al pedir subsanar.
En su PDF el recuadro se llama `campoFirma="firmaSolicitante"`; si lo llamas de otra manera, `faseDeEntrada(…, recuadroDeFirma = "firmaPadre")`.
`estadoDeVerificacion(aLaVista = solicitud) { destino }` pone el estado `PENDIENTE_VERIFICACION` con su botón `VERIFICAR` (correcto o subsanar, con su `pideSubsanar` ya puesto). Le toca a la unidad tramitadora; si comprueba otro, `turno = Quien.JEFATURA_ESTUDIOS`. Lo que va entre llaves es lo que pasa si es correcta, y se escribe como un botón (`pide`, `prepara` y un destino).
`VERIFICAR` escribe `fechaVerificacion`, un `LocalDate` (sin hora), cada vez que se pulsa: también al devolverla para subsanar. `textoSubsanacion`, lo que había que corregir, sigue relleno mientras no se vuelva a presentar: vale para el aviso del que la cierra sin corregir.
Los dos ya están en la entidad: no se escriben en `domains.xml`.
Con `ademas = { boton(…) { … } }` se le añaden botones.
