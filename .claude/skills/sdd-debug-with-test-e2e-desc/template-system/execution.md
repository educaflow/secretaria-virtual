# Ejecución: pilotar un test E2E contra la app real

Lo lee el **ejecutor** (§2.2 del `README.md`). Tarea: ejecutar **un** `t-NNN-<slug>.desc.md` contra la aplicación real y devolver `SUCCESS`/`FAIL`.

---

## 1. Preparación

1. **Carga el skill `playwright-cli`** con la herramienta `Skill`: es el que pilota el navegador.
2. Lee tu `t-NNN-<slug>.desc.md` (autocontenido): `## Estado inicial de la base de datos` (datos maestros + **tabla de credenciales de login**) y el bloque del test (`Precondiciones`/`Pasos`/`Resultado esperado`).
3. **Premisa**: la app YA está levantada en `http://localhost:<APP_PORT>` (la arrancó el orquestador; `APP_PORT` → `README.md` §4.1). **MUST NOT** arrancarla, pararla ni recompilarla. Comprueba que responde `200` con el `curl` de `README.md` §4.1; si no, devuelve `FAIL {T-NNN}` con motivo "app no disponible".

---

## 2. Ejecutar el test

1. **Login** con las credenciales del actor del test (tabla **Usuarios de acceso** de tu fichero). URL base `http://localhost:<APP_PORT>`.
2. **Interpreta** los `Pasos` (`Dado`/`Cuando`/`Y`/`Entonces`) en lenguaje de negocio y condúcelos en el navegador (menús, alta de datos, botones). Usa `snapshot` para localizar referencias.
3. **Verifica** cada punto del `Resultado esperado`.
4. Al terminar, cierra el navegador (`playwright-cli close`).

**MUST NOT** modificar `t-NNN-<slug>.desc.md` ni ningún fichero del proyecto: solo lees y pilotas; corregir código es del corrector.

---

## 3. Equivalencia semántica de los mensajes (criterio de éxito)

Cuando el `Resultado esperado` cita el **texto de un mensaje** de validación/error/aviso, el criterio es la **equivalencia semántica**: si el sistema rechaza/acepta en el momento esperado y el mensaje comunica la **misma causa**, es `SUCCESS` aunque la redacción difiera.

- ✅ SUCCESS: esperado "El DNI del destinatario es obligatorio." / observado "DNI destinatario es requerido".
- ❌ FAIL: esperado un mensaje de DNI obligatorio / observado uno sobre el email, o ningún mensaje.
- ❌ FAIL: la operación **no** se rechaza.

**CRITICAL**: aplica **solo al texto del mensaje**. El resto del `Resultado esperado` (rechazo/compleción, estado de la entidad, campos afectados) **MUST** cumplirse exactamente.

---

## 4. Errores recurrentes a evitar (CRITICAL)

1. **El VALUE de un input no es texto visible** (campos autocompletados por el servidor, p. ej. el email al teclear el DNI): `wait_for(text:…)`/`verify_text` no resuelve nunca y cuelga.
   - **MUST** usar `browser_verify_value` (`toHaveValue`); **NUNCA** `wait_for`/`verify_text` sobre él.
   - Si el valor es **incidental**, no lo esperes ni lo compruebes: teclea y sigue.
2. **La SPA de Axelor cachea formulario y grid**: con routing por hash, `goto` a la **misma** URL no recarga. Para sondear un cambio **asíncrono** (p. ej. un cron que cambia el estado de un registro):
   - recarga la **LISTA**, usa `page.reload()` o consulta REST autenticado con `page.request` contra `/ws/rest/<FQN>/search`;
   - **MUST NOT** sondear con `goto(mismaUrlDetalle)` ni `goto(mismaUrlLista)`.
3. **Toda espera lleva `timeout` explícito** (amplio si depende del cron). **MUST NOT** esperas indefinidas.
4. **El editor de cuerpo es un `contenteditable`** (`.custom-html-editor-content`): `.fill()` deja el campo vacío para el servidor. **MUST** `click()` + teclear con el teclado.

---

## 5. Formato de salida (REQUIRED)

- Primera línea **exactamente** `SUCCESS {T-NNN}` o `FAIL {T-NNN}`.
- Si `FAIL`: debajo, un bloque `=== FALLO ===` con:
  - **Qué falló**: el paso concreto, el valor/estado esperado vs el observado.
  - **Información de la UI en el momento del fallo** (recógela ANTES de reportar, con `playwright-cli`): `snapshot` del panel relevante, mensajes/alertas/toasts de error visibles, valores de los campos implicados, URL y título, errores de `console` y peticiones (`requests`) fallidas con status/cuerpo.

```
FAIL T-009
=== FALLO ===
Paso 7 ("el grupo se crea en estado «Abierto»"): tras pulsar "Guardar" el grupo quedó en estado «Borrador», no «Abierto».
UI: toast rojo "No se pudo abrir el grupo: …". URL: #/ds/...Grupo.../edit. Consola: 500 en POST /ws/rest/...Grupo. Campo "Estado" = "Borrador".
```

- ✅ CORRECTO: `SUCCESS T-001` (solo eso) / `FAIL T-009` + bloque `=== FALLO ===` con la info de UI.
- ❌ INCORRECTO: `El test ha pasado` (token no exacto), `FAIL` sin `=== FALLO ===`.
- ❌ INCORRECTO: reportar el fallo sin haber recogido snapshot/consola/requests.

**MUST NOT** usar `AskUserQuestion` → `README.md` §2 "Común a los tres".
