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

Fuente de verdad del schema de dominio ante cualquier duda sobre si un atributo existe o qué valores acepta: `../axelor-open-platform/axelor-core/src/main/resources/domain-models.xsd` (→ `modelos.md`).

Skills hermanos:
- validaciones (`V-XXX`), reglas de negocio (`R-XXX`) y reglas de UI (`U-XXX`) → `k-validaciones`;
- cualquier XML de `views/` → `k-vistas`;
- cualquier `data-init/` → `k-datainit`.

## Subsistema vs sistema

Un sistema y un subsistema son técnicamente idénticos en estructura; la diferencia es conceptual:

- **Subsistema**: capacidad reutilizable (no necesariamente) por múltiples sistemas o por otros subsistemas; no desaparecería si se eliminara un sistema concreto.
  Ejemplos reales del proyecto: `firmas`, `registroentradasalida`, `sistemaeducativo`, `common`, `tramitador` (motor de tramitación de expedientes que usan los trámites), `security`, `correos`, `notificaciones`, `sms`, `criptografia`, `registrousuario`.
- **Sistema**: funcionalidad concreta ofrecida al usuario; no necesita ser reutilizada por nadie y se eliminaría sin afectar al resto.
  Ejemplos: `actas`, `gestioncentro`.
- Los trámites y sus tipos de expediente **no son sistemas**: viven en `tramites/` con arquitectura propia, fuera de este skill.
  Su motor `subsystem/tramitador` sí es un subsistema, pero no se diseña ni se toca desde este skill: lo documenta el skill **`k-tipo-expediente`**.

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

- Ficheros XML de definición de entidades Axelor (namespace `domain-models`), un fichero por entidad; el build genera las clases Java correspondientes en `db/` (no se editan manualmente).
- También puede contener diagramas de modelo (`.plantuml`, `.png`).

### `service/`

- La **interfaz** del servicio `MiEntidadService.java`, los **DTOs de inserción** si son necesarios (`MiEntidadInsertDTO.java`, record Java) y las **interfaces de callback** si las hay (p.ej. `TareaFirmaNotifier.java`).
- La subpaquete `impl/` con la **implementación** `MiEntidadServiceImpl.java`.
- Nombre exacto `<Entidad>ServiceImpl`, descubrimiento por `ModelServiceFactory` sin módulo Guice y prohibición del prefijo `Default` → `servicios.md` §"Descubrimiento automático — sin registro en módulo".

### `db/`

- Reservada a las clases generadas por el build a partir de los XML de `domains/`. **No se editan manualmente.**
- `db/repo/` sí se edita manualmente cuando se necesita un **repository personalizado** (hereda de `Abstract<Entidad>Repository` para añadir queries propias) o un **listener JPA**.
- Si no hay repositorios ni listeners propios, la carpeta puede existir vacía con un `.gitkeep`.
- **CRITICAL** al crear un repository personalizado en `db/repo/`, el `<entity>` correspondiente en `domains/<Entidad>.xml` **MUST** llevar `repository="abstract"`.
  Motivo: así Axelor genera solo `Abstract<Entidad>Repository` y la clase personalizada es la única implementación concreta, sin colisión de binding.
  - ✅ CORRECTO: `<entity name="Persona" repository="abstract">` + `class PersonaRepository extends AbstractPersonaRepository { … }`
  - ❌ INCORRECTO: `<entity name="Persona">` + `class PersonaRepository extends AbstractPersonaRepository { … }` (Axelor genera también `PersonaRepository` por defecto; colisión)
  - ❌ INCORRECTO: `<entity name="Persona" repository="none">` + repository personalizado (no se genera `AbstractPersonaRepository`; no hay de qué heredar)
- Si **no** hay repository personalizado, **MUST NOT** poner `repository="abstract"`: déjalo en su valor por defecto. Detalle del atributo → `references/repositories.md`.
- Las consultas JPA (`.all().filter().bind().fetch*()`) van en el repositorio, nunca inline en el servicio → `servicios.md` §"Las consultas con filtros van en el repositorio, nunca en el servicio".
- La lógica de negocio **NUNCA va en un listener**: va siempre en el servicio mediante métodos `fireActionRule_*` llamados desde `insert()`/`update()`/`remove()`.
  Los listeners JPA solo para casos técnicos muy específicos (auditoría externa, sincronización con sistemas de terceros); si tienes dudas, usa el servicio.
