# Contrato de build — verificar y corregir la compilación

Lo leen el **verificador-build** (README §2.3) y el **corrector-build** (README §2.4): cómo compilar, qué cuenta como éxito y cómo reportar/corregir los errores.
El bucle lo orquesta el motor (`SKILL.md` §10).

---

## 1. Comando de compilación

El verificador-build **MUST** compilar con:

```bash
./gradlew clean build --info
```

- Cuentan como fallo los tests unitarios (JUnit + Mockito) de `src/test/...`; los E2E no corren aquí (los corre `/sdd-debug-with-test-e2e-desc`).
- **MUST NOT** usar `gradlew run` ni `--debug-jvm`: no se arranca la app.
- El verificador-build **ejecuta él mismo** el comando con `Bash` (prohibición al motor → `SKILL.md` §2.2).

---

## 2. Criterio de éxito

- **Éxito** = `BUILD SUCCESSFUL` (compila y todos los tests unitarios pasan) **+** sin ningún warning de Error Prone en `src/` (§2.1) **+** §5 sin superficie no declarada → responde **exactamente** `OK-COMPILA`.
- **Fallo** = error de compilación, warning de Error Prone en `src/`, test unitario que falla o hallazgo de §5 → responde con el JSONL de §3.
- **Bloqueo** = el build no se puede ni ejecutar por el entorno (falta una herramienta, no hay red, la BD no responde) → primera línea `BLOCKED: {motivo}` (`SKILL.md` §10). **MUST NOT** inventarse un JSONL.

### 2.1 Warnings de Error Prone

Error Prone corre dentro de `javac` (`agent_docs/deploy.md`, «Análisis estático»); sus avisos **no** rompen el build: salen como `warning: [NombreDelCheck] …` precedidos de ruta y línea.

- **MUST** guardar la salida completa del build y buscar las líneas `warning: [` cuyo fichero esté bajo `src/` (`build/` está excluido).
- **MUST NOT** deducir «sin warnings» de un build incremental: solo vale la salida de `clean build`.
- Cada warning es una línea JSONL de §3 con `tipo: WARNING`. **MUST NOT** responder `OK-COMPILA` mientras quede alguno.
- ✅ CORRECTO: `BUILD SUCCESSFUL` con dos `warning: [BooleanLiteral]` en `src/test/java` → dos líneas `tipo: WARNING`, no `OK-COMPILA`.
- ❌ INCORRECTO: `OK-COMPILA` porque pone `BUILD SUCCESSFUL`, sin haber buscado `warning: [` en la salida.

---

## 3. Formato de reporte de errores (verificador-build)

Formato de las líneas JSONL (campos, orden, un error por línea, sin texto fuera) → `SKILL.md` §10.
Valores de `tipo` en esta plantilla: `COMPILE` (error del compilador) | `WARNING` (Error Prone, §2.1) | `TEST` (test que falla) | `CONFORMANCE` (superficie no declarada, §5).
`tarea` = la `task_NN.md` de `implementation/` de la que probablemente proviene (así el corrector sabe qué skills aplican), o `null`.

- ✅ CORRECTO: `{"id":"E-001","tipo":"COMPILE","fichero":"src/main/java/com/educaflow/system/bar/service/BarServiceImpl.java","ubicacion":"línea 42","tarea":"task_03.md","mensaje":"cannot find symbol: method getNombre()","correccion":"Usar getName() según Bar.xml."}`
- ✅ CORRECTO (test que falla): `{"id":"E-002","tipo":"TEST","fichero":"src/test/java/com/educaflow/system/bar/service/BarServiceImplTest.java","ubicacion":"validateInsert_nombreVacio","tarea":"task_08.md","mensaje":"expected exception ValidationException but none was thrown","correccion":"Implementar la validación VAL-Bar-001 en BarServiceImpl.validateInsert."}`
- ❌ INCORRECTO: `BUILD FAILED, hay 3 errores` (prosa, no JSONL), o `OK` cuando un test falla.

---

## 4. Qué puede y qué NO puede tocar el corrector-build

El corrector-build resuelve cada línea JSONL:

- **MUST** corregir **solo código Java** (producción o tests). Si el contrato de dominio lo aconseja, delega en `developer-code-implementer` cargando antes los skills de la tarea de origen (`tarea`).
- **CRITICAL — los XML del diseño ya colocados son contrato fijo** (dominios, vistas, `menus.xml`; `implementation.md` §1/§4): **MUST NOT** editarlos para que cuadre el Java; se corrige el Java.
  Si un error **solo** se resuelve cambiando el diseño (XML mal o inconsistente, referencia que el diseño no define, reglas contradictorias), **MUST NOT** editarlo ni adivinar:
  - errata pequeña (`SKILL.md` §2.4) → primera línea `DESIGN-ERRATA: corrector-build` + sus líneas `ERRATA:`, y termina (el motor te relanza, `SKILL.md` §9.2);
  - si no → primera línea `DESIGN-ERROR: {motivo detallado}` (fichero del diseño, qué es inconsistente, por qué no se arregla con código), y termina.
