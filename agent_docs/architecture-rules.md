# Reglas de arquitectura — secretaría virtual

Catálogo de las **decisiones de arquitectura verificables** del proyecto, en formato ADR (plantilla de Michael Nygard adaptada: *Contexto / Decisión / Verificación / Cumplimiento*, sin estado de ciclo de vida). Este fichero **NO contiene código ArchUnit**: describe **qué** debe verificarse; el código lo escribe `/developer-create-arch-tests` en `src/test/java/com/educaflow/architecture` (una clase de test por categoría), como **proyección** de este catálogo. Para cambiar un test se edita este fichero y se regenera, nunca se editan los `.java` a mano.

> **Mantener coherencia con [`architecture.md`](architecture.md).** Este fichero **cataloga como reglas verificables** las invariantes de la arquitectura; `architecture.md` la **describe** en prosa (paquetes, responsabilidades, sistemas/subsistemas, expedientes). Si cambias una regla aquí, **MUST** comprobar si hay que actualizar la descripción de `architecture.md`, y viceversa. Los dos ficheros describen la misma arquitectura desde ángulos distintos y no deben divergir.

## Fuente de verdad

Las reglas se derivan de la **arquitectura documentada**, NO de lo que el código hace hoy (el código puede tener bugs; codificar "lo que el código hace" produciría reglas erróneas). El origen de cada regla es:

- `CLAUDE.md` raíz (capas `com.educaflow`, multicentro, sistemas/subsistemas).
- Skill `k-sistemas` (`SKILL.md`, `servicios.md`, `controladores.md`): capas, nomenclatura, Controller→Service→Repository, `ModelServiceFactory`, repositorios.
- Skill `k-secure-coding`: antipatrones (`Beans.get`, mass-assignment…).
- Skill `k-guice`: módulos `AxelorModule`.

> **CRITICAL — el código puede incumplir una regla correcta.** Si una clase real viola una regla, eso es un **bug del código**, NO una excepción a la regla. **MUST NOT** debilitar una regla para que "pase": el incumplimiento se registra en su apartado **Cumplimiento** y el test se genera congelado (ver más abajo) como deuda conocida.

## Convenciones de verificación (aplican a todas las reglas)

- **Ámbito de análisis:** las clases de producción del paquete `com.educaflow` **compiladas por este proyecto**.
  Quedan fuera del análisis los tests y todo lo que llegue empaquetado en un JAR de dependencia: el JAR `com.educaflow:EducaFlowBuildTools` comparte el paquete raíz `com.educaflow` y está en el classpath de test (lo usan los tests de `com.educaflow.tiposexpedientes`), pero son herramientas de tiempo de compilación, no código de la aplicación, y no se les aplica ninguna de estas reglas.
- **Paquetes exentos:** `..expedientes..` y `..tramites..` (incluido `tramites/marco`, el marco con el que se escriben los trámites) tienen **arquitectura propia** (PhaseEventManager, view_models, carpetas en plural) y quedan fuera de todas las reglas salvo las que digan expresamente que se les aplican: se excluyen del **sujeto** de cada regla y, en las reglas de dependencias/ciclos, también como **origen y destino** de las dependencias analizadas.
- **Marcas de cumplimiento** (apartado *Cumplimiento* de cada regla):
  - ✅ CUMPLE — el código la cumple hoy; el test se genera tal cual.
  - ⚠️ — cumplimiento previsible pero no verificado; el test se genera tal cual y puede fallar al ejecutar.
  - ❌ INCUMPLE — hay violaciones conocidas; el test se genera **congelado** (freezing de ArchUnit, ver `/k-archunit`) con la violation store versionada en `src/test/resources/archunit_store`: el build sigue verde y solo falla ante violaciones **nuevas**. Arreglar la deuda encoge la store.
- **Mensaje de fallo:** cuando una regla define un *Mensaje*, el test **MUST** usarlo **literal** como justificación/descripción de la regla. **CRITICAL**: la descripción es la clave con la que el freezing identifica cada regla en la store; cambiar el texto re-baseliza sus violaciones.

## Mapa de capas y paquetes reales

```
base/util  ←  base/infrastructure  ←  subsystem  ←  system  ←  secretariavirtual
(más baja)                                                      (más alta, ensamblaje)
```

| Capa                | Paquete                              |
|---------------------|--------------------------------------|
| base/util           | `com.educaflow.base.util`            |
| base/infrastructure | `com.educaflow.base.infrastructure`  |
| subsystem           | `com.educaflow.subsystem.*`          |
| system              | `com.educaflow.system.*`             |
| secretariavirtual   | `com.educaflow.secretariavirtual.*`  |

`com.educaflow.tramites.*` **no aparece en el mapa**: es paquete exento (arquitectura propia) y la estratificación no se le aplica.

Estructura interna de cada sistema/subsistema:

| Elemento          | Paquete           | Convención de nombre                 | Tipo base                 |
|-------------------|-------------------|--------------------------------------|---------------------------|
| Controlador       | `..controller..`  | `<Entidad>Controller`                | —                         |
| Interfaz servicio | `..service..`     | `<Entidad>Service`                   | `ModelService<T>`         |
| Impl. servicio    | `..service.impl..`| `<Entidad>ServiceImpl`               | `DefaultModelService<T>`  |
| Repositorio       | `..db.repo..`     | `<Entidad>Repository` / `<E>Listener`| —                         |
| Entidad dominio   | `..db..`          | `<Entidad>` (generada)               | POJO                      |
| DTO               | `..service..`     | `<algo>DTO`                          | `record`                  |
| Módulo Guice      | `..module..`      | `<Subsistema>Module`                 | `AxelorModule`            |

Tipos del framework Axelor a los que se refieren las reglas: `com.axelor.app.AxelorModule`, `com.axelor.db.modelservice.ModelService`, `com.axelor.db.modelservice.DefaultModelService`, `com.axelor.db.JpaRepository`, `com.axelor.inject.Beans`.

### Unidades y dueños

