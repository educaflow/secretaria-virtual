# Contrato de materialización — de una tarea al árbol del proyecto

Cómo materializar **una** `task_NN.md` según su naturaleza: lo lee el **implementador** (README §2.2) y el **corrector-build** (README §2.4), para saber qué puede tocar.

> Tarea de **tests** unitarios → `tests-code.md`.

---

## 1. Principio: no regenerar los XML materializados — copiarlos literalmente

Los XML de `design/domains/`, `design/views/` y `design/menus.xml` son la **fuente de verdad** (ya validados con `xmllint` contra sus XSD): **MUST** copiarlos tal cual al destino.

- **MUST NOT** reescribirlos desde el `design.md`.
- **MUST NOT** reformatearlos (indentación, orden de atributos…).
- XML del diseño **mal** → **MUST NOT** arreglarlo aquí: §4.

Motivo: regenerarlos pierde correcciones manuales e introduce divergencias silenciosas.

---

## 2. Principio: no escribir Java a mano — delegar en `developer-code-implementer`

→ `materializar-java.md` (cárgalo cuando la tarea sea de Java o de tests unitarios, o seas el corrector-build y vayas a corregir Java).

---

## 3. Materializar según la naturaleza de la tarea

→ `materializar-xml.md` (cárgalo cuando la tarea sea de XML ya materializado o de `menus.xml`; la de Java → `materializar-java.md`; la de tests → `tests-code.md`).

---

## 4. Los XML ya colocados son contrato fijo para el Java

Las tareas van en orden: dominios y vistas se colocan antes que el Java que los usa.

- Las firmas de los métodos Java **deben coincidir** con las acciones de las vistas (`<action-method method="action-..." class="..."/>` ↔ controlador.método).
- Las entidades JPA generadas **deben coincidir** con los dominios XML (campos, tipos, relaciones).
- XML ya colocado (o del diseño, §1) con un error → **detente y notifica**, no lo edites: `DESIGN-ERRATA` si es errata pequeña; si no, `DESIGN-ERROR: {tarea} — XML del diseño incorrecto: {detalle}` (`tokens-bloqueo.md`).

---

## 5. Detenerse y reportar ante un bloqueo

→ `tokens-bloqueo.md` (cárgalo ante un bloqueo, antes de responder con un token distinto de `DONE`).

---

## 6. Marcar la tarea como completada en el índice

**Solo al devolver `DONE`**, antes de responder, marca **esta** tarea en `{iniciativa}/implementation/tasks.md` con `Edit`: `- [ ] [Tarea NN](task_NN.md)` → `- [x] [Tarea NN](task_NN.md)`.

- **MUST** marcar solo la línea de la tarea recibida; **MUST NOT** tocar las demás.
- **MUST NOT** marcar ante `CONFLICT`, `BLOCKED`, `DESIGN-ERROR` o `DESIGN-ERRATA`.
- Si el índice se llama distinto o no existe (otra plantilla), omite este paso sin error.
