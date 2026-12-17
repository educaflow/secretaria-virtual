# Contrato de build — verificar y corregir la compilación

Lo leen el **verificador-build** (`README.md` §3.3) y el **corrector-build** (`README.md` §3.4): cómo compilar, qué cuenta como éxito, cómo reportar y qué puede tocar el corrector.
El bucle lo orquesta el motor (`SKILL.md` §10).
Los placeholders son los de `README.md` §0.1.

---

## 1. Comando de compilación

El verificador-build **MUST** compilar con:

```bash
./gradlew clean build
```

Compila, genera (`States`, entidades y `Repository`, vistas preprocesadas, `documentospdf`, `i18n_*.csv`, data-init), ejecuta **todos** los tests (incluidos `com/educaflow/tiposexpedientes` y `com/educaflow/views`) y regenera `estados.png`: el fallo de **cualquiera** de esos pasos es un fallo del build.

- `gradlew run` / `--debug-jvm` → `CLAUDE.md` §«Script del proyecto».
- **MUST NOT** lanzarse `just stop build start` ni `just start` en este rol: arrancan el servidor; solo `just build`.
- Quién lo ejecuta → `SKILL.md` §2.2.

### 1.1 CRITICAL — nota de entorno: el *sandbox* y Gradle

El sandbox de `Bash` impide escribir en `.gradle/` y en `build/`; síntomas literales:

```
Cannot create directory '…/.gradle/…'
Failed to create parent directory '…/build/…'
```

- **MUST**: ante cualquiera de esos errores, reintentar el **mismo** comando con `dangerouslyDisableSandbox: true` antes de reportar nada.
- **MUST NOT** reportarse un fallo de creación de directorio como error del build.
- **MUST NOT** cambiarse el comando, añadirse flags ni tocarse ningún fichero para sortear el sandbox.
- Solo si el reintento sin sandbox falla por la misma causa → bloqueo de entorno (`BLOCKED:`), no JSONL.
- ✅ CORRECTO: `Failed to create parent directory` → relanzar con `dangerouslyDisableSandbox: true` → `BUILD SUCCESSFUL` → `OK-COMPILA`.
- ❌ INCORRECTO: emitir `{"id":"E-001","tipo":"COMPILE",…,"mensaje":"Cannot create directory '.gradle/8.5'",…}` sin haber reintentado sin sandbox.

---

## 2. Criterio de éxito

- **Éxito** = `BUILD SUCCESSFUL` **Y** sin warning de Error Prone en `src/` (§2.1) **Y** `build-conformidad.md` sin hallazgos → responde exactamente `OK-COMPILA`.
- **Fallo** = error de compilación, warning de Error Prone en `src/`, test que falla, `cpdCheck` con duplicados, `crapCheck` por encima del umbral o hallazgo de `build-conformidad.md` → JSONL de §3.
- **Bloqueo** = el build no se puede ni ejecutar por el entorno (falta una herramienta, no hay red, la BD no responde) → `BLOCKED:` según `../prompts/verificador-build.md`; **MUST NOT** inventarse un JSONL.

**CRITICAL** — **MUST NOT** darse el build por bueno si falla algún test de `tiposexpedientes` → `tests-existentes.md` §2.

### 2.1 Warnings de Error Prone

Sus avisos no rompen el build: salen como `warning: [NombreDelCheck] …` precedidos de ruta y línea.
Solo analiza Java: en el `.kt` no se buscan.

- **MUST** guardar la salida completa del build y buscar `warning: [` en ficheros bajo `src/` (lo generado bajo `build/`, `States.java` incluido, está excluido).
- **MUST NOT** deducir «sin warnings» de un build incremental.
- Cada warning es una línea JSONL con `tipo: WARNING`; **MUST NOT** responder `OK-COMPILA` mientras quede alguno.
- ✅ CORRECTO: `BUILD SUCCESSFUL` con un `warning: [MissingOverride]` en un `PhaseEventManagerImpl.java` → una línea `tipo: WARNING`, no `OK-COMPILA`.
- ❌ INCORRECTO: `OK-COMPILA` sin haber buscado `warning: [` en la salida.

---

## 3. Formato de reporte de errores (verificador-build)

Formato y campos del JSONL (`id`, `tipo`, `fichero`, `ubicacion`, `tarea`, `mensaje`, `correccion`; una línea por error, sin texto fuera) → `../prompts/verificador-build.md`.
Valores de `tipo` en este artefacto:

- `COMPILE` — error del compilador o de una tarea de generación del build.
- `WARNING` — aviso de Error Prone (§2.1).
- `TEST` — test que falla.
- `QUALITY` — `cpdCheck` con duplicados o `crapCheck` por encima de `crapUmbral` (los dos cuelgan de `check`). Una línea por duplicado o por método, con lo que el corrector necesita para cambiar el código:
  - CPD: `fichero` y `ubicacion` = un fragmento (`ruta`, `líneas a-b`); `mensaje` = la otra ruta y líneas del duplicado, sacadas de la salida del build o de `build/reports/cpd/cpd.md`.
  - CRAP: `fichero` y `ubicacion` = el método (`ruta`, `línea`, nombre); `mensaje` = su CRAP, su CC y su cobertura, de la salida del build o de `build/reports/crap/crap.csv`.
  - CPD no cuenta lo repetido entre versiones (`vN`) del mismo trámite.
- `CONFORMANCE` — superficie o inventario no declarados (`build-conformidad.md`).

`tarea` es la `task_NN.md` de `implementation/` de la que probablemente proviene.

> **Ejemplo** (ilustrativo, NO normativo), con nombres inventados:
>
> ```jsonl
> {"id":"E-001","tipo":"TEST","fichero":"src/main/java/com/educaflow/tramites/solicitud_de_ejemplo/v1/revision/PhaseEventManagerImpl.java","ubicacion":"PhaseEventManagerTest [E3]","tarea":"task_07.md","mensaje":"[E3] Falta el método onEnterPendiente anotado con @OnEnterState","correccion":"Añadir onEnterPendiente(SolicitudDeEjemploV1, EventContext) anotado @OnEnterState, con cuerpo vacío, según la lista de onEnter de design.md seccion 9."}
> ```

- ❌ INCORRECTO: `BUILD FAILED, hay 3 errores` (prosa, no JSONL).

---

## 4. Qué puede y qué NO puede tocar el corrector-build

→ `build-corrector.md` (cárgalo cuando seas el corrector-build).

---

## 5. Chequeo de conformidad (verificador-build)

→ `build-conformidad.md` (cárgalo cuando seas el verificador-build y el build termine en `BUILD SUCCESSFUL`, antes de responder `OK-COMPILA`).

---

## 6. Catálogo de errores típicos de este artefacto

→ `catalogo-errores.md` (cárgalo cuando, como corrector-build, diagnostiques un error del JSONL).