Las reglas de acceso a datos (C26, C27) se expresan con estos conceptos:

- **Unidad**: un sistema/subsistema —`com.educaflow.<subsystem|system>.<X>`, con `<X>` el subpaquete de primer nivel— o un **trámite** —el paquete de una carpeta bajo `com/educaflow/tramites` que contiene un `TramiteInstance.xml`—.
- **Dueño de una entidad**: la unidad en cuya carpeta está el XML de dominio (`<domain-models>`) que la declara con `<entity name="…">`. El FQN de la entidad es el `package` de su `<module>` + `.` + el `name`.
  - La entidad de un tipo de expediente se **genera** en `com.educaflow.subsystem.expedientes.db`, pero la **declara** el `domains.xml` de su trámite: su dueño es el trámite, no `expedientes`.
  - Una entidad del framework ampliada desde una unidad (p. ej. `com.axelor.auth.db.User`, ampliada en `subsystem/common`) es de esa unidad.
  - Una entidad que ninguna unidad declara no tiene dueño y queda fuera de C26/C27.
- **Dueño de un repositorio** (`*Repository` de `..db.repo..`): el de la entidad cuyo nombre simple es el del repositorio sin el prefijo `Abstract` ni el sufijo `Repository`, si esa entidad tiene dueño; si no, la unidad en cuyo paquete reside el repositorio.

---

# Categoría 1 — Dependencias entre capas

Modelo en capas con dependencia **solo ascendente**: una capa solo puede ser usada por las capas superiores.

> **Decisión de verificación de la categoría:** la estratificación se verifica con **reglas negativas individuales** (C1–C5), no con una única regla consolidada de "arquitectura en capas": los mensajes de fallo resultan más específicos. (El antiguo identificador `C6` era esa variante consolidada y está **retirado**; no reutilizar el número.)

### C1 — `base.util` no depende de ningún otro paquete `com.educaflow`

**Decisión.** `base/util` es la capa más baja: solo puede usar el JDK y librerías externas, nunca otro paquete `com.educaflow`.

**Verificación.**
- Sujeto: clases de `com.educaflow.base.util..`.
- Condición: ninguna depende de clases de `com.educaflow..` que estén **fuera** de `com.educaflow.base.util..`.
- Exenciones: no aplican.
- Mensaje: «base/util es la capa más baja: no puede depender de ningún otro paquete com.educaflow».

**Cumplimiento.** ✅ CUMPLE.

### C2 — `base.infrastructure` solo depende (dentro de educaflow) de `base.util`

**Decisión.** `base/infrastructure` puede usar `base/util` y a sí misma, nunca `subsystem`, `system`, `tramites` ni `secretariavirtual`.

**Verificación.**
- Sujeto: clases de `com.educaflow.base.infrastructure..`.
- Condición: ninguna depende de clases de `com.educaflow.subsystem..`, `com.educaflow.system..`, `com.educaflow.tramites..` ni `com.educaflow.secretariavirtual..`.
- Exenciones: no aplican. **CRITICAL**: esta regla declara expresamente que no se le aplica la exención global, así que `com.educaflow.tramites..` **MUST** figurar como destino prohibido; si no, una capa baja podría depender de los trámites sin que nadie lo detecte.
- Mensaje: «base/infrastructure solo puede depender, dentro de com.educaflow, de base/util».

**Cumplimiento.** ✅ CUMPLE.

### C3 — `subsystem` no depende de `system` ni de `secretariavirtual`

**Decisión.** Un subsistema puede depender de `base/**` y de otros subsistemas (sin ciclos, ver C7), nunca de un sistema ni del ensamblaje.

**Verificación.**
- Sujeto: clases de `com.educaflow.subsystem..`, excluidos los paquetes exentos.
- Condición: ninguna depende de clases de `com.educaflow.system..` ni `com.educaflow.secretariavirtual..`.
- Mensaje: «un subsystem nunca depende de un system ni del ensamblaje secretariavirtual».

**Cumplimiento.** ✅ CUMPLE.

### C4 — `system` no depende de `secretariavirtual`

**Decisión.** Un sistema puede depender de `base/**` y de subsistemas, nunca del ensamblaje (capa más alta). La independencia entre sistemas la cubre C8.

**Verificación.**
- Sujeto: clases de `com.educaflow.system..`, excluidos los paquetes exentos.
- Condición: ninguna depende de clases de `com.educaflow.secretariavirtual..`.
- Mensaje: «un system nunca depende del ensamblaje secretariavirtual (capa más alta)».

**Cumplimiento.** ✅ CUMPLE.

### C5 — `secretariavirtual` es la capa más alta: nadie depende de ella

**Contexto.** `secretariavirtual` (menús, arranque, vistas globales) ensambla la aplicación; si otra capa dependiera de ella, dejaría de ser el punto de ensamblaje.

**Decisión.** Ninguna otra capa (`base`, `subsystem`, `system`) puede depender de `secretariavirtual`.

**Verificación.**
- Sujeto: clases de `com.educaflow.base..`, `com.educaflow.subsystem..` y `com.educaflow.system..`, excluidos los paquetes exentos.
- Condición: ninguna depende de clases de `com.educaflow.secretariavirtual..`.
- Mensaje: «secretariavirtual es la capa más alta: ninguna otra capa puede depender de ella».

**Cumplimiento.** ✅ CUMPLE.

### C7 — Sin ciclos entre subsistemas

**Decisión.** No puede haber dependencias cíclicas entre subsistemas (`subsystem.A → subsystem.B → A`).

**Verificación.**
- Sujeto: los subsistemas, entendidos como *slices* = subpaquetes de **primer nivel** de `com.educaflow.subsystem`.
- Condición: el grafo de dependencias entre slices está libre de ciclos.
- Exenciones: `..expedientes..` queda fuera del análisis (como origen y como destino).
- Mensaje: el generado por defecto (sin mensaje propio).

