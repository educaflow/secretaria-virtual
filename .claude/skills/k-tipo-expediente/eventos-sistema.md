# 5.1 Eventos de sistema: los dispara el servidor

Un evento de `systemEvents` no tiene botón (→ `tipo-expediente-instance.md` §2.1, `vistas.md` §4): lo dispara el código cuando ocurre lo que el expediente esperaba (p. ej. el callback de una `TareaFirma`, `recetas/firma-tarea-firma.md`).
Ese código hace de **controlador**: saca del hecho expediente, evento, `requestData` y `uidEstado` y llama a `TramitadorService`, sin devolver vista.

```java
@Inject
TramitadorService tramitadorService;
@Inject
ModelServiceFactory modelServiceFactory;
...
Map<String, Object> requestData = Map.of("pdfResolucionFirmada", Map.of("id", documentoFirmado.getId()));
try {
    tramitadorService.triggerEvent(expediente, "FIRMAR", requestData, new EventContext(expediente, getEstado(expediente).getProfile(), referenciaEstadoExpediente.getUidEstado(), modelServiceFactory));
} catch (BusinessException ex) {
    throw new IllegalStateException("No se ha podido disparar el evento FIRMAR del expediente " + expediente.getNumeroExpediente() + ": " + ex.getBusinessMessages(), ex);
}
```

- `requestData`: clave = campo de la entidad; un escalar tal cual, una referencia como `Map.of("id", <id>)`; `Map.of()` si nada.
- Cada clave del `requestData` lleva su `field(...) { +Required() }` en el validador → `validator.md` §1.
- El perfil del `EventContext` es el del estado origen: `getEstado(expediente).getProfile()`, con `getEstado` un método privado del `PhaseEventManagerImpl` que usa `States.INSTANCE.getState(...)` (`recetas/firma-tarea-firma.md` §3.4). **MUST NOT** poner un perfil a mano (`Profile.DIRECTOR`).
- El `uidEstado` del `EventContext` (tercer parámetro) es el que tenía el expediente al dejarse esperando (`ReferenciaEstadoExpediente.getUidEstado()` del `callBackData`, `recetas/firma-tarea-firma.md` §3.3). **MUST** ir en el contexto, no en el `requestData`: si ya no es el del expediente, se rechaza el evento.
- El motor hace lo mismo que con cualquier evento → `motor.md`.
- Un usuario no puede dispararlo con una petición: `TramitadorController.triggerEvent` lanza `UnauthorizedException` si el evento está en `State.getSystemEvents()`.
- **MUST NOT** guardar en el expediente una referencia a lo que dispara el evento (la `TareaFirma`…) para que el `trigger*` vuelva a por sus datos: el `trigger*` solo conoce el expediente.
- ✅ CORRECTO: `notify` pasa en el `requestData` el documento firmado, y `triggerFirmar` lo lee con `expediente.getPdfResolucionFirmada()` (`recetas/firma-tarea-firma.md` §3.4).
- ❌ INCORRECTO: un `many-to-one` a la `TareaFirma` en el `domains.xml` y `triggerFirmar` leyendo `expediente.getTareaFirmaResolucion().getDocumentosFirma()`.
- ❌ INCORRECTO: una clave en el `requestData` sin su `field` en el validador (no se copia, en silencio).
