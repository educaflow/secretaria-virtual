# El diagrama de clases — `model.puml` y `model.png`

Un **único** `model.puml` por spec: diagrama de clases **PlantUML** de los modelos de los `entity-<Nombre>.md` y sus relaciones, más su imagen `model.png`.

**No añade información nueva**: si discrepa del texto, **manda el texto**.
Se **regeneran** al crear la spec y cada vez que cambia **cualquier entidad o relación** (campo, estado, entidad nueva o borrada, multiplicidad); en «refinar», si nada cambió, **MUST NOT** tocarlos.

## Qué contiene

- Una **clase** por cada modelo de la tabla «Modelos» (una por `entity-*.md`), con sus **campos** de «Campos», uno por línea.
- Un **enum** por cada campo de estado con ciclo de vida, con los valores de «Estados y transiciones», enlazado a su clase.
- Las **relaciones** descritas bajo «Modelos», con su tipo y su **multiplicidad** (→ «Sintaxis y convenciones»).

## Qué NO va

- Métodos.

## Sintaxis y convenciones

- Nombre de clase en **PascalCase**, idéntico al `<Nombre>` de su `entity-*.md`.
- Cada campo va sin tipo (`+ tipo de certificado`), sin anotaciones JPA ni visibilidad técnica; tipos, FQN y campos técnicos → `README.md` «Lenguaje de negocio».
- Relaciones (la flecha sale del padre):
  - `*--` **composición** (maestro-detalle con borrado en cascada);
  - `-->` **asociación** (referencia a otra entidad independiente);
  - **multiplicidad** entre comillas en los extremos (`"1"`, `"0..*"`, `"many"`).
- Un enum se declara con `enum <Nombre>` y se enlaza con `-->` a la clase que lo usa.

**Ejemplo** (coherente con los `entity-*.md` del `example/`):

```plantuml
@startuml

class SolicitudCertificado {
  + alumno solicitante
  + centro
  + tipo de certificado
  + documentos adjuntos
  + fecha de solicitud
  + estado
  + motivo de rechazo
  + fecha de resolución
  + documento emitido
}

enum EstadoSolicitud {
  PENDIENTE
  EMITIDA
  RECHAZADA
}

class AdjuntoSolicitud {
  + nombre de fichero
  + contenido
  + solicitud
}

class TipoCertificado {
  + nombre
  + descripción
}

SolicitudCertificado --> EstadoSolicitud
SolicitudCertificado "1" *-- "0..*" AdjuntoSolicitud : adjuntos
SolicitudCertificado "many" --> "1" TipoCertificado : tipo
@enduml
```

## Render a `model.png`

`model.png` **MUST** obtenerse **siempre** renderizando `model.puml` con PlantUML, **nunca** a mano; se re-renderiza cada vez que `model.puml` se crea o cambia.

- En la **carpeta de la iniciativa**, con la **última** versión del jar de PlantUML del repositorio Maven local (`~/.m2`):
  ```bash
  PLANTUML_JAR=$(find ~/.m2/repository/net/sourceforge/plantuml/plantuml \
    -name 'plantuml-*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' | sort -V | tail -1)
  java -Djava.awt.headless=true -Djava.io.tmpdir="${TMPDIR:-/tmp}" \
    -jar "$PLANTUML_JAR" -tpng model.puml
  ```
  - **CRITICAL — `-Djava.awt.headless=true`** obligatorio: sin él aborta buscando X11 (`Can't connect to X11 window server`).
  - **CRITICAL — `-Djava.io.tmpdir="${TMPDIR:-/tmp}"`** obligatorio: `/tmp` puede ser de solo lectura en el sandbox (`Can't create cache file!`).
- Si no hay jar (`PLANTUML_JAR` vacío) o el render falla, **MUST NOT** fallar en silencio: conserva `model.puml` y **avisa al usuario** de que falta `model.png`.