**Cumplimiento.** ❌ INCUMPLE (test congelado): ciclo `subsystem.common ↔ subsystem.importacion` por la relación JPA bidireccional `Centro.tareasImportacion` ↔ `TareaImportacion.centro` / `ResultadoImportacion.centro`. Arreglo posible: eliminar la back-reference `Centro.tareasImportacion`.

### C8 — Los sistemas son independientes entre sí

**Contexto.** Cada sistema se debe poder eliminar sin afectar a los demás. Sí pueden depender de subsistemas.

**Decisión.** Ningún `system` puede depender de otro `system`.

**Verificación.**
- Sujeto: los sistemas, entendidos como *slices* = subpaquetes de **primer nivel** de `com.educaflow.system`.
- Condición: los slices no dependen unos de otros.
- Exenciones: no aplican. `com.educaflow.tramites` **no** es un subpaquete de `com.educaflow.system`, así que nunca puede ser slice ni aparecer como origen o destino de este análisis: excluirlo aquí sería ruido.
- Mensaje: el generado por defecto (sin mensaje propio).

**Cumplimiento.** ✅ CUMPLE.

---

# Categoría 2 — Estructura interna (Controller → Service → Repository)

Dentro de un sistema/subsistema la dependencia fluye Controller → Service → Repository → Entidad. Las reglas de esta categoría excluyen de su sujeto los paquetes exentos, salvo las que declaran expresamente lo contrario.

### C9 — Un controlador no accede a un repositorio (pasa por el servicio)

**Contexto.** El controlador es el punto de entrada y delega TODA la lógica (incluido el acceso a datos) en el servicio.

**Decisión.** Un controlador nunca usa un repositorio directamente.

**Verificación.**
- Sujeto: clases de `..controller..`, excluidos los paquetes exentos.
- Condición: ninguna depende de clases de `..db.repo..`.
- Mensaje: «el controlador delega el acceso a datos en el servicio, nunca usa el repositorio directamente».

**Cumplimiento.** ❌ INCUMPLE (test congelado): `gestioncentro.controller.GestionCentroController` accede a repositorios directamente.

### C10 — Un controlador no usa `com.axelor.db.JpaRepository`

**Contexto.** Cargar entidades (`JpaRepository.of(X.class).find(id)`) es responsabilidad del servicio.

**Decisión.** Un controlador nunca depende de `com.axelor.db.JpaRepository`.

**Verificación.**
- Sujeto: clases de `..controller..`, excluidos los paquetes exentos.
- Condición: ninguna depende de la clase `com.axelor.db.JpaRepository`.
- Mensaje: «cargar entidades es del servicio; el controlador no usa JpaRepository».

**Cumplimiento.** ❌ INCUMPLE (test congelado): `firmas.controller.TareaFirmaController` hace `JpaRepository.of(...).find(...)`.

### C11 — Un repositorio no depende de servicios ni controladores

**Decisión.** La dependencia es Controller → Service → Repository; nunca al revés.

**Verificación.**
- Sujeto: clases de `..db.repo..`, excluidos los paquetes exentos.
- Condición: ninguna depende de clases de `..service..` ni `..controller..`.
- Mensaje: «el repositorio es capa de datos: no conoce servicios ni controladores».

**Cumplimiento.** ✅ CUMPLE.

### C12 — Un servicio no depende de un controlador

**Decisión.** La dependencia es Controller → Service, nunca Service → Controller.

**Verificación.**
- Sujeto: clases de `..service..`, excluidos los paquetes exentos.
- Condición: ninguna depende de clases de `..controller..`.
- Mensaje: «la dependencia es Controller→Service, nunca Service→Controller».

**Cumplimiento.** ✅ CUMPLE.

### C13 — Las entidades de dominio son POJOs (no dependen de service/controller)

**Decisión.** Las entidades de `..db..` (excluyendo `..db.repo..`) no llevan lógica de negocio: esa vive en el servicio.

**Verificación.**
- Sujeto: clases de `..db..`, excluidas las de `..db.repo..` y los paquetes exentos.
- Condición: ninguna depende de clases de `..service..` ni `..controller..`.
- Mensaje: «las entidades de dominio son POJOs; la lógica de negocio vive en el servicio».

**Cumplimiento.** ✅ CUMPLE.

### C14 — `Beans.get(...)` prohibido en controladores y `*ServiceImpl`

**Contexto.** El service-locator `com.axelor.inject.Beans` oculta dependencias. En esas capas se usa inyección / `ModelServiceFactory`.

**Decisión.** Ni los controladores ni las implementaciones de servicio usan `com.axelor.inject.Beans`.

**Verificación.**
- Sujeto: clases de `..controller..` y `..service.impl..`, excluidos los paquetes exentos. `base/util` queda deliberadamente **fuera** del sujeto: allí algún `Beans.get` de infraestructura puede ser legítimo.
- Condición: ninguna depende de la clase `com.axelor.inject.Beans`.
- Mensaje: «Beans.get es service-locator; se usa inyección / ModelServiceFactory».

**Cumplimiento.** ❌ INCUMPLE (test congelado): `firmas.service.impl.TareaFirmaServiceImpl` usa `Beans.get(...)` (instanciación dinámica de un `TareaFirmaNotifier`).

### C23 — Toda acción de un `*Service` declara su validador `validate<Accion>`

**Contexto.** Toda acción propia de un subsistema necesita su validador declarado junto a ella (`k-sistemas/servicios.md` §"Estructura de la interfaz"). Sin el `validate<Accion>`, quien implementa la acción acaba validando inline, reutilizando el validador de **otra** acción, o no validando nada, y el controlador no tiene a qué llamar en su `Remote-validate<Accion>-action`.
El `allowProperties<Accion>` queda **fuera** de esta regla: es la whitelist del bind cliente→entidad y solo aplica a las acciones que reciben la entidad construida desde el request (`ActionRequestHelper.getModel(...)`). Una acción de parámetros escalares (`String dni`, `Long centroId`) no tiene mapa que filtrar y no lo declara.

