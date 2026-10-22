# Checklist: crear un tipo de expediente nuevo

1. **Trámite**: asegúrate de que existe `tramites/<tramite>/TramiteInstance.xml` (`k-tramite`); si es la primera versión, sin `<defaultTipoExpediente>` aún.
2. **Carpeta**: crea `tramites/<tramite>/v1/` con `estados.puml` (`estados-puml.md`) y `TipoExpedienteInstance.xml` (`SKILL.md` §2), los dos con las fases comunes `ENTRADA` y `VERIFICACION` tal cual (`SKILL.md` §1.2) y, detrás, las fases propias del tipo.
3. **Fases comunes**: copia `entrada/` y `verificacion/` de un tipo existente → `recetas/copiar-fase.md`; después adapta lo del tipo → `recetas/presentacion.md`.
4. **Esqueletos**: `./gradlew -q CreateFilesTask -Ptipo=src/main/java/com/educaflow/tramites/<tramite>/v1` (`SKILL.md` §3.1). No pisa las fases copiadas: genera la raíz y las fases propias.
5. **Modelo**: añade los campos a `domains.xml`, sin los cinco comunes que hereda de `ExpedienteResoluble` → `modelo.md`.
6. **Documentos**: crea `documentospdf/` → `documentos.md` (y `documentotexto.md` si es en prosa). Con más de un documento, **MUST** extraer cada sección idéntica a un fragmento `_<contenido>.xml`.
7. **Evento inicial y fases**: rellena el `triggerInitialEvent` y, en cada fase, sus `trigger<Evento>` y `onEnter<Estado>` → `phaseeventmanager.md`. Lo compartido, en `<Code>Util` (`SKILL.md` §1.7).
8. **Validadores**: rellena las `rules { }` de cada pareja (estado, evento) → `validator.md`.
9. **Vistas**: paneles en el form plantilla de la raíz (los de las fases comunes ya están en los `common-template-views.xml` de `tramites/shared`, `vistas-fases-comunes.md`) y un `<form state=...>` por estado y perfil en el `views.xml` de su fase → `vistas.md`.
10. **Permisos**: el perfil de cada estado (`CREADOR`, `TRAMITADOR`…) **MUST** estar asignado a alguien (`k-tramite` §6).
11. **Activa** la versión en el `TramiteInstance.xml` (`<defaultTipoExpediente>v1</defaultTipoExpediente>`) y compila y arranca con `./run.sh`.
12. **Prueba** navegando por **todos** los estados con usuarios de cada perfil (menú Expedientes → Trámites) (`SKILL.md` §3.4).