- Finders, extra-code y repositorio personalizado → `modelos.md` y `references/repositories.md`.

### `controller/`

- Clases con métodos `@CallMethod` que delegan en los servicios. Solo existen si las vistas necesitan lógica disparada por botones o eventos de formulario.
- Convención de paquete: `com.educaflow.{layer}.{nombre}.controller` (singular).

### `module/`

- Solo cuando hay bindings que `ModelServiceFactory` no puede descubrir por convención (servicios que no son `ModelService`, implementaciones de terceros, decoradores, servicios de infraestructura).
- **CRITICAL** NUNCA crear un módulo Guice para registrar un `ModelService`: la factoría lo descubre por nombre → `servicios.md` §"Descubrimiento automático — sin registro en módulo".
  Motivo: el servicio quedaría registrado dos veces y rompería la factoría.
- `module/<Subsistema>Module.java` extiende `com.axelor.app.AxelorModule`; Axelor carga todos los `AxelorModule` del classpath al arrancar, así que **NUNCA** se añade `install(new <Subsistema>Module())` en `SecretariaVirtualModule` ni en ningún otro sitio.
  Cualquier paso de diseño o implementación que diga "registrar el módulo en `SecretariaVirtualModule`" es incorrecto y se omite.

### `views/`

- Ficheros XML de vistas Axelor (namespace `object-views`). Cada fichero contiene un grid, un form, sus paneles auxiliares y todas las acciones (`action-group`, `action-method`, `action-record`, `action-attrs`, `action-validate`, `action-condition`) que necesita **un único `<action-view>`**.
- **REGLA ARQUITECTÓNICA — un `<action-view>` por fichero**, aunque dos `<action-view>` de la misma entidad compartan campos o acciones.
  Motivo: evolucionan de forma independiente, y juntos generan ramas de `showIf`/`groups`/`if` cruzadas difíciles de mantener.
- Cuántos `<action-view>` necesita una entidad lo decide el diseño o análisis (uno por estado, por tipo de usuario, por caso de uso o cualquier combinación); **sea cual sea el número, cada uno va en su propio fichero**.
- Nombre de fichero: `<NombreEntidad>-<discriminador>.xml`, y la acción lleva el prefijo de variante `{Discriminador}@…` (p.ej. `Pendiente@…`); la variante `Main@…` va simplemente en `<NombreEntidad>.xml`.
- Excepción: las vistas de referencia `Ref@…-grid` + `Ref@…-form` viven juntas en `<NombreEntidad>-ref.xml` (ver `k-vistas`), porque no abren un `<action-view>` propio.
- `i18n_es.csv` e `i18n_ca.csv` los genera el build: **no se crean a mano**.

### `documentospdf/` (opcional)

Plantillas PDF (`.pdf`, `.odt`) y recursos gráficos (`.png`, logos) para generar documentos PDF desde el servicio; se cargan como recursos del classpath.

### `data-init/`

- Opcional **solo si el sistema/subsistema no necesita datos iniciales**; en cuanto los necesite, su carga es **OBLIGATORIA aquí**.
- **CRITICAL** el sistema/subsistema que **define la tabla principal** que usa unos datos **MUST** crear su **propia** `data-init/` en su raíz con esos datos; **MUST NOT** dejarlos en la global `src/main/resources/data-init/`.
  Ejemplo: `Cargo`/`TipoUsuario` (de `subsystem/common`) llevan sus `cargos.xml`/`tiposUsuario.xml` en `subsystem/common/data-init/`.
- `input-config.xml` (manifiesto de binding) e `input/*.xml` (los registros).
- **CRITICAL** los permisos van en `input/auth-<nombresistema>.xml` **dentro de este `data-init/`**; **MUST NOT** mezclarse en la global.

