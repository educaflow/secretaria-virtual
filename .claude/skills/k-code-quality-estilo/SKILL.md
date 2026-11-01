---
name: k-code-quality-estilo
description: Reglas de estilo del código Java/Kotlin del proyecto — idiomas modernos obligatorios (Optional, `Objects.requireNonNull`/`TextUtil.requireNonBlank`, `TextUtil.isNullOrBlank`, records, pattern matching, switch expressions, `var`, colecciones inmutables) y cuándo se comenta y cuándo no (el único comentario admitido es el *por qué*; los separadores de bloque se mantienen). Úsalo al escribir o revisar cualquier código Java, un comentario o un Javadoc/KDoc. Es una de las lentes de `k-code-quality`.
---

# k-code-quality-estilo

Reglas de estilo, casi comprobables con una búsqueda de texto; son parte de `k-code-quality` y las aplican quien escribe código Java/Kotlin (`sdd-implementer`) y la lente `estilo` de `developer-code-reviewer`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `java-idioms.md` | Optional, `Objects.requireNonNull`/`TextUtil.requireNonBlank`, `TextUtil.isNullOrBlank` en guardas, records, idiomas modernos obligatorios (pattern matching, switch expressions, var, colecciones inmutables) | Al escribir o revisar cualquier código Java |
| `comentarios.md` | Cuándo se comenta y cuándo no: el único comentario admitido (el *por qué*) y los separadores de bloque, que se mantienen | Al escribir, quitar o revisar comentarios y Javadoc/KDoc |

## Cuándo leer cada fichero

- Al escribir o revisar cualquier código Java, lee `java-idioms.md`.
- Al escribir, quitar o revisar un comentario o Javadoc/KDoc, lee `comentarios.md`.
