# Qué hace el motor por ti

Fuente de verdad: `subsystem/tramitador/tramitacion/core/Tramitador.java` (léela en tiempo real).

**Al crear**:

1. Comprueba el permiso sobre el trámite y el centro (`k-tramite` §6).
2. Instancia la entidad y rellena tipo, centro, `usuarioRegistrador`, `presentadoEnPapel`, `presentadoEnRepresentacion`, personas (`modelo.md` §2.1), `name` y `numeroExpediente`.
3. Llama a `triggerInitialEvent`, que fija el estado inicial (`phaseeventmanager.md` §2.1).
4. Añade el historial, llama al `onEnter` inicial y guarda.

**Al disparar un evento** (botón del footer o, si es de sistema, el servidor: `tipo-expediente-instance.md` §2.1), en este orden:

1. Exige el `profile` del estado (el administrador tiene todos: si un evento no debe dispararlo ni él, el `trigger*` lo comprueba con una guarda al principio: inline si es solo suya, de `<Code>Util` si la comparten ≥2 `trigger*`, `code-util.md`).
2. Exige que el evento esté en `events` o `systemEvents`.
3. Copia del formulario solo los campos con reglas en el validador de esa pareja (whitelist → `validator.md` §1) y restaura las personas y `presentadoEnPapel`/`presentadoEnRepresentacion`.
4. Valida; si falla, mensajes en el footer y no guarda.
5. Llama a `trigger<Evento>(expediente, original, eventContext)`: `original` es el expediente antes de copiar los datos y el `trigger*` decide el destino con `eventContext.updateState(...)`.
   Lo que el `trigger*` puede hacer (PDF, registros, firmas, correos) → `acciones-evento.md` (cárgalo cuando un `trigger*` deba hacer una de esas acciones).
6. Añade el historial, llama al `onEnter<Estado>` del destino (en la clase de **su** fase) y guarda.
7. Muestra la vista del nuevo estado (`vistas.md` §2).

Consecuencias:

- **CRITICAL**: una `BusinessException` en un `trigger*` descarta los cambios del expediente, pero **no** deshace lo ya creado fuera de él (registro de entrada o salida, `MetaFile`, `TareaFirma`, correo): las comprobaciones que la lanzan **MUST** ir al principio del `trigger*`, antes de crear nada.
- Un `trigger*` sin `updateState` deja el mismo estado, pero el historial gana una línea y el `onEnter` se vuelve a ejecutar.
- `EXIT` existe sin declararlo (cierra; no llega al `PhaseEventManagerImpl`); `DELETE` sí se declara en `events` y solo llama a `triggerDelete` y borra → `phaseeventmanager.md` §4, `validator.md` §5.
- `BACK` **NO** es común: se declara e implementa como cualquier evento.
