## 3. Materializar según la naturaleza de la tarea

- **Tarea de XML ya materializado** (dominio, vista): localiza el XML en `design/...`, `mkdir -p` de la carpeta destino y `cp` literal (`implementation.md` §1).
  Si el destino existe decide la columna `Acción` de la fila que la tarea trae:
  - `Crear` + destino no existe → copiar.
  - `Crear` + destino existe → `CONFLICT: {tarea} — ya existe {ruta destino}`.
  - `Modificar` + destino existe → **comprobación de conservación** antes de sobrescribir: todo elemento con nombre del fichero real (campo, enum, finder, panel, botón, acción) **MUST** estar en el XML del diseño, salvo los listados en `## Eliminaciones declaradas` del `design.md` (ausente = nada se elimina).
    Pasa → sobrescribe con el fichero del diseño (no es CONFLICT).
    Falla → `CONFLICT: {tarea} — el XML del diseño perdería elementos preexistentes no declarados: {lista}` (salida: `/sdd-designer` en modo Revisar/Modificar).
    **MUST NOT** fusionar los dos ficheros a mano.
  - `Modificar` + destino no existe → `BLOCKED: {tarea} — la base que el diseño asume no existe: {ruta destino}`.
- **Tarea de `menus.xml`**: extrae los `<menuitem>` de `design/menus.xml` e insértalos en `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml` justo antes de `</object-views>`.
  `<menuitem name="...">` ya existente con el mismo `name` → `CONFLICT: {tarea} — <menuitem name="..."> ya existe`.
  Tras fusionar **MUST** validar:
  ```bash
  xmllint --noout --schema ../axelor-open-platform/axelor-core/src/main/resources/object-views.xsd \
    src/main/java/com/educaflow/secretariavirtual/menus/menus.xml
  ```
  Si falla → `BLOCKED: {tarea} — xmllint no valida el menus.xml fusionado: {detalle}`.
- **Tarea de Java** (servicios, controladores, repositorios, DTOs, jobs, datos iniciales, seguridad) → `materializar-java.md`.
- **Tarea de tests** unitarios → `tests-code.md` (también delega en `developer-code-implementer`).

`developer-code-implementer` implementa únicamente la tarea recibida, sin diseños de otras iniciativas → `SKILL.md` §2.1.
