# 2.2.b Copiar una fase suelta a otro tipo de expediente

La subcarpeta de una fase es autocontenida salvo por dos cosas que hay que llevarse a mano al destino:

1. Los **paneles** que sus `<include-panels>` referencian (form plantilla del `views.xml` de la raíz).
2. Los **campos** del `domains.xml` que usan sus validaciones y sus vistas.

Después: añadir la `<fase>` con sus `<state>` al `TipoExpedienteInstance.xml` del destino, y sustituir el `<Code>` y el paquete igual que en `recetas/versionado.md` §2.2.

**Todo tipo nuevo** copia así de un trámite escrito a mano las carpetas `entrada/` y `verificacion/` de las fases comunes (`SKILL.md` §1.2).
En el árbol ya no queda ninguno que las tenga: se miran en el commit `bf99c2ce`, con `git show bf99c2ce:<ruta>` (con la ruta de una carpeta lista lo que contiene).

- `src/main/java/com/educaflow/tramites/alumnos/anulacion_matricula_ciclo_formativo/v1/`
- `src/main/java/com/educaflow/tramites/profesores/justificacion_falta_profesorado/actual/v1/`

**MUST NOT** copiarlas de la versión actual de esos trámites: la genera el marco (`SKILL.md`, CRITICAL del principio).

Diferencias con la copia de una fase cualquiera:

- Paneles: los comunes **no** se llevan (→ `vistas-fases-comunes.md`); sí los propios del origen que los forms incluyan (sus datos, su anexo), sustituidos por los del destino.
- Campos: los cinco comunes de `ExpedienteResoluble`, de la que el destino **MUST** extender (→ `modelo.md` §4.1, `recetas/presentacion.md` §1.1).
- De cada `trigger*` y `rules { }` se queda lo común y se cambia lo propio del origen (campos de datos, guardas, anexos, destino de `VERIFICAR`).