- `tipo: WARNING` (Error Prone): corrige como indica el check (suele traer `Did you mean …`). `@SuppressWarnings("NombreDelCheck")` en el sitio concreto **solo** ante un falso positivo, con el motivo en un comentario al lado. **MUST NOT** desactivar el check en `build.gradle`.
- `tipo: TEST`: decide si el fallo es del **código de producción** (corrige la producción) o del **test mal generado** (corrige el test según `design/test-unit-desc.md`). **MUST NOT** debilitar un test si el fallo real está en la producción.
- **CRITICAL — no legitimar superficie no diseñada**: ante *"method does not override or implement a method from a supertype"* (o un `@Override`/firma que no cuadra), **MUST NOT** ampliar la interfaz/supertipo ni crear el método sin antes comprobar si figura en la `task` de origen o en `design.md`:
  - si figura → alinéalo con la firma del diseño;
  - si no figura (superficie inventada por una tarea previa) → elimínalo del impl y de cualquier llamador, nunca lo añadas a la interfaz (ampliar la API consolida el invento);
  - **CRITICAL — guarda anti-borrado**: antes de eliminar, **MUST** comprobar con `git diff`/`git log` del fichero si preexistía a la iniciativa; si preexistía → **MUST NOT** eliminarlo: **detente y repórtalo**. Solo es eliminable lo que añadió el diff de **esta** iniciativa;
  - si no puedes determinar el origen → **detente y repórtalo**, no adivines.
- Primera línea de respuesta: `CORREGIDO` si corregiste; `BLOCKED: {motivo}` ante un bloqueo **del entorno**; `DESIGN-ERRATA`/`DESIGN-ERROR` ante un error **del diseño** (tokens → `SKILL.md` §10; `AskUserQuestion` prohibido → `SKILL.md` §6).

Relanzamiento del verificador, LIMIT 20 y fallo persistente → `SKILL.md` §10.

---

## 5. Chequeo de conformidad de superficie (verificador-build)

Compilar no detecta superficie de más (clases, controladores o métodos públicos que ninguna tarea pidió) y el bucle de build tiende a legitimarla.
**Solo cuando `./gradlew clean build` termina en `BUILD SUCCESSFUL`**, el verificador-build **MUST** ejecutar este chequeo **antes** de responder `OK-COMPILA`:

1. **Superficie declarada**: unión de las tablas de ficheros de todas las `implementation/task_NN.md` (columna `Fichero`) más los métodos/clases públicos de sus bloques de firma.
2. **Superficie real** de esta iniciativa, por origen del fichero (`git status`/`git diff --name-only` respecto al punto de partida):
   - fichero Java **nuevo** bajo `src/main/...` o `src/test/...` → toda su superficie pública;
   - fichero Java **preexistente modificado** → solo las clases/métodos públicos añadidos o con firma cambiada según su `git diff`. **MUST NOT** reportar un método público preexistente (presente en la versión base).
3. Compara. **MUST** reportar como `CONFORMANCE` todo elemento real que no esté en la declarada:
   - clase/fichero nuevo no listado en ninguna tabla de tareas (p.ej. un `XxxController` no pedido);
   - método público no descrito por ninguna tarea, o renombrado / con firma distinta de la declarada.
   - ✅ CORRECTO: `MailSenderImpl.java` (fila `Modificar`) gana `sendWithAttachment(...)` no declarado por ninguna tarea → `CONFORMANCE`.
   - ❌ INCORRECTO: reportar `MailSenderImpl.send(...)` cuando ya existía antes de la iniciativa (está en la versión base, no en el diff).
4. Los XML de dominios/vistas/menús y el código generado (`build/`) **NO** cuentan: solo Java escrito a mano bajo `src/main/...` y `src/test/...`.

Cada hallazgo es una línea JSONL de §3 con `tipo: CONFORMANCE`, `tarea` = la más cercana (o `null`) y `correccion` apuntando a eliminar la superficie (§4) o, si de verdad falta en el diseño, a volver a `/sdd-designer`.

- ✅ CORRECTO: `{"id":"E-001","tipo":"CONFORMANCE","fichero":"src/main/java/com/educaflow/system/gruposnotas/controller/AlumnoGrupoController.java","ubicacion":"guardarAlumnoGrupo","tarea":null,"mensaje":"Controlador y método no declarados en ninguna task_NN.md (el alta de AlumnoGrupo va por save-modal → insert).","correccion":"Eliminar AlumnoGrupoController.guardarAlumnoGrupo y la firma asociada del servicio; el alta es insert genérico (build.md §4)."}`
- ❌ INCORRECTO: `OK-COMPILA` con una clase/método de más que ninguna tarea pidió.