**Decisión.** Por cada acción propia declarada en una interfaz de servicio existe, en esa misma interfaz, un `validate<Accion>` con los mismos tipos de parámetros.

**Verificación.**
- Sujeto: métodos **declarados** (no heredados) en interfaces asignables a `com.axelor.db.modelservice.ModelService`, excluidos los paquetes exentos y excluidos los propios métodos de infraestructura del contrato: los que empiezan por `validate` o por `allowProperties`.
- Condición: para cada método `m` del sujeto existe en la misma interfaz un método llamado `validate` + el nombre de `m` con la inicial en mayúscula, con **la misma lista de tipos de parámetros en el mismo orden** y con tipo de retorno `java.util.Optional`.
- Vacuidad: una interfaz sin acciones propias cumple la regla (no debe fallar por sujeto vacío).
- Nota: el argumento genérico de `Optional<BusinessMessages>` se borra en bytecode, así que la condición de retorno solo puede comprobar `Optional`. Es suficiente: ningún otro método del contrato devuelve `Optional`.
- Mensaje: «cada acción propia de un *Service declara su validador validate<Accion> con la misma firma de parámetros».

**Cumplimiento.** ❌ INCUMPLE (test congelado): `correos.service.CorreoService` declara `enviarCorreo(Long)` y `listarCorreosEnFail()` sin validador. Las otras 9 interfaces `ModelService` del proyecto cumplen.

### C28 — Un controlador que expone una acción de un `*Service` expone también su validación

**Contexto.** Una acción propia se ejecuta desde la vista con la secuencia `Remote-validate<Accion>-action` → `Remote-<accion>-action` (`k-sistemas/controladores.md`, `k-validaciones/validaciones.md` §5): la primera llama al `validate<Accion>` del servicio y devuelve sus mensajes al formulario **antes** de ejecutar nada.
C23 solo garantiza que el validador está declarado en el servicio. Si el controlador no lo expone, la vista no tiene a qué llamar y el único aviso que le queda al usuario es la excepción de la salvaguarda de la propia acción.

**Decisión.** Un controlador que llama a una acción propia de un servicio tiene un método `validate<Accion>` que llama al validador de esa acción.

**Verificación.**
- Sujeto: clases de `..controller..`, excluidos los paquetes exentos, que llaman a algún método **acción** de servicio. Un método acción es el sujeto de C23: un método **declarado** (no heredado) en una interfaz de `com.educaflow` asignable a `com.axelor.db.modelservice.ModelService`, cuyo nombre no empieza por `validate` ni por `allowProperties`.
- Condición: por cada acción `m` de una interfaz `S` a la que llama la clase, la misma clase declara un método llamado `validate` + el nombre de `m` con la inicial en mayúscula, y ese método llama a un método de `S` con ese mismo nombre.
- Vacuidad: un controlador que no llama a ninguna acción de servicio cumple la regla.
  Si no se encuentra **ningún** controlador la regla sí debe fallar: es que faltan las clases compiladas (p. ej. otro build ha hecho `clean` a la vez), y darla por cumplida vaciaría la violation store.
- Mensaje: «el controlador que expone una acción de un *Service expone también su validate<Accion>, que llama al validador de esa acción».

**Cumplimiento.** ❌ INCUMPLE (test congelado): hay controladores que llaman a una acción de servicio sin exponer su validación (acciones de lectura o de preparación de una pantalla, como `criptografia.controller.CertificadoDigitalController` con `getDatosTitularByDni`).

### C24 — El motor de tramitación no depende de los servicios ni de los controladores del tramitador

**Contexto.** `com.educaflow.subsystem.tramitador.tramitacion` es el **motor de tramitación** (la máquina de estados: `core`, `eventmanager`, `validation` y su `internal`).
Es la pieza de la que cuelgan todos los tipos de expediente, y la dependencia solo puede ir en un sentido: los servicios y los controladores del tramitador usan el motor, nunca al revés.
Si el motor pudiera llamar hacia arriba, cualquier cambio en un servicio o en un controlador arrastraría a la tramitación entera y a todos los trámites que la heredan.

**Decisión.** Ninguna clase del motor de tramitación depende de `com.educaflow.subsystem.tramitador.service` ni de `com.educaflow.subsystem.tramitador.controller`.

**Verificación.**
- Sujeto: clases de `com.educaflow.subsystem.tramitador.tramitacion..`.
- Condición: ninguna depende de clases de `com.educaflow.subsystem.tramitador.service..` ni de `com.educaflow.subsystem.tramitador.controller..`.
- Exenciones: no aplican. `tramitador` **no** está entre los paquetes exentos de las Convenciones de verificación, así que esta regla —como el resto— se le aplica sin más.
- Mensaje: «el motor de tramitación no depende de los servicios ni de los controladores del tramitador: la dependencia va de los servicios/controladores al motor, nunca al revés».

**Cumplimiento.** ✅ CUMPLE.

### C25 — El dominio de expedientes no depende del tramitador

**Contexto.** `subsystem/expedientes` (el dominio del expediente: entidades, persistencia y datos iniciales) y `subsystem/tramitador` (el motor de tramitación y su API) son subsistemas hermanos, y la dependencia solo tiene un sentido: el tramitador tramita expedientes, el expediente no sabe que existe el tramitador.
La dirección contraria es fácil de introducir sin darse cuenta desde un `<extra-code-model>` de un `domains.xml`, porque las entidades de **todos** los tipos de expediente se generan en `com.educaflow.subsystem.expedientes.db`: basta que una llame al motor para que el dominio entero pase a depender de él.

**Decisión.** Ninguna clase de `com.educaflow.subsystem.expedientes` depende de `com.educaflow.subsystem.tramitador`.

**Verificación.**
- Sujeto: clases de `com.educaflow.subsystem.expedientes..`, **incluidas** las entidades generadas de `..db..` — que son justamente el punto por el que el ciclo entra.
  **CRITICAL**: esta regla declara expresamente que **NO** se le aplica la exención global de `..expedientes..` de las Convenciones de verificación; su sujeto es precisamente ese paquete exento, y excluirlo dejaría la regla vacía.
