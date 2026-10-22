---
name: k-skill
description: Define cómo se escribe un skill del proyecto en `.claude/skills/`: tipos y prefijos, frontmatter y `description`, estructura de la carpeta (`agents/`, `templates/`, `scripts/`, `evals/`…), redacción y el catálogo de checks que todo skill debe pasar. Úsalo siempre que crees, revises, partas o refactorices un skill o un `SKILL.md`, o cuando dudes de una convención de skills. Es el criterio que aplican `skill-reviewer` y `skill-compact`.
---

# k-skill

Eres un autor de skills: produces o revisas skills en `.claude/skills/` siguiendo las convenciones del proyecto.
Este skill es meta y se aplica a sí mismo como ejemplo (por eso, aun siendo `k-*`, tiene User Input, Outline y STOP conditions).

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `frontmatter.md` | `name`, reglas de la `description`, `allowed-tools`, `handoffs` | Al escribir o revisar el frontmatter |
| `estructura.md` | Árbol de carpetas, qué va en cada una, tabla índice, nombres, índice interno, límite de palabras | Al decidir qué ficheros tiene el skill o al añadir uno |
| `estilo.md` | Formato receta, marcadores, ✅/❌, `LIMIT`, plantillas, checklists, STOP, subagentes, Apéndice A, contrato de subagentes | Al redactar o revisar el cuerpo de cualquier fichero |
| `agents.md` | Plantilla y rasgos de los ficheros de `agents/` | Si el skill lanza subagentes con rol propio |
| `scripts.md` | Reglas de `scripts/` | Si el skill ejecuta código |
| `evals.md` | Formato de `evals/`: casos, evaluadores y reglas | Si el skill tiene o va a tener casos de prueba |
| `checks.md` | Catálogo de checks `CHK-*` que todo skill debe pasar | Al validar un skill antes de entregarlo |
| `templates/action-skill.md` | Plantilla copy-paste de un action-skill | Al crear un action-skill nuevo |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos:

- Ruta a un `SKILL.md` o carpeta de skill existente → revísalo/refactorízalo contra estas reglas.
- Nombre de skill nuevo (`k-foo`, `sdd-bar`) + descripción funcional → créalo desde cero.
- Pregunta puntual sobre convenciones → respóndela cargando solo el fichero que aplique.
- Vacío → muestra el índice.

---

## Outline

1. **Decidir el tipo de skill** (§3) — knowledge (`k-*`) o action (`sdd-*`/`developer-*`/`skill-*`/`git-*`/imperativo).
2. **Decidir los ficheros y carpetas** que necesita: lee `estructura.md`, y `agents.md`, `scripts.md` o `evals.md` si los va a tener.
3. **Escribir el frontmatter**: lee `frontmatter.md`.
4. **Escribir el cuerpo** (§5) — H1 + frase de entrada + tabla índice + estructura según tipo; un action-skill nuevo parte de `templates/action-skill.md`.
5. **Aplicar las convenciones de estilo**: lee `estilo.md`.
6. **Validar contra `checks.md`**, con su **LIMIT** de iteraciones.

**STOP conditions**:

- Falta `name` o `description` en el frontmatter → **ERROR** y detente.
- El fichero no es exactamente `SKILL.md` dentro de una carpeta con el nombre del skill (§1) → **ERROR**.
- El skill mezcla knowledge y action sin justificación (§7) → **STOP** y pregunta al usuario qué quiere.

Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».

---

## 1. Qué es un skill

Un skill es una unidad de conocimiento o de proceso que el modelo carga al invocarlo con `/<nombre-skill>` o cuando otro skill lo pide por nombre. Vive en `.claude/skills/<nombre-skill>/SKILL.md`.

**REQUIRED**:

- La carpeta **MUST** llamarse exactamente igual que el `name:` del frontmatter.
- El fichero **MUST** llamarse `SKILL.md` (mayúsculas, sin extensión adicional).
- **MUST NOT** existir más de un `SKILL.md` por skill.
- El resto de ficheros se organizan según `estructura.md`.

---

## 2. Principio cero — claridad sobre exhaustividad

Un skill se carga en contexto cada vez que se invoca: cada línea **cuesta tokens**.

- **MUST** decir lo imprescindible para que el modelo haga bien su trabajo.
- **MUST NOT** repetir teoría general que el modelo ya sabe (qué es JPA, cómo funciona git).
- **MUST NOT** convertirse en un manual de usuario (→ §7).
- Lo que quepa como ejemplo va como ✅/❌, y lo enumerable en formato receta (→ `estilo.md`), no como párrafo.
- Prueba de duda: ¿esta línea cambiaría la salida del modelo si la quito? Si **no**, sobra.
- Lo que solo hace falta en algún caso va en un fichero aparte que se carga bajo demanda; límite de palabras y regla en un solo fichero → `estructura.md` §3.

---

## 3. Tipos de skill

El proyecto distingue **dos tipos**, cada uno con su estructura mínima.

### 3.1 Knowledge skills (`k-*`)

Encapsulan **conocimiento de dominio reutilizable** (convenciones, patrones, vocabulario, decisiones arquitectónicas) que otros skills cargan como referencia.
Ejemplos: `k-sistemas`, `k-vistas`, `k-code-quality`.
No hacen cosas, las describen: sin fases ni subagentes.

**Estructura mínima** del `SKILL.md`:

```markdown
---
name: k-<tema>
description: <Qué cubre y cuándo usarlo (→ frontmatter.md §2).>
---

# k-<tema>

<Frase de entrada: qué cubre, a quién va dirigido (qué otros skills lo usan).>

## Índice
<Tabla Fichero | Qué contiene | Cuándo cargarlo, si hay más ficheros.>

## 1. Conceptos clave
<Vocabulario y modelo mental del dominio.>

## 2. Convenciones del proyecto
<Reglas específicas de EducaFlow, no del framework genérico; cada tema largo, en su <tema>.md.>

## 3. Patrones recomendados
<Plantillas literales, o punteros a templates/.>

## 4. Ejemplos ✅/❌
<Casos correctos e incorrectos con explicación corta.>

## 5. Anti-patrones
<Qué NUNCA hacer y por qué.>
```

### 3.2 Action skills (`sdd-*`, `developer-*`, `skill-*`, `git-*`, imperativos)

Ejecutan un **proceso multi-fase** (leen artefactos, preguntan, generan ficheros, invocan subagentes, validan). Familias por prefijo:

- `sdd-*` → pasos del pipeline SDD (ver `agent_docs/sdd-workflow.md`).
- `developer-*` → producen o revisan código real en el árbol del proyecto.
  La revisión va un skill por artefacto (`developer-code-reviewer`, `developer-view-reviewer`, `developer-model-reviewer`): son wrappers finos cuyo bucle aporta `skill-orquestador-reviewer` y cuyo criterio declara su `review-contract.md`; para cambiar qué revisa uno se edita ese contrato, no su `SKILL.md`.
- `skill-*` → meta: ayudan a otros skills de forma abstracta, sin conocimiento del dominio (motores de proceso o evaluar/mejorar skills).
- `git-*` → operaciones sobre el repositorio Git.

Ejemplos: `sdd-designer`, `developer-code-reviewer`, `skill-reviewer`.
Estructura inspirada en `github/spec-kit` → plantilla copy-paste en `templates/action-skill.md`.

**REQUIRED — secciones que siempre aparecen** en un action-skill:

1. Frontmatter con `name` + `description`.
2. `## User Input` con un bloque `text` cuyo único contenido es el placeholder de argumentos: `$` seguido de `ARGUMENTS`, escrito junto (aquí va partido porque el harness lo sustituye al cargar este skill).
3. `## Outline` con pasos numerados y **STOP conditions** (→ `estilo.md` §6.7).
4. Al menos una sección de detalle por fase del Outline.
5. `## Quick Guidelines` (o `## N. Quick Guidelines` si el skill numera sus secciones) al final con los principios condensados, antes de checklists finales y apéndices; **LIMIT**: 10 bullets.

---

## 4. Frontmatter

→ `frontmatter.md`.

---

## 5. Cuerpo del skill

### 5.1 Idioma

- **MUST** escribir el cuerpo del skill en **español**. Excepción: `references/`, que puede ir en inglés.
- **MUST** mantener las **palabras-clave imperativas en inglés**: `MUST`, `MUST NOT`, `REQUIRED`, `CRITICAL`, `STOP`, `ERROR`, `LIMIT` (el modelo las trata como señales imperativas con peso especial).
- **MUST NOT** mezclar prosa en inglés con prosa en español dentro del mismo párrafo (salvo las palabras-clave y la línea literal de spec-kit del `User Input`: `You **MUST** consider the user input…`).

### 5.2 Tono

- Directo, técnico, sin adornos ni introducciones literarias.
- Imperativo en segunda persona del singular («lee», «valida», «lanza»), no condicional («podrías leer», «sería buena idea validar»).

### 5.3 Encabezados

- H1 (`#`) **MUST** coincidir con el `name:` del frontmatter.
- H2 (`##`) para secciones principales (Índice, User Input, Outline, Fases, Quick Guidelines).
- H3 (`###`) para subdivisiones de fase.
- **MUST NOT** anidar más allá de H4; si necesitas H5, replantea la estructura.

---

## 6. Convenciones de estilo

→ `estilo.md`.

---

## 7. Lo que un skill NUNCA debe hacer

- **MUST NOT** lanzar otros skills tú mismo si el flujo del proyecto dice que el usuario decide cuándo: indica el comando exacto (`/sdd-foo …`) y **STOP**.
- **MUST NOT** suponer que el usuario ha leído el SKILL.md: el skill se dirige al **modelo**, no es un manual para un humano.
- **MUST NOT** repetir convenciones generales del proyecto que ya están en `CLAUDE.md`: referéncialas.
- **MUST NOT** mezclar knowledge y action en el mismo skill salvo justificación explícita en la frase de entrada; si necesitas ambos, dos skills (`k-tema` + `sdd-tema`).
- **MUST NOT** documentar contenido derivable del código (estructuras de clases, listas de subsistemas) sin un puntero «leer en tiempo real desde `src/main/java/...`».
- **MUST NOT** depender de información volátil (fechas, versiones, IDs de ticket, listas de casos actuales) en el cuerpo.

---

## 8. Quick Guidelines

- Cuerpo en español, palabras-clave en inglés (§5.1).
- `description`: qué hace y cuándo, en tercera persona, sin proceso, ≤1.024 caracteres (`frontmatter.md`).
- `k-*` describe convenciones; action ejecuta un proceso por fases (§3).
- Carpeta según el árbol de `estructura.md`, con tabla índice de todos los ficheros en el `SKILL.md`.
- Roles de subagente en `agents/`, código en `scripts/` ejecutado con comando exacto, casos de prueba en `evals/`.
- Formato receta, plantillas literales, ✅/❌ con razón y cardinalidades como `LIMIT` (`estilo.md`).
- Cada línea cuesta tokens: si quitarla no cambia la salida, sobra (§2).
- Antes de entregar, todos los checks de `checks.md` en PASS.

---

## 9. Checks del skill

→ `checks.md`.

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — fichero `SKILL.md` a revisar/refactorizar explícito.
- `--out=<ruta>` — destino alternativo si se reescribe el skill.
- `--root=<ruta>` — raíz alternativa a `.claude/skills/`.

En uso normal no se especifican.
