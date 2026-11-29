# Problemas de la capa de actos

Análisis de si los métodos de `src/main/java/com/educaflow/tramites/actos/` son actos de verdad o acciones técnicas disfrazadas de actos.

## Resolución aplicada (solución A)

El criterio «todo lo público es un acto de negocio» era irrealizable: un `trigger*` necesita actos, pasos técnicos sobre `ExpedienteResoluble` y un adaptador del callback.
Se cambió el **criterio**, no la puerta: `tramites/actos/CLAUDE.md` declara tres familias (actos, pasos del expediente, adaptador) y la completitud se exige por invariante, no por línea del `trigger*`.
Los trámites son diversos, así que no se crean actos compuestos por anticipación (descartada la solución B, un acto por evento).

| Problema | Qué se hizo |
|---|---|
| P1 | Quitada la llamada de `triggerResolver`; `descartarResolucionFirmada` es privado |
| P2 | Declarado adaptador en `TareaFirmaActos`, sin cambio de notifier ni de BD |
| P3 | `recogerResolucionFirmada` es un paso: movido a `DocumentosExpediente` |
| P4 | Renombrado como paso: `tomarResolucionFirmadaComoBorrador` |
| P5 | Renombrado: `recibirSolicitudEscaneada` |
| P6 | `DocumentosActos` → `DocumentosExpediente`: familia «pasos», su invariante es su razón de ser |
| P7 | `CLAUDE.md` admite piezas internas de paquete |
| P8 | Sin cambios |

El criterio «Nombre» de abajo solo aplica a la familia de los actos.

## Resumen

De los 21 métodos públicos de `actos/`:

| Veredicto | Métodos |
|---|---|
| Actos de verdad | 7 |
| Guardas: no son actos, pero son legítimas | 4 |
| Frontera | 5 |
| Técnicos disfrazados | 5 |

La causa de fondo es que `DocumentosActos` está organizado por parejas de campos y no por acciones del expediente.
El test E6 no detecta nada de esto: comprueba los imports de un tipo, no si un nombre es de negocio.

## Criterio

Sale de `tramites/actos/CLAUDE.md`:

- **Nombre:** negocio reconoce el nombre.
  Un acto cuyo nombre nadie de negocio reconoce es señal de alarma.
- **Completo:** hace todo lo que el negocio entiende por esa acción.
- **Vocabulario:** habla del expediente (solicitud, resolución, firmante), no del dispositivo (`MetaFile`, `TareaFirma`, `callBackData`).
- **Efecto real:** la línea cambia algo; si no, es residuo técnico.

## Clasificación completa

«Llamadas» cuenta las llamadas desde los tipos en `tramites/alumnos` y `tramites/profesores`.

