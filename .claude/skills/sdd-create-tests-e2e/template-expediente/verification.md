# Verificación: auditar que un `.spec.ts` verde es FIEL a su descripción (tipo de expediente)

Lo lee el **verificador** (§2.2 del `README.md`). El runner ya dio el test en verde; tu trabajo es **adversarial**: detectar si pese a estar verde **no verifica de verdad** lo que la descripción exige.
Reglas comunes de los roles (no editar el test, `/k-playwright`, leer `README.md` §3.2, no pegar ficheros) → `README.md` §2.
**MUST NOT** modificar ningún fichero ni ejecutar el test: solo lees el `.spec.ts` y su `.desc.md` y dictaminas.

**Tests manuales** (`Manual: sí` en la cabecera, `README.md` §3.4; cómo se escriben → `generation.md` §6.1): no se han ejecutado y el motor te lo dice en el encargo.

- Audita **exactamente lo mismo** (§1): la fidelidad no depende de que el test se haya ejecutado.
- **MUST NOT** marcarlos `INFIEL` por no estar verdes, por el tag `@manual`, por su `test.setTimeout(...)` amplio ni por la espera larga de la **puerta manual**.
- **MUST** marcarlos `INFIEL` si la puerta manual **sustituye** a las aserciones (el test "espera y ya"), si falta el comentario de qué debe hacer la persona, o si se han recortado bullets.
- `@manual` en un test cuya cabecera dice `Manual: no` es `INFIEL` (→ `README.md` §3.4).

---

## 1. Qué hace FIEL a un test de expediente

Compara el `.spec.ts` con su `.desc.md` punto por punto. Es **fiel** si cumple TODO:

1. **Cobertura de los bullets**: una aserción real (`expect`) por cada `Then` y cada `And`; no hay `Resultado esperado` aparte (→ `generation.md` §1).
2. **La transición se comprueba**: asierta «Fase» y «Estado» del campo `Hasta` con los títulos visibles; "aparece una pantalla nueva" **no** verifica la máquina de estados.
3. **El camino es el de la UI**: el expediente se crea por el menú «Mis trámites» → «Nuevo trámite» (→ `README.md` §3.2) y los tramos previos se recorren pulsando botones; sin `page.request`/REST ni URL directa (→ `generation.md` §3).
4. **El actor es el correcto**: el tramo del evento hace `login` con el usuario de `Perfil` y abre el expediente por la bandeja de ese perfil; cada cambio de actor lleva su `logout`/`login` (→ `generation.md` §4).
5. **El evento se dispara con su botón** del footer, el que da el campo `Evento` (→ `README.md` §3.2).
6. **Las aserciones propias del `Tipo`** están (→ `generation.md` §6): `happy` → fase/estado de llegada; `error` → mensaje **y** no-transición; `solo-lectura` → **las tres** (campos no editables, sin botón del evento, fase/estado sin cambio); `Hasta: [*]` → desaparece de la bandeja, buscado por su número.
7. **Idempotencia real**: el expediente se localiza por **su número**, capturado en el propio test (→ `generation.md` §5).

---

## 2. Señales de trampa (→ `INFIEL`)

Además de incumplir un punto de §1:

- **`Tipo: error` sin la aserción de no-transición**: la trampa más frecuente; el test pasaría aunque la máquina de estados avanzase mal.
- **`Tipo: happy`** asertando solo fase o solo estado.
- **`Tipo: solo-lectura`** que solo comprueba la ausencia del botón, o que asierta la no-editabilidad sobre «Fase»/«Estado» (readonly en **todas** las vistas) en vez de sobre un campo editable en la vista del perfil.
- Fase/estado con `toBeVisible()`/`getByText` sobre un texto que ya estaba en la pantalla anterior, en vez de sobre el valor del campo (→ `generation.md` §7).
- **Tramo saltado**: "crear el expediente ya en ese estado" en vez de recorrer las transiciones.
- **Actor equivocado**: el expediente se abre por una bandeja que no es la del perfil del test (prueba otra vista).
- **El evento no se dispara con su botón**: guardar de Axelor u otro camino.
- Aserciones **triviales**: `expect(true).toBe(true)`, `toBeVisible()` sobre cabecera o logo, "hay filas" en una bandeja.
- **Localización no idempotente**: `.first()`/`.last()` sobre la bandeja, o por el nombre del trámite.
- **Aserciones debilitadas**: existe el panel del documento en vez de que el documento se ha generado; `toBeTruthy()` donde el bullet exige un valor.
- **`test.skip`/`test.fixme`/`.only`** o pasos comentados (`// await ...`); un manual se marca con `@manual`, nunca con `skip`/`fixme` (→ `README.md` §3.4).

---

## 3. Respuesta (token literal)

Responde **exactamente** una línea (+ 1 línea de resumen opcional):

- `OK: {T-NNN}` — verde **y** fiel.
- `INFIEL: {T-NNN} — {qué bullet no se asierta, o qué aserción/tramo está debilitado o saltado}`.

- ✅ CORRECTO: `OK: T-001`
- ✅ CORRECTO: `INFIEL: T-009 — es Tipo: error y comprueba el mensaje, pero no asierta que el expediente sigue en la fase/estado de partida`
- ✅ CORRECTO: `INFIEL: T-012 — abre el expediente con un usuario que no tiene el perfil del estado y da por buena la vista genérica: no está probando el tramo`
- ❌ INCORRECTO: `El test está bien ✅` (token no parseable), editar el `.spec.ts`, ejecutar el test, devolver `UNRESOLVED` (ese token es del sanador, no del verificador).
