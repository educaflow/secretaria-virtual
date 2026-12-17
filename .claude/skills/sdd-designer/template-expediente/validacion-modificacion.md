# Bloques B-M en una iniciativa de MODIFICACIÓN (`validacion.md` §2)

Las §N citadas sin fichero son de `validacion.md`, salvo las de los apartados que este fichero contiene.

**CRITICAL — iniciativa de MODIFICACIÓN de una versión existente** (el `design.md` lleva la fila «Modificación de» en «Identidad del trámite y del tipo»; `contexto-proyecto.md` §4.2 y `partes-diseno.md`, cárgalos cuando necesites el contexto o las partes de una MODIFICACIÓN; `design-contract.md` §8).
El diseño es un **delta**: en `design/` solo existen `design.md`, `test-e2e-desc.md`, `test-unit-desc.md` y **exactamente** los ficheros que el delta toca, y las secciones del `design.md` que no cambian dicen `*(sin cambios)*`.
Los bloques B-M se reinterpretan así **antes** de aplicarlos:

- **Ámbito reducido.** Solo sobre los ficheros y secciones **presentes** en `design/`. Que falte un fichero de `partes-diseno.md` §5.1 (cárgalo cuando dudes si un fichero ausente era obligatorio) o que una sección diga `*(sin cambios)*` **NO es fallo**: el verificador **MUST NOT** reportar `no existe` / `falta` sobre lo que el delta no toca, y el corrector **MUST NOT** crearlo ni regenerarlo (reintroduciría el as-is).
- **Coherencia contra el as-is.** Si una comprobación cruza dos representaciones y solo una está en `design/`, el lado ausente se lee del **fichero real** de la carpeta de versión modificada (el verificador puede leerlo). La incoherencia real entre el delta y el as-is sigue siendo fallo.
- **Se aplican íntegras**: C-A02, C-A03, C-A05, el Bloque K sobre las filas de la tabla §6 del `design.md` y los pasos (con las dos excepciones siguientes), C-L04, C-L05 y el Bloque M.
- **Excepciones del Bloque K** (`design-contract.md` §8 y §9), aplicadas **antes** de reportar nada (exigir la forma greenfield no converge):
  - **C-K06** y **C-K08** solo se exigen **si el delta añade fases nuevas**; sin fases nuevas el paso `CreateFilesTask` **MUST NOT** existir y su presencia **es fallo** (`design-contract.md` §9.1).
  - **C-K09** se comprueba como **orden relativo** sobre las filas de la tabla §6 del `design.md`: un paso por fila, renumerados sin huecos, `just stop build start` el último; un paso sin fila en §6 es fallo.
- **Fallos específicos de este modo**, ambos **BLOCKING**:
  - `design/` contiene un fichero que la tabla §6 del `design.md` **no** lista, o la tabla lista uno que el delta no necesita. Corrección: borrar el fichero o la fila sobrante.
  - «Identidad del trámite y del tipo», «Ficheros a crear o modificar» o «Pasos» dicen `*(sin cambios)*` en vez de ir completas (`design-contract.md` §8). Corrección: rellenarlas con los valores reales de la versión modificada (la identidad se lee de su `TipoExpedienteInstance.xml` y de su ruta): sin ellas `/sdd-implementer` no tiene `<Entidad>`.
