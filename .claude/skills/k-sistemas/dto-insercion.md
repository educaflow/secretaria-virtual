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

La implementación aplica validate + throw con el validador de **esta** acción (`validateInsert(dto)`), construye la entidad y persiste con `repository.save()`.
`validateInsert(MiEntidadInsertDTO)` y `validateInsert(MiEntidad)` son overloads distintos, ambos en la interfaz y en la impl; el de entidad **no** corre aquí.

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
