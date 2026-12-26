---
description: Escribe de nuevo el CLAUDE.md del Marco, pone al día los documentos y los skills que lo nombran, lo prueba con un lector que no lo conoce y comprueba el proyecto entero.
---

# Fase 8 · La documentación y la comprobación final

Al acabar, los documentos cuentan el Marco como es, alguien que no lo conoce lo entiende leyendo una página, no queda ningún nombre viejo y la aplicación funciona igual que antes de empezar.
`M/` es `src/main/java/com/educaflow/tramites/marco/`; `T/`, `src/test/java/com/educaflow/tramites/marco/`. Las reglas para todas las tareas están en [`tareas.md`](tareas.md).

Todo el Markdown va con una frase por línea, sin cortar a un ancho fijo.

- [✅] Escribir de nuevo el CLAUDE.md del Marco
  `M/CLAUDE.md`. Sale de los apartados 1, 2, 3, 5.1, 5.3, 7.1 a 7.6 de `tareas/arquitectura.md`, resumidos: es una página para orientarse, no una copia del anexo. No puede enlazar a `agents_plans` ni contar la refactorización: dice cómo es, no cómo era.
  En este orden:
  1. En la primera línea, que **para escribir un trámite** se va al skill `developer-create-expediente`; esta página es para quien cambia el Marco.
  2. La idea en un párrafo, el dibujo y las palabras que hay que saber (1).
  3. Qué se ejecuta cuándo (1), que **MUST** estar entera.
  4. Una tabla por carpeta, con sus ficheros y para qué es cada uno (2); qué va en `comprobacion/` y qué en `alcompilar/`; qué significa `internal/`; y las dependencias permitidas, citando las reglas C30, C31 y C32.
  5. Cómo se sigue una petición, una firma que llega, una pantalla, un alta y la generación (7.1 a 7.5), con los órdenes que no se pueden cambiar y por qué `aDondeVuelve` y `dondeSeEmitio` son dos.
  6. Qué se mira para cada cosa, y la tabla de sitios que toca **añadir una manera de acabar** (7.6), que **MUST** estar entera. Se conservan, con los nombres nuevos, las filas de «Dónde se añade algo» del documento de hoy que no estén ya.
  7. «Cómo razona» `ComprobacionDeCamposVacios`, que hoy es «Cómo razona `Caminos`», con los nombres nuevos.
  8. Las reglas de hoy, con los nombres nuevos, y tres más: el dato se llama como la palabra que lo escribe; lo que se usa desde otra clase dice qué devuelve, sin `loQue…` ni `losQue…` (5.3); y `porque` frente a `motivo` (5.1). También los tres resultados de comprobar: fallos, dudas y advertencias.
  9. Las decisiones que `tareas.md` marca como candidatas a ADR, en una línea cada una con su porqué.
  Hecho cuando cada fichero, clase y función que nombra existe con ese nombre, y cada ruta también.

- [✅] Poner al día los demás documentos y skills que nombran el Marco
  Buscar en todo el repositorio, sin `agents_plans`, `.sdd` ni los `sdd-*`: `git grep --untracked -nE 'tramites[/.]marco|\bmarco\b' -- '*.md'`. Por lo menos:
  - `src/main/java/com/educaflow/tramites/shared/CLAUDE.md`: la línea 50 nombra `Oficina`, que es `FirmasRegistroYAvisos`; mirar también las demás que hablan del Marco (7, 9, 10, 47, 56 y 67), y decir que `tramites/shared` no puede usar el Marco (C32).
  - `CLAUDE.md` de la raíz (24, 25, 82 y 83): qué va en `tramites/marco`. La orden de generar no cambia.
  - `agent_docs/architecture.md` (30 y 77 a 82): qué es el Marco, sus seis carpetas en una línea cada una, las tres reglas y las candidatas a ADR; el detalle se deja en `M/CLAUDE.md`. Tiene que ser coherente con `agent_docs/architecture-rules.md`, incluida su línea 22.
  - `.claude/skills/k-tipo-expediente/`: `SKILL.md` (3, 11, 13 y 14) y `recetas/copiar-fase.md` (16).
  - `.claude/skills/k-tramite/SKILL.md` (69 y 114).
  - `.claude/skills/developer-create-expediente/`, una lectura entera más, con `agents/`: nada puede contradecir a `M/CLAUDE.md`.
  - `agent_docs/deploy.md` y `agent_docs/README.md`, si nombran algo que ha cambiado.
  Un documento que ya dice la verdad no se toca.
  Los skills, con `k-skill` y pasando `python3 .claude/skills/skill-reviewer/scripts/checks.py <carpeta del skill>` a cada uno que cambie.
  Hecho cuando `agents_plans/20261225-213250-0-arquitectura-del-marco/tareas/nombres-viejos.sh` acaba con «OK: no queda ningún nombre viejo». Si señala algo que no es un nombre del Marco (una frase en la que la palabra quiere decir otra cosa), no se cambia: se dice en el resultado de la tarea.