| Clase | Método | Llamadas | Veredicto | Motivo |
|---|---|---|---|---|
| `RegistroActos` | `registrarEntradaSolicitud` | 4 | Acto | Asienta, guarda el resguardo, avisa y da por atendida la subsanación |
| `RegistroActos` | `registrarSalidaResolucion` | 2 | Acto | Asienta, guarda el documento registrado y avisa |
| `FirmaActos` | `firmarSolicitud` | 2 | Acto | Firma, fecha y borra la clave |
| `FirmaActos` | `firmarResolucionConCertificadoDelCargo` | 1 | Acto | Negocio entiende que firma el certificado del director |
| `VerificacionActos` | `darPorCorrecta` | 2 | Acto | Es lo que decide quien verifica |
| `VerificacionActos` | `pedirSubsanacion` | 2 | Acto | Es lo que decide quien verifica, y lleva su aviso |
| `TareaFirmaActos` | `ponerResolucionAFirmar` | 2 | Acto | Es exactamente lo que dice negocio |
| `ControlAccesoActos` | `exigeSerElCreador` | 9 | Guarda | Regla de negocio que no cambia nada |
| `ControlAccesoActos` | `exigePertenecerAlCentroDelExpediente` | 3 | Guarda | Regla de negocio que no cambia nada |
| `ControlAccesoActos` | `exigeOstentarElPerfilDelEstado` | 3 | Guarda | Legítima, pero «perfil del estado» es vocabulario del motor |
| `TareaFirmaActos` | `exigeCargoCubierto` | 3 | Guarda | Exige la configuración del centro |
| `DocumentosActos` | `generarSolicitud` | 2 | Frontera | Nombre de negocio, pero es media acción |
| `DocumentosActos` | `generarSolicitudConJustificante` | 1 | Frontera | Nombre de negocio, pero es media acción |
| `DocumentosActos` | `generarResolucion` | 1 | Frontera | Siempre precede a `ponerResolucionAFirmar` |
| `DocumentosActos` | `descartarSolicitudFirmada` | 2 | Frontera | Tiene efecto real: si cambian los datos, la firma anterior no vale; pero el nombre oculta esa regla |
| `DocumentosActos` | `descartarResolucion` | 2 | Frontera | Con sentido tras un rechazo; tras registrar es limpieza de campos |
| `TareaFirmaActos` | `atenderResultadoDeLaTareaDeFirma` | 1 | Disfrazado | Ver P2 |
| `TareaFirmaActos` | `recogerResolucionFirmada` | 1 | Disfrazado | Ver P3 |
| `DocumentosActos` | `pasarResolucionFirmadaASiguienteFirmante` | 1 | Disfrazado | Ver P4 |
| `DocumentosActos` | `fecharSolicitudEscaneada` | 2 | Disfrazado | Ver P5 |
| `DocumentosActos` | `descartarResolucionFirmada` | 1 | Disfrazado | Ver P1 |

## Problemas

### P1. `descartarResolucionFirmada` no tiene efecto en `triggerResolver`

**Qué pasa.**
  Es el mismo caso que `descartarClaveCertificado`: código muerto con nombre de acto.

**Evidencia.**
  `pdfResolucionFirmada` solo se escribe en el evento `FIRMAR`, que es el único cuyo validador admite ese campo (`firma/StateEventValidatorImpl.kt`).
  Tras firmar el secretario, `pasarResolucionFirmadaASiguienteFirmante` la descarta.
  Tras firmar el director, el expediente se cierra.
  `PENDIENTE_RESOLUCION` solo se alcanza desde `triggerVerificar` y desde `triggerRechazarFirma`, y en los dos casos la firmada ya está a `null`.

**Límite de la evidencia.**
  Está deducido leyendo el código, no ejecutándolo.

**Propuesta.**
  Quitar la llamada de `triggerResolver` y dejar el método privado, porque `pasarResolucionFirmadaASiguienteFirmante` sí lo usa.

### P2. `atenderResultadoDeLaTareaDeFirma` es fontanería del callback

**Qué pasa.**
  Es el caso más claro.
  Recibe `TareaFirma`, `callBackData` como `Object`, un `JpaRepository` y los nombres de dos eventos: todo vocabulario del dispositivo.
  Negocio no reconoce ese nombre.
  Está en `actos/` solo porque un tipo no puede llamar a `operaciones/` y el `notify` del tipo tiene que llamar a algo.

**Propuesta.**
  Sacarlo con un notifier común en `operaciones/`, de modo que el tipo deje de implementar `TareaFirmaNotifier`.

**Coste.**
  Cambia el `fqcnFirmaNotifier` guardado en cada `TareaFirma`, así que las tareas pendientes necesitan otro `UPDATE`.
  Es el cambio más caro de este informe.

**Alternativa.**
  Si no compensa, declararlo como excepción explícita en `actos/CLAUDE.md`, y no como un acto más.

### P3. `recogerResolucionFirmada` no es un paso de negocio

**Qué pasa.**
  Clona un `MetaFile` porque el documento que llega es de la tarea, no del expediente, y lo fecha.
  Negocio no conoce ese paso.