## Ejemplos

### `subsystem/firmas`

```
firmas/
├── domains/
│   ├── TareaFirma.xml
│   └── DocumentoFirma.xml
├── service/
│   ├── TareaFirmaService.java          ← interfaz
│   ├── DatosFirma.java            ← record DTO de entrada
│   ├── FirmaNotifier.java         ← interfaz de callback
│   └── impl/
│       └── TareaFirmaServiceImpl.java
├── db/                            ← (vacío, repos generados por Axelor)
├── module/
│   └── FirmasModule.java
├── controller/
│   └── TareaFirmaController.java
└── views/
    ├── firma-pendiente.xml
    ├── firma-firmado.xml
    ├── firma-rechazado.xml
    └── firma-todos.xml
```

### `subsystem/registroentradasalida`

```
registroentradasalida/
├── domains/
│   ├── RegistroEntrada.xml
│   └── RegistroSalida.xml
├── service/
│   ├── RegistroEntradaService.java
│   ├── RegistroEntradaInsertDTO.java
│   ├── RegistroSalidaService.java
│   ├── RegistroSalidaInsertDTO.java
│   ├── PersonaRegistro.java       ← record DTO
│   └── impl/
│       ├── RegistroEntradaServiceImpl.java
│       └── RegistroSalidaServiceImpl.java
├── db/
│   └── repo/
│       ├── RegistroEntradaRepository.java
│       ├── RegistroEntradaListener.java   ← EXCEPCIÓN: auditoría hacia sistema externo (no es el patrón habitual)
│       ├── RegistroSalidaRepository.java
│       └── RegistroSalidaListener.java    ← EXCEPCIÓN: auditoría hacia sistema externo (no es el patrón habitual)
├── documentospdf/
│   └── registro_entrada_plantilla.pdf
└── views/
    ├── registro_entrada.xml
    └── registro_salida.xml
```

### `subsystem/sistemaeducativo`

```
sistemaeducativo/
├── domains/
│   ├── LeyEducativa.xml
│   ├── Nivel.xml
│   ├── Grado.xml
│   ├── FamiliaProfesional.xml
│   ├── Ciclo.xml
│   ├── Curso.xml
│   ├── CursoModulo.xml
│   └── Modulo.xml
├── service/
│   ├── LeyEducativaService.java
│   └── impl/
│       └── LeyEducativaServiceImpl.java
├── controller/
│   └── LeyEducativaController.java
└── views/
    ├── LeyEducativa.xml
    ├── Nivel.xml
    ├── Grado.xml
    ├── FamiliaProfesional.xml
    ├── Ciclo.xml
    ├── Curso.xml
    ├── CursoModulo.xml
    └── Modulo.xml
```

## Advertencia importante

**NUNCA uses como referencia el código de `expedientes`**: sigue una arquitectura ligeramente distinta al resto del proyecto y tomarlo como ejemplo llevaría a implementaciones incorrectas.

## Workflow para crear un sistema o subsistema

1. **Analiza** qué hay que crear: dominio, servicios, controladores, vistas, menús.
2. **Lee los ficheros existentes** antes de generar nada: modelo, vistas del sistema o subsistema, menús, etc.
3. **Decide el patrón estructural** de vistas a aplicar (ver skill `k-vistas`).
4. **Genera o modifica el dominio** → `modelos.md`.
5. **Genera o modifica los servicios** → `servicios.md`.
6. **Genera o modifica los controladores** → `controladores.md`.
7. **Genera o modifica las vistas** → skill `k-vistas`.
8. **Verifica la coherencia** entre todas las referencias (menuitems → actions → vistas → modelo).

## Patrones estructurales de vistas

### Patrón 1 — Maestro-Detalle

Cuando una entidad tiene una relación `one-to-many` que se edita inline, usa `<panel-related>`:

