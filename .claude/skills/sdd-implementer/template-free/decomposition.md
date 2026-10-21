# Contrato de descomposición — del `design.md` a las tareas (feature libre)

Lo lee el **descomponedor** (README §2.1): convierte el diseño en tareas atómicas en `{iniciativa}/implementation/` sin implementar nada.

> Para las tareas de **tests unitarios**, lee también `tests-code.md`.

---

## 1. Leer el `design.md` íntegro

1. Lee **todo** el `design.md`: la tabla dice **qué** ficheros hay; «Piezas», «Estrategia de verificación» y «Pasos» dicen **cómo** y **en qué orden**.
2. Cabecera `**Ubicación del código:**`: carpetas contra las que se resuelven las rutas relativas (prefijo `src/main/java/com/educaflow/`); las rutas que ya empiezan por `src/` se usan tal cual.
3. Localiza la tabla **«Ficheros a crear o modificar»** (`| Fichero | Acción | Skill | Descripción |`). Si no existe → indica el problema en la respuesta (el motor lo trata como STOP).
4. Lee `design/test-unit-desc.md`: una tarea de test por `## Clase:`; sin fichero, ninguna tarea de test → `tests-code.md` §2.
5. `## 7. Pasos` del `design.md` es el **orden** de las tareas: **MUST** respetarlo; solo lo ajustas si una dependencia real lo obliga, y lo anotas en la respuesta.

---

## 2. Agrupar los ficheros en tareas y ordenarlas (TDD)

Cada fila de la tabla genera **una tarea**, salvo los ficheros **fuertemente acoplados**, que van juntos:

- ✅ AGRUPAR: una interfaz, su `Impl` y sus DTOs; las clases auxiliares privadas de una pieza con esa pieza.
- ❌ NO AGRUPAR: un XML con la clase Java que lo usa; dos piezas de carpetas distintas; **un test con su pieza de producción** (dos tareas consecutivas, ver abajo).

Una tarea agrupa como mucho los ficheros de **un único componente lógico**; si dudas, no agrupes.
La fila `src/test/java/...` de la tabla y la `## Clase:` correspondiente de `test-unit-desc.md` son la **MISMA** tarea de test.

**CRITICAL — orden TDD.** Por cada pieza de producción que `test-unit-desc.md` describe:

1. **Tarea de test** (`tests-code.md`): `<Clase>Test.java` **contra las firmas que el diseño declara**, aunque la clase aún no exista (fase **red**).
2. **Tarea de pieza**, **inmediatamente después**: la clase hasta que `<Clase>Test` pase (fase **green**); su `<texto del prompt>` acaba con el cierre de §4.

- ✅ CORRECTO: `task_03.md` = `AvisoGlobalServiceTest` (test) → `task_04.md` = `AvisoGlobalService` + `AvisoGlobalServiceImpl` (pieza, hasta que pase `task_03`).
- ❌ INCORRECTO: todos los tests al final (la pieza se escribe sin red).
- ❌ INCORRECTO: test y pieza en la misma tarea (el implementador «adaptaría» el test al código).

Pieza **sin** test (excluida con justificación en la tabla 6.1 del diseño): solo la tarea de pieza.

**Orden general** (los «Pasos» del `design.md` mandan; esto es el fallback):

1. XML materializados (dominios, vistas, menús, data-init).
2. Parejas (test → pieza) en orden de dependencias, empezando por las que no dependen de nadie.
3. Configuración y recursos.
4. Lo demás.

**Dependencias cruzadas no bloquean**: elige un orden razonable y sigue; el build final verifica.

---

## 3. Determinar los skills de cada tarea

- Columna `Skill` de la tabla, normalizada al nombre real (`k-sistemas`, `k-vistas`, `k-secure-coding`, `k-code-quality`, `k-validaciones`, `k-guice`, `k-scheduler`, `k-datainit`, `k-i18n`, …); ignora las anotaciones entre paréntesis.
- **CRITICAL**: `k-secure-coding` y `k-code-quality` en **toda** tarea con Java/Kotlin, aunque la tabla no lo liste; en tareas de solo XML o recursos, solo si aportan.
- Tareas de test: los skills de `tests-code.md` §1.