**Efecto.**
  `triggerFirmar` necesita tres llamadas para algo que negocio ve como una sola cosa, emitir la resolución firmada:

  ```java
  tareaFirmaActos.recogerResolucionFirmada(expediente);
  registroActos.registrarSalidaResolucion(expediente, List.of(), eventContext);
  documentosActos.descartarResolucion(expediente);
  ```

  Eso incumple la propiedad «completo».

**Propuesta.**
  Fundir las tres en un acto como `emitirResolucionFirmada`; `recogerResolucionFirmada` deja de ser público.

### P4. `pasarResolucionFirmadaASiguienteFirmante` es media acción

**Qué pasa.**
  El nombre es de negocio, pero el cuerpo clona el `MetaFile` y mueve campos.
  Además, siempre va seguido de `ponerResolucionAFirmar`, así que no es completo.

**Propuesta.**
  Fundirlo con la puesta a firma del siguiente, para que el tipo haga una sola llamada.

### P5. `fecharSolicitudEscaneada` nombra un campo

**Qué pasa.**
  Dice qué campo rellena, no lo que ocurre, que es recibir la solicitud escaneada.

**Propuesta.**
  Renombrarlo a algo como `recibirSolicitudEscaneada`, sin cambiar lo que hace.

### P6. `DocumentosActos` está organizado por campos

**Qué pasa.**
  De sus 8 métodos, 4 son técnicos disfrazados y 4 están en la frontera: ninguno es un acto completo.
  Sus métodos son parejas `pdf<X>` / `fechaHoraPdf<X>`.
  Es la causa de P1, P3, P4 y P5.

**Valor que sí aporta.**
  Centraliza un invariante real: cada PDF con su fecha.
  Lo discutible es que ese invariante sea la puerta que usan los tipos, y no un detalle interno de los actos.

**Propuesta.**
  No hace falta eliminarla: con P1, P3, P4 y P5 resueltos, su superficie pública se reduce sola.

### P7. `NotificacionActos` no es un acto según la definición de la capa

**Qué pasa.**
  La capa dice que los actos solo los usan los tipos, y a esta clase solo la llaman `RegistroActos` y `VerificacionActos`.
  Ningún tipo puede llamarla, porque sus métodos son de paquete.
  Contiene textos de negocio, así que el problema es dónde vive y cómo se llama, no su contenido.

**Propuesta.**
  Corregir la definición de `actos/CLAUDE.md` para admitir piezas internas de paquete, o integrar los textos en los actos que los usan.

### P8. `exigeOstentarElPerfilDelEstado` usa vocabulario del motor

**Qué pasa.**
  La regla es legítima, pero «perfil del estado» es un concepto del motor, y repite la exigencia de `TramitadorService` sin la exención del administrador.

**Propuesta.**
  Dejarla como está: es el problema menor del informe, y el mensaje que recibe ya habla en términos de negocio.

## Orden recomendado

| Orden | Problema | Cambio | Coste |
|---|---|---|---|
| 1 | P1 | Quitar la llamada y dejar el método privado | Bajo |
| 2 | P3 | Fundir las tres llamadas de `triggerFirmar` | Bajo |
| 3 | P4 | Fundir el paso al siguiente firmante con su puesta a firma | Bajo |
| 4 | P5 | Renombrar | Bajo |
| 5 | P7 | Decidir qué es una pieza interna de `actos/` | Bajo |
| 6 | P2 | Notifier común o excepción declarada | Alto |

Con los cambios 1 a 4, el catálogo pierde cuatro de los cinco disfrazados y los tipos hacen menos llamadas.
P6 se resuelve solo con ellos y P8 no requiere cambios.
Cualquier cambio de catálogo debe reflejarse en `tramites/actos/CLAUDE.md`, en `plan_actos.md` y en el skill `k-tipo-expediente`, `actos.md`.
