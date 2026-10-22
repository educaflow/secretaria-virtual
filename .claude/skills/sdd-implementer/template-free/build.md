# Contrato de build — verificar y corregir la compilación (feature libre)

Lo leen el **verificador-build** (README §2.3) y el **corrector-build** (README §2.4).
El bucle (LIMIT 20) y los tokens de respuesta → `SKILL.md` §10.

---

## 1. Comando de compilación

```bash
./gradlew clean build --info
```

- El verificador-build lo ejecuta **él mismo** con `Bash`.
- **MUST NOT** usar `gradlew run` ni `--debug-jvm`.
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

Formato JSONL y campos → `SKILL.md` §10; aquí:

- `tipo` — `COMPILE` | `WARNING` | `TEST` (test unitario) | `ARCH` (ArchUnit, vistas, orden de métodos, tipos de expediente) | `QUALITY` (CPD o CRAP) | `CONFORMANCE` (`build-conformidad.md`).
- `ubicacion` — línea / método / nombre del test / regla (`C-12`, `VAR-forms.3`); `null` si no aplica.

- ✅ CORRECTO: `{"id":"E-001","tipo":"ARCH","fichero":"src/main/java/com/educaflow/base/web/AvisoGlobalBanner.java","ubicacion":"C-3","tarea":"task_04.md","mensaje":"Classes in base should not depend on com.educaflow.system..","correccion":"Invertir la dependencia: base expone una interfaz y gestioncentro la implementa (ver design.md §2)."}`
- ✅ CORRECTO: `{"id":"E-002","tipo":"TEST","fichero":"src/test/java/com/educaflow/system/gestioncentro/service/AvisoGlobalServiceImplTest.java","ubicacion":"insert_textoVacio_lanzaExcepcion","tarea":"task_04.md","mensaje":"expected ValidationException but none was thrown","correccion":"Implementar REQ-003 en AvisoGlobalServiceImpl.validateInsert."}`
- ✅ CORRECTO: `{"id":"E-003","tipo":"QUALITY","fichero":"src/main/java/com/educaflow/base/web/AvisoGlobalBanner.java","ubicacion":"render","tarea":"task_04.md","mensaje":"CRAP 42 > crapUmbral 30 (CC 6, cobertura 0.10)","correccion":"Añadir los tests de ramas descritos en test-unit-desc.md o trocear render()."}`
- ❌ INCORRECTO: prosa; `OK` con un test rojo; omitir un fallo de `cpdCheck` porque «no es código mío».

---

## 4. Qué puede y qué NO puede tocar el corrector-build

→ `build-corrector.md` (cárgalo cuando seas el corrector-build).

---

## 5. Chequeo de conformidad de superficie (verificador-build)

→ `build-conformidad.md` (cárgalo cuando seas el verificador-build y el build termine en `BUILD SUCCESSFUL`, antes de responder `OK-COMPILA`).
