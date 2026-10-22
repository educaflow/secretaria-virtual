---
name: k-sistemas
description: Este Skill permite diseñar y generar la estructura de carpetas, ficheros y código Java y XML de un sistema o subsistema en el proyecto Axelor — incluye modelos de dominio XML, servicios ModelService/DefaultModelService, controladores con @CallMethod/ModelServiceFactory y sus referencias detalladas.
---

# Sistemas y Subsistemas

Este `SKILL.md` es el índice: solo es dueño de la estructura de carpetas/paquetes de un sistema o subsistema y de la decisión sistema vs subsistema.
Todo lo demás vive en su fichero.

## Ficheros de este skill

| Fichero | Contenido | Cuándo cargarlo |
|---------|-----------|-----------------|
| `modelos.md` | Entidades en XML de dominio: tipos de campo, relaciones, enumerados, herencia, finders y extra-code en repositorio y en dominio | Al crear o modificar cualquier XML de `domains/` |
| `servicios.md` | Interfaz `ModelService`, implementación `DefaultModelService`, constructor obligatorio, validaciones con `BusinessMessages`, DTOs, descubrimiento automático y cómo obtener otro servicio con `ModelServiceFactory` | Al crear o modificar la interfaz o la implementación de un servicio |
| `controladores.md` | Tipos de método con `@CallMethod`, `ModelServiceFactory`, `ActionRequestHelper`, `ActionResponseHelper`, `AllowProperties` y señales de respuesta | Al crear o modificar cualquier controlador |
| `references/models.md` | Atributos y elementos completos del modelo de dominio XML | Duda de sintaxis de dominio |
| `references/repositories.md` | Finders y extra-code en repositorios | Finders, extra-code o repositorio personalizado |
| `references/ActionRequest.md`, `references/ActionResponse.md` | Métodos públicos de `ActionRequest` y `ActionResponse` | API completa desde un controlador |
| `references/action-method.md` | Sintaxis de `<action-method>` para llamar controladores desde vistas | Enlazar una vista con un controlador |
| `references/controller.md` | Estructura de controladores Axelor (referencia oficial) | Contraste con la doc oficial |
| `examples/domains.xml` | Ejemplo (con un trámite inventado, `MiTramite`) de modelo de dominio con entidad que extiende `Expediente` | Ejemplo de dominio |
| `examples/Expediente.xml` | Modelo base `Expediente` con herencia `JOINED` | Ejemplo de herencia |
| `examples/TareaFirma.xml` | Ejemplo completo de dominio de un subsistema (`module`, `entity`, `enum`) | Ejemplo completo de fichero de dominio |
| `examples/estructuras.md` | Árboles reales de `firmas`, `registroentradasalida` y `sistemaeducativo` | Ver la estructura de un subsistema real al crear uno nuevo |
| `patrones-vistas.md` | Los cuatro patrones estructurales de vistas (maestro-detalle, fichero de menú, selector many-to-one, máquina de estados en form) | Decidir el patrón de vistas (paso 3 del workflow) o generar las vistas |
| `plantillas/service-impl.md` | Plantilla Java completa de una `*ServiceImpl` con sus bloques y headers | Crear una `*ServiceImpl` o reordenar sus bloques |
| `dto-insercion.md` | DTO de inserción: `record` con `requireNonNull`, `insert(DTO)`/`validateInsert(DTO)` | Cuando el alta necesita parámetros que no coinciden con la entidad |
| `references/allocation-size.md` | `allocationSize`: tamaños, configuración global/por entidad, prioridad, alineación con la secuencia | Configurar `allocationSize` o el `INCREMENT BY` de una secuencia |

Schema de dominio (`domain-models.xsd`), fuente de verdad ante cualquier duda de atributos → `modelos.md`.

Skills hermanos:
- validaciones (`V-XXX`), reglas de negocio (`R-XXX`) y reglas de UI (`U-XXX`) → `k-validaciones`;
- cualquier XML de `views/` → `k-vistas`;
- cualquier `data-init/` → `k-datainit`.

## Subsistema vs sistema

Un sistema y un subsistema son idénticos en estructura; la diferencia es conceptual:

- **Subsistema**: capacidad reutilizable por sistemas u otros subsistemas, que no desaparecería al eliminar un sistema concreto (p.ej. `firmas`, `correos`, `common`, `tramitador`).
- **Sistema**: funcionalidad concreta para el usuario, no reutilizada, eliminable sin afectar al resto (p.ej. `actas`, `gestioncentro`).
- Los trámites y sus tipos de expediente **no son sistemas**: viven en `tramites/`, fuera de este skill.
  Su motor `subsystem/tramitador` es un subsistema, pero no se diseña ni se toca desde este skill → `k-tipo-expediente`.

