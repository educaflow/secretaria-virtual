# Contrato de descomposición — del `design.md` a las tareas

Lo lee el **descomponedor** (README §2.1): convierte el diseño en tareas atómicas escritas en `{iniciativa}/implementation/` (ficheros de tarea, su índice y los ficheros de contrato propagados), sin implementar nada.

> Tareas de **tests** unitarios (si existe `design/test-unit-desc.md`) → `tests-code.md`.

---

## 1. Leer el `design.md` íntegro y su tabla de ficheros

1. Lee **todo** el `design.md`: la tabla dice **qué** ficheros hay; "Paso N", "Frontera de confianza — AllowProperties por acción" y "Trazabilidad V/R/U" dicen **cómo** se implementa cada uno.
2. Localiza la tabla **"Ficheros a crear o modificar"**. Cada fila tiene la forma:

   | Fichero | Acción | Skill | Descripción |
   |---------|--------|-------|-------------|
   | `subsystem/foo/domains/Bar.xml` | Crear | k-sistemas (modelos.md) | Entidad Bar |
   | `subsystem/foo/service/BarService.java` | Crear | k-sistemas, k-secure-coding | Interfaz del servicio |
   | `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml` | Modificar | k-vistas (menus.md) | Añadir menú |

   Sin esa tabla → no respondas `ESCRITO: implementation/`: indica el problema (el motor lo trata como STOP).
3. Las rutas tipo `subsystem/foo/domains/Bar.xml` se resuelven contra `src/main/java/com/educaflow/`; las que empiezan por `src/main/...` se usan tal cual.

---

## 2. Agrupar los ficheros en tareas

Cada fila de la tabla genera **una tarea**, salvo los ficheros **fuertemente acoplados**, que van juntos en **una sola tarea**:

- ✅ AGRUPAR: una interfaz `XService`, su `XServiceImpl` y su `XInsertDTO`; o las clases auxiliares privadas de un servicio (factories, records de resultado) con ese servicio.
- ❌ NO AGRUPAR: `Bar.xml` (dominio) con `BarController.java` (capas distintas).
- ❌ NO AGRUPAR: dos vistas distintas (`Bar-Todos.xml` y `Bar-MiCentro.xml`) que el diseño describe por separado.

**LIMIT**: una tarea agrupa como mucho los ficheros de **un único componente lógico** (un servicio con su impl/DTO/auxiliares, o un dominio con su enum embebido). Si dudas, **NO agrupes**.

Numera las tareas `01`, `02`, … **colocando cada tarea después de aquellas de las que depende**, empezando por las independientes, según las dependencias reales del diseño (qué clase usa a cuál).
Fallback por capas, solo sin más información:

1. dominios →
2. servicios →
3. repositorios →
4. controladores →
5. vistas →
6. menús →
7. jobs / seguridad / datos iniciales →
8. **tests unitarios** (al final).

**Dependencias cruzadas — no bloquean.** Si varias tareas se dependen mutuamente:

- **MUST NOT** detenerte, bloquear ni reportar el ciclo como error; **MUST NOT** fusionar tareas solo para romperlo.
- Elige un orden razonable (el de capas sirve) y **continúa**: cada tarea se implementa con **su propio** `<texto del prompt>`, y la compilación final (`./gradlew clean build`, `SKILL.md` §10) verifica que las piezas encajan.

---

## 3. Determinar los skills de cada tarea

- Los skills salen de la columna `Skill`, normalizados al nombre real (`k-sistemas`, `k-vistas`, `k-secure-coding`, `k-scheduler`, `k-code-quality`, `k-i18n`, `k-guice`, …); ignora las anotaciones entre paréntesis tipo `(modelos.md)`.
- **CRITICAL**: añade `k-secure-coding` y `k-code-quality` a **toda** tarea cuyo Java toque entidades, servicios o controladores, aunque la tabla no lo liste: `k-secure-coding` define las defensas que protegen al resto del sistema.
  Para tareas de solo XML (dominios, vistas, menús) no los añadas si no aportan.
- Tareas de test → `tests-code.md`.

---

## 4. Escribir cada `task_NN.md`

Por cada tarea, escribe `{iniciativa}/implementation/task_NN.md` con **exactamente** esta plantilla:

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

Reglas de relleno:

- `NN`: número de dos dígitos (`01`, `02`, …).
- `template:` se **copia verbatim** del frontmatter del `design.md`, incluido el valor `external`; **MUST NOT** escribirse de memoria (con un `--template-dir` externo sería un dato falso).
  - ✅ CORRECTO: el `design.md` dice `template: system` → la tarea dice `template: system`.
  - ❌ INCORRECTO: el `design.md` dice `template: external` y la tarea dice `template: system`.
