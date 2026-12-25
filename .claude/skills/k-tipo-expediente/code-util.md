# `<Code>Util` — las funciones propias del tipo

Toda función que no es `trigger*`/`onEnter*`/`triggerInitialEvent`, un `rules { }` ni el `notify` de `TareaFirmaNotifier` (`recetas/firma-tarea-firma.md` §3.4) es una **función estática** de la clase `<Code>Util.java` en la raíz de la versión (`MiTramiteV1Util`), `final` y con constructor privado.

Cuándo va a `<Code>Util`:

- Si la necesita el validador (el DSL solo admite referencias a función) **y ninguna regla del catálogo cubre la comprobación** (`validator.md` §3), o si se llama desde varios sitios (**LIMIT**: ≥2 sitios de llamada, p. ej. varios eventos o varias fases).
- **MUST NOT** si se usa en un solo sitio y es corta: se queda inline en el `trigger*`.

Tres familias:

- **Predicado** para el validador: recibe el expediente y devuelve `boolean` (`true` = válido); no lanza `BusinessException` ni conoce mensajes: el mensaje lo pone la regla `Lambda` que la usa.
- **Guarda de negocio** que comparten varios `trigger*` (**LIMIT**: ≥2 sitios de llamada): recibe el expediente y el mensaje, `void`, lanza `BusinessException(I18n.get(mensaje))` si no se cumple.
  La de un solo `trigger*` se queda inline al principio de él: `if (…) { throw new BusinessException(I18n.get(…)); }`.
  Si solo usa `Expediente` y el usuario autenticado, no depende del tipo y no va en la `<Code>Util`: ya es una guarda estática de `tramites/shared/controlacceso/ControlAccesoExpediente` (`exigeSerElCreador`, `exigePertenecerAlCentroDelExpediente`, `exigeOstentarElPerfilDelEstado`), y cada tipo la llama directamente.
- **Mutación** compartida por varios eventos o fases: recibe el expediente, `void`.

Reglas:

- **MUST NOT** crear una `ValidationRule` propia del tipo: función `boolean` + `Lambda`/`ifLambda` → `validator.md` §3.1.
- **LIMIT**: exactamente 1 clase `<Code>Util` por tipo: **MUST NOT** repartir las funciones en varias clases por tema; si crece, bloques comentados.
- **Validación vs assert**: `false`/`BusinessException` solo por lo que el usuario de la pantalla puede corregir; lo que nunca debería darse (falta un dato que fija el servidor) es `IllegalStateException`, sin i18n.

- ✅ CORRECTO: `public static boolean sinOtraSolicitudEnCurso(MiTramiteV1 expediente)` en `MiTramiteV1Util` + `+Lambda(util::sinOtraSolicitudEnCurso, "Ya tiene una solicitud en curso")` en el validador.
- ✅ CORRECTO: `ControlAccesoExpediente.exigeSerElCreador(expediente, "Solo puede modificar sus propias solicitudes")` (de `tramites/shared/controlacceso`) como primera línea de `triggerGuardarDatos` y de `triggerDesistir`.
- ✅ CORRECTO: `MiTramiteV1Util.exigeNoTenerOtraSolicitudEnCurso(expediente, mensaje)` en `MiTramiteV1Util`: depende de algo propio del tipo (sus solicitudes) y la llaman ≥2 sitios.
- ❌ INCORRECTO: `MiTramiteV1Util.exigeSerElCreador(...)` copiada en la `<Code>Util` del tipo (ya existe en `tramites/shared/controlacceso`: CPD rompe el build si dos tipos la repiten).
- ❌ INCORRECTO: `MiTramiteV1Util.exigeNoTenerOtraSolicitudEnCurso(...)` que solo llama `triggerDesistir` (un solo sitio: la guarda va inline en el `trigger*`).
- ❌ INCORRECTO: `ControlDeAcceso.java` + `DevolucionDelDirector.java` en la carpeta de la versión (varias clases de utilidad: todo va en `MiTramiteV1Util`).
- ❌ INCORRECTO: `return false` cuando `cursoAcademico` es nulo (lo fija el servidor al crear el expediente: es un assert → `IllegalStateException`).