- Condición: ninguna depende de clases de `com.educaflow.subsystem.tramitador..`.
- Exenciones: no aplican.
- Mensaje: «el dominio de expedientes no depende del tramitador: la dependencia va del tramitador al dominio, nunca al revés».

**Cumplimiento.** ✅ CUMPLE.

### C26 — Un repositorio solo lo usa su dueño

**Contexto.** Los repositorios son **privados** de la unidad dueña de su entidad (ver «Unidades y dueños»): son el detalle de cómo guarda y consulta sus datos.
Si otra unidad usa un repositorio ajeno, se salta los servicios del dueño (sus validaciones, su seguridad y su forma de consultar) y queda acoplada a su persistencia.
Quien necesita datos de otra unidad los pide a un **servicio** de esa unidad.
Los trámites siguen la misma regla: usan el repositorio de las entidades que declaran, nunca el de otro trámite ni el de un sistema/subsistema.
Que un controlador de la propia unidad tampoco los use ya lo cubre C9.

**Decisión.** Un repositorio solo lo usan los servicios de su unidad dueña si es un sistema/subsistema, cualquier clase de su trámite si el dueño es un trámite, y los demás repositorios del mismo dueño (p. ej. el repositorio escrito a mano que hereda del `Abstract<Entidad>Repository` generado).

**Verificación.**
- Sujeto: clases de `com.educaflow..` que residen en `..db.repo..` y cuyo nombre simple termina en `Repository`.
  Los `*Listener` de `db.repo` (C18) quedan fuera: los referencia la propia entidad por diseño.
- Dueño de cada repositorio del sujeto: el definido en «Unidades y dueños».
- Condición: toda clase que dependa de un repositorio del sujeto cumple una de estas:
  - es un repositorio del sujeto con el **mismo** dueño;
  - el dueño es un sistema/subsistema `com.educaflow.<subsystem|system>.<X>` y la clase reside en `com.educaflow.<subsystem|system>.<X>.service..`;
  - el dueño es un trámite y la clase reside en el paquete de ese trámite (o en sus subpaquetes).
- Exenciones: no aplican. **CRITICAL**: esta regla declara expresamente que **NO** se le aplican las exenciones globales de `..expedientes..` ni de `..tramites..`, ni como origen ni como destino: los repositorios de `subsystem/expedientes` y los de las entidades de los trámites (que se generan en `com.educaflow.subsystem.expedientes.db.repo`) también son privados.
- Mensaje: «un repositorio es privado de la unidad dueña de su entidad: solo lo usan sus servicios (o, en un trámite, sus clases); las demás unidades piden los datos a uno de sus servicios».

**Cumplimiento.** ✅ CUMPLE.

### C27 — `JpaRepository` solo lee entidades de su propia unidad

**Contexto.** `JpaRepository.of(Entidad.class)` es un repositorio genérico: da acceso directo a la tabla de la entidad igual que su `*Repository`, así que tiene que respetar el mismo dueño (C26).
Leer con él una entidad de otra unidad se salta sus servicios exactamente igual que usar su repositorio.

**Decisión.** Solo la unidad dueña de una entidad (ver «Unidades y dueños») crea un `JpaRepository` sobre ella.

**Verificación.**
- Sujeto: las llamadas a `com.axelor.db.JpaRepository.of(Class)` y al constructor de `com.axelor.db.JpaRepository` (el `super(Entidad.class)` de un repositorio que hereda de él) hechas desde clases de `com.educaflow..`.
- Entidad de cada llamada: el literal de clase (`Entidad.class`) que aparece en la **misma línea** que la llamada y que es una entidad con dueño según «Unidades y dueños».
  Una llamada sin literal (la clase llega en una variable, como en los helpers genéricos de `base/infrastructure`) o cuyo literal no es una entidad con dueño queda fuera: no se puede atribuir.
- Condición: la clase que hace la llamada reside en el paquete de la unidad dueña de la entidad (o en sus subpaquetes), **o** es un repositorio de `..db.repo..` con ese mismo dueño según C26 (los `Abstract<Entidad>Repository` generados).
- Exenciones: no aplican. **CRITICAL**: igual que C26, **NO** se le aplican las exenciones globales de `..expedientes..` ni de `..tramites..`.
- Mensaje: «JpaRepository solo lee entidades de su propia unidad: las de otra unidad se piden a uno de sus servicios».

**Cumplimiento.** ❌ INCUMPLE (test congelado):
- `system.gestioncentro.db.repo.GestionCentroRepository` hereda de `JpaRepository<Centro>` (`Centro` es de `subsystem/common`).
- `secretariavirtual.startup.CriptografiaStartup` lee `DispositivoCriptografico` (de `subsystem/criptografia`).
- `subsystem.registrousuario.service.impl.RegistroServiceImpl` lee `User` (ampliada en `subsystem/common`).
- `subsystem.tramitador.tramitacion.util.ExpedienteUtil` lee `Expediente` (de `subsystem/expedientes`).

### C30 — Las carpetas del Marco solo se usan en un sentido

**Contexto.** El Marco (`com.educaflow.tramites.marco`) está repartido en carpetas para que se pueda leer una sin conocer las demás, y eso solo dura mientras las dependencias entre ellas vayan en un sentido.
En Kotlin `internal` es por módulo de compilación, y el Marco se compila junto con los trámites y los tests: avisa a quien lee, pero no impide nada.
Una subcarpeta `internal` significa siempre lo mismo: solo la usa la carpeta de la que cuelga.
Lo que comprueba o genera al compilar lee ficheros fuente que en la aplicación arrancada no existen, así que nada de lo que corre en ella puede llegar hasta ahí.

**Decisión.** Cada carpeta del Marco usa solo las de su fila, a una carpeta `internal` solo se entra desde la que la contiene, y nada de lo que corre en la aplicación llega a `comprobacion.alcompilar` ni a `generacion`.

