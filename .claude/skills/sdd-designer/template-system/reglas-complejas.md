# Parte del diseño: reglas de negocio complejas

Por cada regla `R-<Entidad>-NNN` que cumpla algún criterio de §1, **el diseñador** crea `design_<n>/rules/R-<Entidad>-NNN.md` con el formato de §3 y lo referencia desde el comentario del método `fireActionRule_*` en `design.md`.

**Cuándo se incluye:** solo si **alguna** regla `R-` cumple al menos un criterio de §1; si ninguna, **no se crea** `design_<n>/rules/` ni referencias a ella.

**Quién más lo usa** (`README.md` §2): el **verificador** comprueba que cada `R-` compleja tiene su `rules/R-*.md` con este formato y sin cuerpos Java (`validacion.md` §2.g); el **corrector** solo lo consulta si un fallo reportado afecta a un `rules/R-*.md`.

---

## 1. Criterios para considerar una regla "compleja"

Una regla `R-<Entidad>-NNN` es compleja —y necesita su `rules/R-<Entidad>-NNN.md`— si su implementación cumple **al menos uno**:

- **Clases auxiliares** propias (helpers, builders, calculadoras, parsers, generadores) que no encajan en el `*ServiceImpl` ni son utilidades genéricas de `base/infrastructure/`.
- **Tipos propios** (DTOs, value objects, records, sealed types) que no son entidades JPA y no existen ya.
- **Interfaces nuevas** (estrategias, adaptadores de integración, ports).
- **Máquina de estados** con transiciones, guardas y acciones por transición.
- Coordina **varios subsistemas** o servicios (más de dos colaboradores externos al servicio del `fireActionRule_*`).
- Integra con un **sistema externo** (SMTP, HSM, firma, OCR, registro telemático, pasarela de pagos…) más allá de un wrapper trivial.
- **Algoritmo no trivial** (planificación, optimización, conciliación, paginación específica, retry/backoff con políticas).
- **Efectos colaterales transaccionales** complejos (commit/rollback parcial, idempotencia, deduplicación, locks).
- Genera artefactos (PDF, CSV, XML firmado) con diseño propio de plantilla, contenido y composición.

Una regla de 2-3 llamadas directas a un servicio existente **no** es compleja: se documenta inline en el comentario del `fireActionRule_*` del `design.md`, sin fichero aparte.

---

## 2. Cómo se diseña cada regla compleja (en orden)

1. **Análisis de la regla** (sección `## Análisis de la regla`), funcional y paso a paso: qué se dispara y cuándo; qué lee y de dónde; qué acciones y en qué orden; efectos colaterales y garantías de transaccionalidad/idempotencia; errores y su tratamiento; entradas/salidas de cada colaborador. **Solo después** se pasa al diseño detallado.
2. **Diseño detallado**, **sin código Java real**: clases nuevas (FQN, responsabilidad, firmas + comentario), interfaces (métodos + justificación), tipos propios (campos y semántica), diagrama de secuencia (ASCII o lista numerada), tabla de errores y el contenido del `fireActionRule_*` (firma + comentario con la secuencia de llamadas, referenciando este fichero).

---

## 3. Formato del fichero `rules/R-<Entidad>-NNN.md`

````markdown
# R-<Entidad>-NNN — <título corto de la regla>

**Entidad:** <Entidad>
**Origen spec:** <RN-<Entidad>-NNN, …>
**Operación:** insert | update | remove | <operación custom>
**Momento:** Antes | Después de repository.save/remove
**Servicio host:** com.educaflow.subsystem.<x>.service.impl.<Entidad>ServiceImpl
**Método host:** fireActionRule_<nombreLegible>(<firma>)

## Análisis de la regla
<descripción funcional paso a paso del qué/cuándo/cómo/errores>

## Diseño detallado

### Clases nuevas
- <FQN> — <responsabilidad en una frase>
  - <firma de método> — <comentario>
  - …

### Interfaces
- <FQN> — <responsabilidad y justificación>
  - <firma de método> — <comentario>

### Tipos propios
- <FQN> (record/value object/enum) — <campos> — <semántica>

### Diagrama de secuencia
fireActionRule_<x>
  ├─ <Colaborador1>.metodo(...) → <qué devuelve>
  ├─ <Colaborador2>.metodo(...) → <qué devuelve>
  └─ …

### Errores
| Condición | Origen | Tratamiento |
|-----------|--------|-------------|
| <cuándo>  | <clase.método> | <BusinessMessages | excepción | log + retry | …> |

### Contenido del método `fireActionRule_*`
```java
// Firma:
<firma completa>
//   Implementa R-<Entidad>-NNN (Origen spec: RN-<Entidad>-NNN). Diseño detallado en design/rules/R-<Entidad>-NNN.md.
//   Secuencia:
//     1. <llamada 1>
//     2. <llamada 2>
//     …
```
````

En `design.md`, el comentario del `fireActionRule_*` referencia el fichero (`Diseño detallado en design/rules/R-<Entidad>-NNN.md`) y la matriz de trazabilidad marca la regla con un puntero a él, p.ej.:

```
| R-Bar-003 | RN-Bar-008 | BarServiceImpl.fireActionRule_publicar (Después de repository.save) | Detalle: design/rules/R-Bar-003.md |
```
