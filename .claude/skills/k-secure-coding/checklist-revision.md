# k-secure-coding — Checklist de revisión

Los `§N` remiten a `SKILL.md`.

Aplica a cada PR o cambio que toque `*ServiceImpl`, `*Controller`, vistas XML con `<form>` que escriben en BD, o que añada un endpoint.

- [ ] **`allowPropertiesXxx`** (§3.2):
  - cada entidad nueva, subclases incluidas, tiene su `*ServiceImpl` (sin él, allow-all);
  - salvo subclases de `Expediente`: ningún `*ServiceImpl` deny-all tipo a tipo (se decide en `createdatainittipoexpediente`) y su Vía B no se da por protegida por validar por evento;
  - declarado en cada acción que recibe la entidad del request (no en las de parámetros escalares);
  - whitelist solo con `cliente`;
  - allow-all solo si todos los `servidor` se asignan incondicionalmente;
  - sin campos → `createDenyAllProperties()`.
- [ ] **Asignación incondicional** (§3.3): ningún `if (campo == null) setCampo(...)` para un campo `servidor`; inmutables restaurados desde `original` en `update`.
- [ ] **Alta vía DTO** (§3.5): el DTO no trae campos `servidor`.
- [ ] **Padre de un alta anidada** (§3.6): en la whitelist de `insert` como `cliente`, validado en `validateInsert` (indicado, autorizado, estado), fuera de la whitelist de `update`.
- [ ] **Multi-centro** (§4):
  - toda consulta de detalle/listado filtra por los centros del usuario (salvo en expedientes, donde el centro es `expediente.centro`);
  - administradores en rama explícita, nunca quitando el filtro sin más;
  - validaciones por tipo de usuario con el `CentroUsuario` en juego (`user.getCentroUsuario(centro)`);
  - en XML `<context>` + `:nombrePlano` (nunca `:__user__.campo`);
  - `<action-view>` de centro con `<domain>`.
- [ ] **Centro al crear** (§4): llega del contexto (padre/expediente) y `validateInsert` comprueba que está indicado, es un centro autorizado (o el del expediente, en trámites) y su estado admite la operación.
- [ ] **JPQL/SQL** (§5): todo filtro con `:param` + `bind`; ninguna query concatena input.
- [ ] **Logs** (§6): nada de la lista prohibida de §6; parametrizados; CRLF saneados.
- [ ] **Adjuntos** (§7): tipo por contenido, límite de tamaño, `filename` saneado.
- [ ] **Secretos** (§8): nada hardcodeado en el diff; ningún response devuelve campos sensibles; `encrypted="true"` + solo escritura en el form.
- [ ] **`validate*`** (§9):
  - las `VAL-` en el servicio; ni en el controller ni solo en XML/JS;
  - acciones propias con su `validateMiAccion` como primera línea;
  - `insert/update/remove` sin `super.*`: persisten con `repository` y `validateXxx(...).ifPresent(throwIfInvalid)` como primera línea;
  - operación nunca admitida: `validate*` siempre rechaza + `UnsupportedOperationException` en `update`/`remove` (§9.2).
- [ ] **UI ≠ seguridad** (§1): eliminar cualquier suposición «readonly en UI → no hace falta validar en servidor».
