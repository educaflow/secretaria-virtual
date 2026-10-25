---
name: k-code-quality
description: Reglas de calidad técnica para el código Java/Kotlin y XML (domains, views) del proyecto — la máxima (legible para el humano y modificable por un LLM, por eso la repetición pequeña gana a la abstracción), métodos, clases, idiomas Java modernos, convenciones específicas del stack (Axelor, Guice, JPA), formato de código (una unidad sintáctica por línea), cuándo se comenta y cuándo no, cómo se escriben los tests (sin copiar los valores del código que prueban), y los olores de DISEÑO que distinguen un diseño senior de una chapuza (decisiones con varios dueños, reglas que se autocondicionan, retornos defensivos, conocimiento tácito). Úsalo al escribir, revisar, refactorizar o diseñar código Java/Kotlin o XML del proyecto, o cuando se pregunte si un método, una clase, un comentario o un test está bien hecho. Lo referencian developer-code-reviewer como criterio de auditoría y corrección, y sdd-designer como rasero de calidad del diseño.
---

# k-code-quality

Reglas de calidad del código Java/Kotlin y XML, de sus tests y del diseño previo al código; referencia que cargan `developer-code-reviewer` y `sdd-designer`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `metodos.md` | Descomposición, ¿hace falta el método? (buscar en el dueño; CPD no justifica un método), cuándo no extraer, responsabilidad única, cálculo puro vs efectos, nombrado, tamaño, CC y CRAP (`crapUmbral`), colecciones con streams, guarda de cortesía | Al escribir o revisar métodos |
| `clases.md` | SOLID, composición frente a herencia, clases colaboradoras, coherencia interfaz/implementación, DTOs y records (homogéneos; nombrar por naturaleza), utilidades estáticas y por qué los privados de una clase inyectable no son `static` | Al crear o revisar clases, interfaces, DTOs, records o utilidades |
| `java-idioms.md` | Optional, `Objects.requireNonNull`/`TextUtil.requireNonBlank`, `TextUtil.isNullOrBlank` en guardas, records, idiomas modernos obligatorios (pattern matching, switch expressions, var, colecciones inmutables) | Al escribir o revisar cualquier código Java |
| `proyecto.md` | Convenciones Axelor: formato (una unidad sintáctica por línea), controladores, fronteras entre subsistemas, capa de servicio (JPQL en el repositorio), DI/Guice, invariantes en el `domains.xml`, zona horaria (`Convert.defaultZoneId`), Error Prone | Al escribir o revisar controladores, servicios, fronteras entre subsistemas, DI/Guice, `domains.xml`, fechas/zona horaria o el formato de cualquier fichero |
| `comentarios.md` | Cuándo se comenta y cuándo no: el único comentario admitido (el *por qué*) y los separadores de bloque, que se mantienen | Al escribir, quitar o revisar comentarios y Javadoc/KDoc |
| `tests.md` | Un test no copia los valores del código que prueba: los toma de producción y comprueba relaciones; qué valores sí van literales | Al escribir o revisar tests |
| `disenyo.md` | Olores de **diseño**: prueba del segundo desarrollador, decisión con varios dueños, dónde va un método (cuatro preguntas), reglas que deciden solas si aplican, retornos defensivos, validación del servicio como control de flujo, piezas que se conocen entre sí, ramas no complementarias, defensa solo en la vista, patrones inventados sin declarar, complejidad heredada por incorporar ventajas | Al diseñar, elegir entre alternativas o introducir una pieza nueva |

## Objetivos, por orden de prioridad

Cuando dos reglas de este skill entren en conflicto, desempata por este orden:

1. **Mantenibilidad**.
2. **Testabilidad** — la lógica de negocio se prueba sin montar la E/S ni la interfaz de usuario.
3. **Determinismo** — sin depender de estado global.
4. **Separación de responsabilidades** — dominio, infraestructura y presentación.

## La máxima: legible para el humano, modificable por el LLM

**CRITICAL**: el código se escribe para que **un humano lo entienda al leerlo** y para que **un LLM lo pueda modificar sin equivocarse**. Las dos cosas a la vez, y en ese orden.
Ha cambiado la prioridad: antes de la IA el coste era *modificar* (el humano se dejaba un sitio al cambiar un idiom repetido); ahora modifica el LLM, y el coste que importa es que el humano *entienda y verifique* leyendo cada método de arriba abajo.

Consecuencias:

- La repetición pequeña y visible gana a la indirección que la evita → `metodos.md` «Extraer solo lo que aporta».
- Antes de abstraer, dimensiona por los casos reales del dominio → `metodos.md` «Pocos casos: un método lineal por caso».
- Lo que no se deduce leyendo: la invariante va al modelo (→ `proyecto.md` «Las invariantes del modelo se declaran en el modelo»), la decisión de diseño a su artefacto (→ `comentarios.md` «El código se explica solo»), y el comportamiento no evidente a un comentario de *por qué* (→ `comentarios.md`).

## Cómo usarlo

```
/developer-code-reviewer <ruta-del-código> k-code-quality
```

`developer-code-reviewer` aplica todos los ficheros del Índice como criterio de revisión y corrección.

Al escribir o revisar código, carga solo lo que toque:

- métodos → `metodos.md`; clases, interfaces, DTOs, records o utilidades → `clases.md`;
- cualquier código Java → `java-idioms.md`;
- controladores, servicios, fronteras entre subsistemas, DI, `domains.xml`, fechas o formato → `proyecto.md`;
- comentarios o Javadoc/KDoc → `comentarios.md`; tests → `tests.md`;
- un diseño o una pieza nueva → `disenyo.md`.

Qué ficheros carga cada rol de `sdd-designer` lo fija el `README.md` de su plantilla.