- [✅] Probar el CLAUDE.md del Marco con un lector que no lo conoce
  Quien lee tiene que saber solo lo que dice la página. Se lanza un subagente nuevo al que se le da **únicamente** el contenido de `M/CLAUDE.md`, con la orden de no abrir ningún otro fichero. Si no se pueden lanzar subagentes, lo hace quien ejecuta la tarea: lee solo ese fichero, escribe las respuestas y después abre el código para corregirlas.
  Preguntas:
  1. ¿Para qué sirve el Marco y quién lo usa?
  2. ¿Dónde se mira para escribir un trámite, y dónde para saber por qué no sale un botón?
  3. Al pulsar un botón que emite un documento, ¿qué clases intervienen y en qué orden?
  4. ¿Dónde se cambia el texto de un correo, cómo se dibuja un documento, una pantalla?
  5. ¿Dónde se añade una comprobación que solo necesita el guion, y dónde una que ejecuta el código del trámite?
  6. ¿Qué hay que tocar para añadir una manera de acabar?
  7. `segun(campo) { valor -> … }`: ¿cuándo se ejecuta lo de dentro?
  8. ¿Puede `generacion` usar `ejecucion`? ¿Puede un `Tramite.kt` usar algo de `guion`?
  Las respuestas buenas son las del apartado 1, 3 y 7 de `tareas/arquitectura.md`.
  Por cada respuesta mala o cada «no se sabe», se arregla la página —no el código— y se vuelve a preguntar a un lector nuevo, hasta tres veces.
  Hecho cuando un lector contesta bien las ocho. En el resultado de la tarea, decir qué falló y qué se cambió.

- [✅] Comprobar el proyecto entero
  1. `just stop build start`: tiene que acabar sin fallos y con la aplicación arrancada. Con esto pasan todos los tests, `cpdCheck`, `crapCheck` y las reglas de arquitectura.
  2. `referencia.sh tests` y `referencia.sh comprueba`, de `agents_plans/20261225-213250-0-arquitectura-del-marco/tareas/`: ningún test del Marco menos y los 81 generados idénticos.
  3. `git diff --stat bbe7cd57 -- src/main/java/com/educaflow/tramites`: de los ficheros generados no sale ninguno. Y `referencia.sh cambiados 8` solo enseña ficheros `.md`. Desde `bbe7cd57` tampoco cambian `src/main/java/com/educaflow/subsystem`, `src/main/java/com/educaflow/base`, `src/main/resources` ni ningún `domains.xml`.
  4. `npx playwright test src/test/e2e/smoke-test-desarrollador src/test/e2e/tramites src/test/e2e/system/ventanilla --reporter=list`, con la aplicación arrancada: los mismos que pasaban en `.run/marco-referencia/e2e.txt`, y ninguno falla que allí pasara. Si uno falla, repetirlo solo una vez; si sigue, acabar mal y contarlo.
  5. Con `playwright-cli` o el MCP de Playwright, entrar como un usuario de los datos de demostración, dar de alta un expediente de un trámite de los que no tienen e2e (`certificado_academico`, `convalidacion_modulos` o `exencion_formacion_empresa`), rellenarlo y llegar a la pantalla de la firma: se ven los botones que tocan, no hay errores en la consola del navegador y en `.run/back.log` no hay excepciones nuevas. Volver con «Atrás» y borrarlo con «Borrar el expediente».
  6. `nombres-viejos.sh`, otra vez: «OK», o solo lo que la tarea de los documentos dijo que no era un nombre del Marco.
  7. Recorrer el apartado 2 de `tareas/arquitectura.md` con `find M -type f`: están los 52 ficheros Kotlin, cada uno en su carpeta, y ninguno más.
  8. `just stop`.
  Hecho cuando los ocho puntos están bien. En el resultado, decir cada uno con su cifra (tests, e2e, ficheros).
