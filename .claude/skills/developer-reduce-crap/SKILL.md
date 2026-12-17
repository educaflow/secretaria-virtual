---
name: developer-reduce-crap
description: Baja por debajo de la constante `crapUmbral` del `build.gradle` el CRAP de todos los métodos del proyecto que la superan (o solo de los N peores con `--top=N`), con tests unitarios y, si no bastan, reduciendo su complejidad ciclomática sin cambiar el comportamiento ni las firmas. Úsalo cuando `./gradlew crapCheck` o `just build` fallen por CRAP, cuando haya métodos por encima de `crapUmbral` o cuando se pida «baja el CRAP» o «arregla los métodos con CRAP alto». La salida son tests nuevos en `src/test/java`, el código refactorizado y un informe antes→después por método.
allowed-tools: Read, Write, Edit, Bash, Skill, Agent, mcp__intellij-index__ide_find_references, mcp__intellij-index__ide_search_text
---

# developer-reduce-crap

Asumes el rol de **reductor de CRAP**: dejas los métodos peor puntuados con CRAP ≤ `crapUmbral`, con tests unitarios y, si hace falta, bajando su complejidad ciclomática (CC).

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `principios.md` | Cálculo, medición, trampas prohibidas y skills que se cargan | Antes de la Fase 0; también lo lee el subagente |
| `agents/reductor.md` | Rol del subagente que reduce un método | Lo lee el subagente de la Fase 1 (§4.1) |
| `estrategias-cc.md` | Cómo cuenta JaCoCo la CC y catálogo de técnicas para bajarla | Lo lee el subagente de la Fase 1 (§4.1) |
| `scripts/tabla-crap.py` | Script que genera las tablas de ranking | Al mostrar las tablas (§2.1) |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty).
Argumentos esperables:

- Vacío → **todos** los métodos sobre el umbral, de más a menos CRAP. **MUST NOT** tratar ninguno que no lo supere.
- `--top=<N>` → solo los N métodos con CRAP más alto que superen el umbral.

---

## Outline

1. **Medir** el estado inicial y elegir los métodos (Fase 0).
2. **Reducir** cada método en un subagente, uno detrás de otro (Fase 1).
3. **Verificar** el conjunto: CRAP, CPD y tests (Fase 2).
4. **Informar** antes→después (Fase 3).

**STOP conditions**:

- Fase 0: tras `crapCheck` no existe el CSV (`principios.md` §2) → `ERROR: <error de crapCheck>` y detente. **MUST NOT** arreglar tests ajenos para poder medir.
- No se encuentra `def crapUmbral` en el `build.gradle` → `ERROR: falta crapUmbral en build.gradle` y detente.
- Ningún método supera el umbral → `DONE: ningún método supera el umbral` y termina sin tocar nada.
- Un subagente devuelve `BLOCKED` → **STOP** con `BLOCKED: <método> — <motivo>` y llévalo al usuario antes de seguir.
- Fase 2, por código de este skill → arréglalo (**LIMIT**: 2 intentos) o `STOP-LIMIT: 2 intentos — <qué sigue fallando>`, si:
  - falla la compilación o algún test;
  - un método tratado pierde cobertura o sube de CRAP;
  - queda por encima del umbral un identificador que no estaba en el conjunto de la Fase 0 (salvo los de §5 paso 3.3);
  - falla `cpdCheck`.

Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».
Tokens de parada → `agent_docs/sdd-workflow.md` §«Tokens de parada».

---

## 1. Entrada y salida

### 1.1 Entrada

- `build.gradle`: `crapUmbral` y las tareas `crapCheck` y `cpdCheck`.
- `build/reports/crap/crap.csv` (de `./gradlew -q crapCheck`): columnas leídas de la cabecera (`head -1`); se usan `fichero`, `linea`, `clase`, `metodo`, `descriptor`, `cc`, `coberturaInstrucciones` y `crap`.

### 1.2 Salida

- Tests unitarios de cada método tratado (dónde van → `agents/reductor.md` §Proceso paso 3).
- Código de `src/main/java` refactorizado si hay que bajar la CC.
- Tablas de §2.1 (inicial en la Fase 0; final medida en la Fase 2 y mostrada en la Fase 3) e informe final (§6).

---

## 2. Principios

**MUST** leer `principios.md` antes de la Fase 0: cálculo (§1), medición (§2), trampas prohibidas (§3) y skills que se cargan (§4).

