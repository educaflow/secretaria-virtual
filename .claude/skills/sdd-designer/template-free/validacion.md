# Reglas de verificación del diseño de una feature libre

Qué cuenta como **fallo** en un diseño libre: la validación mecánica de los XML materializados (si los hay) y las comprobaciones de estructura, cobertura, arquitectura, **estrategia de verificación** y seguridad.

Salida y «solo cumplimiento, sin olores» → contrato del verificador del motor (`../prompts/verificador.md`, cárgalo cuando actúes de verificador).

---

## 1. Validación mecánica de los XML materializados (xmllint)

Solo si `design/` contiene XML; si no hay ninguno, no aplica (sin fallo).
Cada XML **MUST** validar contra su XSD de AOP (fallo **bloqueante**), ejecutando con `Bash`, no «a ojo»:

```bash
# Desde la raíz del proyecto
XSD=../axelor-open-platform/axelor-core/src/main/resources
for f in .sdd/drafts/{iniciativa}/design/domains/*.xml; do
  [ -e "$f" ] && { xmllint --noout --schema "$XSD/domain-models.xsd" "$f" || echo "FAIL: $f"; }
done
for f in .sdd/drafts/{iniciativa}/design/views/*.xml .sdd/drafts/{iniciativa}/design/menus.xml; do
  [ -e "$f" ] && { xmllint --noout --schema "$XSD/object-views.xsd" "$f" || echo "FAIL: $f"; }
done
```

Los XML de `design/data-init/` se comprueban como XML bien formado (`xmllint --noout`) y contra las reglas de `k-datainit`.

---

## 2. Comprobaciones del diseño

Cada punto incumplido es un **fallo** con su ubicación; `design-contract.md §N` es la regla incumplida.

- **a) Estructura** (`design-contract.md` §2 y §3): frontmatter, cabecera completa y las 10 secciones en orden.
- **b) XML válidos** (§1), si los hay; cada XML materializado tiene su fila en la tabla de ficheros y viceversa.
- **c) Cobertura spec → diseño** (`design-contract.md` §3 `## 5`): reportar `REQ-` sin cubrir ni descartar con justificación, y piezas fantasma (referenciadas pero ausentes de la tabla de ficheros o de «Piezas»).
- **d) Ubicación justificada** (`design-contract.md` §3 `## 2`). Cada carpeta respeta `agent_docs/architecture-rules.md` y los `CLAUDE.md` de carpeta: nada nuevo en `subsystem/tramitador` sin justificar que es del motor; `base` sin dependencias hacia sistemas; `expedientes` sin dependencias hacia `tramitador`.
- **e) Piezas completas** (`design-contract.md` §3 `## 4`), con mensajes **exactos** (iguales a la spec).
- **f) Tests E2E** (`tests-e2e.md` §1), si la spec tiene escenarios.
- **g) Estrategia de verificación** (`design-contract.md` §3 `## 6`). **CRITICAL.** Fallos: pieza con lógica sin test ni justificación; justificación inválida de 6.1/6.2; `ESC-` ausente de 6.2; test unitario previsto que no está en la tabla de ficheros.
- **h) Pasos TDD** (`design-contract.md` §3 `## 7`).
- **i) Reglas fijas** (`design-contract.md` §5). `SecurityUtil.getUser()` y no `AuthUtils`; multicentro según `CLAUDE.md`; `AllowProperties` declarado para toda acción que reciba datos del cliente y campos `servidor` asignados incondicionalmente (`k-secure-coding` §3), con detector mecánico del anti-patrón:
  ```bash
  grep -nE "if\s*\(.*==\s*null\s*\).*set[A-Z]" .sdd/drafts/{iniciativa}/design/design.md
  ```
  cualquier coincidencia sobre un campo `servidor` es un fallo; propiedades de configuración en `axelor-config.properties`; nada de `i18n_*.csv`.
- **j) Prohibiciones** (`design-contract.md` §1.1).
- **k) Coherencia con el árbol real** (`design-contract.md` §1.2): lee cada fichero `Modificar`, nunca lo escribas.
- **l) Coherencia con las guías** (`design-contract.md` §6): reportar cada guía incumplida.
- **m) Coherencia con los tests existentes del proyecto** (`design-contract.md` §3 `## 6.3`). Vistas → `agent_docs/view-rules.md`; servicios/controladores → orden de métodos de `k-sistemas`; cruce de capas → `architecture-rules.md`. Romper alguna es fallo (no compilaría en `./gradlew clean build`).
