# Guía para desarrollar servicios de negocio en EducaFlow Secretaría Virtual

Los ejemplos son de subsistemas, pero aplica a cualquier capa.

Un servicio de negocio se compone de dos ficheros Java:
- **Interfaz** (`NombreService.java`) — define el contrato público, extiende `ModelService<T>`
- **Implementación** (`impl/NombreServiceImpl.java`) — extiende `DefaultModelService<T>` e implementa la interfaz

## Descubrimiento automático — sin registro en módulo

`ModelServiceFactory` instancia la implementación por reflexión sobre FQN fijos.
Para la entidad `com.pkg.db.MiEntidad` busca **exactamente** estas cuatro clases, en este orden:

1. `com.pkg.service.MiEntidadService`
2. `com.pkg.service.MiEntidadServiceImpl`
3. `com.pkg.service.impl.MiEntidadService`
4. `com.pkg.service.impl.MiEntidadServiceImpl`

**CRITICAL** — el nombre de la implementación **MUST** ser `<Entidad>ServiceImpl`: si se llama de otra forma la entidad cae **silenciosamente** en `DefaultModelService` (`resolve(...)` nunca devuelve `null`) y no se ejecutan ni sus validaciones ni su `allowPropertiesXxx`.
El prefijo `Default` pertenece **solo** a la clase padre (`DefaultModelService<T>`): **MUST NOT** anteponerlo a la implementación concreta.

- ✅ CORRECTO: `CorreoServiceImpl extends DefaultModelService<Correo> implements CorreoService`
- ❌ INCORRECTO: `DefaultCorreoService` (lleva el prefijo `Default` del padre y le falta el sufijo `Impl` — la factoría no lo encuentra)
- ❌ INCORRECTO: `CorreoSvcImpl` (sufijo abreviado no contemplado por la factoría)

No hace falta módulo ni binding: la implementación **MUST** estar en uno de esos cuatro paquetes con ese nombre exacto y tener el constructor obligatorio (§"Constructor obligatorio").

**CRITICAL** — la búsqueda es por el **nombre exacto** de la entidad y **no** recorre la herencia: una subclase sin ninguna de esas cuatro clases cae en `DefaultModelService` y no hereda el servicio de su base, ni sus validaciones ni su `allowPropertiesXxx`.
Cada entidad que necesite servicio propio **MUST** declararlo, aunque su clase base ya tenga uno.
`AuthSecurity` tampoco recorre superclases: una subclase necesita sus propias entradas en `auth-<sistema>.xml`.

## Estructura de la interfaz

```java
package com.educaflow.subsystem.SUBSYSTEM.service;

import com.axelor.db.modelservice.ModelService;
import com.axelor.db.modelservice.BusinessMessages;
import com.educaflow.subsystem.SUBSYSTEM.db.MiEntidad;

import java.util.Optional;

public interface MiEntidadService extends ModelService<MiEntidad> {

    // Acciones propias del subsistema (insert/update/remove ya vienen de ModelService<T>).
    MiEntidad hacerAlgoEspecial(MiEntidad entidad, MiEntidad original);

    // Validaciones — UNA por cada acción propia.
    Optional<BusinessMessages> validateHacerAlgoEspecial(MiEntidad entidad, MiEntidad original);

    // AllowProperties — UNA por cada acción que reciba la ENTIDAD construida desde el request.
    AllowProperties allowPropertiesHacerAlgoEspecial();
}
```

Los comentarios de la plantilla son explicación para ti: **MUST NOT** copiarlos a una interfaz real.

**Orden de los métodos** — la interfaz fija el orden; la `*Impl` (§"Estructura de la implementación") y el controlador (`controladores.md` §"Orden de los métodos") lo siguen:

- La interfaz **MUST** declarar primero todas las acciones, después todas las validaciones y por último todos los `allowProperties`.
- Las validaciones y los `allowProperties` van en el mismo orden que sus acciones.
- Los bloques se separan con **dos líneas en blanco, sin comentarios ni headers**.

