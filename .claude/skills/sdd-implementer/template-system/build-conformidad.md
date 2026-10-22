## 5. Chequeo de conformidad de superficie (verificador-build)

Compilar no detecta superficie de más (clases, controladores o métodos públicos que ninguna tarea pidió).
**Solo con `BUILD SUCCESSFUL`**, el verificador-build **MUST** ejecutar este chequeo **antes** de responder `OK-COMPILA`:

1. **Superficie declarada**: unión de las tablas de ficheros (columna `Fichero`) de todas las `implementation/task_NN.md` más los métodos/clases públicos de sus bloques de firma.
2. **Superficie real**, por origen del fichero (`git status`/`git diff --name-only` respecto al punto de partida):
   - Java **nuevo** → toda su superficie pública;
   - Java **preexistente modificado** → solo las clases/métodos públicos añadidos o con firma cambiada en su `git diff`; **MUST NOT** reportar un método público presente en la versión base.
3. **MUST** reportar como `CONFORMANCE` todo elemento real que no esté en la declarada:
   - clase/fichero nuevo no listado en ninguna tabla de tareas (p.ej. un `XxxController` no pedido);
   - método público no descrito por ninguna tarea, renombrado o con firma distinta de la declarada.
   - ✅ CORRECTO: `MailSenderImpl.java` (fila `Modificar`) gana `sendWithAttachment(...)` no declarado → `CONFORMANCE`.
   - ❌ INCORRECTO: reportar `MailSenderImpl.send(...)`, que ya estaba en la versión base.
4. Solo cuenta el Java escrito a mano bajo `src/main/...` y `src/test/...`: los XML de dominios/vistas/menús y lo generado (`build/`) **NO**.

Cada hallazgo es una línea JSONL de `build.md` §3 con `tipo: CONFORMANCE`, `tarea` = la más cercana (o `null`) y `correccion` apuntando a eliminar la superficie (`build-corrector.md`) o, si de verdad falta en el diseño, a volver a `/sdd-designer`.

- ✅ CORRECTO: `{"id":"E-001","tipo":"CONFORMANCE","fichero":"src/main/java/com/educaflow/system/gruposnotas/controller/AlumnoGrupoController.java","ubicacion":"guardarAlumnoGrupo","tarea":null,"mensaje":"Controlador y método no declarados en ninguna task_NN.md (el alta de AlumnoGrupo va por save-modal → insert).","correccion":"Eliminar AlumnoGrupoController.guardarAlumnoGrupo y la firma asociada del servicio; el alta es insert genérico (build-corrector.md)."}`
- ❌ INCORRECTO: `OK-COMPILA` con una clase/método de más que ninguna tarea pidió.