**Verificación.**
- Sujeto: clases de `com.educaflow.tramites.marco..`, incluidas las anidadas, las sintéticas y las de fichero (`XxxKt`).
- Carpeta de una clase: su paquete exacto, escrito aquí sin el prefijo `com.educaflow.tramites.marco.`; la **raíz** es el propio paquete `com.educaflow.tramites.marco`, sin sus subpaquetes.
- Condición: toda dependencia hacia una clase de **otra** carpeta del Marco es una de las permitidas; lo que no está en esta lista, incluida una carpeta nueva, incumple la regla:
  - `vocabulario` → ninguna;
  - `guion` → `vocabulario`;
  - `comprobacion` → `guion` y `vocabulario`;
  - `ejecucion` → `guion`, `vocabulario` y, de `comprobacion`, solo la clase `ComprobacionDelGuion`;
  - `bloques` → `guion`, `vocabulario` y, de `ejecucion`, solo la clase `HistorialDelExpediente`;
  - `comprobacion.alcompilar` → `comprobacion`, `guion` y `vocabulario`;
  - `generacion` → `comprobacion`, `comprobacion.alcompilar`, `guion` y `vocabulario`;
  - raíz → `bloques`, `ejecucion`, `comprobacion`, `guion` y `vocabulario`; y además `comprobacion.alcompilar` y `generacion`, pero solo desde la clase `GeneradorDeTramites`, que es la única de la raíz que no corre en la aplicación;
  - `X.internal`, sea cual sea `X` → la propia `X` y lo mismo que tiene permitido `X`;
  - `X` → su propia `X.internal`, y nadie más: ni la raíz, ni la carpeta que contiene a `X`.
- Nombrar una carpeta en la lista no incluye sus subcarpetas: `comprobacion` no permite `comprobacion.internal` ni `comprobacion.alcompilar`.
- Nombrar una clase incluye sus clases anidadas, pero no la de su fichero: `ComprobacionDelGuion` no permite `ComprobacionDelGuionKt`.
- Exenciones: no aplican. **CRITICAL**: esta regla declara expresamente que **NO** se le aplica la exención global de `..tramites..`: su sujeto es justamente parte de ese paquete.
- Vacuidad: si no se encuentra ninguna clase del sujeto, la regla **MUST** fallar (sin `allowEmptyShould(true)`).
- Lo que no ve: el uso de una constante `const val`, porque el compilador copia su valor y no deja rastro en el bytecode.
- Mensaje: «las carpetas del Marco solo se usan en un sentido, a una carpeta internal solo entra la que la contiene, y nada de lo que corre en la aplicación llega a comprobacion.alcompilar ni a generacion».

**Cumplimiento.** ✅ CUMPLE.

### C31 — Un trámite solo usa del Marco lo que es suyo

**Contexto.** Quien escribe un trámite necesita conocer solo las palabras del Marco: la raíz, `bloques` y `vocabulario`, y dos tipos de `guion` que solo se nombran, `Documento` y `Destino`.
Si un trámite pudiera usar lo de dentro, cambiar el Marco por dentro rompería trámites.
Como en C30, el `internal` de Kotlin no lo impide, porque todo se compila en el mismo módulo.

**Decisión.** Un trámite solo depende de la raíz del Marco, de `bloques`, de `vocabulario`, de `guion.Documento` y de `guion.Destino`, y no usa nada que en Kotlin sea `internal`.

**Verificación.**
- Sujeto: clases de `com.educaflow.tramites..`, excluidas las de `com.educaflow.tramites.marco..` y las de `com.educaflow.tramites.shared..`.
  Entran las escritas a mano y las generadas.
- Condición: se cumplen las dos:
  - **Dónde está.** Toda clase del Marco (`com.educaflow.tramites.marco..`) de la que depende reside en uno de estos paquetes exactos, sin subpaquetes: `com.educaflow.tramites.marco`, `com.educaflow.tramites.marco.bloques` o `com.educaflow.tramites.marco.vocabulario`; o es exactamente `com.educaflow.tramites.marco.guion.Documento` o `com.educaflow.tramites.marco.guion.Destino`, sin sus clases anidadas.
  - **Que no sea `internal`.** Por cada acceso de la clase (llamada, referencia a función o constructor, y lectura o escritura de un campo) se busca el miembro donde está **declarado** (`resolveMember()` de ArchUnit), porque un miembro heredado, como `Tramite.guion`, se llama a través de la clase del trámite.
    Si lo declara una clase del Marco, no se da **ninguna** de estas tres señales, que hacen falta las tres porque ninguna lo ve todo:
    1. el nombre del miembro contiene `$secretaria_virtual`, la marca que deja Kotlin en los miembros `internal` de una clase (`getGuion$secretaria_virtual`);
    2. el miembro es un método o un constructor y su función de Kotlin (`ReflectJvmMapping.getKotlinFunction`, de `kotlin-reflect`) tiene visibilidad `INTERNAL`; es la que ve las funciones sueltas (`alReves`) y los constructores, que no llevan la marca;
    3. la clase que declara el miembro, o una de las que la contienen, tiene en Kotlin visibilidad `INTERNAL`; es la que ve las clases `internal` enteras (`GeneradorDeTramites`, `Quien.DeUnCargo`), cuyos miembros son públicos y sin marca.
- Qué se da por bueno en las señales:
  - en la 2, que `getKotlinFunction` conteste `null`: es lo que contesta a los getters y a las llamadas con parámetros por defecto, que usan todos los trámites;
  - en la 3, una clase que no es una clase de Kotlin (sin `kotlin.Metadata`, o con su `k` distinto de 1, como las de fichero `XxxKt`): no hay una clase escrita a la que preguntarle la visibilidad.
- Exenciones: no aplican. **CRITICAL**: esta regla declara expresamente que **NO** se le aplica la exención global de `..tramites..`: su sujeto es justamente parte de ese paquete.
- Vacuidad: si no se encuentra ninguna clase del sujeto, la regla **MUST** fallar (sin `allowEmptyShould(true)`).
  Una clase que no usa el Marco, como las de un trámite escrito a mano, la cumple.
