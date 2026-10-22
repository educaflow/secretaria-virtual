## 6. Detenerse y reportar — qué token usar

Token según el **origen** del problema (→ `SKILL.md` §2.4/§9):

| Token | Cuándo | Ejemplos de este artefacto |
|---|---|---|
| `DONE: {tarea}` | Tarea materializada | — |
| `CONFLICT: {tarea} — {qué destino ya existe}` | El destino **preexistía a la iniciativa** con contenido propio y la fila dice `Crear` | La carpeta del trámite ya existía con su `TramiteInstance.xml`; ya existe una carpeta de versión con el mismo nombre |
| `BLOCKED: {tarea} — {motivo}` | Bloqueo del **entorno**, no culpa del diseño | `CreateFilesTask` falla porque Gradle no arranca; falta un esqueleto que la tarea 3 debía crear |
| `STOP-LIMIT: {LIMIT} — {tarea}: {estado}` | El delegado agotó sus reintentos (`materializar-java.md` §4.1) | — |
| `DESIGN-ERRATA: {tarea}` + sus líneas `ERRATA:` | **Errata pequeña** del diseño | Ver §6.1 |
| `DESIGN-ERROR: {tarea} — {motivo detallado}` | Problema del diseño que no es errata pequeña ni se resuelve con código | Ver §6.1 |

Solo el token + 1-2 líneas de resumen → `../prompts/implementador.md`; sin pegar código → `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

### 6.1 Qué es un `DESIGN-ERRATA` y un `DESIGN-ERROR` en este artefacto

**MUST NOT** editarse el diseño ni su copia en el árbol → `SKILL.md` §2.4; máximo detalle del motivo → `../prompts/implementador.md`.

**Errata pequeña** (`DESIGN-ERRATA`):

- XML de `design/` **mal formado** (etiqueta sin cerrar, atributo mal escrito) cuya forma correcta es evidente.
- Nombre que no cuadra entre ficheros del diseño pero existe con otro: `trigger<Evento>` de §9 o método de §10 frente al evento o estado declarado, estado de un `UPDATE_STATE`, campo que §8/§9/§10 usan y `domains.xml` define con otro nombre, `<include-panels>` frente al panel de la plantilla de la raíz, constante `TipoDocumentoPdf` frente al nombre de su documento.
- Falta la constante `TipoDocumentoPdf` de un documento que sí está en `design/documentospdf/`.

**`DESIGN-ERROR`**:

- XML de `design/` mal formado cuya forma correcta **no** es evidente.
- Superficie insuficiente: la tarea necesitaría un método, clase, campo o acción que la especificación no lista (`materializar-java.md`).
- Una fila `Acción: Modificar` cuyo destino no existe: la base que el diseño asume no existe (`materializar-xml.md` §2.1).
- XML de `design/` incompleto o con restos de esqueleto (`TODO`, `...`, `<button name="">`) cuyo contenido no se deduce del resto del diseño.
- Fase declarada sin `design/fases/<fase>/views.xml`, o al revés → `README.md` §2.1.
- **Falta** el `trigger<Evento>` de §9 de un evento declarado o el método de §10 de una pareja (estado, evento) declarada; o §10 incluye un `getForState<Estado>InEventDelete` (prohibido).
- Un `UPDATE_STATE` contradice la tabla de transiciones.
- `domains.xml` no define, con ningún nombre, un campo que §8, §9 o §10 asignan o validan; o un `field(...)` del validador menciona un campo clasificado como `servidor`.
- Un `views.xml` de fase incluye un panel que el form plantilla de la raíz no declara con ningún nombre.
- Dos reglas del diseño se contradicen entre secciones.
