# Guía para desarrollar servicios de negocio en EducaFlow Secretaría Virtual

Los ejemplos son de subsistemas, pero aplica a cualquier capa.

Un servicio son dos ficheros Java:
- **Interfaz** `NombreService.java`: extiende `ModelService<T>`.
- **Implementación** `impl/NombreServiceImpl.java`: extiende `DefaultModelService<T>` e implementa la interfaz.

## Índice

- Descubrimiento automático — sin registro en módulo
- Estructura de la interfaz
- Patrón validate + throw
- Persistir: siempre `repository`, nunca `super.*`
- Estructura de la implementación
- Constructor obligatorio
- Usar `repository` en los métodos
- Las consultas con filtros van en el repositorio, nunca en el servicio
- DTO de inserción
- Convenciones clave (errores de negocio, obtener otro servicio desde un servicio)
- `allowPropertiesXxx` y campos `servidor`
- Checklist

## Descubrimiento automático — sin registro en módulo

Fuente de verdad de las clases candidatas y del constructor exigido: `../axelor-open-platform/axelor-core/src/main/java/com/axelor/db/modelservice/impl/ModelServiceFactoryImpl.java` (`findServiceConstructor`).

Para la entidad `com.pkg.db.MiEntidad`, `ModelServiceFactory` busca **exactamente** estas cuatro clases, en este orden:

1. `com.pkg.service.MiEntidadService`
2. `com.pkg.service.MiEntidadServiceImpl`
3. `com.pkg.service.impl.MiEntidadService`
4. `com.pkg.service.impl.MiEntidadServiceImpl`

**CRITICAL** — el nombre de la implementación **MUST** ser `<Entidad>ServiceImpl`: si se llama de otra forma la entidad cae **silenciosamente** en `DefaultModelService` y no se ejecutan ni sus validaciones ni su `allowPropertiesXxx`.
**MUST NOT** anteponer a la implementación concreta el prefijo `Default`, que es solo de la clase padre.

- ✅ CORRECTO: `CorreoServiceImpl extends DefaultModelService<Correo> implements CorreoService`
- ❌ INCORRECTO: `DefaultCorreoService` (prefijo `Default` y sin sufijo `Impl`: la factoría no lo encuentra)

No hace falta módulo ni binding, pero sí el constructor obligatorio (§"Constructor obligatorio").

**CRITICAL** — la búsqueda **no** recorre la herencia: una subclase sin ninguna de esas cuatro clases cae en `DefaultModelService` y no hereda el servicio de su base.
Cada entidad que necesite servicio propio **MUST** declararlo, aunque su clase base ya tenga uno.
`AuthSecurity` tampoco recorre superclases: una subclase necesita sus propias entradas en `auth-<sistema>.xml`.

## Estructura de la interfaz

