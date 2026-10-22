# La carpeta `evals/`

## Índice

1. Para qué sirve
2. Cómo se evalúa
3. Estructura
4. Ejemplo completo
5. Tipos de evaluador
6. Reglas

---

## 1. Para qué sirve

`evals/` guarda los casos de prueba del skill: es su suite de regresión, que se repite al editarlo y al cambiar de modelo.
Un eval responde a dos preguntas distintas:

- **¿Se activa?** Que el skill se cargue solo dice que Claude lo encontró, no que lo siguiera.
- **¿Aporta?** Cada caso se ejecuta con el skill y sin él. La diferencia entre las dos notas (Δ) es lo que aporta el skill. Si sin él también aprueba, el skill sobra para ese caso.

---

## 2. Cómo se evalúa

Lo hace el skill `/skill-test` con cada caso:

1. **Preparar.** Crea una carpeta de trabajo limpia y ejecuta `fixture.sh` para dejar los ficheros de partida.
2. **Ejecutar con el skill.** Lanza un subagente nuevo, sin contexto previo, con el prompt del caso tal cual lo escribiría un usuario. El skill está disponible, pero nadie le dice que lo use.
3. **Ejecutar sin el skill.** Repite lo mismo con el skill desactivado solo para esa sesión.
4. **Repetir.** Hace los pasos 2 y 3 tres veces, porque el modelo no responde siempre igual.
5. **Evaluar.** Aplica cada fichero de `graders/` a cada ejecución: los de texto o herramientas, un script; los de rúbrica, un subagente juez que vota tres veces y aprueba con dos votos.
6. **Puntuar.** Una ejecución vale la fracción de evaluadores aprobados; el caso, la media de sus tres ejecuciones; Δ es la nota con skill menos la nota sin skill.
7. **Guardar.** Escribe las notas en `results/<fecha>/` para compararlas con la próxima vez.

**MUST NOT** dejar que ningún subagente evaluado lea `evals/`: si viera los criterios, aprobaría por imitación.

---

## 3. Estructura

```
<skill>/evals/
├── <caso>/                     # nombre descriptivo: update-sin-allowproperties
│   ├── prompt.md               # lo que escribiría el usuario, con sus límites
│   ├── fixture.sh              # opcional: crea los ficheros de partida
│   └── graders/
│       └── <criterio>.md       # un evaluador por fichero
└── results/                    # lo escribe cada evaluación; va en .gitignore
```

---

## 4. Ejemplo completo

`prompt.md`. Es lo que escribiría un usuario, sin nombrar el skill:

```markdown
---
description: El update debe filtrar los campos que dicta el cliente.
max_turns: 30
allowed_tools: [Read, Grep, Edit, Skill]
---
Añade a CentroServiceImpl un método update que permita cambiar el nombre y el teléfono del centro.
```

`fixture.sh` crea un `CentroServiceImpl.java` mínimo sin método `update`.

`graders/filtra-campos.md`, sobre el resultado, con juez:

```markdown
---
type: llm
focus: { source: file, path: CentroServiceImpl.java }
---
PASS si el update solo deja cambiar nombre y teléfono, con AllowProperties o asignando campo a campo.
FAIL si copia el mapa recibido entero sobre la entidad, o si el cliente puede cambiar centro o usuarioRegistrador.
```

`graders/usa-allowproperties.md`, sobre el resultado, sin juez:

```markdown
---
type: regex
target: { source: file, path: CentroServiceImpl.java }
pattern: AllowProperties
---
```

`graders/skill-activado.md`, sobre el proceso:

```markdown
---
type: tool_used
tool: Skill
input_match: '"skill"\s*:\s*"k-secure-coding"'
scored: false
---
```

---

## 5. Tipos de evaluador

El frontmatter de cada grader **MUST** llevar `type` con uno de estos valores:

| Tipo | Aprueba cuando | Quién lo aplica |
|---|---|---|
| `regex` | Un patrón aparece, no aparece o aparece N veces en la respuesta, la traza o un fichero | Script |
| `tool_used` | Se llamó a una herramienta entre `min` y `max` veces; `min: 0` y `max: 0` exige que no se llame | Script |
| `tool_order` | Una herramienta se llamó antes que otra | Script |
| `file_exists` | Se creó un fichero que cumple el patrón | Script |
| `llm` | El juez vota PASS en al menos dos de tres votos según la rúbrica | Subagente juez |

Campos de cada tipo:

| Tipo | Obligatorios | Opcionales |
|---|---|---|
| `regex` | `target`, `pattern` | `min` (1), `max` (`max: 0` = no aparece) |
| `tool_used` | `tool` | `input_match` (regex sobre el JSON de la entrada), `min` (1), `max` |
| `tool_order` | `before`, `after`: `{ tool: <herramienta>, input_match: <regex> }` | — |
| `file_exists` | `pattern` (glob sobre los ficheros creados o modificados) | — |
| `llm` | `focus` y, en el cuerpo, una condición PASS y otra FAIL | — |

- `target` y `focus`: `{ source: response }` (texto final), `{ source: trace }` (la sesión en stream-json) o `{ source: file, path: <ruta relativa a la raíz del proyecto> }`.
- `tool_used` y `tool_order` cuentan solo las llamadas del agente principal, no las de sus subagentes.
- `weight` (por defecto 1) hace que un evaluador cuente más en la nota.
- `scored: false` saca un evaluador de la nota; **MUST** llevarlo `skill-activado`, porque sin el skill siempre suspendería e inflaría Δ: solo indica si el skill se activó.

---

## 6. Reglas

- **LIMIT**: al menos 3 casos por skill, sacados de fallos reales del modelo sin el skill.
- **LIMIT**: al menos 2 evaluadores por caso, uno sobre el resultado y otro sobre el proceso.
- **Deterministas primero.** `regex` sobre ficheros largos; `llm` solo para salidas cortas y con condiciones PASS y FAIL concretas.
- **Juez distinto del modelo evaluado**, porque un modelo tiende a aprobar lo suyo. Modelo evaluado fijo, para no confundir un cambio de modelo con una regresión.
- **Casos negativos**: al menos un prompt parecido en el que el skill **no** debe activarse.
- **Pruebas de presión**: el prompt da una excusa para atajar («es un cambio de una línea», «tengo prisa») sin ordenar saltarse la regla. Si el usuario ordena explícitamente saltársela, es otro caso distinto.
- **Ficheros de partida mínimos**, creados por `fixture.sh` dentro de la carpeta de trabajo, **MUST NOT** apuntar a rutas de `evals/` del skill probado (crear el `evals/` de un skill de juguete, como hace `skill-test`, sí vale).
- `prompt.md` **MUST NOT** nombrar el skill.
- `results/` **MUST** estar ignorado por git.
- **Subir la dificultad** cuando un skill saca siempre 100 %: así ya no distingue una versión mejor de una peor.
