# Contrato de materialización — de una tarea al árbol del proyecto

Lo lee el **implementador** (README §2.2) y lo consulta el **corrector-build** (README §2.4) para saber qué puede tocar.
Define cómo materializar **una** `task_NN.md` según su naturaleza.

> Tarea de **tests** unitarios → su materialización la define `tests-code.md`.

---

## 1. Principio: no regenerar los XML materializados — copiarlos literalmente

Los XML de `design/domains/`, `design/views/` y `design/menus.xml` son la **fuente de verdad** (ya validados con `xmllint` contra sus XSD): **MUST** copiarlos tal cual al destino.

- **MUST NOT** reescribirlos desde el `design.md`.
- **MUST NOT** reformatearlos (indentación, orden de atributos…).
- XML del diseño **mal** → **MUST NOT** arreglarlo aquí: §4.

Motivo: regenerarlos pierde correcciones manuales del diseño e introduce divergencias silenciosas.

---

## 2. Principio: no escribir Java a mano — delegar en `developer-code-implementer`

El implementador **MUST NOT** escribir Java directamente: toda la implementación (servicios, controladores, repositorios, DTOs, jobs, datos iniciales, seguridad y el código de los tests — `tests-code.md`) se delega en `developer-code-implementer` con el texto de la tarea tal cual.

**OBLIGATORIO**, en este orden:

1. Lee `## Skills a usar` de la tarea y carga cada skill con la herramienta `Skill` **antes** de implementar nada.
2. Invoca `developer-code-implementer` con el `<texto del prompt>` de la tarea **verbatim**.

Inclúyele además:

- Que los XML de dominios/vistas/menús ya están colocados en `src/main/...` y son contrato fijo (§4): no los regenera ni edita.
- La superficie cerrada (§2.1), incluido el tratamiento del delta en `Acción: Modificar`.
- **Comentarios**: **MUST** aplicarse `k-code-quality/comentarios.md` (sin comentarios salvo el *por qué* que leerlo no revela; los separadores de bloque se conservan).
- Parar y reportar ante cualquier bloqueo (§5).

### 2.1 Superficie cerrada — implementar solo lo que la tarea lista

**CRITICAL**: el implementador (y `developer-code-implementer`) **MUST** materializar únicamente los ficheros y los métodos/clases públicos que la tarea enumera (su tabla de ficheros y los bloques de firma del diseño verbatim).
En un fichero con `Acción: Modificar` esa superficie es el **delta** que la tarea declara: se edita la clase existente añadiendo/cambiando solo eso y conservando todo lo demás (métodos, campos, imports); lo preexistente no es superficie de más y **MUST NOT** eliminarse ni renombrarse.

- **MUST NOT** crear clases, controladores, métodos públicos, acciones ni endpoints que la tarea no liste.
- **MUST NOT** renombrar un método de la tarea (p.ej. `insert` → `guardarX`) ni cambiar su firma.
- **MUST NOT** clonar el patrón de otra entidad/tarea: la coherencia entre entidades la decide el diseño.
- Si «haría falta» un método/clase de más → **MUST NOT** inventarlo: `BLOCKED: {tarea} — superficie insuficiente: {qué falta y por qué}`; ampliar la superficie lo decide `/sdd-designer`.

- ✅ CORRECTO: la tarea lista `insert` + guardado por `save-modal` genérico → implementas `insert`, sin controlador.
- ❌ INCORRECTO: la tarea lista `insert` pero implementas `guardarAlumnoGrupo(...)` + un `AlumnoGrupoController` clonando el patrón de `Nota` (superficie no listada → debió ser `BLOCKED`).

---

## 3. Materializar según la naturaleza de la tarea

- **Tarea de XML ya materializado** (dominio, vista): localiza el XML en `design/...`, `mkdir -p` de la carpeta destino y `cp` literal (§1).
  Si el destino existe decide la columna `Acción` de la fila que la tarea trae:
  - `Crear` + destino no existe → copiar.
  - `Crear` + destino existe → `CONFLICT: {tarea} — ya existe {ruta destino}`.
  - `Modificar` + destino existe → **comprobación de conservación** antes de sobrescribir: todo elemento con nombre del fichero real (campo, enum, finder, panel, botón, acción) **MUST** estar en el XML del diseño, salvo los listados en `## Eliminaciones declaradas` del `design.md` (ausente = nada se elimina).
    Pasa → sobrescribe con el fichero del diseño (no es CONFLICT).
    Falla → `CONFLICT: {tarea} — el XML del diseño perdería elementos preexistentes no declarados: {lista}` (diseño destructivo u obsoleto; la salida es `/sdd-designer` en modo Revisar/Modificar).
    **MUST NOT** fusionar los dos ficheros a mano.
  - `Modificar` + destino no existe → `BLOCKED: {tarea} — la base que el diseño asume no existe: {ruta destino}`.