## Reglas de dependencia

```
base/util  ←  base/infrastructure  ←  subsystem  ←  system
```

- Un **subsistema** puede depender de `base/` y de otros subsistemas (sin ciclos). Nunca de un sistema.
- Un **sistema** puede depender de `base/` y de subsistemas. **Nunca de otro sistema.**

## Raíz de cada capa

| Capa                | Paquete Java                        | Ruta de ficheros       |
|---------------------|-------------------------------------|------------------------|
| base/util           | `com.educaflow.base.util`           | `base/util/`           |
| base/infrastructure | `com.educaflow.base.infrastructure` | `base/infrastructure/` |
| subsystem           | `com.educaflow.subsystem.<nombre>`  | `subsystem/<nombre>/`  |
| system              | `com.educaflow.system.<nombre>`     | `system/<nombre>/`     |

## Estructura interna

Sistemas y subsistemas comparten la misma estructura de carpetas:

```
<nombre>/
├── domains/            ← modelos de datos (XML de Axelor)
├── service/            ← interfaz del servicio + DTOs + interfaces de callback
│   └── impl/           ← implementación del servicio
├── db/                 ← repositorios JPA y listeners (generados o escritos a mano)
│   └── repo/
├── controller/         ← controladores Axelor (@CallMethod), si los hay
├── module/             ← módulo Guice (solo si hay bindings que no descubre ModelServiceFactory)
├── views/              ← vistas XML de Axelor (grids, formularios, actions, menuitems inline)
├── documentospdf/      ← plantillas PDF propias del sistema/subsistema (opcional)
└── data-init/          ← datos iniciales de BD propios del sistema/subsistema (ver k-datainit)
    └── input/
```

### `domains/`

- Un XML por entidad (namespace `domain-models`); el build genera las clases en `db/`, que no se editan.
- También puede contener diagramas (`.plantuml`, `.png`).

### `service/`

- La interfaz `MiEntidadService.java`, los DTOs de inserción si hacen falta (`MiEntidadInsertDTO.java`, record → `dto-insercion.md`) y las interfaces de callback (p.ej. `TareaFirmaNotifier.java`).
- `impl/` con `MiEntidadServiceImpl.java`.
- Nombre exacto `<Entidad>ServiceImpl`, descubrimiento por `ModelServiceFactory` sin módulo Guice y prohibición del prefijo `Default` → `servicios.md` §"Descubrimiento automático — sin registro en módulo".

### `db/`

- Reservada a las clases generadas por el build. **No se editan manualmente.**
- `db/repo/` sí se edita para un **repository personalizado** (hereda de `Abstract<Entidad>Repository`) o un **listener JPA**.
- Sin repositorios ni listeners propios, la carpeta puede existir vacía con un `.gitkeep`.
- **CRITICAL** con un repository personalizado en `db/repo/`, el `<entity>` de `domains/<Entidad>.xml` **MUST** llevar `repository="abstract"`: así la clase personalizada es la única implementación concreta, sin colisión de binding.
  - ✅ CORRECTO: `<entity name="Persona" repository="abstract">` + `class PersonaRepository extends AbstractPersonaRepository { … }`
  - ❌ INCORRECTO: `<entity name="Persona">` + `class PersonaRepository extends AbstractPersonaRepository { … }` (Axelor genera también `PersonaRepository` por defecto; colisión)
  - ❌ INCORRECTO: `<entity name="Persona" repository="none">` + repository personalizado (no se genera `AbstractPersonaRepository`; no hay de qué heredar)
- Sin repository personalizado **MUST NOT** poner `repository="abstract"`. Detalle del atributo → `references/repositories.md`.
- Consultas JPA (`.all().filter().bind().fetch*()`) en el repositorio, nunca inline en el servicio → `servicios.md` §"Las consultas con filtros van en el repositorio, nunca en el servicio".
- La lógica de negocio **NUNCA va en un listener**: va en el servicio con `fireActionRule_*` llamados desde `insert()`/`update()`/`remove()`.
  Listeners JPA solo para casos técnicos (auditoría externa, sincronización con terceros); en duda, servicio.
- Finders, extra-code y repositorio personalizado → `modelos.md` y `references/repositories.md`.

