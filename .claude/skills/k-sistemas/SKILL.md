---
name: k-sistemas
description: Este Skill permite diseñar y generar la estructura de carpetas, ficheros y código Java y XML de un sistema o subsistema en el proyecto Axelor — incluye modelos de dominio XML, servicios ModelService/DefaultModelService, controladores con @CallMethod/ModelServiceFactory y sus referencias detalladas. Úsalo al crear o modificar un sistema o subsistema, un XML de `domains/`, una interfaz `*Service` o una `*ServiceImpl`, un `*Controller` o un repositorio personalizado, y al decidir si algo es sistema o subsistema.
---

# k-sistemas

Cubre cómo se construye un sistema o subsistema de `com.educaflow`: carpetas y paquetes, dominio XML, servicios y controladores.
Lo cargan el pipeline SDD, `developer-code-implementer` y los reviewers de código y de modelos al diseñar, escribir o revisar esas piezas.
Este `SKILL.md` solo es dueño de la estructura de carpetas/paquetes, de la decisión sistema vs subsistema y de la política de truncado al arrancar; todo lo demás vive en su fichero.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---------|--------------|-----------------|
| `modelos.md` | Entidades en XML de dominio: tipos de campo, relaciones, enumerados, herencia, finders y extra-code en repositorio y en dominio | Al crear o modificar cualquier XML de `domains/` |
| `servicios.md` | Interfaz `ModelService`, implementación `DefaultModelService`, constructor obligatorio, validaciones con `BusinessMessages`, DTOs, descubrimiento automático y cómo obtener otro servicio con `ModelServiceFactory` | Al crear o modificar la interfaz o la implementación de un servicio |
| `dto-insercion.md` | DTO de inserción: `record` con `requireNonNull`, `insert(DTO)`/`validateInsert(DTO)` | Cuando el alta necesita parámetros que no coinciden con la entidad |
| `controladores.md` | Tipos de método con `@CallMethod`, `ModelServiceFactory`, `ActionRequestHelper`, `ActionResponseHelper`, `AllowProperties` y señales de respuesta | Al crear o modificar cualquier controlador |
| `patrones-vistas.md` | Los cuatro patrones estructurales de vistas (maestro-detalle, fichero de menú, selector many-to-one, máquina de estados en form) | Decidir el patrón de vistas (paso 1 del workflow) o generar las vistas |
| `templates/service-impl.md` | Plantilla Java completa de una `*ServiceImpl` con sus bloques y headers | Crear una `*ServiceImpl` o reordenar sus bloques |
| `templates/controller.md` | Plantilla Java completa de un `*Controller` (acción, `validate<Operacion>` y headers) | Crear un `*Controller` nuevo o reordenar sus bloques |
| `references/models.md` | Atributos y elementos completos del modelo de dominio XML | Duda de sintaxis de dominio |
| `references/allocation-size.md` | `allocationSize`: tamaños, configuración global/por entidad, prioridad, alineación con la secuencia | Configurar `allocationSize` o el `INCREMENT BY` de una secuencia |
| `references/repositories.md` | Finders y extra-code en repositorios | Finders, extra-code o repositorio personalizado |
| `references/action-request.md` | Métodos públicos de `ActionRequest` | API completa de la petición desde un controlador |
| `references/action-response.md` | Métodos públicos de `ActionResponse` | API completa de la respuesta desde un controlador |
| `references/controller.md` | Estructura de controladores Axelor (referencia oficial) | Contraste con la doc oficial |
| `examples/domains.xml` | Ejemplo (con un trámite inventado, `MiTramite`) de modelo de dominio con entidad que extiende `Expediente` | Ejemplo de dominio |
| `examples/expediente.xml` | Modelo base `Expediente` con herencia `JOINED` | Ejemplo de herencia |
| `examples/tarea-firma.xml` | Ejemplo completo de dominio de un subsistema (`module`, `entity`, `enum`) | Ejemplo completo de fichero de dominio |
| `examples/estructuras.md` | Árboles resumidos de `firmas`, `registroentradasalida` y `sistemaeducativo`, con puntero al código real | Ver la estructura de un subsistema real al crear uno nuevo |

Schema de dominio (`domain-models.xsd`), fuente de verdad ante cualquier duda de atributos → `modelos.md`.

Skills hermanos:
- restricciones (`RES-`), validaciones (`VAL-`), reglas de negocio (`RN-`), reglas de UI (`RUI-`) y campos calculados (`CC-`) → `k-validaciones`;
- cualquier XML de `views/` → `k-vistas`;
- cualquier `data-init/` → `k-datainit`.

