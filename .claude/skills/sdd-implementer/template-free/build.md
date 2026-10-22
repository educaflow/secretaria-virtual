# Contrato de build — verificar y corregir la compilación (feature libre)

Lo leen el **verificador-build** (README §2.3) y el **corrector-build** (README §2.4).
El bucle (LIMIT 20) → `SKILL.md` §10; tokens de respuesta → `../prompts/verificador-build.md`, `../prompts/corrector-build.md`.

---

## 1. Comando de compilación

```bash
./gradlew clean build --info
```

- El verificador-build lo ejecuta **él mismo** con `Bash`.
- `gradlew run` / `--debug-jvm` → `CLAUDE.md` §«Script del proyecto».
- No ejecuta los E2E; todo lo demás que corre (tests, CPD, CRAP) cuenta como fallo según §2.

---

## 2. Criterio de éxito

- **Éxito** = `BUILD SUCCESSFUL` **y** sin `warning: [` de Error Prone en `src/` (§2.1) **y** `build-conformidad.md` limpio → **exactamente** `OK-COMPILA`.
- **Fallo** = error de compilación, warning de Error Prone en `src/`, cualquier test que falle (unitario o de los `tipo: ARCH` de §3), `cpdCheck` con duplicados, `crapCheck` por encima del umbral, o superficie no declarada (`build-conformidad.md`) → JSONL de §3.
- **Bloqueo** = el build no se puede ni ejecutar por el entorno → `BLOCKED: {motivo}`.

### 2.1 Warnings de Error Prone

Salen como `warning: [NombreDelCheck] …` con fichero y línea.
**MUST** guardar la salida completa y buscar los que estén bajo `src/`; cada uno es una línea JSONL `tipo: WARNING`, y **MUST NOT** responderse `OK-COMPILA` mientras quede alguno.

---

## 3. Formato de reporte de errores (verificador-build)

Formato JSONL y campos → `../prompts/verificador-build.md`; aquí:

- `tipo` — `COMPILE` | `WARNING` | `TEST` (test unitario) | `ARCH` (ArchUnit, vistas, orden de métodos, tipos de expediente) | `QUALITY` (CPD o CRAP) | `CONFORMANCE` (`build-conformidad.md`).
- `QUALITY` lleva lo que el corrector necesita para cambiar el código, una línea por duplicado o por método:
  - CPD: `fichero`/`ubicacion` = un fragmento (ruta, líneas); `mensaje` = la otra ruta y líneas, de la salida del build o de `build/reports/cpd/cpd.md`.
  - CRAP: `fichero`/`ubicacion` = el método (ruta, línea, nombre); `mensaje` = CRAP, CC y cobertura, de la salida o de `build/reports/crap/crap.csv`.
- `ubicacion` — línea / método / nombre del test / regla (`C-12`, `VAR-forms.3`); `null` si no aplica.

- ✅ CORRECTO: `{"id":"E-001","tipo":"ARCH","fichero":"src/main/java/com/educaflow/base/web/AvisoGlobalBanner.java","ubicacion":"C-3","tarea":"task_04.md","mensaje":"Classes in base should not depend on com.educaflow.system..","correccion":"Invertir la dependencia: base expone una interfaz y gestioncentro la implementa (ver design.md §2)."}`
- ❌ INCORRECTO: prosa; `OK` con un test rojo; omitir un fallo de `cpdCheck` porque «no es código mío».

---

## 4. Qué puede y qué NO puede tocar el corrector-build

→ `build-corrector.md` (cárgalo cuando seas el corrector-build).

---

## 5. Chequeo de conformidad de superficie (verificador-build)

→ `build-conformidad.md` (cárgalo cuando seas el verificador-build y el build termine en `BUILD SUCCESSFUL`, antes de responder `OK-COMPILA`).