- ✅ CORRECTO: `hacerA(…); hacerB(…);` ⏎⏎⏎ `validateHacerA(…); validateHacerB(…);` ⏎⏎⏎ `allowPropertiesHacerA();`
- ❌ INCORRECTO: `hacerA(…); validateHacerA(…); hacerB(…); validateHacerB(…);` (bloques mezclados: cada validación pegada a su acción)
- ❌ INCORRECTO: `hacerA(…); hacerB(…);` ⏎⏎⏎ `validateHacerB(…); validateHacerA(…);` (validaciones en otro orden que las acciones)

**Qué declara**:

- Por cada acción propia `miAccion(parametros)` **MUST** existir `validateMiAccion(parametros)`, con **la misma firma de parámetros** y retorno `Optional<BusinessMessages>`, **sin excepciones** — también las acciones de solo lectura.
  Sin él quien implemente la acción acaba validando inline o reutilizando el validador de **otra** acción, y el controlador no tiene a qué llamar en su `Remote-validateMiAccion-action`.
- `allowPropertiesMiAccion()` (sin parámetros, retorno `AllowProperties`) **solo** si la acción recibe la entidad construida desde el request: criterio en §"`allowPropertiesXxx` y campos `servidor`".
  Sin él el controlador no puede aplicar la whitelist.
- **MUST NOT** re-declarar `insert`/`update`/`remove`, ni sus `validateInsert/Update/Remove`, ni sus `allowPropertiesInsert/Update/Remove`: se invocan **siempre** desde el endpoint REST automático de Axelor (`/ws/rest/<FQN>`), nunca desde un `@CallMethod` propio, y `DefaultModelService<T>` ya trae sus implementaciones por defecto.
  Solo se sobrescribe en la `*Impl` lo que **realmente** se quiera cambiar.
- `BusinessMessage` / `BusinessMessages` son del framework Axelor (`com.axelor.db.modelservice.*`); se importan siempre de ahí.

Métodos que ya hereda de `ModelService<T>`, implementados por defecto en `DefaultModelService<T>`:
- `T insert(T entity)`
- `T update(T entity, T original)`
- `void remove(T entity)`
- `Optional<BusinessMessages> validateInsert(T entity)`
- `Optional<BusinessMessages> validateUpdate(T entity, T original)`
- `Optional<BusinessMessages> validateRemove(T entity)`
- `AllowProperties allowPropertiesInsert()`
- `AllowProperties allowPropertiesUpdate()`
- `AllowProperties allowPropertiesRemove()`
- `Map<String, Object> validate(Map<String, Object> json, Map<String, Object> context)`

## Patrón validate + throw

**MUST** que **toda** acción de la `*Impl` —propia o sobrescritura de `insert`/`update`/`remove`— empiece llamando a su validador y dispare la excepción de negocio con `BusinessMessages::throwIfInvalid`.

Una acción tiene dos puntos de entrada y en los dos valida el servicio:
- **Código directo** (otro servicio, job): nada valida automáticamente.
- **Controller `@CallMethod`**: el UI debería haber llamado antes a `<action-validate>`; si llegan datos inválidos es un bug del controlador o un intento malicioso.

`insert` / `update` / `remove`:
- **No los sobrescribes** → `DefaultModelService` ya hace `validateXxx(...).ifPresent(throwIfInvalid)` + `repository.save/remove`. **MUST NOT** sobrescribirlos solo para replicar eso.
- **Los sobrescribes** (action rules, decorar el bean…) → como no se llama a `super.*` (§"Persistir: siempre `repository`, nunca `super.*`"), **MUST** poner tú `validateXxx(...).ifPresent(throwIfInvalid)` como primera línea; si lo olvidas, persistes sin validar.

**Forma canónica** (toda acción de la `*Impl`):

```java
@Override
public MiEntidad miAccion(MiEntidad entidad, MiEntidad entidadOriginal) {
    validateMiAccion(entidad, entidadOriginal).ifPresent(BusinessMessages::throwIfInvalid);

    // …action rules…
    entidad = repository.save(entidad);
    // …action rules…
    return entidad;
}
```

- ✅ CORRECTO: la primera línea ejecutable del método es `validateMiAccion(...).ifPresent(BusinessMessages::throwIfInvalid)`.
- ❌ INCORRECTO: la acción modifica el bean antes de validar (un valor inválido pasa por la validación parcialmente modificado).
- ❌ INCORRECTO: reimplementar el patrón con `throw new IllegalArgumentException(...)` (`BusinessMessages::throwIfInvalid` ya lo encapsula y mantiene la semántica de errores de negocio).

