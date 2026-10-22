# Plantilla de `test-unit-desc.md` (`tests-unitarios.md` §5)

Las §N y rutas citadas sin fichero son de `../tests-unitarios.md`, salvo las de los apartados que este fichero contiene.

El subagente escribe un fichero con esta estructura exacta:

```markdown
# Tests unitarios

Descripción de los tests unitarios (JUnit 5 + Mockito) por clase y método para el diseño. **Solo descripción, sin código**: `/sdd-implementer` genera el código a partir de aquí. Las reglas que viven solo en la capa cliente/XML (`U-`) no se testean aquí (van como E2E en `test-e2e-desc.md`).

## Convenciones
- JUnit 5 (Jupiter) + Mockito (`MockitoExtension`). Estáticos del stack con `Mockito.mockStatic`.
- Nombres de test: `metodo_condicion_resultadoEsperado`.

---

## Clase: `<FQN de la clase>`  —  <servicio | controlador | helper>

**Responsabilidad:** <qué hace, según el diseño>
**Colaboradores a mockear:** <repositorios, otros servicios, SecurityUtil (estático), Beans/ModelServiceFactory, I18n, ActionRequest/ActionResponse…>
**Origen diseño:** <métodos y reglas V/R/CC de design.md que cubren estos tests>

### Método: `<firma del método>`

- **`<nombre_test>`** — Tipo: happy|error|borde. Verifica: `V-…`/`R-…`/`CC-…` (o `—`).
  - **Arrange:** <entrada; mocks programados y qué devuelven>.
  - **Act:** <invocación>.
  - **Assert:** <retorno esperado / excepción + mensaje exacto / verify(...)>.
- **`<otro_test>`** — …

(repite por cada método público con lógica)

---

## Clase: `<FQN>` — sin lógica testable
**Motivo:** <p.ej. POJO de dominio generado por Axelor; sin métodos con lógica>.

---

## Cobertura
- Clases con lógica descritas: <N>.
- Clases omitidas (sin lógica): <lista>.
- Reglas server-side cubiertas (`V`/`R`/`CC`): <lista>.
- Reglas solo-cliente excluidas (E2E en test-e2e-desc.md): <lista de `U-`>.
```
