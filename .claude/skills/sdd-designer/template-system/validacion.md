# Reglas de verificación del diseño de un sistema

Define **qué cuenta como fallo en un diseño**: la validación XML mecánica (§1) y las comprobaciones de cobertura, coherencia y seguridad (§2); las de vistas, incluida la **auditoría de layout**, viven en `vistas.md` §3 (invocado desde §2.f).
Lo aplica el **verificador** sobre `design/`; el **corrector** lo usa para saber qué arreglar.

**Contrato de salida del verificador:** cualquier fallo se reporta claro (qué falla, en qué fichero, por qué); sin nada que corregir, responde **exactamente** `OK-CORRECTO`.

---

## 1. Validación mecánica de los artefactos XML (xmllint)

- Cada XML del diseño **MUST** validar contra su XSD; uno que no valida es **fallo bloqueante**.
- La ejecuta **el verificador** corriendo con `Bash` el script `validate.sh` de esta plantilla (fuente de verdad, junto a este fichero): **MUST** ejecutarlo; **MUST NOT** sustituirlo por una inspección manual.
  - **Dominios** (`design/domains/*.xml`) → `../axelor-open-platform/axelor-core/src/main/resources/domain-models.xsd`
  - **Vistas y menús** (`design/views/*.xml`, `design/menus.xml`) → `../axelor-open-platform/axelor-core/src/main/resources/object-views.xsd`

```bash
# Desde la raíz del proyecto, con la carpeta del diseño a validar:
bash {ruta-de-esta-plantilla}/validate.sh .sdd/drafts/{iniciativa}/design
# Imprime "FAIL: <fichero>" (con el error de xmllint) por cada XML inválido,
# y como última línea "VALIDACION-XML: OK" (código 0) o "VALIDACION-XML: FAIL" (código ≠0).
```

- Cada línea `FAIL: <fichero>` (o código de salida `≠0`) es **fallo bloqueante** que el verificador **MUST** reportar con el error de `xmllint` y el fichero afectado.

---

## 2. Comprobaciones del diseño

Cada punto incumplido es un **fallo** a reportar con su ubicación; las referencias `design-contract.md §N` son la regla que el diseño debía cumplir.

- **a) Estructura.** `decisiones.md` y los `log_*.txt` los declara el motor (`sdd-designer` §2.5): no son fallos de estructura.
  `design.md` con frontmatter `type: design` (más `template:` copiada de la spec) y las secciones canónicas (cabecera + metadatos, `## Ficheros a crear o modificar`, `## Pasos` en el orden obligatorio, la matriz de trazabilidad — `design-contract.md` §7, §8, §10).
  Un `domains/<Entidad>.xml` por entidad del spec; un `views/<Fichero>.xml` por `<action-view>`; `menus.xml`.
  Cada `rules/R-*.md` referenciado desde `design.md` y viceversa.
- **b) XML válido** (§1). **MUST** ejecutar `validate.sh`; cualquier `FAIL: <fichero>` o código `≠0` es fallo bloqueante.
- **c) Cobertura spec → V/R/U → ubicación** (`design-contract.md` §2, §4). Cada `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` del spec aparece como `Origen spec` de al menos una V/R/U en la matriz (o, para `CC-` de lectura, en un campo del modelo), **o** está en "Reglas del spec descartadas" con justificación; cada ubicación de la matriz existe en un fichero real del diseño.
  Reportar: reglas sin cubrir y entradas con referencia rota.
- **d) Frontera de confianza — AllowProperties y campos `servidor`** (`design-contract.md` §3, §8.2, §8.3 + `[[k-secure-coding]]` §3). Con acciones invocadas desde `@CallMethod`, la sección **MUST** existir; columnas `Origen` coherentes con las líneas `Input AllowProperties` y los `CC-` del spec; cualquier incumplimiento de `[[k-secure-coding]]` §3 es vulnerabilidad de mass-assignment.
  Detector del anti-patrón en campos `servidor`:
  ```bash
  grep -nE "if\s*\(.*==\s*null\s*\).*set[A-Z]" .sdd/drafts/{iniciativa}/design/design.md
  ```
  Cualquier coincidencia sobre un campo `servidor` es fallo (corrección: eliminar el `if`).
- **e) Reglas arquitectónicas** (`design-contract.md` §6; capas en §5; sin cuerpos Java, §1.1). FQN coherentes (`com.educaflow.subsystem.X.…` / `com.educaflow.system.X.…`); cada V/R/U en su capa; ningún módulo Guice para `ModelService`; ningún listener JPA para lógica de negocio; parámetros del controlador `actionRequest`/`actionResponse`.
- **f) Vistas** (`vistas.md` §3). Aplica **todas** sus comprobaciones y detectores sobre `views/*.xml`, `menus.xml` y los resúmenes estructurales del `design.md`, incluida la **auditoría de layout (ASCII Layout)** de cada `<form>`; los de `buttons-panel` son **bloqueantes**.
- **g) Reglas R complejas** (`reglas-complejas.md`). Cada `R-` que cumple los criterios tiene su `rules/R-<Entidad>-NNN.md` (y viceversa); ningún `rules/R-*.md` con cuerpos Java.
- **h) Prohibiciones en `design.md`** → `design-contract.md` §1.1: sin cuerpos de método Java, sin JPQL real, sin acoplamiento a `expedientes`/`tramites`.
- **i) Tests E2E** (`design/test-e2e-desc.md`, `tests-e2e.md`). Con escenarios en el spec, `test-e2e-desc.md` **MUST** existir y cada escenario aparece como `Origen ESC` en al menos un test; cada `Verifica` y `Pantalla principal` referencia algo existente.
  Sin escenarios no se exige.
- **j) Coherencia diseño ↔ spec** (`design-contract.md` §1.3).
  - **Nueva** (sin marcador de existente en su `entity-*.md`/`screen-*.md`): campos de cada `domains/<Entidad>.xml` = su `entity-*.md` (nombres y enums); columnas/paneles de `views/*.xml` = su `screen-*.md`; `<menuitem>` = menús del spec.
  - **Existente** (fila `Modificar`): el verificador **MUST** leer (nunca escribir) el fichero real de `src/main/...` que la fila referencia y comprobar: (1) todo campo/enum del **delta** está en el XML del diseño; (2) todo elemento del **fichero real base** está en el XML, salvo "Eliminaciones declaradas" — conservar lo preexistente es obligación, no fallo; (3) ningún elemento del XML está fuera de base ∪ delta.
    Reportar: elemento preexistente perdido sin declarar o añadido sin origen en el spec.
- **k) Guías de diseño.** Si existe `design-guidelines.md`, el diseño **MUST** respetarlo (encapsulaciones, nombres prescritos, mecanismos obligatorios, patrones a evitar); reportar cada guía incumplida con la ubicación de la fuga.
- **l) Acciones coherentes con el árbol real.** Cada fila `Modificar` referencia un fichero que **existe** y cada `Crear` uno que **no existe**; lo contrario es fallo (corrección: cambiar la Acción y aplicar `design-contract.md` §1.3).