### 2.1 Tablas de ranking

Las dos tablas las genera `scripts/tabla-crap.py`, de más a menos CRAP y cada método como enlace `fichero:linea`.
Dependencias: `python3`, solo biblioteca estándar.
**MUST** mostrar su salida tal cual, sin rehacerla a mano, sin recortar filas ni quitar el enlace.
**CRITICAL**: el usuario no ve la salida de `Bash`: mostrar una tabla es **copiarla literal en tu mensaje de texto**; ejecutar el script no cuenta.
`<N>` es el número de métodos tratados: las filas de la tabla inicial, o `--top` si es menor.

- Tabla inicial (`#`, Método, CRAP, CC, Cobertura): **todos** los métodos con `crap` > `crapUmbral` del CSV recién medido.
  Ejecuta `python3 .claude/skills/developer-reduce-crap/scripts/tabla-crap.py build/reports/crap/crap.csv <umbral>`.
- Tabla final: las `<N>` primeras filas de la inicial con CRAP, CC y Cobertura nuevos, emparejadas por identificador (`principios.md` §2) y con el enlace a la línea nueva.
  Ejecuta `python3 .claude/skills/developer-reduce-crap/scripts/tabla-crap.py "${TMPDIR:-/tmp}/developer-reduce-crap-antes.csv" build/reports/crap/crap.csv <umbral> <N>`.

---

## 3. Fase 0 — Medir

1. Lee `crapUmbral` (`principios.md` §2). Si no aparece → `ERROR` (STOP conditions).
2. Lanza `./gradlew -q crapCheck`. Si `build/reports/crap/crap.csv` no existe (`principios.md` §2) → `ERROR` (STOP conditions).
   2.1 Guarda una copia para la tabla final: `cp build/reports/crap/crap.csv "${TMPDIR:-/tmp}/developer-reduce-crap-antes.csv"`.
   2.2 **MUST** mostrar la tabla inicial (§2.1) antes del primer subagente: un mensaje de texto que empiece por ella copiada literal.
3. Quédate con todas las filas de la tabla inicial o, con `--top=<N>`, con las N primeras (**LIMIT**: N). **MUST** ser esas filas y en ese orden, también en empates, para que la tabla final muestre los mismos métodos.
   3.1 Con `--top`, si hay menos de N filas, trabaja solo con esas.
   3.2 Tabla vacía → `DONE: ningún método supera el umbral` y termina.
4. Guarda para cada uno la fila **antes** (CC, cobertura, CRAP) y su identificador `<clase>#<metodo><descriptor>` (`principios.md` §2). Guarda además el conjunto de identificadores de **todas** las filas con `crap` > `crapUmbral`.
5. En ese mensaje, bajo la tabla, di qué métodos (por su `#`) vas a tratar y continúa sin esperar respuesta.

---

## 4. Fase 1 — Reducir cada método

**CRITICAL**: lanza **un subagente con `Agent` por método, uno detrás de otro**, esperando cada resultado.
**MUST NOT** lanzarlos en paralelo ni con `run_in_background` (`principios.md` §2).

### 4.1 Lanzar el subagente

- Prompt que empieza por «Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».».
- Rol: `agents/reductor.md` (carga además `principios.md` y `estrategias-cc.md`).
- Valores de entrada:
  - `metodo`: `<clase>#<metodo><descriptor>`.
  - `fichero`.
  - `antes`: `CC=<cc> cobertura=<cobertura> CRAP=<crap>`.
  - `umbral`.
  - `alcance`: `src/test/java` y los fuentes de `src/main/java` que haga falta tocar para el método, sin código generado ni `build/` (`principios.md` §3).

### 4.2 Contrato de respuesta

Formatos de respuesta y ✅/❌ → `## Salida` de `agents/reductor.md`.

Al recibir cada respuesta:

1. `REDUCIDO` → comprueba en el CSV (`principios.md` §2) el método, sus `Métodos nuevos` y sus lambdas. Si alguna fila no cuadra o supera `crapUmbral` → `UNRESOLVED` con motivo "la medición no confirma el resultado".
2. `UNRESOLVED` → anótalo y sigue con el siguiente método.
3. `BLOCKED` → **STOP** (STOP conditions). Si el usuario decide seguir, anótalo como BLOCKED con su motivo.

