---
name: k-code-quality-refactor
description: Reglas para refactorizar el código Java/Kotlin del proyecto, de modo que sea más mantenible y de más calidad sin cambiar lo que hace. Úsalo al refactorizar código o al revisar si se puede refactorizar. Es una de las lentes de `k-code-quality`.
---

# k-code-quality-refactor

Refactorizaciones que dejan el código más claro sin cambiar su comportamiento, dentro de una clase o entre varias, y cómo hacerlas sin romper nada en este proyecto; parte de `k-code-quality`, que fija la máxima general y el orden de prioridades.
Lo cargan quien refactoriza a mano y la lente `refactor` de `developer-code-reviewer`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `una-clase.md` | Refactorizaciones dentro de una clase: renombrar, juntar métodos, separar un método, quitar un método que no aporta | Al refactorizar o revisar los métodos, campos y nombres de una clase |
| `varias-clases.md` | Refactorizaciones entre clases: mover un método, un campo o una clase de paquete, partir una clase, unir dos clases, recomponer varias clases, introducir una abstracción que falta, quitar una clase que no aporta | Al refactorizar o revisar cómo se reparten los métodos entre clases |

---

## 1. La máxima: ¿el nombre ayuda a entender qué hace?

**CRITICAL**: toda refactorización se juzga con una pregunta: **¿el nombre de la clase o del método ayuda a entender qué hace?**

- Un método hace lo que dice su nombre, todo y solo eso.
- Una clase cumple la función que dice su nombre, y **cada** uno de sus métodos forma parte de esa función.
- Si la respuesta es no, se cambia el nombre (cuando el cuerpo es coherente) o se cambia el cuerpo (cuando no cabe en ningún nombre honesto): separar, juntar, mover, partir, unir, recomponer, introducir la pieza que falta o quitar la que sobra.

Es SOLID aplicado a la refactorización, sobre todo SRP: un nombre honesto y corto solo existe si la pieza tiene una única responsabilidad (→ `k-code-quality-estructura` `clases.md` «SOLID»).

---

## 2. Cuándo compensa una refactorización

Una refactorización cambia la **forma**, nunca el comportamiento: mismas entradas, mismas salidas, mismos efectos, mismas excepciones.

Se propone solo si cumple las tres:

1. Hay una **señal** de `una-clase.md` o `varias-clases.md` (o una regla de otro `k-code-quality-*` incumplida).
2. Se puede escribir su **coste actual**: qué malinterpreta quien lee el nombre, qué se rompe al cambiar una parte y no la otra, qué hay que recordar.
3. Las clases hermanas no resuelven lo mismo con la forma actual (si lo hacen, es convención del proyecto y se deja).

**MUST NOT** proponerse:

- Por gusto o por «quedaría más limpio» sin coste escrito.
- Mezclada con un cambio funcional en el mismo paso: primero se refactoriza con los tests en verde, luego se cambia el comportamiento.
- Si deja una indirección que las clases hermanas no tienen (→ `k-code-quality-estructura` `metodos.md` «Extraer solo lo que aporta»).

---

## 3. Nombres que no se tocan

Estos nombres los resuelve el framework o el build **por texto o por reflexión**, no por el compilador: renombrarlos compila y falla en ejecución.

- `trigger<Evento>` de un `PhaseEventManagerImpl` y `triggerInitialEvent`: salen de los eventos del `TipoExpedienteInstance.xml` (→ `k-tipo-expediente`).
- Prefijos de convención de servicios y validadores: `validate*`, `fireActionRule_*` (→ `k-validaciones`), `allowProperties*` (→ `k-secure-coding`).
- Métodos de controlador referenciados desde XML en `<call class="…" method="…"/>` o en `action-method`: renombrar el Java **MUST** ir con el cambio del XML en el mismo paso.
- Getters y setters de entidades generadas: el nombre sale del campo en `domains.xml`.
- Clases referenciadas por FQN en XML (`class="com.educaflow…"`, `model="…"`, `input-config.xml`): moverlas, renombrarlas o unirlas **MUST** ir con la búsqueda y el cambio de cada FQN.

Si el nombre es de convención y aun así no dice lo que hace, el problema no es el nombre sino el cuerpo: se separa o se mueve lo que sobra.

---

## 4. Cómo se ejecuta

Usa el MCP de IntelliJ, no ediciones de texto (`CLAUDE.md` §MCP de IntelliJ, detalle en `agent_docs/mcp.md`):

1. **Antes de juntar, mover, separar, unir o borrar**: `ide_find_references` sobre el símbolo, para saber todos los llamadores; y `ide_search_text` con el nombre del método o el FQN de la clase para encontrar las referencias desde XML, que el índice Java no ve.
2. **Renombrar** un símbolo: `ide_refactor_rename`, nunca `sed` ni un `Edit` por fichero; después, `ide_search_text` del nombre viejo para cazar las referencias de texto que quedaron.
3. **Mover** un fichero: `ide_move_file`.
4. **Borrar** un símbolo: `ide_refactor_safe_delete`, que se niega si aún hay usos.
5. **Comprobar**: `ide_diagnostics` sobre los ficheros tocados y, al terminar, `just build` (compila, pasa los tests, `cpdCheck` y `crapCheck`; `CLAUDE.md` §Script del proyecto).

Una refactorización por paso: renombrar, compilar; mover, compilar. Así un fallo apunta a un único cambio.

Cuando aplican varias, en este orden:

1. Primero las de `varias-clases.md`: deciden en qué clase vive cada cosa.
2. Después las de `una-clase.md` sobre la clase ya recompuesta.
3. Renombrar, lo último: el nombre correcto depende de dónde ha quedado la pieza y de lo que hace al final.

Al mover, renombrar o unir:

- Los tests de la pieza van con ella: se mueven y renombran a la vez que la clase que prueban.
- Un método que llega a una interfaz `*Service`, a su `*ServiceImpl` o a un controlador **MUST** colocarse en el orden que fija `k-sistemas` `servicios.md` «Orden de los métodos»; lo comprueban los tests de `src/test/java/com/educaflow/ordenmetodos`.
