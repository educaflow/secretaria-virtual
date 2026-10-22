## 2. Tareas de XML y `.puml` — mapeo origen → destino

Copia **literalmente** (con `cp`, creando la carpeta destino con `mkdir -p` si no existe):

| Origen en `design/` | Destino en el árbol |
|---|---|
| `design/TramiteInstance.xml` | `src/main/java/com/educaflow/tramites/<tramite>/TramiteInstance.xml` |
| `design/TipoExpedienteInstance.xml` | `<carpeta de versión>/TipoExpedienteInstance.xml` |
| `design/domains.xml` | `<carpeta de versión>/domains.xml` |
| `design/views.xml` | `<carpeta de versión>/views.xml` |
| `design/estados.puml` | `<carpeta de versión>/estados.puml` |
| `design/fases/<fase>/views.xml` | `<carpeta de versión>/<fase>/views.xml` |
| `design/documentospdf/<doc>.xml` | `<carpeta de versión>/documentospdf/<doc>.xml` |
| `design/documentospdf/_<fragmento>.xml` | `<carpeta de versión>/documentospdf/_<fragmento>.xml` |

- **CRITICAL — `design/fases/<fase>/views.xml` → `<carpeta de versión>/<fase>/views.xml` pierde el segmento `fases/`**: la carpeta de la fase va **directamente bajo la carpeta de versión**, **en minúsculas**; en otra ubicación el preprocesador no la encuentra.
- La carpeta de documentos **MUST** llamarse `documentospdf`: `documentos/` renderiza pero no se escanea para el enum `TipoDocumentoPdf`.
- Verifica cada copia con un `diff` contra el origen: **MUST** ser vacío.
- Los perfiles viajan en el `<acl>` de `TramiteInstance.xml` y de `TipoExpedienteInstance.xml`: **MUST NOT** escribirse perfiles en ningún otro fichero (ni data-init de demo ni `AceProfileGlobal.xml`/`AceProfileTipoUsuarioTramite.xml` de security).

### 2.1 CRITICAL — copiar ENCIMA del esqueleto es lo esperado, no es un CONFLICT

`CreateFilesTask` es idempotente y **nunca pisa lo ya escrito**, así que los ficheros que genera (lista en `createfilestask.md`) existen como **cáscaras vacías** cuando llega su tarea.

- Los XML del diseño se copian **encima** de esas cáscaras, sobrescribiéndolas: la fila de §6 dice `Crear` y el destino existe porque lo acaba de crear `CreateFilesTask`.
- **MUST NOT** reportarse `CONFLICT` por ello ni «fusionarse» el XML del diseño con la cáscara.
- `CONFLICT` **sí** procede cuando el destino existía **antes de esta iniciativa** con contenido propio y la fila dice `Crear` (el diseño debería decir `Modificar`; lo decide el usuario).
- Fila `Acción: Modificar` cuyo destino **no exista** → `BLOCKED: {tarea} — la base que el diseño asume no existe: {ruta destino}`.
- **Iniciativa de MODIFICACIÓN** (fila «Modificación de» de la sección «Identidad del trámite y del tipo» del diseño): sobrescribir con una fila `Modificar` un fichero real con contenido propio **es lo esperado, no un `CONFLICT`**; **MUST NOT** tocarse ningún fichero de la carpeta de versión sin fila en la tabla del diseño.

- ✅ CORRECTO: `cp design/fases/<fase>/views.xml <carpeta de versión>/<fase>/views.xml`, sobrescribiendo la cáscara con `<button name="">` sin rellenar.
- ❌ INCORRECTO: devolver `CONFLICT: … ya existe <carpeta de versión>/domains.xml` cuando ese fichero es el esqueleto que la tarea 3 acaba de generar.
- ❌ INCORRECTO: conservar del esqueleto un `<include-panels>` vacío o un `<button name="">` «por si acaso» (→ `tests-existentes.md` regla **Y1**).
