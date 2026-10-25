# k-secure-coding — Ejemplos de `validate*` (§9)

Los `§N` remiten a `SKILL.md`.

## §9.1 Forma general de un `validate*`

✅ CORRECTO:

```java
@Override
public Optional<BusinessMessages> validateUpdate(Correo nuevo, Correo original) {
    if (seCumpleLaValidacionA(nuevo, original)==false) {
        return Optional.of(BusinessMessages.single(I18n.get("Mensaje de negocio explicando que no se cumple la validación A.")));
    }
    return Optional.empty();
}
```

✅ CORRECTO (`update` sobrescrito: `validate*` como primera línea y luego el flujo normal —asignaciones `servidor`, restauraciones de inmutables (§3.3), `repository.save/remove`—):

```java
@Override
public Correo update(Correo nuevo, Correo original) {
    validateUpdate(nuevo, original).ifPresent(BusinessMessages::throwIfInvalid);
    nuevo.setFechaCreacion(original.getFechaCreacion());
    return repository.save(nuevo);
}
```

❌ INCORRECTO (repite inline la comprobación de la `VAL-` en lugar de dejarla solo en `validateUpdate` → `k-sistemas/servicios.md` §"Checklist", `*ServiceImpl`):

```java
if (seCumpleLaValidacionA(nuevo, original)==false) throw new IllegalStateException(I18n.get("Mensaje de negocio explicando que no se cumple la validación A."));
```

## §9.2 Entidad que NUNCA admite la operación

✅ CORRECTO:

```java
@Override
public Optional<BusinessMessages> validateUpdate(Correo nuevo, Correo original) {
    return Optional.of(BusinessMessages.single(I18n.get("El correo es inmutable tras su creación.")));
}

@Override
public Correo update(Correo nuevo, Correo original) {
    validateUpdate(nuevo, original).ifPresent(BusinessMessages::throwIfInvalid);
    throw new UnsupportedOperationException(I18n.get("El correo es inmutable tras su creación."));
}
```

❌ INCORRECTO: solo el `throw` sin `validate*` (el usuario recibe un error técnico, no el mensaje de negocio) o solo el `validate*` sin `throw` (un caller que ignore el `Optional` persiste).
