---
name: k-code-quality-estructura
description: Reglas de estructura del código Java/Kotlin del proyecto — cómo se descompone en métodos (cuándo extraer y cuándo no, ¿hace falta el método?, un método lineal por caso, guarda de cortesía, tamaño, complejidad y CRAP) y en clases (SOLID, composición frente a herencia, clases colaboradoras, DTOs y records, utilidades estáticas, interfaz/implementación). Úsalo al escribir, revisar o refactorizar un método o una clase, o cuando se pregunte si algo debe extraerse, partirse o moverse. Es una de las lentes de `k-code-quality`.
---

# k-code-quality-estructura

Reglas de descomposición del código en métodos y en clases; son parte de `k-code-quality`, que fija la máxima y el orden de prioridades, y las aplican quien escribe código Java/Kotlin (`sdd-implementer`) y la lente `estructura` de `developer-code-reviewer`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `metodos.md` | Descomposición, ¿hace falta el método? (buscar en el dueño; CPD no justifica un método), cuándo no extraer, responsabilidad única, cálculo puro vs efectos, nombrado (un solo verbo por concepto: la variante privada es una sobrecarga), tamaño, CC y CRAP (`crapUmbral`), colecciones con streams, guarda de cortesía | Al escribir o revisar métodos |
| `clases.md` | SOLID, composición frente a herencia, clases colaboradoras, coherencia interfaz/implementación, DTOs y records (homogéneos; nombrar por naturaleza), utilidades estáticas y por qué los privados de una clase inyectable no son `static` | Al crear o revisar clases, interfaces, DTOs, records o utilidades |

## Cuándo leer cada fichero

- Al escribir o revisar un método, lee `metodos.md`.
- Al crear o revisar una clase, interfaz, DTO, record o utilidad, lee `clases.md`.
