# Iniciativa de MODIFICACIÓN: ficheros, secciones y pasos (`design-contract.md` §8 y §9)

Las §N citadas sin fichero son de `design-contract.md`, salvo las de los apartados que este fichero contiene.

## Ficheros y secciones (§8)

**Iniciativa de MODIFICACIÓN de una versión existente** (la spec lo declara en su línea «Versión»; es un delta):

- El inventario mínimo **NO aplica**: la tabla lista **SOLO** los ficheros tocados por el delta, normalmente `Modificar` (`Crear` solo lo genuinamente nuevo: una fase, un documento…).
- Cada XML `Modificar` se materializa en `design/` **completo**: el fichero real **más** el delta.
- Si el delta añade o cambia perfiles (§14), el fichero maestro que los lleva (`TramiteInstance.xml` o `TipoExpedienteInstance.xml`) es fila `Modificar`, materializado entero con sus `<ace>` nuevos.
- **MUST NOT** listarse ni regenerarse ningún fichero que el delta no toque, ni aparecer ninguna fila que cree una carpeta de versión nueva.
- En las secciones del `design.md` que el delta no cambie se escribe `*(sin cambios)*`.
- **CRITICAL — «Identidad del trámite y del tipo», «Ficheros a crear o modificar» y «Pasos» van SIEMPRE completas; MUST NOT** escribirse `*(sin cambios)*` en ninguna: las dos últimas **son** el delta, y de la Identidad (→ §4, con su fila `| Modificación de | … |`) derivan `/sdd-implementer` `<tramite>`, `<vN>`, `<Entidad>` y `<basePackageName>` (`sdd-implementer/template-expediente/decomposition.md` §1) y `/sdd-create-tests-e2e` la carpeta de tests destino.
  - ✅ CORRECTO: «Máquina de estados» → `*(sin cambios)*`, y «Identidad del trámite y del tipo» → la tabla entera con valores reales, incluida su fila `| Modificación de | … |`.
  - ❌ INCORRECTO: «Identidad del trámite y del tipo» → `*(sin cambios)*` (deja al implementador sin `<Entidad>` y al generador de tests sin carpeta destino).

## Pasos (§9)

En una MODIFICACIÓN (§8) la tabla es **solo un orden relativo**: **exactamente un paso por fila** de la tabla §6 del `design.md`, renumerados `1..N` contiguos en su orden relativo; un paso de fichero cuya fila no esté en §6 **es un fallo**.
Los dos pasos que no son de fichero:

- `CreateFilesTask` existe **si y solo si** el delta **añade fases nuevas** (§9.1); si no, **MUST NOT** aparecer (`/sdd-implementer` tampoco genera su tarea: `sdd-implementer/template-expediente/decomposition.md`, reglas de instanciación).
- El paso final de verificación (`just stop build start`, §9.4) existe **siempre** y es el último.
- ✅ CORRECTO: un delta que solo cambia el `views.xml` de una fase y su `StateEventValidatorImpl.kt` → 3 pasos: el `.kt`, el `views.xml` y `just stop build start`.
- ❌ INCORRECTO: reproducir los 12 pasos poniendo «sin cambios» en los que el delta no toca, o meter `CreateFilesTask` en un delta que no añade fases.