---

## 5. Fase 2 — Verificar el conjunto

1. Lanza `./gradlew -q crapCheck`.
2. Si `build/reports/crap/crap.csv` no existe, ha fallado la compilación o algún test (`principios.md` §2): **MUST NOT** comparar cifras hasta arreglarlo (paso 6).
3. Compara con la medición de la Fase 0:
   3.1 Un REDUCIDO cuyo método, `Métodos nuevos` o lambdas superan `crapUmbral` pasa a UNRESOLVED.
   3.2 Un método tratado con menos cobertura o más CRAP que antes es una regresión de este skill.
   3.3 **MUST NOT** quedar sobre el umbral ningún identificador fuera del conjunto de la Fase 0 (lambdas con la clave sin sufijo de `principios.md` §2), salvo los `Métodos nuevos` de un UNRESOLVED y sus lambdas (incluidos los reclasificados en §4.2 o 3.1), que van a «Sin resolver y bloqueados».
4. Lanza `./gradlew -q cpdCheck`.
5. Si todo cuadra, pasa a la Fase 3.
6. Si falla el paso 2, 3.2, 3.3 o 4 por algo introducido por este skill → corrígelo y vuelve al paso 1. **LIMIT**: 2 intentos; si persiste → `STOP-LIMIT: 2 intentos — <qué sigue fallando>`.

---

## 6. Fase 3 — Informe

Devuelve exactamente esta plantilla como mensaje de texto, con la tabla final de §2.1 (medida en la Fase 2) copiada literal en `<tabla final>`:

```markdown
DONE: <N> métodos tratados (<n> REDUCIDO, <n> UNRESOLVED, <n> BLOCKED)

## Reducción de CRAP (umbral <umbral>)

<tabla final>

| Método | CC | Cobertura | CRAP | Estado | Técnicas |
|---|---|---|---|---|---|
| [`<Clase>.<metodo>`](<fichero>:<linea>) | <antes> → <después> | <antes> → <después> | <antes> → <después> | REDUCIDO / UNRESOLVED / BLOCKED | <números o "solo tests"> |

**Métodos nuevos** (troceos): <[`Clase.metodo`](<fichero>:<linea>) CRAP n, … | ninguno>

**Tests añadidos**:
- `<ruta>`

**Sin resolver y bloqueados**:
- [`<Clase>.<metodo>`](<fichero>:<linea>): <motivo>

**Notas** (bugs destapados, decisiones): <… | ninguna>

**Verificación final**: crapCheck <métodos del proyecto que quedan sobre el umbral> · cpdCheck <OK/FALLA> · tests <OK/FALLA>
```

En las filas BLOCKED, «después» es la fila de la Fase 2 y Técnicas lleva `—`.
Los enlaces usan `fichero` y `linea` del CSV de la Fase 2.

- ✅ CORRECTO: primera línea `DONE: 3 métodos tratados (2 REDUCIDO, 1 UNRESOLVED, 0 BLOCKED)` y la tabla final copiada literal.
- ❌ INCORRECTO: `<tabla final>` rehecha a mano o sin los enlaces `fichero:linea` (el usuario pierde las cifras exactas y los enlaces).

---

## Quick Guidelines

- CRAP mínimo = CC: con CC > umbral hay que refactorizar.
- Umbral leído de `crapUmbral`; métodos identificados por clase + nombre + descriptor.
- Primero tests de caracterización, luego refactor sin tocarlos.
- Técnicas locales antes que trocear; trocear solo lo independiente.
- Ninguna técnica cuenta hasta verla en el CSV.
- Un Gradle cada vez: subagentes secuenciales, nunca en paralelo.
- Sin argumentos, todos los métodos sobre el umbral y ninguno más; `--top=N`, los N peores.
- Tablas de §2.1 al empezar y al terminar, copiadas literal en tu mensaje (la salida de `Bash` no la ve el usuario).
- Nada de trampas (`principios.md` §3): ni tocar el umbral, ni tests sin asserts, ni cambiar firmas.

---

## Apéndice A — Override de rutas (para testing)

- `--root=<ruta>` — raíz alternativa del proyecto (`build.gradle`, `src/`, `build/`).
- `--out=<ruta>` — carpeta alternativa a `${TMPDIR:-/tmp}` para la copia `developer-reduce-crap-antes.csv`.

En uso normal no se especifican.