---

## 4. Escribir cada `task_NN.md`

```
---
type: implementation-task
template: <valor copiado del design.md>
---

# Tarea NN a implementar

## Skills a usar
Para hacer esta tarea vas a usar estos skills
- <skill A>
- <skill B>

<texto del prompt>
```

Reglas:

- `NN` de dos dígitos. `template:` **verbatim** del `design.md` (incluido `external`).
- **`<texto del prompt>`**: todo lo relevante del `design.md` para los ficheros de la tarea, copiado **verbatim**: su(s) fila(s) de la tabla (con la columna `Acción`), su subsección de «Piezas» (firmas, colaboradores, comportamiento), las filas de «Trazabilidad» que le tocan y la línea de «Dónde vive el código y por qué» de su carpeta.
- Tarea de **XML materializado**: indicar que el fichero está en `design/...` y se **copia literalmente** (o fusiona, `menus.xml`), sin regenerarlo; si es `Modificar`, que el destino existe y aplica la comprobación de conservación (`implementation.md` §4).
- Tarea de **pieza con test** (fase green): el `<texto del prompt>` **MUST** terminar con este bloque, con los placeholders rellenados:
  ```
  Tarea de test previa: task_MM.md (fase red). Al terminar la pieza ejecuta
  ./gradlew test --tests '<FQN de la clase de test>'
  y devuelve DONE solo si está en verde o aplica implementation.md §3 paso 5 (dependencia cruzada).
  ```
- Tarea de **test**: el prompt lo fija `tests-code.md` §2.
- **MUST NOT** resumir ni parafrasear el diseño. **MUST NOT** inventar ficheros, pasos ni validaciones.

---

## 5. Escribir el índice `tasks.md` y propagar `test-e2e-desc.md`

```
---
type: implementation-tasks
template: <valor copiado del design.md>
---

# Lista de tareas a implementar
- [ ] [Tarea 01](task_01.md)
- [ ] [Tarea 02](task_02.md)
```

- Un enlace por tarea, en orden, con checkbox **sin marcar** (lo marca el implementador al completar).
- Si existe `design/test-e2e-desc.md`, **cópialo literalmente** a `implementation/test-e2e-desc.md`. Es contrato fijo hacia abajo: **MUST NOT** modificarlo.

---

## 6. Token de salida

- Formato de respuesta (`ESCRITO: implementation/`, `=== TAREAS ===`, `task_NN.md | {título} | {ficheros que cubre}`, sin pegar el contenido) → `SKILL.md` §"7. Fase 2 — Descomponer".
- En el título de una tarea de test añade `(TDD red)` y en el de su pieza `(TDD green de task_MM)`.

---

## 7. Checklist del descomponedor

**LIMIT**: 3 iteraciones de corrección.

- [ ] ¿Se leyó el `design.md` íntegro (cabecera, tabla, Piezas, Estrategia de verificación, Pasos) y `test-unit-desc.md`?
- [ ] ¿Cada fichero de la tabla está en **exactamente una** tarea?
- [ ] ¿Cada pieza con test tiene su **pareja consecutiva** test → pieza, y la tarea de pieza termina con el bloque de cierre de §4?
- [ ] ¿Ninguna pieza excluida con justificación tiene tarea de test inventada?
- [ ] ¿Cada `task_NN.md` tiene `type: implementation-task`, `template:` verbatim, sus skills (§3) y el texto del diseño **verbatim**?
- [ ] ¿El orden sigue los «Pasos» del diseño (o la desviación está anotada en la respuesta)?
- [ ] ¿Existe `tasks.md` correcto y, si existía, `implementation/test-e2e-desc.md` copiado literalmente?
- [ ] ¿La respuesta lleva `ESCRITO: implementation/` + `=== TAREAS ===`?
