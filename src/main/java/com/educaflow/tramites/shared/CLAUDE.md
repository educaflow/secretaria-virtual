# `tramites/shared` — el modelo y los paneles comunes a varios tipos de expediente

Aquí vive lo común a varios tipos que **no es Java de un `trigger*`**: el modelo común, los paneles comunes con sus traducciones y el Java que solo sirve a esas vistas y al DSL de validación.

El código que invocan los `trigger*` va a [`tramites/actos/`](../actos/CLAUDE.md), y el pegamento de bajo nivel que usan los actos, a [`tramites/operaciones/`](../operaciones/CLAUDE.md).

Cada carpeta es **un propósito** y junta lo suyo: sus paneles (`common-template-views.xml`), su modelo (`domains.xml`), sus traducciones y el Java/Kotlin de esos paneles.
Una carpeta puede tener solo XML (`presentadoenpapel/`) o XML y código (`firma/`).
En la raíz quedan los paneles que no son de ningún propósito (`common-template-views.xml`, `system-template-views.xml`).

## Qué puede entrar

Una pieza de código entra aquí **solo si cumple las seis**:

1. La usa —o está pensada para usarla— **más de un tipo de expediente**.
   Lo que solo sirve a un trámite se queda en su carpeta de versión.
2. **Sirve a una vista o al DSL de validación**, no a un `trigger*`.
   Si la llama un `trigger*` es un acto o una operación.
3. **Necesita un `subsystem`.**
   Si le basta `base`, su sitio es `base/util` (utilidades de bajo nivel, sin estado) o `base/infrastructure` (clases completas reutilizables en cualquier proyecto).
4. **No es dominio propio de un subsistema.**
   Si lo es, va a ese subsistema.
5. **No la necesita `subsystem/tramitador`.**
   Si el motor de tramitación tuviera que conocerla, es que no es de aquí — y el motor **MUST** mantenerse lo más pequeño posible, porque todo lo que se le añade lo heredan todos los tipos de expediente.
6. **No es una función que agrupe reglas del catálogo del DSL de validación.**
   Las reglas de un evento se escriben en el `StateEventValidatorImpl` de cada tipo, para que se vea en él toda la validación, aunque varios tipos repitan el mismo bloque.

**MUST NOT** existir un `Utils`/`Helpers` cajón de sastre: lo que no encaje en un propósito ya existente abre una carpeta nueva.

## Dirección de las dependencias

`tramites → subsystem → base`, y nunca al revés.

**MUST NOT** existir ningún import de `com.educaflow.tramites..` desde `base/**`, `subsystem/**`, `system/**` ni `secretariavirtual/**`.
La regla de arquitectura **C2** lo verifica para `base.infrastructure`.

`tramites.shared..` **MUST NOT** depender de `tramites.actos..` ni de `tramites.operaciones..`: lo verifica el test E6 (`tiposexpedientes/phaseeventmanager/UnicaPuertaActosTest`).
Un tipo **MUST NOT** importar el Java de esta carpeta desde un `trigger*`; solo lo usan las vistas (por XML), los `StateEventValidatorImpl.kt` (DSL) y EFBT (`getSharedPath()`).

`com.educaflow.tramites..` es paquete **exento** del resto de reglas ArchUnit, así que las condiciones de arriba se sostienen por revisión, no por test.

## Contenido

- **`expedienteresoluble/`** — la entidad `ExpedienteResoluble` (`domains.xml`), que extienden los tipos que se tramitan con solicitud, verificación y resolución firmada, y sus paneles.
- **`firma/`** — los paneles con los que se firma un documento de un expediente, en el servidor o en el equipo del usuario.
  En el equipo del usuario: el controlador que monta la petición para AutoFirma__!! (`FirmaClienteController`), al que la vista llama con una `<action-method>` encadenada con `serial:` antes del evento.
  En el servidor: las reglas del DSL de validación que gobiernan cuándo y con qué clave se puede firmar (`FirmaServidorRules.kt`); la firma la hace `FirmaActos`.
  La situación de firma de quien firma se la da a la vista `CertificadoDigitalController.getSituacionFirma`, de `subsystem/criptografia`, no esta carpeta.
  La situación de firma **MUST NOT** ser un campo de ningún `domains.xml`: solo la necesita la pantalla para elegir qué panel pinta, así que el formulario la pide en su `onLoad` al controlador y el servidor la recalcula del DNI cada vez que valida o firma.
- **`presentadoenpapel/`** — los paneles del camino en papel (la solicitud escaneada).
- **`solicitanteinteresada/`** — los paneles de la persona solicitante y la interesada.
