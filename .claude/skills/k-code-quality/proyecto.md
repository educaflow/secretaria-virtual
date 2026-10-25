# Reglas específicas del proyecto

## Índice

- Formato de código: una unidad sintáctica por línea
- Controladores Axelor
- Fronteras entre subsistemas
- Capa de servicio
- DI y módulos Guice
- Las invariantes del modelo se declaran en el modelo
- Zona horaria
- Análisis estático (Error Prone)

---

## Formato de código: una unidad sintáctica por línea

En todo el código que se escriba o edite —XML (`domains.xml`, `views.xml`, `menus.xml`, `TipoExpedienteInstance.xml`, etc.) o Java/Kotlin— **cada unidad sintáctica va completa en una sola línea, aunque la línea quede muy larga**:

- XML: cada etiqueta completa en una sola línea, con **todos sus atributos en esa misma línea**; **MUST NOT** partir los atributos en líneas separadas.
- Java/Kotlin: cada sentencia o declaración en una sola línea; **MUST NOT** partir los parámetros o argumentos en líneas separadas.

Motivo: se trabaja con un monitor de 27" y una etiqueta/sentencia por línea permite ver de un vistazo la estructura del fichero completo.

**MUST NOT** reescribir ni reformatear ficheros existentes solo para aplicar esta regla: se aplica al código nuevo o a la etiqueta/sentencia que de verdad se toca, no de forma retrospectiva.

XML (`com.educaflow.subsystem.notificaciones.domains.Notificacion.xml`):

❌ (atributos partidos en dos líneas):
```xml
<string name="name" title="Motivo" required="true"
        help="Texto interno que explica de qué va la notificación; no lo ve el destinatario"/>
```
✅:
```xml
<string name="name" title="Motivo" required="true" help="Texto interno que explica de qué va la notificación; no lo ve el destinatario" />
```

Java:

❌ `com.educaflow.subsystem.registroentradasalida.service.impl.RegistroEntradaServiceImpl` (constructor partido en una línea por argumento):
```java
DatosRegistroEntradaPdf datosRegistroEntradaPdf=new DatosRegistroEntradaPdf(
        registroEntradaInsertDTO.centro(),
        registroEntradaInsertDTO.solicitante(),
        registroEntradaInsertDTO.interesado(),
        registroEntradaInsertDTO.numeroExpediente(),
        registroEntradaInsertDTO.asunto(),
        ahora,
        numeroRegistro,
        Idioma.deCodigo(registroEntradaInsertDTO.idioma())
);
```
✅:
```java
DatosRegistroEntradaPdf datosRegistroEntradaPdf = new DatosRegistroEntradaPdf(registroEntradaInsertDTO.centro(), registroEntradaInsertDTO.solicitante(), registroEntradaInsertDTO.interesado(), registroEntradaInsertDTO.numeroExpediente(), registroEntradaInsertDTO.asunto(), ahora, numeroRegistro, Idioma.deCodigo(registroEntradaInsertDTO.idioma()));
```

---

## Controladores Axelor

- Resolver el `ModelService` en una variable local al principio de **cada método que lo usa**: `final MiEntidadService miEntidadService = (MiEntidadService) modelServiceFactory.resolve(MiEntidad.class);`. Es un idioma del proyecto: **MUST NOT** envolverse en un método privado `getMiEntidadService()` ni guardarse en un campo (ver `metodos.md`, «Extraer solo lo que aporta»).
- Nombres de los parámetros de `@CallMethod`, delegación en el servicio, `ActionRequestHelper<T>` y de dónde sale el `AllowProperties` → `k-sistemas` `controladores.md`; elección entre `createAllowProperties`/`createAllowAllProperties`/`createDenyAllProperties` → `k-secure-coding` §3.

---

## Fronteras entre subsistemas

Cualquier acceso a entidades de otro subsistema —lectura, escritura o eliminación— se hace a través del servicio de ese subsistema (`*Service`), nunca llamando a su repositorio, que es un detalle interno del subsistema propietario.
El propietario expone en su servicio los métodos de consulta y de mutación que necesiten los clientes, y así las validaciones de negocio (`validateInsert`, `fireActionRule_*`) se ejecutan siempre, independientemente del origen de la llamada.