## Persistir: siempre `repository`, nunca `super.*`

**CRITICAL** — en un `*ServiceImpl` **MUST NOT** llamar **nunca** a `super.insert` / `super.update` / `super.remove`.
**Toda** acción que persista —las sobrescrituras de `insert`/`update`/`remove`, sus overloads (`insert(MiEntidadInsertDTO)`) y las acciones propias (`marcarComoFirmada`, `cambiarEstado`, …)— sigue el mismo patrón: `validateXxx(...)` como primera línea y luego `repository.save(entidad)` (alta/modificación) o `repository.remove(entidad)` (baja).

Motivos:
- `super.insert/update/remove` ya ejecutan `validateXxx` + `repository.save/remove`: llamarlos tras tu `validateXxx` repetiría la validación.
- Una acción propia tiene su propio validador; `super.update(...)` le impondría además `validateUpdate`, la validación de **otra** acción con un contrato distinto.

No hay riesgo de mass-assignment por usar `repository.save(...)`: el bean ya llega filtrado por `allowPropertiesXxx()` (controlador) o por `validate(json, context)` (REST), y `repository.save(...)` solo persiste.

- ✅ CORRECTO: `insert` sobrescrito → `validateInsert(entidad).ifPresent(BusinessMessages::throwIfInvalid); ... return repository.save(entidad);`
- ❌ INCORRECTO: dentro de `marcarComoFirmada(...)` → `super.update(tareaFirma, original);` (arrastra `validateUpdate`, validación de otra acción)
- ❌ INCORRECTO: dentro de una acción `borrarBorrador(...)` → `super.remove(entidad);` (debe ser `repository.remove(entidad)`)

## Estructura de la implementación

La implementación **MUST** ordenar sus métodos en estos cinco bloques, en este orden:

1. **Acciones** (sin header) — métodos `public` que ejecutan la lógica de negocio: las acciones propias y, **solo si se quieren sobrescribir**, `insert` / `update` / `remove`.
   Toda acción sigue §"Patrón validate + throw" y §"Persistir: siempre `repository`, nunca `super.*`".
   Entre el validate y el save la acción lleva **inline** lo que ella *es* (el estado que pone, los campos que fija, los pasos que la componen): quien la lee de arriba abajo sabe qué hace sin saltar a ningún privado.
2. **Métodos de Validación** (con header) — métodos `public` que devuelven `Optional<BusinessMessages>`, uno por cada acción propia declarada en la interfaz.
3. **AllowProperties** (con header) — métodos `public` que devuelven `AllowProperties`, uno por cada acción propia que recibe la entidad del request (§"`allowPropertiesXxx` y campos `servidor`").
4. **Action Rules** (con header) — métodos `private` cuyo nombre empieza por `fireActionRule_`.
   Encapsulan lo que el negocio exige **además** de la acción que los dispara (avisar, numerar, propagar); **nunca** el cuerpo de la acción ni mecánica técnica (transacciones, rollback, estados de error del software).
   Las dos pruebas que deciden si un método lleva el prefijo están en `[[k-validaciones]]` `reglas-negocio.md` §1.0.
   Se llaman antes o después de persistir, **dentro de la acción correspondiente**.
5. **Otras funciones** (con header) — helpers `private` que no son ni validaciones, ni allow-properties, ni action rules: utilidades, conversiones, builders, métodos compartidos, y los trozos del cuerpo de una acción cuando de verdad hace falta trocearla.

Dentro de los bloques 1, 2 y 3 los métodos **MUST** ir **en el mismo orden en que los declara la interfaz `*Service`**.

Los cuatro headers se ponen **siempre**, aunque su bloque no tenga métodos: así el fichero sirve de plantilla para lo que se añada después.
Son tres líneas de comentario `/************...************/` y las 3 líneas de un mismo bloque **MUST** tener **exactamente el mismo número de caracteres** (ajustar con `*`); cada header puede tener una longitud distinta de los otros.
Verifica con:

```bash
awk '/\/\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*/{print NR": "length($0)}' <fichero>
```

```java
package com.educaflow.subsystem.SUBSYSTEM.service.impl;

import com.axelor.db.Repository;
import com.axelor.db.modelservice.DefaultModelService;
import com.axelor.db.modelservice.BusinessMessage;
import com.axelor.db.modelservice.BusinessMessages;
import com.educaflow.base.util.AllowProperties;
import com.educaflow.subsystem.SUBSYSTEM.db.MiEntidad;
import com.educaflow.subsystem.SUBSYSTEM.service.MiEntidadService;
import jakarta.inject.Inject;

import java.util.Map;
import java.util.Optional;

public class MiEntidadServiceImpl extends DefaultModelService<MiEntidad> implements MiEntidadService {

    // Repositorios adicionales (NO servicios) se pueden inyectar como campos con @Inject
    @Inject
    OtroRepositorio otroRepositorio;

    // Constructor obligatorio — ModelServiceFactory lo invoca por reflexión
    public MiEntidadServiceImpl(Class<MiEntidad> model, Repository<MiEntidad> repository) {
        super(model, repository);
    }

    @Override
    public MiEntidad update(MiEntidad entidad, MiEntidad entidadOriginal) {
        validateUpdate(entidad, entidadOriginal).ifPresent(BusinessMessages::throwIfInvalid);

        fireActionRule_AsignarCampoCalculado(entidad);
        entidad = repository.save(entidad);   // NUNCA super.update
        fireActionRule_NotificarCambio(entidad);
        return entidad;
    }

    @Override
    public MiEntidad hacerAlgoEspecial(MiEntidad entidad, MiEntidad entidadOriginal) {
        validateHacerAlgoEspecial(entidad, entidadOriginal).ifPresent(BusinessMessages::throwIfInvalid);

        entidad.setEstado(Estado.ESPECIAL);   // cuerpo de la acción: lo que hacerAlgoEspecial ES, inline, nunca en un fireActionRule_
        fireActionRule_AsignarCampoCalculado(entidad);
        entidad = repository.save(entidad);
        fireActionRule_NotificarCambio(entidad);
        return entidad;
    }

    /****************************************************************************************/
    /******************************** Métodos de Validación *********************************/
    /****************************************************************************************/

    @Override
    public Optional<BusinessMessages> validateHacerAlgoEspecial(MiEntidad entidad, MiEntidad entidadOriginal) {
        BusinessMessages messages = new BusinessMessages();

        if (entidad.getCampoA() == null) {
            messages.add(new BusinessMessage("campoA", "Es requerido"));
        }
        if (entidad.getCampoB() != null && entidad.getCampoB().isBlank()) {
            messages.add(new BusinessMessage("campoB", "No puede estar vacío"));
        }

        return messages.isValid() ? Optional.empty() : Optional.of(messages);
    }

    /**************************************************************************************/
    /********************************   AllowProperties   *********************************/
    /**************************************************************************************/

    @Override
    public AllowProperties allowPropertiesHacerAlgoEspecial() {
        return AllowProperties.createAllowProperties(Map.of(
            "campoA", Map.of(),
            "campoB", Map.of()
        ));
    }

    /*************************************************************************************/
    /********************************    Action Rules    *********************************/
    /*************************************************************************************/

    private void fireActionRule_AsignarCampoCalculado(MiEntidad entidad) {
        // efecto secundario: asignar un valor derivado de otros campos
    }

    private void fireActionRule_NotificarCambio(MiEntidad entidad) {
        // efecto secundario: notificar tras persistir
    }

    /*************************************************************************************/
    /********************************    Otras funciones    ******************************/
    /*************************************************************************************/

    private String formatearCampoX(MiEntidad entidad) {
        // helper interno: ni validación ni regla de negocio
        return entidad.getCampoX() == null ? "" : entidad.getCampoX().trim().toUpperCase();
    }

    private boolean cumpleCondicionTecnica(MiEntidad entidad) {
        // otro helper interno
        return entidad.getCampoY() != null;
    }
}
```

## Constructor obligatorio

`ModelServiceFactory` instancia el servicio **por reflexión** buscando exactamente este constructor (si no existe lanza `IllegalStateException`):