- Lo que no ve:
  - una propiedad `internal` suelta (`CargoCodigo.enFrase`), porque se usa por su getter;
  - un constructor o una función suelta `internal` llamados con parámetros por defecto;
  - una clase `internal` de la que solo se nombra el tipo, sin acceder a ningún miembro suyo (`GeneradorDeTramites::class`);
  - una constante `const val`, porque el compilador copia su valor.
- Mensaje: «un trámite solo usa del Marco la raíz, bloques, vocabulario, guion.Documento y guion.Destino, y nada que en Kotlin sea internal».

**Cumplimiento.** ✅ CUMPLE.

### C32 — El Marco no conoce ningún trámite, y `tramites/shared` no conoce el Marco

**Contexto.** La dependencia va en un solo sentido: `tramites/<tipo> → tramites/marco → tramites/shared → subsystem → base`.
Si el Marco conociera un trámite concreto, dejaría de servir igual para todos.
`tramites/shared` lo usan también los trámites escritos a mano, que no usan el Marco: si dependiera de él, los ataría a los dos.

**Decisión.** Ninguna clase del Marco depende de una de un trámite concreto, y ninguna de `tramites/shared` depende de una del Marco.

**Verificación.** Dos comprobaciones (a/b), una por cada sentido prohibido:
- **C32a** — Sujeto: clases de `com.educaflow.tramites.marco..`. Condición: ninguna depende de clases de `com.educaflow.tramites..` que estén fuera de `com.educaflow.tramites.marco..` y de `com.educaflow.tramites.shared..`.
- **C32b** — Sujeto: clases de `com.educaflow.tramites.shared..`. Condición: ninguna depende de clases de `com.educaflow.tramites.marco..`.
- Exenciones: no aplican. **CRITICAL**: esta regla declara expresamente que **NO** se le aplica la exención global de `..tramites..`, ni como origen ni como destino.
- Vacuidad: si una de las dos no encuentra ninguna clase de su sujeto, **MUST** fallar (sin `allowEmptyShould(true)`).
- Lo que no ve:
  - lo que se nombra en un XML, que no es una dependencia entre clases: `system-template-views.xml`, de `tramites/shared`, nombra `BotonesDisponiblesController`, y es correcto;
  - la entidad de un trámite, que se genera en `com.educaflow.subsystem.expedientes.db`.
- Mensaje: «la dependencia va de cada trámite al Marco y del Marco a tramites/shared, nunca al revés».

**Cumplimiento.** ✅ CUMPLE.

---

# Categoría 3 — Nomenclatura y ubicación

`ModelServiceFactory` descubre servicios por nombre/paquete exactos, así que estas reglas protegen un contrato real, no solo estilo.

### C15 — Controladores: `..controller..` ⇔ `*Controller`

**Decisión.** Toda clase del paquete `controller` se llama `<Entidad>Controller`, y toda clase llamada `*Controller` vive en un paquete `controller`.

**Verificación.** Dos comprobaciones (a/b), una por dirección:
- **C15a** — Sujeto: clases de `..controller..`, excluidos los paquetes exentos. Condición: su nombre simple termina en `Controller`.
- **C15b** — Sujeto: clases cuyo nombre simple termina en `Controller`, excluidos los paquetes exentos. Condición: residen en `..controller..`.
- Mensaje: el generado por defecto (sin mensaje propio).

**Cumplimiento.** ✅ CUMPLE.

### C16 — Impl. de servicio: `DefaultModelService` ⇒ `*ServiceImpl` en `..service.impl..`

**Contexto.** `ModelServiceFactory` instancia por reflexión `<Entidad>ServiceImpl`; un nombre o paquete distinto hace que `resolve(...)` devuelva `null` en runtime **sin error de compilación**.

**Decisión.** Toda implementación de servicio (subtipo de `DefaultModelService`) se llama `<Entidad>ServiceImpl` y vive en `service.impl`.

**Verificación.**
- Sujeto: clases asignables a `com.axelor.db.modelservice.DefaultModelService` (excluida la propia clase base y los paquetes exentos).
- Condición: su nombre simple termina en `ServiceImpl` **y** residen en `..service.impl..`.
- Mensaje: «ModelServiceFactory descubre la impl por el nombre <Entidad>ServiceImpl en service.impl».

**Cumplimiento.** ✅ CUMPLE.

### C17 — Interfaz de servicio: `ModelService` ⇒ `*Service` en `..service..`

**Decisión.** Toda interfaz de servicio (subtipo de `ModelService`) se llama `<Entidad>Service` y vive en `service`.

**Verificación.**
- Sujeto: interfaces asignables a `com.axelor.db.modelservice.ModelService` (excluida la propia interfaz base y los paquetes exentos).
- Condición: su nombre simple termina en `Service` **y** residen en `..service..`.
- Mensaje: «la interfaz de servicio se llama <Entidad>Service y vive en service».
- Nota: `..service.impl..` es subpaquete de `..service..`, así que la ubicación también es válida para una interfaz auxiliar allí; la impl. la cubre C16.

**Cumplimiento.** ✅ CUMPLE.

### C18 — Repositorios: clases en `..db.repo..` terminan en `Repository` o `Listener`

**Decisión.** En `db/repo` solo hay repositorios (`*Repository`) y, excepcionalmente, listeners (`*Listener`).

**Verificación.**
- Sujeto: clases de `..db.repo..`, excluidos los paquetes exentos.
- Condición: su nombre simple termina en `Repository` **o** en `Listener`.
- Mensaje: «en db/repo solo hay repositorios (*Repository) y, excepcionalmente, listeners (*Listener)».

**Cumplimiento.** ✅ CUMPLE.

### C19 — Módulos Guice: `AxelorModule` ⇒ `*Module` en `..module..`

**Decisión.** Todo módulo Guice (subtipo de `AxelorModule`) se llama `<Subsistema>Module` y vive en `module/`.

