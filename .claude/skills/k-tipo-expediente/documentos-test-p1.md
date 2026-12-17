# Test P1: las expresiones Groovy de `documentospdf/`

**Test P1** (`src/test/java/com/educaflow/tiposexpedientes/documentos/ExpresionesDeDocumentoTest.java`, a mano, `tests.md`):

- Lee cada documento de `documentospdf/` **del classpath** (XML resuelto con `PdfGenerator.getExpresiones`: `nombreCampo`, inline de los dos idiomas y `visible`, fragmentos expandidos; o los nombres de campo del PDF versionado con `DocumentoPdfFactory`).
- **Compila** (no evalúa) cada expresión en un método `@groovy.transform.TypeChecked` con parámetros `<Entidad> self` y `java.time.LocalDateTime now` (`<Entidad>` = primera `<entity>` del `domains.xml`): rechaza la propiedad inexistente, el FQCN que no resuelve (enum `...V1` al versionar → `recetas/versionado.md`) y el error de sintaxis.
- Corre con `./gradlew test` (y `just build`); solo: `./gradlew test --tests 'com.educaflow.tiposexpedientes.documentos.*'`.
- **P1 NO ve** lo que depende de los datos (relación a `null`, patrón de `DateTimeFormatter` inválido): tras cambiar esas expresiones **MUST** probar el evento con datos reales (con y sin los opcionales).
- ✅ `self.tipoResolucion.title` (`ValueEnum` aporta `getTitle()`).
- ❌ `self.personaInteresada.nombreCompleto` si `Persona` no tiene ese campo (`No such property: nombreCompleto for class: ...Persona`).
- ❌ `...db.SentidoRevisionMiTramiteV1.RECHAZAR` en el XML de la `v2` (`The variable [com] is undeclared`).