```java
package com.educaflow.subsystem.SUBSYSTEM.service;

import com.axelor.db.modelservice.AllowProperties;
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

Los comentarios de las plantillas (esta y `templates/service-impl.md`) son explicación para ti: **MUST NOT** copiarlos al código real, salvo los headers de bloque de la `*Impl`.

**Orden de los métodos** — la interfaz fija el orden; la `*Impl` (§"Estructura de la implementación") y el controlador (`controladores.md` §"ActionRequestHelper y ActionResponseHelper" › "Orden de los métodos") lo siguen:

- La interfaz **MUST** declarar primero todas las acciones, después todas las validaciones y por último todos los `allowProperties`.
- Las validaciones y los `allowProperties` van en el mismo orden que sus acciones.
- Los bloques se separan con **dos líneas en blanco, sin comentarios ni headers**.

- ✅ CORRECTO: `hacerA(…); hacerB(…);` ⏎⏎⏎ `validateHacerA(…); validateHacerB(…);` ⏎⏎⏎ `allowPropertiesHacerA();`
- ❌ INCORRECTO: `hacerA(…); validateHacerA(…); hacerB(…); validateHacerB(…);` (bloques mezclados: cada validación pegada a su acción)
- ❌ INCORRECTO: `hacerA(…); hacerB(…);` ⏎⏎⏎ `validateHacerB(…); validateHacerA(…);` (validaciones en otro orden que las acciones)

**Qué declara**:

- Por cada acción propia `miAccion(parametros)` **MUST** existir `validateMiAccion(parametros)`, con **la misma firma de parámetros** y retorno `Optional<BusinessMessages>`, **sin excepciones** — también las acciones de solo lectura.
  - ✅ CORRECTO: `miAccion(MiEntidad entidad, MiEntidad original)` → `Optional<BusinessMessages> validateMiAccion(MiEntidad entidad, MiEntidad original)`
  - ❌ INCORRECTO: `validateMiAccion(MiEntidad entidad)` para esa misma acción (no tiene los mismos parámetros que la acción)
- `allowPropertiesMiAccion()` (sin parámetros, retorno `AllowProperties`) **solo** si la acción recibe la entidad construida desde el request: criterio en §"`allowPropertiesXxx` y campos `servidor`".
- **MUST NOT** re-declarar `insert`/`update`/`remove`, ni sus `validateInsert/Update/Remove`, ni sus `allowPropertiesInsert/Update/Remove`: los invoca el REST automático (`/ws/rest/<FQN>`) y `DefaultModelService<T>` ya los implementa.
  Solo se sobrescribe en la `*Impl` lo que **realmente** se quiera cambiar.
- `BusinessMessage` / `BusinessMessages` se importan siempre de `com.axelor.db.modelservice`.

Heredados de `ModelService<T>` (implementados en `DefaultModelService<T>`; firmas en `../axelor-open-platform/axelor-core/src/main/java/com/axelor/db/modelservice/ModelService.java`):
- `insert(T)`, `update(T, T original)`, `remove(T)`;
- sus `validateInsert/Update/Remove` (mismos parámetros, `Optional<BusinessMessages>`);
- `allowPropertiesInsert/Update/Remove()`;
- `Map<String, Object> validate(Map<String, Object> json, Map<String, Object> context)`.

## Patrón validate + throw

**Toda** acción de la `*Impl` —propia o sobrescritura de `insert`/`update`/`remove`— **MUST** empezar llamando a su validador y disparar la excepción de negocio con `BusinessMessages::throwIfInvalid`: el servicio valida en las dos entradas, código directo y `@CallMethod`.

`insert` / `update` / `remove`:
- **No los sobrescribes** → `DefaultModelService` ya hace `validateXxx(...).ifPresent(throwIfInvalid)` + `repository.save/remove`. **MUST NOT** sobrescribirlos solo para replicar eso.
- **Los sobrescribes** (action rules, decorar el bean…) → como no se llama a `super.*` (§"Persistir: siempre `repository`, nunca `super.*`"), **MUST** poner tú `validateXxx(...).ifPresent(throwIfInvalid)` como primera línea.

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
- ❌ INCORRECTO: reimplementar el patrón con `throw new IllegalArgumentException(...)` (pierde la semántica de error de negocio de `throwIfInvalid`).

## Persistir: siempre `repository`, nunca `super.*`

**CRITICAL** — en un `*ServiceImpl` **MUST NOT** llamar **nunca** a `super.insert` / `super.update` / `super.remove`.
**Toda** acción que persista —las sobrescrituras de `insert`/`update`/`remove`, sus overloads (`insert(MiEntidadInsertDTO)`) y las acciones propias (`marcarComoFirmada`, `cambiarEstado`, …)— sigue el mismo patrón: `validateXxx(...)` como primera línea y luego `repository.save(entidad)` (alta/modificación) o `repository.remove(entidad)` (baja).

Motivo: `super.*` repetiría la validación ya hecha o, en una acción propia, le impondría `validateUpdate`, el validador de **otra** acción.

- ✅ CORRECTO: `insert` sobrescrito → `validateInsert(entidad).ifPresent(BusinessMessages::throwIfInvalid); ... return repository.save(entidad);`
- ❌ INCORRECTO: dentro de `marcarComoFirmada(...)` → `super.update(tareaFirma, original);` (arrastra `validateUpdate`, validación de otra acción)

## Estructura de la implementación

La implementación **MUST** ordenar sus métodos en estos cinco bloques, en este orden:

1. **Acciones** (sin header) — métodos `public` que ejecutan la lógica de negocio: las acciones propias y, **solo si se quieren sobrescribir**, `insert` / `update` / `remove`.
   Toda acción sigue §"Patrón validate + throw" y §"Persistir: siempre `repository`, nunca `super.*`".
   Entre el validate y el save la acción lleva **inline** lo que ella *es* (el estado que pone, los campos que fija, los pasos que la componen), para leerla sin saltar a ningún privado.
2. **Métodos de Validación** (con header) — métodos `public` que devuelven `Optional<BusinessMessages>`; **LIMIT**: 1 por cada acción (propia o `insert`/`update`/`remove` heredada).
   Aquí van también sus auxiliares `private`, y **MUST** ir aquí todo `private` que devuelva `Optional<BusinessMessages>`.
3. **AllowProperties** (con header) — métodos `public` que devuelven `AllowProperties`; **LIMIT**: 1 por cada acción (propia o `insert`/`update`/`remove` heredada) que recibe la entidad del request (§"`allowPropertiesXxx` y campos `servidor`").
   Sus auxiliares `private` pueden ir aquí.
4. **Action Rules** (con header) — métodos `private` cuyo nombre empieza por `fireActionRule_`.
   Encapsulan lo que el negocio exige **además** de la acción que los dispara (avisar, numerar, propagar); **nunca** el cuerpo de la acción ni mecánica técnica (transacciones, rollback, estados de error del software).
   - ✅ CORRECTO: `fireActionRule_NotificarCambio`
   - ❌ INCORRECTO: `fireActionRule_notificarCambio` (minúscula tras el guion bajo: el nombre va en PascalCase)
   Las dos pruebas que deciden si un método lleva el prefijo están en `k-validaciones` `reglas-negocio.md` §1.0.
   Se llaman antes o después de persistir, **dentro de la acción correspondiente**.
5. **Otras funciones** (con header) — helpers `private` que no son ni validaciones, ni allow-properties, ni action rules: utilidades, conversiones, builders, métodos compartidos, y los trozos del cuerpo de una acción cuando de verdad hace falta trocearla.

Dentro de los bloques 1, 2 y 3 los métodos **MUST** ir **en el mismo orden en que los declara la interfaz `*Service`**, con los heredados de `ModelService` que se sobrescriban (`insert`/`update`/`remove` y sus `validate*`/`allowProperties*`) delante.

Los cuatro headers se ponen **siempre**, aunque su bloque no tenga métodos.
Son tres líneas de comentario `/************...************/` y las 3 líneas de un mismo bloque **MUST** tener **exactamente el mismo número de caracteres** (ajústalas con `*`); cada header puede tener una longitud distinta de los otros.
- ✅ CORRECTO: las 3 líneas del header de `Action Rules` miden lo mismo, con la del título rellenada con `*` hasta igualarlas.
- ❌ INCORRECTO: la línea del título un carácter más corta que las dos de asteriscos (las 3 líneas de un header MUST medir lo mismo).

Verifica con:

```bash
awk '/\/\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*\*/{print NR": "length($0)}' <fichero>
```

→ `templates/service-impl.md` (cárgalo cuando crees una `*ServiceImpl` nueva o reordenes sus bloques).

## Constructor obligatorio

`ModelServiceFactory` busca por reflexión exactamente este constructor (si no existe, `IllegalStateException`):

```java
public MiEntidadServiceImpl(Class<MiEntidad> model, Repository<MiEntidad> repository) {
    super(model, repository);
}
```

- ✅ CORRECTO: `Repository<MiEntidad> repository` + `super(model, repository);`
- ❌ INCORRECTO: `super(MiEntidad.class, repository);` (hardcodea la clase en vez de usar `model`)
- ❌ INCORRECTO: `super(model, (MiEntidadRepository) repository);` (el cast sobra: el campo heredado es `Repository<T>`)
- ❌ INCORRECTO: `Repository repository` (sin el tipo genérico `<MiEntidad>`)
- Las dependencias adicionales **no van en el constructor**: son campos `@Inject`.

## Usar `repository` en los métodos

Usa directamente el campo `repository` heredado de `DefaultModelService`; no lo crees otra vez con `JpaRepository.of(MiEntidad.class)`.

- ✅ CORRECTO: `List<MiEntidad> activos = ((MiEntidadRepository) repository).findActivos();` (delega en un finder del repositorio heredado)
- ❌ INCORRECTO: `List<MiEntidad> activos = JpaRepository.of(MiEntidad.class).all().filter("self.activo = true").fetch();` (crea otro repository para la misma entidad)

`JpaRepository.of(OtraEntidad.class)` sí es válido para consultar una entidad **diferente** a la que gestiona el servicio.

## Las consultas con filtros van en el repositorio, nunca en el servicio

**CRITICAL** — cualquier consulta JPA que use `.filter()` / `.bind()` **MUST NOT** ir inline en el servicio: pertenece al repositorio, como `<finder-method>` en el XML de dominio o como método del repositorio personalizado.

- ✅ CORRECTO: `CertificadoDigital certificado = ((CertificadoDigitalRepository) repository).findByDni(dni);` (delega en un finder del repositorio, con cast al tipo específico)
- ❌ INCORRECTO: `CertificadoDigital certificado = repository.all().filter("self.dni = :dni").bind("dni", dni).fetchOne();` (consulta JPA inline en el servicio)

- El cast hace falta porque el campo heredado es `Repository<T>` y el finder está en `MiEntidadRepository` (`db/repo/`).
- El finder se define en el XML de dominio: `<finder-method name="findByDni" using="String:dni" filter="self.dni = :dni" />` (API → `references/repositories.md`).
- Si la lógica no cabe en el XML, crea un repositorio personalizado en `src/.../db/repo/MiEntidadRepository.java` que extienda el generado y añade el método allí.

## DTO de inserción (cuando el insert necesita datos especiales)

→ `dto-insercion.md` (cárgalo cuando la creación de la entidad necesite parámetros que no coinciden con la entidad).

## Convenciones clave

### Errores de negocio
Los métodos de validación **nunca lanzan `BusinessException`**: acumulan en `BusinessMessages` y devuelven `Optional`; el controlador decide cómo mostrar los errores.

```java
messages.add(new BusinessMessage("campoA", "Es requerido"));
return messages.isValid() ? Optional.empty() : Optional.of(messages);
```

### Obtener otro servicio desde un servicio

**MUST NOT** inyectarse un `ModelService` con `@Inject` —ni en otro servicio ni en un controlador—: siempre `ModelServiceFactory`.

- ✅ CORRECTO: campo `@Inject ModelServiceFactory modelServiceFactory;` y, dentro del método que lo necesite, `final OtroModelService otroServicio = (OtroModelService) modelServiceFactory.resolve(OtraEntidad.class);`
- ❌ INCORRECTO: campo `@Inject OtroModelService otroServicio;` (prohibido para un `ModelService`)

La prohibición es **solo** para `ModelService`: lo demás (`MailSender`, un `AlmacenClaveLoader`, un cliente HTTP…) sí va con `@Inject` y su binding en `module/<Subsistema>Module.java` (→ `SKILL.md` §`module/`).
Forma de binding y cuándo hace falta un `Provider` → `k-guice`.

## `allowPropertiesXxx` y campos `servidor`

**CRITICAL** → qué forma usar (`createAllowProperties` vs `createAllowAllProperties`) y cómo asignar incondicionalmente los campos `servidor` en la acción está en `k-secure-coding` §3: lectura **obligatoria** al implementar o revisar cualquier `allowPropertiesXxx` o acción que toque campos `servidor`.

`AllowProperties` es la whitelist del bind **cliente→entidad**.
El criterio es **qué recibe la acción**, no quién la llama:

- **MUST** declararlo la acción que recibe la **entidad construida desde el request** (el controlador la obtiene con `actionRequestHelper.getModel(...)`).
- **MUST NOT** declararlo la acción de **parámetros escalares** (`String dni`, `Long centroId`): no hay mapa del cliente que filtrar.

- ✅ CORRECTO: `reenviar(Correo entidad, Correo original)` declara `allowPropertiesReenviar()` (el controlador construye el `Correo` con `getModel(...)`).
- ❌ INCORRECTO: `allowPropertiesGetSituacionFirmaByDni()` para `getSituacionFirmaByDni(String dni)` (recibe un escalar: no hay entidad que filtrar).

La `*Impl` lo implementa en el bloque (3) `AllowProperties`; cómo lo consume el controlador (`service.allowPropertiesMiAccion()`, nunca inline) → `controladores.md` §"Reglas del controlador".


## Checklist 
Para desarrollar y revisar `*Service` / `*ServiceImpl`; cada ítem remite a su sección.

### Estructura básica

- [ ] Interfaz `extends ModelService<T>`; impl `extends DefaultModelService<T>` e implementa la interfaz.
- [ ] Impl en `service.impl.MiEntidadServiceImpl` con el constructor obligatorio.

### Interfaz (`*Service`)

- [ ] Cada acción propia tiene su `validateMiAccion(...)` (misma firma, `Optional<BusinessMessages>`).
- [ ] `allowPropertiesMiAccion()` solo en las acciones que reciben la entidad del request.
- [ ] **NO** re-declara `validateInsert/Update/Remove` ni `allowPropertiesInsert/Update/Remove` heredados de `ModelService<T>`, tampoco para dejarlos como stub vacío (`Optional.empty()` / default): se quedan con el heredado.
- [ ] **NO** tiene acciones cuyo retorno `Optional<BusinessMessages>` las haga "validadores disfrazados" duplicando el `validate*` del par: o es acción, o es validador.
- [ ] Si el insert necesita parámetros especiales → `record` DTO (`dto-insercion.md`).
- [ ] Orden acciones → validaciones → `allowProperties` (§"Estructura de la interfaz").

### Implementación (`*ServiceImpl`)

- [ ] **NO** sobrescribe `insert/update/remove` salvo que añada lógica real (`fireActionRule_*`, decoración del bean).
- [ ] Cada acción empieza con `validateXxx(...).ifPresent(BusinessMessages::throwIfInvalid);` y, si persiste, lo hace de verdad (**NO** devuelve la entidad sin persistir) con `repository.save/remove`, nunca `super.*`.
- [ ] Tiene `@Override` en cada método que sobrescribe de la interfaz o de la clase padre.
- [ ] La acción **NO** incluye comprobaciones inline (`if (...) throw new BusinessException(...)`) que pertenecen al validador.
- [ ] Las validaciones **nunca** lanzan `BusinessException` ni `IllegalArgumentException`.
- [ ] Ningún `ModelService` con `@Inject` (§"Obtener otro servicio desde un servicio").
- [ ] Ninguna consulta `.filter()/.bind()` inline (§"Las consultas con filtros…").
- [ ] Ningún `fireActionRule_` es el cuerpo de la acción que lo dispara (aunque dos acciones lo compartan) ni mecánica técnica (bloque 4).
- [ ] Ningún método tiene `;` sobrante tras la `}` de cierre.
- [ ] Nomenclatura `fireActionRule_<NombreEnPascalCase>` consistente (no `fireActionRule_asignarCosa` con minúscula tras el guion bajo).

### Orden de los métodos en la `*Impl`

> Este orden lo verifican los tests de `src/test/java/com/educaflow/ordenmetodos` (interfaces, `*ServiceImpl` y controladores): si cambias la regla aquí, **MUST** cambiar el test, y viceversa (cómo están hechos esos tests → `CLAUDE.md` §"Tests de convenciones").

- [ ] 5 bloques en orden, 1-3 en el orden de la interfaz, los cuatro headers siempre y de 3 líneas iguales (§"Estructura de la implementación").
- [ ] Los helpers privados que devuelven `Optional<BusinessMessages>` están en `Métodos de Validación` (§"Estructura de la implementación", bloque 2).

### Seguridad — `allowPropertiesXxx` y campos `servidor`

- [ ] Aplica `k-secure-coding` §3 (elección de forma y asignación incondicional de campos `servidor`) y sus detectores mecánicos del §3.4 al revisar.
