# DTO de inserción (cuando el insert necesita datos especiales)

Si la creación necesita parámetros que no coinciden con la entidad: `record` DTO en el paquete del servicio.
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

- La implementación aplica validate + throw con el validador de **esta** acción (`validateInsert(dto)`).
- `validateInsert(MiEntidadInsertDTO)` y `validateInsert(MiEntidad)` son overloads distintos y el de entidad **no** corre aquí.
- El de DTO se declara en la interfaz y se implementa en la impl; el de entidad se hereda de `ModelService<T>` sin redeclararlo y solo se sobrescribe en la impl si cambia algo (→ `servicios.md` §"Estructura de la interfaz").
- `validateInsert(dto)` sigue el patrón de errores de negocio de `servicios.md` (acumula en `BusinessMessages` y devuelve `Optional`).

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
```
