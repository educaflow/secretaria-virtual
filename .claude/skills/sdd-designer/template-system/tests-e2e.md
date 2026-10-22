# Parte del diseño: tests E2E

**El diseñador** escribe `design_<n>/test-e2e-desc.md` a partir de los escenarios `ESC-NNN` embebidos bajo cada `HU-NNN` de `specification.md`.

**Cuándo se incluye:** solo si `specification.md` contiene al menos un `ESC-NNN`; si no, **no se crea**.

Referencia de nombres reales (pantallas, botones, campos, mensajes): el propio diseño (las V/R/U y su `Origen spec`) y los `screen-*.md` / `entity-*.md` del spec.

---

## 1. Reglas de materialización

- Numeración `T-NNN` de tres dígitos, global al fichero y sin huecos. **Arranca en el primer número libre de la carpeta de tests del sistema**, no siempre en `001`:
  - Carpeta vacía o inexistente (sistema nuevo) → `T-001`.
  - Carpeta con tests ya persistidos → el siguiente al mayor `NNN` que ya haya.

  **CRITICAL — es el único punto del pipeline donde se puede evitar el choque** con los ficheros persistidos de otras iniciativas. La carpeta es `src/test/e2e/<capa>/<sistema>/`, con el `<capa>/<sistema>` del campo `**Capa:**` del `design.md`:

  ```bash
  ls src/test/e2e/<capa>/<sistema>/t-*.desc.md 2>/dev/null
  ```

  **MUST NOT** rellenarse un hueco dejado por un test retirado: el bloque de esta iniciativa arranca por encima de **todos** los existentes y es contiguo.

  - ✅ CORRECTO: la carpeta tiene `t-001…t-026`; la iniciativa describe 4 tests → `T-027`…`T-030`.
  - ❌ INCORRECTO: numerar `T-001`… sobre una carpeta poblada.
- Cabecera de cada test: `Origen ESC` (lista de `ESC-NNN` que materializa, **mínimo 1**), `Verifica` (lista de `V-`/`R-`/`U-` que ejerce, o `—`), `Pantalla principal` (un `screen-*.md` que exista) y `Tipo` (`happy` | `error` | `UI`).
  Cada `V-`/`R-`/`U-` de `Verifica` existe en el diseño.
  - ✅ CORRECTO `Origen ESC`: `ESC-001`, `ESC-002, ESC-005`
  - ❌ INCORRECTO: `ESC-1` (sin 3 dígitos), `Escenario 1` (sin prefijo), celda vacía en `Origen ESC` (mínimo 1 ID)
- **Cobertura mínima obligatoria**: cada `ESC-NNN` del spec aparece como `Origen ESC` en **al menos un test**; un escenario con ramas condicionales da **un test por rama**.
- Pasos en lenguaje de negocio con `Dado`/`Cuando`/`Y`/`Entonces` (o `Given`/`When`/`And`/`Then`), con nombres reales de pantallas (entrecomillados), botones, campos y mensajes que existan en el `screen-*.md` / `entity-*.md` correspondiente (no inventados). **MUST NOT** selectores CSS ni comandos `playwright-cli`: la traducción la hace `/sdd-debug-with-test-e2e-desc`.
- Cada test es **autosuficiente e independiente**: empieza por el login del actor, prepara sus propios datos, realiza la acción y verifica la respuesta. El único estado previo admisible es el de «Estado inicial de la base de datos».
- **Estado inicial de la base de datos (precondición común).** `test-e2e-desc.md` **MUST** empezar con una sección `## Estado inicial de la base de datos` que **materialice** el estado previo del apartado de recursos/datos iniciales del spec (los datos maestros de otros subsistemas de los que parten **todos** los escenarios: centros, catálogo educativo, usuarios…). Cada test lo referencia en sus `Precondiciones` en lugar de repetirlo.
- **Credenciales de acceso.** Esa sección **MUST** incluir una **tabla de usuarios** con `login` y `contraseña` de **cada** actor que inicia sesión en algún test (más su rol/tipo y, si el spec es multi-centro, su centro); un actor que no figura es un fallo de cobertura. Si el spec no fija las credenciales, el diseñador define una convención coherente (logins derivados del nombre/rol; una contraseña común salvo que el spec diga otra cosa) y la documenta en esa misma sección.

---

## 2. Plantilla de `test-e2e-desc.md`

→ `plantillas/test-e2e-desc.md` (cárgalo cuando escribas `test-e2e-desc.md` o, como corrector, lo reestructures): la estructura exacta del fichero.

---

## 3. Checklist de los tests

- [ ] ¿Empieza con «Estado inicial de la base de datos» con la tabla de usuarios completa, y ningún test presupone más estado (§1)?
- [ ] ¿Cada `ESC-NNN` es `Origen ESC` de al menos un test (§1)?
- [ ] ¿Cada cabecera está completa y sus `Pantalla principal` y `Verifica` existen (§1)?
- [ ] ¿Cada campo, botón o mensaje de los pasos existe en el `screen-*.md` / `entity-*.md` (no inventado)?
- [ ] ¿Pasos en `Dado`/`Cuando`/`Y`/`Entonces`, sin selectores CSS ni `playwright-cli`, y cada test independiente desde el login (§1)?
- [ ] ¿La numeración `T-NNN` empieza en el **primer libre de `src/test/e2e/<capa>/<sistema>/`** y es contigua y sin huecos (§1)?