## Subsistema vs sistema

Un sistema y un subsistema son idénticos en estructura; la diferencia es conceptual:

- **Subsistema**: capacidad reutilizable por sistemas u otros subsistemas, que no desaparecería al eliminar un sistema concreto (p.ej. `firmas`, `notificaciones`, `common`, `tramitador`).
- **Sistema**: funcionalidad concreta para el usuario, no reutilizada, eliminable sin afectar al resto (p.ej. `actas`, `gestioncentro`).
- Los trámites y sus tipos de expediente **no son sistemas**: viven en `tramites/`, fuera de este skill.
  Su motor `subsystem/tramitador` es un subsistema, pero no se diseña ni se toca desde este skill → `k-tipo-expediente`.

## Reglas de dependencia

```
base/util  ←  base/infrastructure  ←  subsystem  ←  system
```

- Un **subsistema** puede depender de `base/` y de otros subsistemas (sin ciclos); **MUST NOT** depender de un sistema.
- Un **sistema** puede depender de `base/` y de subsistemas; **MUST NOT** depender de otro sistema.

## Raíz de cada capa

| Capa                | Paquete Java                        | Ruta de ficheros       |
|---------------------|-------------------------------------|------------------------|
| base/util           | `com.educaflow.base.util`           | `base/util/`           |
| base/infrastructure | `com.educaflow.base.infrastructure` | `base/infrastructure/` |
| subsystem           | `com.educaflow.subsystem.<nombre>`  | `subsystem/<nombre>/`  |
| system              | `com.educaflow.system.<nombre>`     | `system/<nombre>/`     |

## Estructura interna

```
<nombre>/
├── domains/            ← modelos de datos (XML de Axelor)
├── service/            ← interfaz del servicio + DTOs + interfaces de callback
│   └── impl/           ← implementación del servicio
├── db/                 ← repositorios JPA y listeners (generados o escritos a mano)
│   └── repo/
├── controller/         ← controladores Axelor (@CallMethod), si los hay
├── module/             ← módulo Guice (solo si hay bindings que no descubre ModelServiceFactory)
├── views/              ← vistas XML de Axelor (grids, formularios, actions)
├── documentospdf/      ← plantillas PDF propias del sistema/subsistema (opcional)
└── data-init/          ← datos iniciales de BD propios del sistema/subsistema (ver k-datainit)
    └── input/
```

### `domains/`

- XML de dominio (namespace `domain-models`) → `modelos.md` §"Reglas generales"; el build genera las clases en `db/`, que no se editan.
- También puede contener diagramas (`.plantuml`, `.png`).

### `service/`

- La interfaz `MiEntidadService.java`, los DTOs de inserción si hacen falta (`MiEntidadInsertDTO.java`, record → `dto-insercion.md`) y las interfaces de callback (p.ej. `TareaFirmaNotifier.java`).
- `impl/` con `MiEntidadServiceImpl.java`.
- Nombre exacto `<Entidad>ServiceImpl`, descubrimiento por `ModelServiceFactory` sin módulo Guice y prohibición del prefijo `Default` → `servicios.md` §"Descubrimiento automático — sin registro en módulo".

### `db/`

- Reservada a las clases generadas por el build, que **MUST NOT** editarse a mano.
- `db/repo/` sí se edita para un **repository personalizado** (hereda de `Abstract<Entidad>Repository`) o un **listener JPA**.
- Sin repositorios ni listeners propios, la carpeta puede existir vacía con un `.gitkeep`.
- **CRITICAL** con un repository personalizado en `db/repo/`, el `<entity>` de `domains/<Entidad>.xml` **MUST** llevar `repository="abstract"`: así la clase personalizada es la única implementación concreta, sin colisión de binding.
  - ✅ CORRECTO: `<entity name="Persona" repository="abstract">` + `class PersonaRepository extends AbstractPersonaRepository { … }`
  - ❌ INCORRECTO: `<entity name="Persona">` + `class PersonaRepository extends AbstractPersonaRepository { … }` (Axelor genera también `PersonaRepository` por defecto; colisión)
  - ❌ INCORRECTO: `<entity name="Persona" repository="none">` + repository personalizado (no se genera `AbstractPersonaRepository`; no hay de qué heredar)
- Sin repository personalizado **MUST NOT** poner `repository="abstract"`. Detalle del atributo → `references/repositories.md`.
- Consultas JPA (`.all().filter().bind().fetch*()`) en el repositorio, nunca inline en el servicio → `servicios.md` §"Las consultas con filtros van en el repositorio, nunca en el servicio".
- La lógica de negocio **MUST NOT** ir en un listener: va en el servicio con `fireActionRule_*` llamados desde `insert()`/`update()`/`remove()`.
  Listeners JPA solo para casos técnicos (auditoría externa, sincronización con terceros); en duda, servicio.
