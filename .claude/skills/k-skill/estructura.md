# Estructura de la carpeta de un skill

Cómo se organizan los ficheros de un skill.
Los skills `sdd-*` quedan fuera de §1 y §3: su estructura de motor con plantillas `template-<nombre>/` es distinta.

---

## 1. Árbol

Solo `SKILL.md` es obligatorio.
Cada carpeta aparece únicamente si el skill tiene ese tipo de contenido.

```
<nombre-skill>/
├── SKILL.md          # Obligatorio. Instrucciones + índice de todos los demás ficheros.
├── <tema>.md         # Conocimiento propio, un fichero por tema (servicios.md, forms.md).
├── agents/           # Un fichero por rol de subagente (juez.md, verificador.md).
├── templates/        # Texto literal a copiar y rellenar (service-impl.md).
├── examples/         # Casos resueltos, solo para entender. Nunca normativos.
├── recetas/          # Procedimientos paso a paso de una tarea concreta, con sus reglas (copiar-fase.md).
├── references/       # Documentación externa copiada (AOP, librerías). Puede ir en inglés.
├── scripts/          # Código que se ejecuta, no se lee (.py, .sh).
├── assets/           # Ficheros no markdown: imágenes, XSD, HTML, JSON.
└── evals/            # Casos de prueba del propio skill.
```

- **MUST NOT** crear en la raíz del skill otras carpetas que las de este árbol: un tema es un fichero `<tema>.md`, no una carpeta.

---

## 2. Qué va en cada carpeta

| Carpeta | Contiene | Lo lee | Se carga |
|---|---|---|---|
| raíz `<tema>.md` | Reglas propias del proyecto sobre un tema | El agente | Cuando la tarea toca ese tema |
| `agents/` | El rol completo de un subagente (→ `agents.md`) | El propio subagente | Al lanzarlo |
| `templates/` | Plantillas literales con placeholders | Quien escribe el artefacto | Al escribirlo |
| `examples/` | Un caso resuelto; si algo solo está en un ejemplo, no es una regla | Quien necesita ver el resultado | Bajo demanda |
| `recetas/` | Un procedimiento paso a paso (pasos, comandos, checklist) para una tarea concreta; sí lleva reglas del proyecto | El agente | Cuando la tarea es esa |
| `references/` | Documentación de terceros sin adaptar; la regla del proyecto va en la raíz y apunta aquí | Quien necesita el catálogo completo | Bajo demanda |
| `scripts/` | Operaciones deterministas; el `SKILL.md` da el comando exacto (→ `scripts.md`) | Nadie: se ejecuta | Al ejecutarlo |
| `assets/` | Recursos que usan los scripts o la salida | Scripts | Bajo demanda |
| `evals/` | Casos de prueba del skill, una carpeta por caso (→ `evals.md`) | `skill-test` | Solo al evaluar el skill |

---

## 3. Reglas comunes

1. **Tabla índice.** Si el skill tiene más ficheros que el `SKILL.md`, este lleva **al principio**, tras la frase de entrada y dentro de `## Índice`, una tabla con todos los ficheros a un solo nivel:

   ```markdown
   | Fichero | Qué contiene | Cuándo cargarlo |
   |---|---|---|
   | `servicios.md` | Reglas de los `*ServiceImpl` | Al escribir o revisar un servicio |
   | `agents/juez.md` | Rol del juez | Al lanzar el juez |
   ```

   - Un fichero que no aparece en la tabla es un **huérfano**.
   - `evals/` y `assets/` pueden ir como una sola fila de carpeta (`evals/`), porque nadie los lee como instrucciones.
2. **Enlace donde se usa.** Además de la tabla, el `SKILL.md` cita cada fichero en la sección donde se usa diciendo cuándo cargarlo.
   - ✅ CORRECTO: `Al lanzar el juez, que lea agents/juez.md.`
   - ❌ INCORRECTO: `Ver también agents/juez.md.` (no dice cuándo)
3. **Nombres** en `kebab-case`, descriptivos y sin repetir la carpeta. Excepciones: `SKILL.md` y `README.md`.
   - ✅ CORRECTO: `agents/juez.md`, `scripts/tabla-crap.py`
   - ❌ INCORRECTO: `agents/juez-agent.md` (repite la carpeta), `scripts/tabla_crap.py` (no es kebab-case)
4. **Índice interno.** Todo `.md` de más de 100 líneas tiene un `## Índice` en sus primeras 40 líneas tras el frontmatter, porque el modelo a veces solo lee el principio.
5. **LIMIT**: 2.500 palabras por fichero `.md`.
   Si lo supera: pásalo por `/skill-compact`, o pártelo por tema si de verdad tiene más de un tema.
6. Una regla vive en **un solo fichero** del skill; los demás la citan con un puntero de una línea («→ `servicios.md` §"Persistir"»), nunca la repiten.
