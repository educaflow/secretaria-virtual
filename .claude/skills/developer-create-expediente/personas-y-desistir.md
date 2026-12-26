# Personas elegidas, desistir y alta

## Personas elegidas, con un informe que firma quien lo escribe

```kotlin
val tutor = persona(Expediente::getTutor, "el profesor que informa", tipo = TipoUsuarioCodigo.PROFESOR)

val informe = documentoInterno(Expediente::getPdfInforme, "el informe", TipoDocumentoPdf.INFORME.fileName) {
    firmaQuienPulsaElBoton(recuadroDeFirma = "firmaTutor", estadoDeEspera = States.Informe.PENDIENTE_FIRMA_INFORME, evento = "FIRMAR_INFORME")
    alCompletarse { vaA(States.Resolucion.PENDIENTE_RESOLUCION) }
}

en(States.Informe.PENDIENTE_INFORME, turno = tutor, ayuda = "Informe sobre si procede la exención. En el paso siguiente lo firmará", losDemasLeen = "Un profesor está informando sobre la solicitud", aLaVista = solicitud) {
    boton("EMITIR_INFORME", "Siguiente") {
        pide {
            campo(Expediente::getSentidoInforme)
            texto(Expediente::getExplicacionInforme)
        }
        emite(informe)
    }
    sePuedeReasignar()
}

boton("DEVOLVER_INFORME", "Devolver al profesor") {
    pide { texto(Expediente::getAclaracionInforme) }
    devuelveA(States.Informe.PENDIENTE_INFORME, motivo = Expediente::getAclaracionInforme)
}
```

Se elige en un botón anterior con `pide { elige(tutor) }`. Deja de ver el expediente cuando se elige a otro o se cierra.
Si quien informa es un cargo con turno propio en `Quien`, no hace falta elegir a nadie.

## Desistir

```kotlin
val desistimiento = documentoConRegistroDeEntrada(Expediente::getPdfDesistimiento, "el desistimiento", TipoDocumentoPdf.DESISTIMIENTO.fileName) {
    firmaQuienPulsaElBoton(recuadroDeFirma = "firmaInteresado", estadoDeEspera = States.Desistimiento.PENDIENTE_FIRMA_DESISTIMIENTO, evento = "FIRMAR_DESISTIMIENTO")
    alCompletarse { vaA(States.Cierre.DESISTIDA) }
}

puedeDesistir(desistimiento, States.Verificacion.PENDIENTE_VERIFICACION, States.Informe.PENDIENTE_INFORME, States.Informe.PENDIENTE_FIRMA_INFORME)
```

En el XML, cada uno de esos estados lleva `DESISTIR` y `profile=""`. Con «Atrás» el interesado se arrepiente y con `RETOMAR` la oficina sigue sin esperarle: los dos vuelven a donde estaba.

## Al crearlo

`alCrear { … }` da valores iniciales, y dentro `rechaza("mensaje")` impide crearlo. No es un destino ni rechaza la solicitud: corta lo que se está haciendo, y quien lo ha pulsado lee el mensaje.