**Verificación.**
- Sujeto: clases asignables a `com.axelor.app.AxelorModule` (excluida la propia clase base y los paquetes exentos).
- Condición: su nombre simple termina en `Module` **y** residen en `..module..`.
- Mensaje: «los módulos Guice se llaman <Subsistema>Module y viven en module/».

**Cumplimiento.** ✅ CUMPLE.

### C20 — DTOs: `*DTO` son `record` y residen en `..service..`

**Decisión.** Los DTOs del proyecto son records de Java y viven junto a la interfaz del servicio.

**Verificación.**
- Sujeto: clases cuyo nombre simple termina en `DTO`, excluidos los paquetes exentos.
- Condición: son records de Java (comprobable por asignabilidad a `java.lang.Record`) **y** residen en `..service..`.
- Mensaje: «los DTOs del proyecto son records de Java y viven junto a la interfaz del servicio».

**Cumplimiento.** ✅ CUMPLE.

---

# Categoría 4 — Inyección de dependencias (Guice)

### C21 — Un `ModelService` nunca se inyecta con `@Inject`

**Contexto.** Los `ModelService` se resuelven con `ModelServiceFactory.resolve(Entidad.class)`, nunca con `@Inject`. Inyectarlos los registraría dos veces y rompería la factoría.

**Decisión.** Ningún campo cuyo tipo sea un `ModelService` lleva `@Inject`.

**Verificación.**
- Sujeto: **campos** (no clases) cuyo tipo es asignable a `com.axelor.db.modelservice.ModelService`.
- Condición: ninguno está anotado con `@Inject` (ni `com.google.inject.Inject` ni `jakarta.inject.Inject`).
- Vacuidad: si no existe ningún campo de ese tipo, la regla se considera **cumplida** (no debe fallar por sujeto vacío).
- Mensaje (descripción de la regla, literal): «Ningún campo de tipo ModelService debe llevar @Inject (se usa ModelServiceFactory)».

**Cumplimiento.** ✅ CUMPLE.

---

# Categoría 5 — Reglas genéricas de higiene

Solo se incluyen reglas genéricas **seguras** para este proyecto (ver la lista de descartadas al final del fichero).

### C22 — No acceder a los streams estándar (`System.out` / `System.err`)

**Decisión.** Se usa logging, no salida por consola.

**Verificación.**
- Sujeto: todas las clases del ámbito de análisis.
- Condición: ninguna accede a los streams estándar (`System.out`, `System.err`, `Throwable.printStackTrace`). Usar la regla predefinida de higiene de ArchUnit para streams estándar.
- Exenciones: no se aplican en esta regla (es global; la regla predefinida no admite recortar el sujeto).
- Mensaje: el de la regla predefinida.

**Cumplimiento.** ❌ INCUMPLE (test congelado): usos de `System.out`/`System.err`/`printStackTrace()` repartidos por `base/infrastructure` y `base/util`. Limpiar progresivamente.

### C29 — La zona horaria es siempre `Convert.defaultZoneId`, nunca la de la JVM

**Contexto.** La zona de la JVM no es la de los centros: en un contenedor suele ser UTC y desplaza las fechas cerca de medianoche. La zona de la aplicación es la constante `Convert.defaultZoneId` (skill `k-code-quality-proyecto`, `proyecto.md`, «Zona horaria»).

**Decisión.** Toda fecha/hora «actual» y toda conversión entre un instante y una fecha/hora local se hace con `Convert.defaultZoneId`.

**Verificación.**
- Sujeto: todas las clases del ámbito de análisis, **incluidas** las de `..expedientes..` y `..tramites..` (no es una regla de estructura, así que la exención de esos paquetes no se aplica).
- Condición: ninguna llama a `java.time.ZoneId.systemDefault()`, a `java.util.TimeZone.getDefault()`, a `java.util.Calendar.getInstance()` sin argumentos ni al método `now()` **sin argumentos** de `LocalDate`, `LocalDateTime`, `LocalTime`, `ZonedDateTime`, `OffsetDateTime`, `OffsetTime`, `Year`, `YearMonth` o `MonthDay` (todos de `java.time`).
- Exenciones: la clase `com.educaflow.base.util.Convert`, dueña de la constante.
- Mensaje: `La zona horaria de la aplicación es Convert.defaultZoneId: usar now(Convert.defaultZoneId) / atZone(Convert.defaultZoneId) en vez de la zona de la JVM`.

**Cumplimiento.** ⚠️ cumplimiento previsible. Las expresiones `eval:` de las vistas XML no son bytecode y quedan fuera: en ellas la misma regla la recoge el skill `k-code-quality-proyecto`.

---

# Reglas genéricas deliberadamente NO incluidas

Decisiones de **no adoptar** estas reglas genéricas de higiene de ArchUnit, porque **chocan con prácticas documentadas** del proyecto y generarían falsos positivos masivos:

- **Prohibir inyección por campo** — el proyecto **usa** inyección por campo (`@Inject` en campos de controladores y servicios, p.ej. `ModelServiceFactory`). Es el patrón correcto aquí, no un antipatrón.
- **Prohibir lanzar excepciones genéricas** — `controladores.md` indica relanzar errores técnicos no esperados como `RuntimeException`; la regla los prohibiría, así que contradice el patrón.

# Fuera del alcance de ArchUnit

Las reglas de `k-secure-coding` son mayormente **de comportamiento**, no estructurales, y no se pueden verificar con ArchUnit (haría falta análisis de flujo de datos). Se citan como recordatorio, sin regla automatizable:

- Mass-assignment / `AllowProperties`: qué campos puede dictar el cliente por acción.
- Asignación incondicional de campos `servidor` en `*ServiceImpl.insert/update`.
- Autorización multicentro / IDOR (cada centro solo ve su información).
- Validación de adjuntos, inyección JPQL/SQL, log injection, manejo de secretos.

Para estas, la defensa vive en revisiones con `k-secure-coding` y en los tests E2E (`/sdd-debug-with-test-e2e-desc`), no en ArchUnit.