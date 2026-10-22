# Contrato de build — verificar y corregir la compilación

Lo leen el **verificador-build** (README §2.3) y el **corrector-build** (README §2.4); el bucle lo orquesta el motor (`SKILL.md` §10).

---

## 1. Comando de compilación

El verificador-build **MUST** compilar con:

```bash
./gradlew clean build --info
```

- Cuentan como fallo los tests unitarios de `src/test/...`; los E2E no corren aquí.
- `gradlew run` / `--debug-jvm` → `CLAUDE.md` §«Script del proyecto».
- Quién ejecuta el comando → `SKILL.md` §2.2.

---

## 2. Criterio de éxito

- **Éxito** = `BUILD SUCCESSFUL` (compila y todos los tests unitarios pasan) **+** sin ningún warning de Error Prone en `src/` (§2.1) **+** `build-conformidad.md` sin superficie no declarada → responde **exactamente** `OK-COMPILA`.
- **Fallo** = error de compilación, warning de Error Prone en `src/`, test unitario que falla, `cpdCheck` con duplicados, `crapCheck` por encima del umbral o hallazgo de `build-conformidad.md` → responde con el JSONL de §3.
- **Bloqueo** = el build no se puede ni ejecutar por el entorno (falta una herramienta, no hay red, la BD no responde) → primera línea `BLOCKED: {motivo}` (→ `../prompts/verificador-build.md`); **MUST NOT** inventarse un JSONL.

### 2.1 Warnings de Error Prone

Los avisos de Error Prone **no** rompen el build: salen como `warning: [NombreDelCheck] …` precedidos de ruta y línea.

- **MUST** guardar la salida completa y buscar las líneas `warning: [` de ficheros bajo `src/` (`build/` excluido).
- **MUST NOT** deducir «sin warnings» de un build incremental: solo vale la salida de `clean build`.
- Cada warning es una línea JSONL de §3 con `tipo: WARNING`. **MUST NOT** responder `OK-COMPILA` mientras quede alguno.
- ✅ CORRECTO: `BUILD SUCCESSFUL` con dos `warning: [BooleanLiteral]` en `src/test/java` → dos líneas `tipo: WARNING`, no `OK-COMPILA`.
- ❌ INCORRECTO: `OK-COMPILA` porque pone `BUILD SUCCESSFUL`, sin haber buscado `warning: [` en la salida.

---

## 3. Formato de reporte de errores (verificador-build)

Formato de las líneas JSONL → `../prompts/verificador-build.md`.
Valores de `tipo` en esta plantilla: `COMPILE` (error del compilador) | `WARNING` (Error Prone, §2.1) | `TEST` (test que falla) | `QUALITY` (CPD o CRAP, abajo) | `CONFORMANCE` (superficie no declarada, `build-conformidad.md`).

- `QUALITY` — `cpdCheck` con duplicados o `crapCheck` por encima de `crapUmbral` (los dos cuelgan de `check`). Una línea por duplicado o por método, con lo que el corrector necesita para cambiar el código:
  - CPD: `fichero` y `ubicacion` = un fragmento (`ruta`, `líneas a-b`); `mensaje` = la otra ruta y líneas del duplicado, sacadas de la salida del build o de `build/reports/cpd/cpd.md`.
  - CRAP: `fichero` y `ubicacion` = el método (`ruta`, `línea`, nombre); `mensaje` = su CRAP, su CC y su cobertura, de la salida del build o de `build/reports/crap/crap.csv`.
`tarea` = la `task_NN.md` de `implementation/` de la que probablemente proviene, o `null`.

- ✅ CORRECTO: `{"id":"E-001","tipo":"COMPILE","fichero":"src/main/java/com/educaflow/system/bar/service/BarServiceImpl.java","ubicacion":"línea 42","tarea":"task_03.md","mensaje":"cannot find symbol: method getNombre()","correccion":"Usar getName() según Bar.xml."}`
- ✅ CORRECTO (test que falla): `{"id":"E-002","tipo":"TEST","fichero":"src/test/java/com/educaflow/system/bar/service/BarServiceImplTest.java","ubicacion":"validateInsert_nombreVacio","tarea":"task_08.md","mensaje":"expected exception ValidationException but none was thrown","correccion":"Implementar la validación VAL-Bar-001 en BarServiceImpl.validateInsert."}`
- ❌ INCORRECTO: `BUILD FAILED, hay 3 errores` (prosa, no JSONL), o `OK` cuando un test falla.
- ❌ INCORRECTO: `tipo: QUALITY` con `mensaje: "cpdCheck falla"` (sin las dos ubicaciones el corrector no sabe qué extraer).

---

## 4. Qué puede y qué NO puede tocar el corrector-build

→ `build-corrector.md` (cárgalo cuando seas el corrector-build).

---

## 5. Chequeo de conformidad de superficie (verificador-build)

→ `build-conformidad.md` (cárgalo cuando seas el verificador-build y el build termine en `BUILD SUCCESSFUL`, antes de responder `OK-COMPILA`).