- Finders, extra-code y repositorio personalizado → `modelos.md` y `references/repositories.md`.

### `controller/`

- Clases con métodos `@CallMethod` que delegan en los servicios; solo existen si las vistas necesitan lógica disparada por botones o eventos de formulario.
- Paquete `com.educaflow.{layer}.{nombre}.controller` (singular).
  - ✅ CORRECTO: `com.educaflow.subsystem.firmas.controller`
  - ❌ INCORRECTO: `com.educaflow.subsystem.firmas.controllers` (el paquete va en singular)

### `module/`

- Solo para bindings que `ModelServiceFactory` no descubre (servicios que no son `ModelService`, implementaciones de terceros, decoradores, infraestructura).
- **CRITICAL** **MUST NOT** crearse un módulo Guice para registrar un `ModelService` → `servicios.md` §"Descubrimiento automático — sin registro en módulo".
- `module/<Subsistema>Module.java` extiende `com.axelor.app.AxelorModule` y Axelor lo carga solo: **MUST NOT** hacerse `install(new <Subsistema>Module())` en `SecretariaVirtualModule` ni en otro sitio.
  Un paso de diseño o implementación que diga "registrar el módulo en `SecretariaVirtualModule`" es incorrecto: omítelo.
  - ✅ CORRECTO: `module/NotificacionesModule.java` con `class NotificacionesModule extends AxelorModule`, sin ningún `install`
  - ❌ INCORRECTO: `install(new NotificacionesModule())` en `SecretariaVirtualModule` (Axelor ya carga solo todo `AxelorModule`)

### `views/`

- XML de vistas (namespace `object-views`); cada fichero contiene el grid, el form, sus paneles auxiliares y las acciones de su `<action-view>`.
- **LIMIT**: 1 `<action-view>` por fichero, aunque compartan campos o acciones: evolucionan de forma independiente.
- Cuántos `<action-view>` necesita una entidad lo decide el diseño (por estado, tipo de usuario, caso de uso…); cada uno en su propio fichero.
- Nombre del fichero (`{Variante}-{Entidad}.xml`), prefijos de acción y menús → `k-vistas` (`VAR-1.2`, `VAR-1.3`).

### `documentospdf/` (opcional)

Definiciones de documentos PDF (normalmente `.xml`) y recursos gráficos para generar documentos desde el servicio; se cargan como recursos del classpath.

### `data-init/`

- **CRITICAL** si el sistema/subsistema define la tabla principal de unos datos iniciales, **MUST** crear su propia `data-init/` (`input-config.xml` + `input/*.xml`) con ellos y sus permisos en `input/auth-<nombresistema>.xml`; **MUST NOT** dejarlos en la global `src/main/resources/data-init/` → `k-datainit`.

## Ejemplos

Para ver la estructura de un subsistema real al crear uno nuevo → `examples/estructuras.md`.

## Advertencia importante

**MUST NOT** usar como referencia el código de `expedientes`: sigue una arquitectura distinta al resto del proyecto.

## Workflow para crear un sistema o subsistema

1. **Decide el patrón estructural** de vistas a aplicar (→ `patrones-vistas.md` y skill `k-vistas`).
2. **Genera o modifica el dominio** → `modelos.md`.
3. **Genera o modifica los servicios** → `servicios.md`.
4. **Genera o modifica los controladores** → `controladores.md`.
5. **Genera o modifica las vistas** → skill `k-vistas`.
6. **Verifica la coherencia** entre todas las referencias (menuitems → actions → vistas → modelo).

## Política de truncado al arrancar

- **MUST NOT** haber ninguna tabla excluida del truncado que tenga un `many-to-one`/`one-to-one` hacia una tabla truncada: el `TRUNCATE TABLE <tabla> CASCADE` del arranque en desarrollo la vaciaría sin avisar.
  Lo vigila **`src/test/java/com/educaflow/secretariavirtual/startup/TablasExcluidasDelTruncadoTest.java`**.
- Qué tablas se truncan, se excluyen o se incluyen (`PREFIJOS_TRUNCADOS`, `TABLAS_EXCLUIDAS`, `TABLAS_INCLUIDAS`, `seTrunca(tableName)`) → `src/main/java/com/educaflow/secretariavirtual/startup/DataBaseStartup.java`.
