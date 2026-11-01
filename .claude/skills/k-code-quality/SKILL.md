---
name: k-code-quality
description: Paraguas de las reglas de calidad técnica del código Java/Kotlin y XML (domains, views) del proyecto — la máxima (legible para el humano y modificable por un LLM, por eso la repetición pequeña gana a la abstracción), el orden de prioridades entre reglas y el índice de los skills hermanos `k-code-quality-*` que contienen las reglas (estructura de métodos y clases, estilo e idiomas, formato, convenciones Axelor, tests, olores de diseño y refactorización). Úsalo al escribir, revisar, refactorizar o diseñar código Java/Kotlin o XML del proyecto, o cuando se pregunte si un método, una clase, un comentario o un test está bien hecho. Lo referencian developer-code-reviewer como criterio de auditoría y corrección, y sdd-designer como rasero de calidad del diseño.
---

# k-code-quality

Paraguas de las reglas de calidad del código Java/Kotlin y XML, de sus tests y del diseño previo al código; fija la máxima y el orden de prioridades, y cada familia de reglas vive en un skill hermano.
Lo cargan `developer-code-reviewer` y `sdd-designer`.

## Índice

| Skill | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `k-code-quality-estructura` | Descomposición en métodos (`metodos.md`) y en clases (`clases.md`): qué extraer, tamaño, CC y CRAP, SOLID, DTOs, utilidades | Al escribir o revisar métodos, clases, interfaces, DTOs, records o utilidades |
| `k-code-quality-estilo` | Idiomas Java modernos (`java-idioms.md`) y cuándo se comenta (`comentarios.md`) | Al escribir o revisar cualquier código Java, comentarios o Javadoc/KDoc |
| `k-code-quality-formato` | Una unidad sintáctica por línea en XML y Java/Kotlin (`formato.md`) | Al escribir, editar o revisar el formato de cualquier XML o Java/Kotlin |
| `k-code-quality-proyecto` | Convenciones Axelor (`proyecto.md`): controladores, fronteras entre subsistemas, capa de servicio, DI/Guice, invariantes en el `domains.xml`, zona horaria, Error Prone | Al escribir o revisar controladores, servicios, fronteras entre subsistemas, DI/Guice, `domains.xml` o fechas |
| `k-code-quality-tests` | Un test no copia los valores del código que prueba (`tests.md`) | Al escribir o revisar tests |
| `k-code-quality-disenyo` | Olores de **diseño** (`disenyo.md`): prueba del segundo desarrollador, decisión con varios dueños, dónde va un método, retornos defensivos, conocimiento tácito | Al diseñar, elegir entre alternativas o introducir una pieza nueva |
| `k-code-quality-refactor` | Refactorizaciones sin cambiar el comportamiento bajo la máxima «¿el nombre ayuda a entender qué hace?»: dentro de una clase (`una-clase.md`: renombrar, juntar, separar, quitar un método que no aporta) y entre varias (`varias-clases.md`: mover, partir, unir y recomponer clases, introducir la abstracción que falta y quitar la que sobra) | Al refactorizar o al revisar si el código se puede refactorizar |

## Objetivos, por orden de prioridad

Cuando dos reglas de estos skills entren en conflicto, desempata por este orden:

1. **Mantenibilidad**.
2. **Testabilidad** — la lógica de negocio se prueba sin montar la E/S ni la interfaz de usuario.
3. **Determinismo** — sin depender de estado global.
4. **Separación de responsabilidades** — dominio, infraestructura y presentación.

## La máxima: legible para el humano, modificable por el LLM

**CRITICAL**: el código se escribe para que **un humano lo entienda al leerlo** y para que **un LLM lo pueda modificar sin equivocarse**. Las dos cosas a la vez, y en ese orden.
Ha cambiado la prioridad: antes de la IA el coste era *modificar* (el humano se dejaba un sitio al cambiar un idiom repetido); ahora modifica el LLM, y el coste que importa es que el humano *entienda y verifique* leyendo cada método de arriba abajo.

Consecuencias:

- La repetición pequeña y visible gana a la indirección que la evita → `k-code-quality-estructura` `metodos.md` «Extraer solo lo que aporta».
- Antes de abstraer, dimensiona por los casos reales del dominio → `k-code-quality-estructura` `metodos.md` «Pocos casos: un método lineal por caso».
- Lo que no se deduce leyendo: la invariante va al modelo (→ `k-code-quality-proyecto` `proyecto.md` «Las invariantes del modelo se declaran en el modelo»), la decisión de diseño a su artefacto (→ `k-code-quality-estilo` `comentarios.md` «El código se explica solo»), y el comportamiento no evidente a un comentario de *por qué* (→ `k-code-quality-estilo` `comentarios.md`).

## Cómo usarlo

```
/developer-code-reviewer <ruta-del-código> k-code-quality
```

`developer-code-reviewer` revisa con una lente por cada skill hermano `k-code-quality-*` (un agente especializado por skill).

Al escribir o revisar código, carga solo el skill hermano que toque (columna «Cuándo cargarlo» del Índice).
Qué skills hermanos carga cada rol de `sdd-designer` lo fija el `README.md` de su plantilla.

## Mantenimiento

Crear o borrar un skill `k-code-quality-*` **MUST** ir acompañado de su agente en `.claude/skills/developer-code-reviewer/agents/<sufijo>.md` (y de su fila en la tabla `## Lentes` de su `review-contract.md`): `developer-code-reviewer` para con `ERROR` si un skill no tiene agente.
