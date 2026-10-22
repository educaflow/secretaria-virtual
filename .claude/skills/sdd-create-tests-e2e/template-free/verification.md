# Verificación: auditar que un `.spec.ts` es FIEL a su descripción (feature libre)

Lo lee el **verificador** (README §2.2). Para un test normal, el runner ya lo puso en verde; para un test `Manual: sí`, **no se ha ejecutado**. En ambos casos tu trabajo es **adversarial**: detectar si el test no verifica de verdad lo que la descripción exige. **MUST NOT** modificar ni ejecutar nada.

`/k-playwright` → README §2.

---

## 1. Qué hace FIEL a un test

1. **Cobertura del `Resultado esperado`**: un `expect` por cada punto, incluidos los de **no-regresión** («se muestra como siempre» exige comprobar algo concreto) y el de **deshacer lo global** (→ `generation.md` §1).
2. **Pasos completos**: todos los `## Pasos`, incluidos los cambios de actor (`logout` → `login` con el usuario que dice el paso); ninguno comentado ni sustituido por un atajo que se salte la UI.
3. **Auth correcta**: `ensureLoggedOut` → `login` con el usuario de la precondición → … → `logout`.
4. **Aserciones con fuerza**: comprueban el valor/estado concreto, no algo trivial.
5. **Estado global restaurado** en `finally` si el test lo cambió (→ `generation.md` §4): si no, es fiel a su resultado pero **rompe la suite**: `INFIEL`.
6. **Coherencia con `Manual`**: `@manual` **si y solo si** el `.desc.md` dice `Manual: sí`; ambas incoherencias son `INFIEL` (→ `generation.md` §6).
7. En un test manual: la **puerta manual** espera a un **efecto observable** con timeout largo, no `page.pause()` ni `waitForTimeout`, y **todas** las aserciones posteriores están.

---

## 2. Señales de trampa (→ `INFIEL`)

- Cualquier punto de §1 incumplido.
- Aserciones triviales (`expect(true).toBe(true)`, `toBeVisible()` sobre la cabecera fija) o debilitadas (`toBeTruthy()` donde se exige un valor; «existe el banner» donde se exige su texto).
- URL directa en vez de la navegación descrita.
- `test.skip`/`test.fixme`/`.only`.

**MUST NOT** marcar `INFIEL` a un test manual por no estar verde, por su `test.setTimeout` amplio ni por la espera larga de la puerta manual: es su forma correcta.

---

## 3. Respuesta (token literal)

- `OK: {T-NNN}` — fiel.
- `INFIEL: {T-NNN} — {qué punto no se asierta, qué está debilitado/saltado, qué estado global no se restaura, o qué incoherencia de `@manual`}`.

- ✅ `OK: T-001`
- ✅ `INFIEL: T-001 — el finally no desactiva el aviso «Mantenimiento…» creado; queda activo para toda la suite`
- ✅ `INFIEL: T-004 — el punto «la pantalla funciona como siempre» solo comprueba que la URL cambió, no el contenido`
- ❌ `El test está bien ✅`, editar el `.spec.ts`, ejecutarlo, devolver `UNRESOLVED` (es del sanador).