- El form padre incluye `<panel-related field="coleccion" form-view="..." grid-view="..."/>` — **siempre con los dos atributos**.
- El form hijo lleva `onNew="subsys{X}.Main@{Padre}.{Hijo}-onNew-action"` para inicializar la referencia al padre.
- La `action-record` del `onNew` asigna `__parent__` al campo de relación inversa:
  ```xml
  <action-record name="subsysActas.Main@Acta.CalificacionAlumno-onNew-action"
                 model="...CalificacionAlumno">
      <field name="acta" expr="eval: __parent__"/>
  </action-record>
  ```
- Si hay varias colecciones, agrúpalas dentro de `<panel-tabs>`.
- El patrón aplica en cualquier profundidad: cada nivel tiene su `panel-related`, su form hijo con `onNew` y su `action-record` que asigna `__parent__`. El nombre de la vista refleja todos los niveles: `subsysSistemaEducativo.Main@Ciclo.Curso.CursoModulo-grid`.

Para los marcadores (Processing Instructions) que separan las vistas y las secciones de acciones, consultar el skill `k-vistas` (sección "Marcadores de bloque y sección (Processing Instructions)").

### Patrón 2 — Fichero de menú

- El fichero de menú (`secretariavirtual/menus/{NNN}_menuitem_{nombre}.xml`) contiene **solo `<menuitem>`**.
- La `<action-view>` que abre la vista vive en el fichero de vistas del subsistema/sistema, no en el de menú.
- El menuitem raíz no tiene `action`, solo `title` y `order`.
- Los menuitems hijo apuntan a la `action-view` definida en el fichero de vistas.

### Patrón 3 — Selector en campos many-to-one

```xml
<!-- Abre un grid de búsqueda específico al seleccionar -->
<field name="familiaProfesional"
       grid-view="subsysSistemaEducativo.Ref@FamiliaProfesional-grid" />

<!-- Con filtro adicional sobre los valores elegibles -->
<field name="grado"
       grid-view="subsysSistemaEducativo.Ref@Grado-grid"
       domain="(self.code='D' OR self.code='E')" />

<!-- Con vista readonly al abrir el registro seleccionado -->
<field name="ciclo"
       grid-view="subsysSistemaEducativo.Ref@Ciclo-grid"
       form-view="subsysSistemaEducativo.Ref@Ciclo-form" />
```

- `grid-view` → abre el grid `Ref@…-grid` en lugar del por defecto al pulsar la lupa.
- `domain` → filtra los registros elegibles (SQL WHERE sobre `self`).
- `form-view` → al hacer clic sobre el registro ya seleccionado, abre esa vista. Usa `Ref@…-form` cuando el campo debe ser solo lectura al navegar.

### Patrón 4 — Máquina de estados en un form

- El form tiene un campo `<field name="pasoActual" showIf="false" />` que define el estado actual.
- Se crean paneles con `showIf="pasoActual=='paso1Inicio'"` para mostrar/ocultar según el estado.
- Se crean `action-record` que asignan `pasoActual` al nuevo estado (van en la sección de acciones básicas).
- El form tiene `onLoad="subsys{X}.{Estado}@{Entidad}-set-pasoActual-{pasoInicial}-action"` para inicializar al primer paso al abrir el formulario.

## Política de truncado al arrancar

Al arrancar (en desarrollo) se vacían tablas con `TRUNCATE TABLE <tabla> CASCADE`, y el CASCADE arrastra a toda tabla con una FK hacia una tabla truncada, esté o no excluida.

- **REGLA — ninguna tabla excluida puede apuntar a una truncada:** si una entidad de una tabla excluida ganara un `many-to-one`/`one-to-one` hacia una entidad de tabla truncada, el CASCADE la vaciaría en cada arranque sin avisar.
  Lo vigila el test **`src/test/java/com/educaflow/secretariavirtual/startup/TablasExcluidasDelTruncadoTest.java`**.
- Qué tablas se truncan, se excluyen o se incluyen (constantes `PREFIJOS_TRUNCADOS`, `TABLAS_EXCLUIDAS`, `TABLAS_INCLUIDAS` y el método `seTrunca(tableName)`, fuente del test) → `src/main/java/com/educaflow/secretariavirtual/startup/DataBaseStartup.java`.
