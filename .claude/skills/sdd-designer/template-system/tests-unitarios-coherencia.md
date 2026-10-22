# Verificación de coherencia de `test-unit-desc.md` (`tests-unitarios.md` §7)

Las §N citadas sin fichero son de `tests-unitarios.md`, salvo las de los apartados que este fichero contiene.

El bucle **`verificador-test-unitarios`** (busca incoherencias entre `test-unit-desc.md` y el diseño) → **`corrector-test-unitarios`** (las corrige), su contrato de salida (`OK-CORRECTO` o JSONL `id`/`severidad`/`fichero`/`ubicacion`/`origen`/`problema`/`correccion`) y su LIMIT 10 → `SKILL.md` §13.
La **fuente de verdad** es `design.md`: si un test no cuadra, se corrige el **test**, nunca el diseño.

### 7.1 Comprobaciones del `verificador-test-unitarios`

**MUST NOT** haber en `test-unit-desc.md` clases, métodos ni reglas que no estén en el diseño (cualquier elemento inventado → `BLOCKING`):
- **Clase:** cada `## Clase: <FQN>` es una clase que el diseño crea o modifica (inventario de `design.md`); si no → `BLOCKING`.
- **Método:** cada `### Método: <firma>` existe en esa clase según el diseño (nombre y, si el diseño la fija, firma compatible); inexistente o de otra clase → `BLOCKING`.
- **Regla:** cada `Verifica: V-…/R-…/CC-…` es una regla que el diseño define para ese método/clase; inventada o mal asignada → `IMPORTANT`.

Además:
- **Cobertura veraz:** las clases con lógica coinciden con las del diseño, las omitidas «sin lógica testable» no la tienen y cada regla server-side listada como cubierta tiene ≥1 test; discrepancia → `IMPORTANT`.
- **Solo-cliente:** las `U-` van como excluidas; una `U-` testeada como unitaria → `IMPORTANT`.
- **Forma:** estructura de la plantilla §5 y sin código Java (§2); desvíos → `MINOR`/`IMPORTANT` según gravedad.

### 7.2 Tarea del `corrector-test-unitarios`

- Aplica **en sitio** sobre `design/test-unit-desc.md` cada incoherencia (eliminar/reasignar la clase/método/regla inexistente, corregir la cobertura, mover la `U-` a excluidas…), ajustándose a la plantilla §5.
- **MUST NOT** modificar `design.md` ni ningún otro fichero del diseño.
- **MUST NOT** introducir clases/métodos/reglas que no estén en el diseño.
