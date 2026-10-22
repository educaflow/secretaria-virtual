# 2.2.b Copiar una fase suelta a otro tipo de expediente

La subcarpeta de una fase es autocontenida salvo por dos cosas que hay que llevarse a mano al destino:

1. Los **paneles** que sus `<include-panels>` referencian (form plantilla del `views.xml` de la raíz).
2. Los **campos** del `domains.xml` que usan sus validaciones y sus vistas.

Después: añadir la `<fase>` con sus `<state>` al `TipoExpedienteInstance.xml` del destino, y sustituir el `<Code>` y el paquete igual que en `recetas/versionado.md` §2.2.

**Todo tipo nuevo** copia así de un tipo existente las carpetas `entrada/` y `verificacion/` de las fases comunes (`SKILL.md` §1.2), con estas diferencias:

- Paneles: los comunes **no** se llevan (→ `vistas-fases-comunes.md`); sí los propios del origen que los forms incluyan (sus datos, su anexo), sustituidos por los del destino.
- Campos: los cinco comunes de `ExpedienteResoluble`, de la que el destino **MUST** extender (→ `modelo.md` §4.1, `recetas/presentacion.md` §1.1).
- De cada `trigger*` y `rules { }` se queda lo común y se cambia lo propio del origen (campos de datos, guardas, anexos, destino de `VERIFICAR`).
