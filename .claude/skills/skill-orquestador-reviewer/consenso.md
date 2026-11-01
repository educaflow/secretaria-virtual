# Consenso por réplicas y falsación

Procedimiento que aplica el subagente revisor a cada lente con `Réplicas 3`: convierte las 3 respuestas de sus réplicas en una única lista consensuada de hallazgos.
Es autocontenido: todo lo que necesitas te llega en el prompt del revisor (lista de lentes con sus réplicas, ruta de `agents/falsador.md`, `ubicacion`, `alcance`).

## 1. Idea

- Un hallazgo que las 3 réplicas reportan es **unánime** y se acepta sin más.
- Un hallazgo que solo reportan 1 o 2 es **disputado**: cada justificación que lo sostiene se somete a un **falsador**, un subagente cuyo único objetivo es demostrar que esa justificación es falsa.
- Sobrevive al menos una justificación → el hallazgo se acepta con ella; se refutan todas → se descarta.

## 2. Identidad de un hallazgo

Dos bloques son el **mismo hallazgo** cuando coinciden sus líneas `FICHERO`, `ELEMENTO` y `REGLA`, aunque la descripción esté redactada de forma distinta.

- ✅ CORRECTO: `FICHERO: …/FooService.java` / `ELEMENTO: FooService#guardar` / `REGLA: k-code-quality-refactor/una-clase.md «Renombrar…»` en dos réplicas con descripciones distintas → un hallazgo reportado por 2.
- ❌ INCORRECTO: fundir dos bloques con la misma `REGLA` pero `ELEMENTO: FooService#guardar` y `ELEMENTO: FooService#borrar` (son dos métodos: dos hallazgos distintos, cada uno con su propio recuento).
- Un bloque sin línea `ELEMENTO:` → trátalo como `ELEMENTO: -` (fichero entero).

## 3. Procedimiento (por cada lente con `Réplicas 3`)

1. Recoge las 3 respuestas. Si una réplica sigue sin respuesta válida tras su reintento, su `UNCLEAR` ya está emitido: para el consenso cuenta como `OK` (no reporta nada).
2. Agrupa todos los bloques de las 3 réplicas por identidad (§2).
3. Clasifica cada grupo:
   - **3 réplicas** → unánime: aceptado. Queda la mayor `SEVERIDAD` y la descripción más completa (más `ruta:línea` y coste). **MUST NOT** lanzar falsadores: no hay discrepancia que resolver.
   - **1 o 2 réplicas** → disputado: pasa al punto 4 con **un falsador por bloque reportado** (1 o 2). Las réplicas que no lo reportaron no aportan justificación que refutar.
   - Las 3 réplicas devuelven `OK` → la lente no reporta nada.
4. Lanza los falsadores de **todas** las lentes disputadas juntos, un `Agent` por justificación, en un solo mensaje, en paralelo y en primer plano. **LIMIT**: 10 falsadores por mensaje; si hay más, lotes sucesivos de 10 hasta agotarlos. Cada uno:
   - Lee `agents/falsador.md` (ruta recibida). Modelo principal (no pasar `model`). **Nunca** como `fork`.
   - Prompt: empieza por «Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».» y sigue con las entradas con nombre: `hallazgo` (el bloque literal, completo), `skill` (el skill de conocimiento de esa lente), `ubicacion` y `alcance`.
   - **MUST NOT** decirle cuántas réplicas lo reportaron ni qué dijeron las demás: trabaja a ciegas sobre una sola justificación.
5. Interpreta cada respuesta por su primera línea:
   - `REFUTADA` → esa justificación cae.
   - `NO-REFUTADA` → esa justificación sobrevive.
   - Otra cosa → relanza ese falsador (**LIMIT**: 1 reintento); si repite, cuenta como `NO-REFUTADA` (un fallo del falsador no borra un hallazgo).
6. Decide cada hallazgo disputado:
   - ≥1 justificación `NO-REFUTADA` → **aceptado**, con el bloque de la justificación superviviente; si sobreviven varias, el de mayor `SEVERIDAD`.
   - Todas `REFUTADA` → **descartado**: no se reporta ni se pasa al corrector.
7. La lista consensuada de la lente = unánimes + disputados aceptados, con el formato de bloque intacto. Sigue con la unión de las lentes.

## 4. Contadores

Acumula sobre todas las lentes con `Réplicas 3` de esta iteración y devuélvelos al orquestador en la línea siguiente al token `CORREGIDO …`, con **exactamente** este formato:

```text
CONSENSO — UNANIMES: <n>, DISPUTADOS: <n>, REFUTADOS: <n>, ACEPTADOS: <n>
```

- `UNANIMES`: hallazgos aceptados por las 3 réplicas.
- `DISPUTADOS`: hallazgos que pasaron por falsadores.
- `REFUTADOS`: disputados descartados (todas sus justificaciones refutadas).
- `ACEPTADOS`: disputados que entraron con una justificación superviviente (`DISPUTADOS = REFUTADOS + ACEPTADOS`).

- ✅ CORRECTO: `CORREGIDO — BLOCKING: 0, IMPORTANT: 2, MINOR: 1` / `CONSENSO — UNANIMES: 1, DISPUTADOS: 3, REFUTADOS: 2, ACEPTADOS: 1`
- ❌ INCORRECTO: `Consenso: hubo 3 disputados y se refutaron 2` (prosa; el orquestador suma por literal)
- Si no se corrigió nada y el revisor devuelve `OK-No hay problemas`, **MUST NOT** añadir la línea `CONSENSO`: ese token va solo.

## 5. Pautas

- **MUST NOT** falsar hallazgos unánimes ni los del revisor general ni los de lentes con `Réplicas 1`.
- **MUST NOT** reescribir la justificación superviviente: el bloque pasa tal cual al corrector.
- **MUST NOT** repetir el consenso sobre la unión de lentes: se hace lente a lente, antes de unir.
- Los falsadores son de solo lectura y no proponen correcciones; la corrección sigue siendo del corrector.
