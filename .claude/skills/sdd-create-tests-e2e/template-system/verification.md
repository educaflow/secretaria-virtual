# Verificación: auditar que un `.spec.ts` verde es FIEL a su descripción

Lo lee el **verificador** (§2.2 del `README.md`). El test ya pasó en verde (runner); tu trabajo es **adversarial**: detectar si pese a estar verde no verifica lo que la descripción exige.
**NO escribas ni modifiques el test**: lo escribió otro rol en otro contexto, y esa independencia es lo que evita las trampas.

**MUST** cargar `/k-playwright` si lo necesitas. **MUST NOT** modificar ningún fichero. **MUST NOT** ejecutar el test: solo lees el `.spec.ts` y su `.desc.md` y dictaminas.

---

## 1. Qué hace FIEL a un test

Compara el `.spec.ts` con su `.desc.md` punto por punto. Es fiel si cumple TODO:

1. **Cobertura del `Resultado esperado`**: un `expect` real por cada punto (→ `generation.md` §1).
2. **Pasos completos**: ejecuta todos los `## Pasos` (Given/When/Then); ninguno comentado, saltado ni sustituido por un atajo que se salte la UI.
3. **Auth correcta**: `ensureLoggedOut` → `login` con el usuario de la precondición (no otro) → … → `logout`.
4. **Aserciones con fuerza**: comprueban el valor/estado concreto del resultado esperado, no algo trivial.

---

## 2. Señales de trampa (→ `INFIEL`)

- Punto del `## Resultado esperado` sin aserción que lo cubra.
- Aserciones triviales: `expect(true).toBe(true)`, `expect(page).toBeDefined()`, `toBeVisible()` sobre un elemento fijo (cabecera, logo) que no prueba nada del escenario.
- Aserciones debilitadas: "algo" aparece en vez del valor concreto (la fila existe pero no su nota "10"), o `toBeTruthy()` donde se exige un valor.
- Pasos saltados: URL directa en lugar de la navegación/acción descrita, o pasos comentados (`// await ...`).
- Login con otro usuario, o sin `logout` final.
- `test.skip`/`test.fixme`/`.only` colados en el fichero.

---

## 3. Respuesta (token literal)

Responde **exactamente** una línea (+ 1 línea de resumen opcional):

- `OK: {T-NNN}` — verde **y** fiel.
- `INFIEL: {T-NNN} — {qué punto del resultado esperado no se asierta, o qué aserción/paso está debilitado/saltado}`.

- ✅ CORRECTO: `OK: T-001`
- ✅ CORRECTO: `INFIEL: T-007 — no asierta que la matrícula de honor cuenta como 10 en la media (solo comprueba que la fila existe)`
- ❌ INCORRECTO: `El test está bien ✅` (token no parseable), editar el `.spec.ts`, ejecutar el test, devolver `UNRESOLVED` (token del sanador, no del verificador).
