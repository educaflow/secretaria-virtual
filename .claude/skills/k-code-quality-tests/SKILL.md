---
name: k-code-quality-tests
description: Regla de calidad de los tests del proyecto — un test no copia los valores del código que prueba: los toma de producción y comprueba relaciones, y solo van literales los datos propios del test, el mensaje exacto que fija la spec y los formatos que impone una norma. Úsalo al escribir o revisar un test unitario o preguntarse si un literal de un test es correcto. Es una de las lentes de `k-code-quality`.
---

# k-code-quality-tests

Cómo se escriben los tests para que no repitan el código que prueban; son parte de `k-code-quality` y las aplican quien escribe tests (`sdd-implementer`, `developer-code-implementer`) y la lente `tests` de `developer-code-reviewer`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `tests.md` | Un test no copia los valores del código que prueba: los toma de producción y comprueba relaciones; qué valores sí van literales | Al escribir o revisar tests |

## Cuándo leer cada fichero

- Al escribir o revisar un test, lee `tests.md`.
