## 5. Chequeo de conformidad (verificador-build)

Compilar y pasar los tests no detecta lo escrito **de más**: por eso, **solo** con `BUILD SUCCESSFUL`, el verificador-build **MUST** ejecutar este chequeo antes de `OK-COMPILA`.

### 5.1 Conformidad de superficie de las clases

Qué exigen los tests sobre esa superficie: `tests-existentes.md` §2.

1. Superficie **declarada**: unión de §8, §9 y §10 del `design.md` (copiadas en las `task_NN.md`): lista de `trigger<Evento>`, lista de `onEnter<Estado>`, tablas de cobertura de cada fase y el único `triggerInitialEvent`.
2. Superficie **real**: métodos anotados `@WhenEvent`, `@OnEnterState` y `@BeanValidationRulesForStateAndEvent` de cada clase del trámite, más los métodos y clases públicos añadidos.
3. Compara y **MUST** reportar como `CONFORMANCE`:
   - un anotado que **sobra** (su evento, estado o pareja no está declarado para **esa** fase);
   - uno que **falta**;
   - un método **renombrado** o con **firma distinta** de la declarada;
   - cualquier clase, método público, campo o constante **añadido** que ninguna sección del `design.md` liste.
4. Los métodos **preexistentes** a la iniciativa (no añadidos por su `git diff`) **MUST NOT** reportarse.

### 5.2 Conformidad de inventario de ficheros

Compara los ficheros **reales** de la carpeta del trámite con la tabla `## 6` del `design.md` (copiada en las tareas).
**MUST** reportar como `CONFORMANCE` cualquiera **de más** y cualquiera **de menos**.

**Exclusiones** (no se comparan en ninguna dirección):

| Excluido | Motivo |
|---|---|
| `**/estados.png` | Lo genera `GenerateDocs`; el `.puml` **sí** se compara |
| `documentospdf/originales/**` | Material de entrada aportado a mano |
| `build/**` y todo lo generado (`States.java`, data-init de trámites/tipos, vistas preprocesadas, PDFs compilados) | No están en `src/` |

**CRITICAL — excepción de los `i18n_*.csv`**: excluidos por nombre, **pero** un `i18n_es.csv` o `i18n_ca.csv` presente en el `git diff` de la iniciativa bajo `src/main/java/com/educaflow/tramites/…` **MUST** reportarse como `CONFORMANCE` bloqueante con la corrección de **borrarlo** (→ `implementation.md` §5).

### 5.3 Formato del hallazgo

Línea JSONL de `build.md` §3 con `tipo: CONFORMANCE`, `tarea` = la más cercana (o `null`) y `correccion` = eliminar lo que sobra o añadir lo que falta según el diseño; si falta en el diseño, volver a `/sdd-designer`.

> **Ejemplo** (ilustrativo, NO normativo), con nombres inventados:
>
> ```jsonl
> {"id":"E-004","tipo":"CONFORMANCE","fichero":"src/main/java/com/educaflow/tramites/solicitud_de_ejemplo/v1/revision/PhaseEventManagerImpl.java","ubicacion":"triggerArchivar","tarea":"task_07.md","mensaje":"Metodo @WhenEvent triggerArchivar cuyo evento ARCHIVAR no esta declarado en ningun <state> de la fase REVISION ni en design.md seccion 9.","correccion":"Eliminar triggerArchivar: es superficie inventada (build-corrector.md)."}
> ```
