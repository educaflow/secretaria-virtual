# Verificación de coherencia de `test-unit-desc.md` (`tests-unitarios.md` §7)

Las §N citadas sin fichero son de `tests-unitarios.md`, salvo las de los apartados que este fichero contiene.

La **fuente de verdad** es `design.md`: si un test no cuadra, se corrige el **test**.

### 7.1 Comprobaciones del `verificador-test-unitarios`

- **Pieza existe y es testeable:** cada `## Clase:` es una pieza marcada testeable en la tabla 6.1. No definida en el diseño → `BLOCKING`; excluida con justificación → `IMPORTANT` (se mueve a Excluidas).
- **Método existe:** cada `### Método:` existe en la pieza según «Piezas» del `design.md`; si no → `BLOCKING`.
- **Requisito existe:** cada `Verifica: REQ-…` existe en la spec y el `design.md` lo asigna a esa pieza; si no → `IMPORTANT`.
- **Cobertura cuadra:** testeadas + excluidas = todas las piezas Java/Kotlin de producción de la tabla de ficheros, y las exclusiones llevan la justificación del diseño; discrepancia → `IMPORTANT`.
- **Sin invención:** nada que no esté en el diseño → `BLOCKING`.
- **Fichero de test** en el paquete espejo de la clase; si no → `MINOR`.
- **Estructura y forma** (§5, sin código) → `MINOR`/`IMPORTANT`.

### 7.2 Tarea del `corrector-test-unitarios`

- Aplica en sitio cada incoherencia sobre `design/test-unit-desc.md`, ajustándose a §5.
- **MUST NOT** modificar `design.md` ni ningún otro fichero del diseño.
- **MUST NOT** añadir clases/métodos/requisitos que no estén en el diseño.

Contrato de salida (`OK-CORRECTO` o JSONL `P-NNN`) y bucle (LIMIT 10) → `../SKILL.md`.
