# Contrato de build — verificar y corregir la compilación (feature libre)

Lo leen el **verificador-build** (README §2.3) y el **corrector-build** (README §2.4): cómo compilar, qué cuenta como éxito y cómo reportar/corregir.
El bucle (LIMIT 20) y los tokens de respuesta → `SKILL.md` §10.

---

## 1. Comando de compilación

```bash
./gradlew clean build --info
```

- El verificador-build lo ejecuta **él mismo** con `Bash`.
- **MUST NOT** usar `gradlew run` ni `--debug-jvm`.
- No ejecuta los E2E; todo lo demás que corre (tests unitarios, ArchUnit, vistas, orden de métodos, tipos de expediente, CPD, CRAP) cuenta como fallo según §2.

---

## 2. Criterio de éxito

- **Éxito** = `BUILD SUCCESSFUL` **y** sin `warning: [` de Error Prone en `src/` (§2.1) **y** §5 limpio → **exactamente** `OK-COMPILA`.
- **Fallo** = error de compilación, warning de Error Prone en `src/`, cualquier test que falle (unitario, ArchUnit, vistas, orden de métodos, tipos de expediente), `cpdCheck` con duplicados, `crapCheck` por encima del umbral, o superficie no declarada (§5) → JSONL de §3.
- **Bloqueo** = el build no se puede ni ejecutar por el entorno → `BLOCKED: {motivo}`.

### 2.1 Warnings de Error Prone

Salen como `warning: [NombreDelCheck] …` con fichero y línea.
**MUST** guardar la salida completa y buscar los que estén bajo `src/`; cada uno es una línea JSONL `tipo: WARNING`.
**MUST NOT** responder `OK-COMPILA` mientras quede alguno.

---

## 3. Formato de reporte de errores (verificador-build)

Formato JSONL y campos (`id`, `tipo`, `fichero`, `ubicacion`, `tarea`, `mensaje`, `correccion`) → `SKILL.md` §10.
Específico de esta plantilla:

- `tipo` — `COMPILE` | `WARNING` | `TEST` (test unitario) | `ARCH` (ArchUnit, vistas, orden de métodos, tipos de expediente) | `QUALITY` (CPD o CRAP) | `CONFORMANCE` (§5).
- `ubicacion` — línea / método / nombre del test / regla (`C-12`, `VAR-forms.3`); `null` si no aplica.

- ✅ CORRECTO: `{"id":"E-001","tipo":"ARCH","fichero":"src/main/java/com/educaflow/base/web/AvisoGlobalBanner.java","ubicacion":"C-3","tarea":"task_04.md","mensaje":"Classes in base should not depend on com.educaflow.system..","correccion":"Invertir la dependencia: base expone una interfaz y gestioncentro la implementa (ver design.md §2)."}`
- ✅ CORRECTO: `{"id":"E-002","tipo":"TEST","fichero":"src/test/java/com/educaflow/system/gestioncentro/service/AvisoGlobalServiceImplTest.java","ubicacion":"insert_textoVacio_lanzaExcepcion","tarea":"task_04.md","mensaje":"expected ValidationException but none was thrown","correccion":"Implementar REQ-003 en AvisoGlobalServiceImpl.validateInsert."}`
- ✅ CORRECTO: `{"id":"E-003","tipo":"QUALITY","fichero":"src/main/java/com/educaflow/base/web/AvisoGlobalBanner.java","ubicacion":"render","tarea":"task_04.md","mensaje":"CRAP 42 > crapUmbral 30 (CC 6, cobertura 0.10)","correccion":"Añadir los tests de ramas descritos en test-unit-desc.md o trocear render()."}`
- ❌ INCORRECTO: prosa; `OK` con un test rojo; omitir un fallo de `cpdCheck` porque «no es código mío».

---

## 4. Qué puede y qué NO puede tocar el corrector-build

- **MUST** corregir solo código Java/Kotlin (producción o tests) y los recursos/configuración que una tarea creó (una propiedad mal escrita, un fichero estático).
  El Java lo delega en `developer-code-implementer` cargando antes los skills de la `tarea` de origen.
- **CRITICAL — los XML del diseño ya colocados son contrato fijo**: **MUST NOT** editarlos para que cuadre el Java.
  Si un error solo se resuelve cambiando el diseño → `DESIGN-ERRATA: corrector-build` + líneas `ERRATA:` (errata pequeña) o `DESIGN-ERROR: {motivo detallado}`.
- **`tipo: TEST`** (unitario): decide si el fallo es de la **producción** (corrige la producción: es la fase green que quedó a medias) o de un **test mal generado** respecto a `design/test-unit-desc.md` (corrige el test para que refleje la descripción).
  **MUST NOT** debilitar un test para que pase si el fallo real está en la producción.
  **MUST NOT** cambiar un mensaje esperado si coincide con la spec.
- **`tipo: ARCH`**: se corrige **respetando la regla**, nunca editando el test de arquitectura/vistas ni añadiendo excepciones a `architecture-rules.md`/`view-rules.md`.
  Si la única forma es cambiar la ubicación que el diseño fijó → `DESIGN-ERROR`.
- **`tipo: QUALITY`**: CPD → extraer el código común donde corresponda (`tramites/shared` si lo comparten trámites, `base` si es transversal, nunca el motor); `// CPD-OFF` solo para duplicación **deliberada** y justificada.
  CRAP → añadir los tests que `test-unit-desc.md` ya describe o trocear el método; **MUST NOT** subir `crapUmbral`.
- **`tipo: WARNING`**: corregir como indica el check; `@SuppressWarnings` solo ante falso positivo con comentario.
  **MUST NOT** desactivar checks en `build.gradle`.
- **CRITICAL — no legitimar superficie no diseñada**: ante «method does not override…» o firma que no cuadra, comprueba el origen en la `task` y en `design.md`; si figura → alinéalo con el diseño; si **no** figura → **elimínalo** (y sus llamadores) en vez de ampliar la interfaz.
  **Guarda anti-borrado**: con `git diff`/`git log`, si el miembro **preexistía** a la iniciativa **MUST NOT** eliminarlo: **detente y repórtalo**.
- `AskUserQuestion` prohibido y tokens de respuesta (`CORREGIDO`, `BLOCKED`, `DESIGN-ERRATA`, `DESIGN-ERROR`) → `SKILL.md` §6 y §10.

---

## 5. Chequeo de conformidad de superficie (verificador-build)

Solo cuando el build termina en `BUILD SUCCESSFUL`, **antes** de `OK-COMPILA`:

1. **Superficie declarada**: unión de las tablas de ficheros de todas las `task_NN.md` + los miembros públicos de sus bloques de firmas.
2. **Superficie real** de la iniciativa (`git status` / `git diff --name-only`): fichero **nuevo** bajo `src/main/...` o `src/test/...` → toda su superficie pública; fichero **preexistente modificado** → solo lo **añadido o con firma cambiada** según su `git diff`.
  **MUST NOT** reportar miembros preexistentes.
3. Reportar como `CONFORMANCE` cualquier clase/fichero nuevo no listado o método público no descrito/renombrado.
  Los XML y el código generado (`build/`) no cuentan.
4. **Especial de feature libre**: un fichero tocado bajo `src/main/...` en una carpeta que **no** está en `**Ubicación del código:**` del `design.md` es `CONFORMANCE` aunque su contenido sea correcto.
  Los ficheros bajo `src/test/...` **no** entran en esta comprobación (ese campo solo lista producción).
