---
name: k-code-quality
description: Reglas de calidad técnica para el código Java/Kotlin y XML (domains, views) del proyecto — la máxima (legible para el humano y modificable por un LLM, por eso la repetición pequeña gana a la abstracción), métodos, clases, idiomas Java modernos, convenciones específicas del stack (Axelor, Guice, JPA), formato de código (una unidad sintáctica por línea), cuándo se comenta y cuándo no, cómo se escriben los tests (sin copiar los valores del código que prueban), y los olores de DISEÑO que distinguen un diseño senior de una chapuza (decisiones con varios dueños, reglas que se autocondicionan, retornos defensivos, conocimiento tácito). Referenciado por developer-code-reviewer para guiar auditorías y correcciones, y por sdd-designer (diseñador, juez, enriquecedor y críticos) como rasero de calidad del diseño.
---

# k-code-quality

Reglas de calidad del código Java/Kotlin y XML, de sus tests y del diseño previo al código; referencia que cargan `developer-code-reviewer` y `sdd-designer`.

## Objetivos, por orden de prioridad

Cuando dos reglas de este skill entren en conflicto, desempata por este orden:

1. **Mantenibilidad** — el código se puede cambiar sin romper partes no relacionadas.
2. **Testabilidad** — la lógica de negocio se puede probar sin montar la E/S ni la interfaz de usuario.
3. **Determinismo** — con las mismas entradas produce el mismo resultado, sin depender de estado global.
4. **Separación de responsabilidades** — dominio, infraestructura y presentación claramente separados.

## La máxima: legible para el humano, modificable por el LLM

**CRITICAL**: el código se escribe para que **un humano lo entienda al leerlo** y para que **un LLM lo pueda modificar sin equivocarse**. Las dos cosas a la vez, y en ese orden.
Ha cambiado la prioridad: antes de la IA el coste era *modificar* (el humano se dejaba un sitio al cambiar un idiom repetido); ahora modifica el LLM, y el coste que importa es que el humano *entienda y verifique* leyendo cada método de arriba abajo.

Consecuencias:

- La repetición pequeña y visible gana a la indirección que la evita → `metodos.md` «Extraer solo lo que aporta».
- Antes de abstraer, dimensionar por los casos reales del dominio (**LIMIT** ~4 → un método lineal por caso) → `metodos.md` «Pocos casos: un método lineal por caso».
- Lo que no se deduce leyendo (invariante, decisión) va al modelo o al `CLAUDE.md` de la carpeta, no a un comentario → `comentarios.md`.

## Ficheros

| Fichero | Contenido |
|---------|-----------|
| `metodos.md` | Descomposición, ¿hace falta el método? (buscar en el dueño; CPD no justifica un método), cuándo no extraer, responsabilidad única, cálculo puro vs efectos, nombrado, tamaño, CC y CRAP (`crapUmbral`), colecciones con streams, guarda de cortesía |
| `clases.md` | SOLID, composición frente a herencia, clases colaboradoras, coherencia interfaz/implementación, DTOs y records (homogéneos; nombrar por naturaleza), utilidades estáticas y por qué los privados de una clase inyectable no son `static` |
| `java-idioms.md` | Optional, `Objects.requireNonNull`/`TextUtil.requireNonBlank`, `TextUtil.isNullOrBlank` en guardas, records, idiomas modernos obligatorios (pattern matching, switch expressions, var, colecciones inmutables) |
| `proyecto.md` | Convenciones Axelor: formato (una unidad sintáctica por línea), controladores, fronteras entre subsistemas, capa de servicio (JPQL en el repositorio), DI/Guice, invariantes en el `domains.xml`, zona horaria (`Convert.defaultZoneId`), Error Prone |
| `comentarios.md` | Cuándo se comenta y cuándo no: el único comentario admitido (el *por qué*) y los separadores de bloque, que se mantienen |
| `tests.md` | Un test no copia los valores del código que prueba: los toma de producción y comprueba relaciones; qué valores sí van literales |
| `disenyo.md` | Olores de **diseño**: prueba del segundo desarrollador, decisión con varios dueños, dónde va un método (cuatro preguntas), reglas que deciden solas si aplican, retornos defensivos, validación del servicio como control de flujo, piezas que se conocen entre sí, ramas no complementarias, defensa solo en la vista, patrones inventados sin declarar, complejidad heredada por incorporar ventajas |

## Cómo usarlo

```
/developer-code-reviewer <ruta-del-código> k-code-quality
```

`developer-code-reviewer` aplica los siete ficheros como criterio de revisión y corrección.

`sdd-designer` (lo ordena el `README.md` de su plantilla) carga por rol:

- **Diseñador**: el skill entero, y `disenyo.md` para elegir entre alternativas antes de escribir.
- **Juez**: `disenyo.md`, `clases.md` y `metodos.md`, como rasero de calidad entre diseños que cubren la spec.
- **Enriquecedor**: **solo `disenyo.md`**, para descartar ventajas que añadan un olor.
- **Crítico** de la lente de calidad de clases: el skill entero; reporta cada olor y cada violación de SOLID como crítica.
- **Verificador**: **no** lo carga; solo comprueba cumplimiento.