```java
public MiEntidadServiceImpl(Class<MiEntidad> model, Repository<MiEntidad> repository) {
    super(model, repository);
}
```

- `Repository` **siempre** lleva el tipo genérico: `Repository<MiEntidad>`.
- El `super()` recibe `model` tal cual — **no** hardcodear `MiEntidad.class` ni hacer `(MiEntidadRepository) repository`; la forma canónica es exactamente `super(model, repository);`.
- Las dependencias adicionales **no van en el constructor**: se declaran como campos `@Inject` y Guice las inyecta después de construir el objeto.

## Usar `repository` en los métodos

El `repository` del constructor queda como campo protegido heredado de `DefaultModelService`: **úsalo directamente**, no vuelvas a crearlo con `JpaRepository.of(MiEntidad.class)`.

```java
// MAL — crear otro repository para la misma entidad
List<MiEntidad> activos = JpaRepository.of(MiEntidad.class).all()
        .filter("self.activo = true").fetch();

// BIEN — delegar en un finder del repositorio heredado
List<MiEntidad> activos = ((MiEntidadRepository) repository).findActivos();
```

`JpaRepository.of(OtraEntidad.class)` sí es válido para consultar una entidad **diferente** a la que gestiona el servicio.

## Las consultas con filtros van en el repositorio, nunca en el servicio

**REGLA CRÍTICA:** cualquier consulta JPA que use `.filter()` / `.bind()` **no va inline en el servicio**: pertenece al repositorio, como `<finder-method>` en el XML de dominio o como método del repositorio personalizado.

```java
// MAL — consulta JPA inline en el servicio
CertificadoDigital certificado = repository.all()
        .filter("self.dni = :dni")
        .bind("dni", dni)
        .fetchOne();

// BIEN — delegar en un finder definido en el repositorio (con cast al tipo específico)
CertificadoDigital certificado = ((CertificadoDigitalRepository) repository).findByDni(dni);
```

- El cast `((MiEntidadRepository) repository).findByMethod(param)` hace falta porque el campo heredado es `Repository<T>` y el finder se genera en la clase concreta `MiEntidadRepository` (`db/repo/`).
- El finder se define en el XML de dominio: `<finder-method name="findByDni" using="String:dni" filter="self.dni = :dni" />` (API → `references/repositories.md`).
- Si la lógica no cabe en el XML, crea un repositorio personalizado en `src/.../db/repo/MiEntidadRepository.java` que extienda el generado y añade el método allí.

## DTO de inserción (cuando el insert necesita datos especiales)

Cuando la creación necesita parámetros que no coinciden con la entidad, se usa un `record` DTO en el mismo paquete del servicio.
El DTO valida los nulos en su constructor compacto con `Objects.requireNonNull`:

```java
// MiEntidadInsertDTO.java — junto a MiEntidadService.java
package com.educaflow.subsystem.SUBSYSTEM.service;

import java.util.Objects;

public record MiEntidadInsertDTO(String campo1, OtraEntidad relacion) {

    public MiEntidadInsertDTO {
        Objects.requireNonNull(campo1, "campo1 no puede ser null");
        Objects.requireNonNull(relacion, "relacion no puede ser null");
    }
}
```

La interfaz declara la acción **y su validador**:

```java
public interface MiEntidadService extends ModelService<MiEntidad> {
    MiEntidad insert(MiEntidadInsertDTO dto);
    Optional<BusinessMessages> validateInsert(MiEntidadInsertDTO dto);
}
```

La implementación aplica validate + throw con el validador de **esta** acción (`validateInsert(dto)`), construye la entidad y persiste con `repository.save()`.
`validateInsert(MiEntidadInsertDTO)` y `validateInsert(MiEntidad)` son overloads distintos: cada uno valida la entrada de su acción, ambos van en la interfaz y en la impl, y el de entidad **no** corre aquí.