- Lista de skills: la de §3.
- **`<texto del prompt>`**: todo lo relevante del `design.md` para los ficheros de esta tarea, copiado **verbatim**. **MUST** incluir, cuando apliquen:
  - Las filas de la tabla "Ficheros a crear o modificar" de esos ficheros (con su ruta destino), **conservando** la columna `Acción` (`Crear`/`Modificar`): el implementador la usa para decidir cómo materializar (`materializar-xml.md`).
  - Las secciones "Paso N" que describen esos ficheros.
  - Las secciones transversales que apliquen: "Frontera de confianza — AllowProperties por acción" y sus filas de "Trazabilidad V/R/U → ubicación".
  - Las referencias a `rules/R-*.md` citadas para esos ficheros (cita la ruta; **MUST NOT** copiar su contenido entero si es extenso).
- Tarea de **XML ya materializado** (dominio, vista, `menus.xml`): el `<texto del prompt>` **MUST** indicar que el fichero está en `design/...` y se **copia literalmente** (o fusiona, para `menus.xml`) a su ruta destino, **sin regenerarlo** (`implementation.md` §1).
  Si la fila es `Acción: Modificar`, **MUST** indicar además que el destino **ya existe** y que antes de sobrescribir aplica la **comprobación de conservación** de `materializar-xml.md`.
- Tarea de **test**: el `<texto del prompt>` → `tests-code.md`.

**MUST NOT**:

- resumir, reescribir ni parafrasear el texto del diseño: el diseño es el contrato.
- inventar pasos, validaciones o ficheros que no estén en el `design.md` (o en las descripciones de test).

Cabecera de tarea:

- ✅ CORRECTO: `# Tarea 03 a implementar` con `type: implementation-task` a ras de margen.
- ❌ INCORRECTO: `# Tarea 3` (sin dos dígitos) o frontmatter `type: design`.

---

## 5. Escribir el índice `tasks.md` y propagar los ficheros de contrato

1. Escribe `{iniciativa}/implementation/tasks.md` con **exactamente** esta plantilla, una línea por tarea generada, en orden:

```
---
type: implementation-tasks
template: <valor copiado del design.md>
---

# Lista de tareas a implementar
- [ ] [Tarea 01](task_01.md)
- [ ] [Tarea 02](task_02.md)
```

- Un enlace por cada `task_NN.md` creado, en orden, con checkbox **sin marcar** `- [ ]`; texto `Tarea NN`, destino `task_NN.md`.
- `template:` verbatim del `design.md`, igual que en §4.
- **MUST NOT** marcar ningún checkbox al crear el índice: los marca el implementador (`implementation.md` §6).
- ✅ CORRECTO: `- [ ] [Tarea 01](task_01.md)`.
- ❌ INCORRECTO: `- [x] [Tarea 01](task_01.md)` (marcado al crear), `- [ ] [Tarea 1](tarea_01.md)` (sin dos dígitos y fichero que no coincide).

2. Si existe `{iniciativa}/design/test-e2e-desc.md`, **cópialo literalmente** a `{iniciativa}/implementation/test-e2e-desc.md`: es **contrato fijo hacia abajo** (lo ejecuta `/sdd-debug-with-test-e2e-desc`) y **MUST NOT** modificarse, resumirse ni renumerarse.
   Si no existe, no pasa nada.

---

## 6. Token de salida

→ `../prompts/descomponedor.md` (formato `ESCRITO: implementation/` + `=== TAREAS ===`).

---

## 7. Checklist del descomponedor

Antes de devolver el token, **MUST** recorrer este checklist; si algo falla, corrige y repite (**LIMIT** → `../prompts/descomponedor.md`).

- [ ] `design.md` leído íntegro y tabla localizada (§1).
- [ ] Cada fichero de la tabla en **exactamente una** tarea, agrupando solo los acoplados (§2).
- [ ] Cada `task_NN.md` con `type: implementation-task`, sus skills y el texto del diseño **verbatim** (§4).
- [ ] Tareas Java de entidades/servicios/controladores con `k-secure-coding` y `k-code-quality` (§3).
- [ ] Tareas de tests unitarios si el diseño trae `test-unit-desc.md` (`tests-code.md`).
- [ ] Numeración por dependencias (capas como fallback, tests al final) **sin** detenerse por dependencias cruzadas (§2).
- [ ] `tasks.md` con `type: implementation-tasks` y checkbox **sin marcar** + enlace correcto por tarea, en orden (§5).
- [ ] `design/test-e2e-desc.md`, si existía, copiado literalmente (§5).
- [ ] Respuesta con el token de §6.
