# Parte del diseño: tests E2E

**El diseñador** escribe `design_<n>/test-e2e-desc.md` a partir de los escenarios `ESC-NNN` de la spec.

**Cuándo se incluye:** siempre que `specification.md` contenga al menos un `ESC-NNN`; si no tiene ninguno, no se crea y la «Estrategia de verificación» del `design.md` lo justifica.

Cada `ESC-NNN` se convierte en uno o más tests `T-NNN` Given/When/Then en lenguaje de negocio, con los nombres reales de pantallas, botones, campos y mensajes que el propio diseño fija.
**MUST NOT** incluir comandos `playwright-cli` ni selectores CSS.

---

## 1. Reglas de materialización

- Numeración `T-NNN` de tres dígitos, global al fichero y sin huecos.
  **Arranca en el siguiente al mayor `NNN` de la carpeta destino** `**Carpeta de tests E2E:**` del `design.md`:
  ```bash
  ls <Carpeta de tests E2E>/t-*.desc.md 2>/dev/null
  ```
  Carpeta vacía o inexistente → `T-001`; con tests persistidos → el siguiente al mayor `NNN`.
  **MUST NOT** rellenar huecos.
  **CRITICAL**: el `T-NNN` llega intacto al nombre del fichero persistido en una carpeta que **comparten** iniciativas, y este es el único punto que evita el choque.
- Cabecera de cada test: `Origen ESC` (mínimo 1), `Verifica` (lista de `REQ-NNN` que ejerce, o `—`), `Pantalla principal` (pantalla o parte de la aplicación donde ocurre), `Tipo` (`happy` | `error` | `UI` | `no-regresion`) y **`Manual`** (`no`, o `sí — <motivo>`).
- **`Manual: sí — <motivo>`** **solo** si el escenario de la spec lleva ` *(manual: <motivo>)*` o la «Estrategia de verificación» del `design.md` lo declara manual con justificación; el motivo se copia.
  Qué cuenta como manual → `design-contract.md` §3 `## 6` (tabla 6.2).
  **MUST NOT** marcar manual un test por laborioso.
  Un test manual se describe **entero**, con todos sus pasos y aserciones: es el único registro ejecutable de ese escenario.
- **Cobertura mínima obligatoria**: cada `ESC-NNN` de la spec es `Origen ESC` de al menos un test; un escenario con ramas puede dar más de uno.
- Pasos con `Dado`/`Cuando`/`Y`/`Entonces`, con los nombres reales entrecomillados.
- Cada test es **autosuficiente e independiente**: login del actor, preparación de sus datos, acción, verificación y, **si cambió algo global** (p. ej. una configuración), lo **deshace al final**.
- `test-e2e-desc.md` **MUST** empezar con la sección `## Estado inicial de la base de datos`: los datos de «Recursos y datos iniciales» de la spec y la **tabla de usuarios** (`| Login | Contraseña | Rol / Tipo | Centro |`) de **cada** actor que inicia sesión en algún test, sacados de los datos de demo que usó la spec (`admin`/`admin` para el administrador).

- ✅ CORRECTO `Manual`: `no` · `sí — la firma abre AutoFirma__!! en la máquina del usuario`
- ❌ INCORRECTO: `Manual: sí — el flujo es muy largo` (laborioso ≠ manual), omitir el campo `Manual` (es uno de los campos obligatorios de la cabecera).

---

## 2. Plantilla de `test-e2e-desc.md`

→ `plantillas/test-e2e-desc.md` (cárgalo cuando escribas `test-e2e-desc.md` o, como corrector, lo reescribas).

---

## 3. Checklist de los tests

Cada punto cita una regla de §1.

- [ ] ¿Empieza con «Estado inicial de la base de datos» y su tabla de usuarios cubre a **cada** actor que inicia sesión?
- [ ] ¿Cada `ESC-NNN` de la spec es `Origen ESC` de al menos un test?
- [ ] ¿Cada test tiene los cinco campos de cabecera, incluido `Manual`?
- [ ] ¿Cada `Manual: sí` viene de un ` *(manual: …)*` de la spec o de la «Estrategia de verificación», y ninguno es «manual» por laborioso?
- [ ] ¿Cada `REQ-` de `Verifica` existe en la spec?
- [ ] ¿Cada pantalla, botón, campo o mensaje de los pasos existe en el diseño o en la spec (no inventado)?
- [ ] ¿Pasos en `Dado`/`Cuando`/`Y`/`Entonces`, sin selectores ni comandos?
- [ ] ¿Cada test es independiente desde el login y deshace lo global que cambió?
- [ ] ¿La numeración `T-NNN` arranca en el siguiente al mayor `NNN` de la `**Carpeta de tests E2E:**` del `design.md`?
