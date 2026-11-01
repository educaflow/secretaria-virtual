# Plantilla del `<texto del prompt>` de una tarea de test (fase red)

```
Genera el código de los tests unitarios descritos en `design/test-unit-desc.md`
para la clase <FQN> (sección «## Clase: <FQN>»).

- Es la fase RED de TDD: la clase <FQN> AÚN NO EXISTE (la crea la tarea siguiente). Escribe el test
  contra las FIRMAS que declara `design.md` en su sección «Piezas» para esa clase (pegadas abajo),
  no contra código existente. Es normal que el test no compile o falle ahora.
- La descripción es el contrato: implementa EXACTAMENTE los tests que describe (nombre, tipo, mocks,
  acción, aserción con el mensaje exacto, y el REQ- que verifica). **MUST NOT** inventar tests
  ni omitir ninguno. **MUST NOT** ajustar un test a lo que «probablemente hará» la implementación:
  los valores esperados salen de la spec (los trae la descripción).
- Ubicación de salida: `<Fichero de test de la sección>`.
- Stack: JUnit 5/Jupiter + Mockito (`MockitoExtension`, `mockStatic` para SecurityUtil/Beans/I18n/AppSettings),
  siguiendo el estilo de los tests existentes en `src/test/java/com/educaflow/...` (incluido `JUnitHelper`).
- Un test comprueba COMPORTAMIENTO (k-code-quality-tests/tests.md): nada de copiar el valor del código ni
  aserciones triviales.
- Si la descripción cita un método o firma que NO está en las firmas del diseño pegadas abajo,
  para y reporta la divergencia (`DESIGN-ERRATA` si es una errata pequeña; si no, `DESIGN-ERROR`), no lo inventes.

Firmas de la pieza según design.md:
<bloque de firmas de la subsección «Piezas» de esa clase, verbatim>
```

Skills de la tarea → `decomposition.md` §3; marca `(TDD red)` → `decomposition.md` §6.