- **Tarea de `menus.xml`**: extrae los `<menuitem>` de `design/menus.xml` e insértalos en `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml` justo antes de `</object-views>`.
  `<menuitem name="...">` ya existente con el mismo `name` → `CONFLICT: {tarea} — <menuitem name="..."> ya existe`.
  Tras fusionar **MUST** validar:
  ```bash
  xmllint --noout --schema ../axelor-open-platform/axelor-core/src/main/resources/object-views.xsd \
    src/main/java/com/educaflow/secretariavirtual/menus/menus.xml
  ```
  Si falla → `BLOCKED: {tarea} — xmllint no valida el menus.xml fusionado: {detalle}`.
- **Tarea de Java** (servicios, controladores, repositorios, DTOs, jobs, datos iniciales, seguridad) → §2.
- **Tarea de tests** unitarios → `tests-code.md` (también delega en `developer-code-implementer`).

`developer-code-implementer` implementa únicamente la tarea recibida; otros `design.md` de otras iniciativas → `SKILL.md` §2.1.

---

## 4. Los XML ya colocados son contrato fijo para el Java

Las tareas van en orden: dominios y vistas se colocan antes que el Java que los usa.

- Las firmas de los métodos Java **deben coincidir** con las acciones de las vistas (`<action-method method="action-..." class="..."/>` ↔ controlador.método).
- Las entidades JPA generadas **deben coincidir** con los dominios XML (campos, tipos, relaciones).
- XML ya colocado (o del diseño, §1) con un error → **detente y notifica**, no lo edites: `DESIGN-ERRATA` si es errata pequeña; si no, `DESIGN-ERROR: {tarea} — XML del diseño incorrecto: {detalle}` (§5).

---

## 5. Detenerse y reportar ante un bloqueo

Reportar, no adivinar (→ `SKILL.md` §9), ante:

- Dependencia declarada en el diseño que no existe o tiene otra API.
- Instrucción del diseño ambigua o contradictoria con el código existente.
- Recurso requerido (fichero, certificado, credencial, clase generada) no disponible.
- XML del diseño con error, referencia a entidad/campo/acción que el diseño no define, o dos reglas del diseño contradictorias.

**CRITICAL**: **MUST NOT** adivinar ni inventar soluciones.
Formato de los tokens y prioridad de `DESIGN-ERRATA` sobre `DESIGN-ERROR` → `SKILL.md` §2.4/§9; cuándo aplica cada uno:

- `CONFLICT: {tarea} — {qué destino ya existe}` — problema de sobrescritura (lo decide el usuario).
- `BLOCKED: {tarea} — {motivo}` — bloqueo del **entorno** (dependencia inexistente, recurso no disponible, ambigüedad que no es culpa del diseño).
- `DESIGN-ERROR: {tarea} — {motivo detallado}` — el problema está en el diseño y no se resuelve con código: qué fichero del diseño, qué es inconsistente o falta y por qué no se resuelve con código.
- `DESIGN-ERRATA: {tarea}` + sus líneas `ERRATA:` — errata pequeña del diseño; la corrige el editor-diseño (`SKILL.md` §9.2), **MUST NOT** editar el diseño tú.
- `DONE: {tarea}` — solo cuando la tarea quedó materializada correctamente.

Respuesta: token + 1-2 líneas de resumen, sin pegar código (→ `SKILL.md` §2.3).

---

## 6. Marcar la tarea como completada en el índice

**Solo al devolver `DONE`**, antes de responder, marca **esta** tarea en `{iniciativa}/implementation/tasks.md`: su línea pasa de `- [ ] [Tarea NN](task_NN.md)` a `- [x] [Tarea NN](task_NN.md)` (con `Edit`).

- **MUST** marcar solo la línea de la tarea recibida; **MUST NOT** tocar las demás.
- **MUST NOT** marcar ante `CONFLICT`, `BLOCKED`, `DESIGN-ERROR` o `DESIGN-ERRATA`.
- Si el índice se llama distinto o no existe (otra plantilla), omite este paso sin error.