### `controller/`

- Clases con métodos `@CallMethod` que delegan en los servicios; solo existen si las vistas necesitan lógica disparada por botones o eventos de formulario.
- Paquete `com.educaflow.{layer}.{nombre}.controller` (singular).

### `module/`

- Solo para bindings que `ModelServiceFactory` no descubre (servicios que no son `ModelService`, implementaciones de terceros, decoradores, infraestructura).
- **CRITICAL** NUNCA un módulo Guice para registrar un `ModelService` → `servicios.md` §"Descubrimiento automático — sin registro en módulo".
- `module/<Subsistema>Module.java` extiende `com.axelor.app.AxelorModule` y Axelor lo carga solo: **NUNCA** `install(new <Subsistema>Module())` en `SecretariaVirtualModule` ni en otro sitio.
  Un paso de diseño o implementación que diga "registrar el módulo en `SecretariaVirtualModule`" es incorrecto y se omite.

### `views/`

- XML de vistas (namespace `object-views`); cada fichero contiene el grid, el form, sus paneles auxiliares y todas las acciones que necesita **un único `<action-view>`**.
- **REGLA ARQUITECTÓNICA — un `<action-view>` por fichero**, aunque compartan campos o acciones: evolucionan de forma independiente.
- Cuántos `<action-view>` necesita una entidad lo decide el diseño (por estado, tipo de usuario, caso de uso…); cada uno en su propio fichero.
- Nombre de fichero: `<NombreEntidad>-<discriminador>.xml`, con prefijo de acción `{Discriminador}@…` (p.ej. `Pendiente@…`); la variante `Main@…` va en `<NombreEntidad>.xml`.
- Excepción: `Ref@…-grid` + `Ref@…-form` van juntas en `<NombreEntidad>-ref.xml` (→ `k-vistas`).
- `i18n_es.csv` e `i18n_ca.csv` los genera el build: **no se crean a mano**.

### `documentospdf/` (opcional)

Plantillas PDF (`.pdf`, `.odt`) y recursos gráficos para generar documentos desde el servicio; se cargan como recursos del classpath.

### `data-init/`

- **CRITICAL** si el sistema/subsistema define la tabla principal de unos datos iniciales, **MUST** crear su propia `data-init/` (`input-config.xml` + `input/*.xml`) con ellos y sus permisos en `input/auth-<nombresistema>.xml`; **MUST NOT** dejarlos en la global `src/main/resources/data-init/` → `k-datainit`.

## Ejemplos

→ `examples/estructuras.md` (cárgalo cuando quieras ver la estructura de un subsistema real como ejemplo al crear uno nuevo).

## Advertencia importante

**NUNCA uses como referencia el código de `expedientes`**: sigue una arquitectura distinta al resto del proyecto.

## Workflow para crear un sistema o subsistema

1. **Analiza** qué hay que crear: dominio, servicios, controladores, vistas, menús.
2. **Lee los ficheros existentes** antes de generar nada: modelo, vistas del sistema o subsistema, menús, etc.
3. **Decide el patrón estructural** de vistas a aplicar (→ `patrones-vistas.md` y skill `k-vistas`).
4. **Genera o modifica el dominio** → `modelos.md`.
5. **Genera o modifica los servicios** → `servicios.md`.
6. **Genera o modifica los controladores** → `controladores.md`.
7. **Genera o modifica las vistas** → skill `k-vistas`.
8. **Verifica la coherencia** entre todas las referencias (menuitems → actions → vistas → modelo).

## Patrones estructurales de vistas

→ `patrones-vistas.md` (cárgalo cuando decidas el patrón estructural de vistas —paso 3 del workflow— o generes las vistas del sistema).

## Política de truncado al arrancar

- **REGLA — ninguna tabla excluida del truncado puede tener un `many-to-one`/`one-to-one` hacia una tabla truncada**: el `TRUNCATE TABLE <tabla> CASCADE` del arranque en desarrollo la vaciaría sin avisar.
  Lo vigila **`src/test/java/com/educaflow/secretariavirtual/startup/TablasExcluidasDelTruncadoTest.java`**.
- Qué tablas se truncan, se excluyen o se incluyen (`PREFIJOS_TRUNCADOS`, `TABLAS_EXCLUIDAS`, `TABLAS_INCLUIDAS`, `seTrunca(tableName)`) → `src/main/java/com/educaflow/secretariavirtual/startup/DataBaseStartup.java`.