```java
@Override
public MiEntidad insert(MiEntidadInsertDTO dto) {
    validateInsert(dto).ifPresent(BusinessMessages::throwIfInvalid);

    MiEntidad entidad = new MiEntidad();
    entidad.setCampo1(dto.campo1());
    entidad.setRelacion(dto.relacion());
    // ...
    return repository.save(entidad);
}

@Override
public Optional<BusinessMessages> validateInsert(MiEntidadInsertDTO dto) {
    BusinessMessages messages = new BusinessMessages();
    // Validaciones específicas del DTO (formato, presencia de campos no nullables, etc.)
    return messages.isValid() ? Optional.empty() : Optional.of(messages);
}
```

## Convenciones clave

### Errores de negocio
Los métodos de validación **nunca lanzan `BusinessException`**: acumulan en `BusinessMessages` y devuelven `Optional`; el controlador decide cómo mostrar los errores.

```java
messages.add(new BusinessMessage("campoA", "Es requerido"));
messages.add(new BusinessMessage("campoB", "No puede estar vacío"));
return messages.isValid() ? Optional.empty() : Optional.of(messages);
```

### Obtener otro servicio desde un servicio

**NUNCA** inyectar un `ModelService` con `@Inject` — ni en otro servicio ni en un controlador.
Siempre se usa `ModelServiceFactory`:

```java
// MAL — prohibido para ModelService
@Inject
OtroModelService otroServicio;

// BIEN — inyectar ModelServiceFactory y resolver en el método
@Inject
ModelServiceFactory modelServiceFactory;

// Dentro del método que lo necesite:
final OtroModelService otroServicio = (OtroModelService) modelServiceFactory.resolve(OtraEntidad.class);
```

La prohibición aplica **únicamente** a `ModelService`.
Para clases que **no** lo son (infraestructura, callbacks, terceros: `MailSender`, un `AlmacenClaveLoader`, un cliente HTTP…) sí se inyecta con `@Inject`, con su binding en `module/<Subsistema>Module.java` (→ `SKILL.md` §`module/`).

```java
// BIEN — clase que NO es ModelService: @Inject + binding en el módulo del subsistema
@Inject
private MailSender mailSender;
```

Forma de binding y cuándo hace falta un `Provider` → `[[k-guice]]`.

## `allowPropertiesXxx` y campos `servidor`

**CRITICAL** → qué forma usar (`createAllowProperties` vs `createAllowAllProperties`) y cómo asignar incondicionalmente los campos `servidor` en la acción está en `[[k-secure-coding]]` §3: lectura **obligatoria** al implementar o revisar cualquier `allowPropertiesXxx` o acción que toque campos `servidor`.

`AllowProperties` es la whitelist del bind **cliente→entidad**: filtra el mapa JSON del request antes de copiarlo sobre el bean.
El criterio es **qué recibe la acción**, no quién la llama:

- **MUST** declararlo la acción que recibe la **entidad construida desde el request** (el controlador la obtiene con `actionRequestHelper.getModel(...)`).
- **MUST NOT** declararlo la acción de **parámetros escalares** (`String dni`, `Long centroId`): no hay mapa del cliente que filtrar.

- ✅ CORRECTO: `reenviar(Correo entidad, Correo original)` declara `allowPropertiesReenviar()` (el controlador construye el `Correo` con `getModel(...)`).
- ✅ CORRECTO: `getSituacionFirmaByDni(String dni)` **sin** `allowProperties` (recibe un escalar; el `@CallMethod` es de tipo 2/3 y no toca ninguna entidad).
- ❌ INCORRECTO: `allowPropertiesGetSituacionFirmaByDni()` (no hay entidad que filtrar; el método no protege nada).

La `*Impl` lo implementa en el bloque (3) `AllowProperties`; cómo lo consume el controlador (`service.allowPropertiesMiAccion()`, nunca inline) → `controladores.md` §"ActionRequestHelper y ActionResponseHelper".


## Checklist 
Checklist única para desarrollar y revisar `*Service` / `*ServiceImpl`.

### Estructura básica

- [ ] La interfaz extiende `ModelService<T>` de `com.axelor.db.modelservice`; la implementación extiende `DefaultModelService<T>` e implementa la interfaz.
- [ ] La implementación está en `service.impl.MiEntidadServiceImpl` y su constructor es `(Class<T> model, Repository<T> repository)` → `super(model, repository)`.

### Interface (`*Service`)