- ❌ INCORRECTO: acceder a `UsuarioAutorizadoRepository` desde `subsystem/importacion`, para leer o para escribir (se salta las validaciones de negocio del servicio dueño)
- ✅ CORRECTO: `usuarioAutorizadoService.findByCentroDniTipoUsuarioCurso(...)` o `.insert(...)` desde `subsystem/importacion`

---

## Capa de servicio

- JPQL en el repositorio, nunca en el servicio → `k-sistemas` `servicios.md` «Las consultas con filtros van en el repositorio, nunca en el servicio»; parámetros nombrados y **MUST NOT** concatenar input del usuario → `k-secure-coding` §5.
- Lógica de negocio en `fireActionRule_*` del servicio, nunca en listeners JPA → `k-sistemas` `SKILL.md` y `k-validaciones` `reglas-negocio.md` §1.
- Asignación incondicional de campos `servidor` en `*ServiceImpl.insert/update` → `k-secure-coding` §3.3.
- `@Transactional` se importa siempre de `com.google.inject.persist`, nunca de `jakarta.transaction`.

---

## DI y módulos Guice

→ `k-guice`: `ModelServiceFactory` descubre los `*ServiceImpl` de `service.impl` (no se registran en módulos Guice), un `AxelorModule` solo para bindings que no se descubren por convención, y los `AxelorModule` los carga Axelor solo (nunca instalarlos en `SecretariaVirtualModule`).

---

## Las invariantes del modelo se declaran en el modelo

Una propiedad que el código necesita siempre de una colección o de un campo (un orden, una unicidad, un valor por defecto) **MUST** garantizarla el `domains.xml`, y el código la da por hecha.
**MUST NOT** recalcularla en cada punto de uso: cada copia es una decisión con varios dueños (ver `disenyo.md`).

La prueba: si **nunca** se quiere la colección sin esa propiedad, la propiedad es del modelo.

- ✅ CORRECTO: `<one-to-many name="movimientos" ... orderBy="fecha"/>` en el `domains.xml` y `cuenta.getMovimientos().getLast()` en el código
- ❌ INCORRECTO: `cuenta.getMovimientos().stream().max(Comparator.comparing(Movimiento::getFecha)).orElseThrow()` en cada sitio que necesita el último (recalcula en el código un orden que el modelo puede garantizar una vez)

---

## Zona horaria

Toda conversión entre un instante y una fecha/hora local, y todo «ahora», **MUST** usar la zona de la aplicación `Convert.defaultZoneId` (`com.educaflow.base.util.Convert`), en Java y en Kotlin: la zona de la JVM no es la del centro (en un contenedor suele ser UTC y desplaza las fechas cerca de medianoche).

- ✅ CORRECTO: `LocalDate.now(Convert.defaultZoneId)`, `offsetDateTime.atZoneSameInstant(Convert.defaultZoneId).toLocalDate()`, `instant.atZone(Convert.defaultZoneId)`
- ❌ INCORRECTO: `ZoneId.systemDefault()`, `TimeZone.getDefault()`, `Calendar.getInstance()` sin zona, `LocalDate.now()`, `LocalDateTime.now()`, `Year.now()` (zona de la JVM, no la de la aplicación)
- ❌ INCORRECTO: `ZoneId.of("Europe/Madrid")` (duplica la constante; solo vive en `Convert`)

En los tests igual: el valor esperado se calcula con `Convert.defaultZoneId`, nunca con `ZoneId.systemDefault()`.

---

## Análisis estático (Error Prone)

- El código Java compila **sin warnings de Error Prone**: cada `warning: [Check]` de un fichero de `src/` es un defecto del cambio que lo produjo y se corrige en ese mismo cambio.
- Se corrige siguiendo la sugerencia del check; `@SuppressWarnings("Check")` va en el sitio concreto y solo para un falso positivo justificado; nunca se desactiva un check para todo el proyecto, salvo las excepciones ya decididas en `build.gradle`.
- Qué es Error Prone y cómo ver todos los avisos: `agent_docs/deploy.md`, «Análisis estático».