- [ ] Por cada acción propia `miAccion(...)` está declarado su `validateMiAccion(...)` con la **misma firma de parámetros** y retorno `Optional<BusinessMessages>`.
- [ ] Por cada acción que recibe la **entidad construida desde el request** está declarado su `allowPropertiesMiAccion()`; las de parámetros escalares **NO** lo declaran.
- [ ] **NO** re-declara `validateInsert/Update/Remove` ni `allowPropertiesInsert/Update/Remove`.
- [ ] **NO** declara `validateXxx` / `allowPropertiesXxx` cuyo cuerpo en la `*Impl` será un stub vacío (`Optional.empty()` / default): esos casos se quedan con el heredado.
- [ ] **NO** tiene acciones cuyo retorno `Optional<BusinessMessages>` las haga "validadores disfrazados" duplicando el `validate*` del par: o es acción, o es validador.
- [ ] Si el insert necesita parámetros especiales, se crea un `record` DTO en el paquete del servicio.
- [ ] Declara primero las acciones, luego las validaciones y luego los `allowProperties`, cada bloque en el orden de las acciones, separados por dos líneas en blanco y sin comentarios.

### Implementación (`*ServiceImpl`)

- [ ] **NO** sobrescribe `insert/update/remove` salvo que añada lógica real (`fireActionRule_*`, decoración del bean).
- [ ] Cada acción (propia o sobrescritura) empieza con `validateXxx(...).ifPresent(BusinessMessages::throwIfInvalid);` y persiste de verdad (**NO** devuelve la entidad sin persistir) con `repository.save/remove`, **NUNCA** `super.insert/update/remove`.
- [ ] Tiene `@Override` en cada método que sobrescribe de la interfaz o de la clase padre.
- [ ] La acción **NO** incluye comprobaciones inline (`if (...) throw new BusinessException(...)`) que pertenecen al validador.
- [ ] Las validaciones devuelven `Optional<BusinessMessages>`; **nunca** lanzan `BusinessException` ni `IllegalArgumentException`.
- [ ] Los `ModelService` adicionales **nunca** se inyectan con `@Inject`: se obtienen con `modelServiceFactory.resolve(OtraEntidad.class)`; las dependencias que **no** son `ModelService` sí.
- [ ] Las consultas JPA con `.filter()/.bind()` **nunca** están inline: `<finder>` en el XML o método del repositorio.
- [ ] Ningún `fireActionRule_` es el cuerpo de la acción que lo dispara (aunque dos acciones lo compartan) ni mecánica técnica (transacción, rollback, estado de error): pasa las dos pruebas de `[[k-validaciones]]` `reglas-negocio.md` §1.0.

### Orden de los métodos en la `*Impl`

> Este orden lo verifican los tests de `src/test/java/com/educaflow/ordenmetodos`: si cambias la regla aquí, **MUST** cambiar el test, y viceversa.

- [ ] 5 bloques en este orden: (1) acciones (sin header), (2) `Métodos de Validación`, (3) `AllowProperties`, (4) `Action Rules`, (5) `Otras funciones`.
- [ ] Dentro de los bloques (1), (2) y (3) los métodos están en el mismo orden en que los declara la interfaz `*Service`.
- [ ] Están los cuatro headers **siempre**, aunque su bloque no tenga métodos (sirven de plantilla). Ningún bloque está fuera de sitio.
- [ ] Los headers `/************…************/` tienen 3 líneas de la **misma longitud** dentro de cada bloque (verifica con `awk '/\/\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*/{print NR": "length($0)}' <fichero>`).
- [ ] Los helpers privados que devuelven `Optional<BusinessMessages>` están en `Métodos de Validación`, no en `Otras funciones`.
- [ ] Ningún método tiene `;` sobrante tras la `}` de cierre.
- [ ] Nomenclatura `fireActionRule_<NombreEnPascalCase>` consistente (no `fireActionRule_asignarCosa` con minúscula tras el guion bajo).

### Seguridad — `allowPropertiesXxx` y campos `servidor`

- [ ] Aplica `[[k-secure-coding]]` §3 (elección de forma y asignación incondicional de campos `servidor`) y sus detectores mecánicos del §3.4 al revisar.
