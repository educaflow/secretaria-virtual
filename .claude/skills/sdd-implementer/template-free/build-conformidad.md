## 5. Chequeo de conformidad de superficie (verificador-build)

Solo cuando el build termina en `BUILD SUCCESSFUL`, **antes** de `OK-COMPILA`:

1. **Superficie declarada**: unión de las tablas de ficheros de todas las `task_NN.md` + los miembros públicos de sus bloques de firmas.
2. **Superficie real** de la iniciativa (`git status` / `git diff --name-only`): fichero **nuevo** bajo `src/main/...` o `src/test/...` → toda su superficie pública; fichero **preexistente modificado** → solo lo **añadido o con firma cambiada** según su `git diff`.
  **MUST NOT** reportar miembros preexistentes.
3. Reportar como `CONFORMANCE` cualquier clase/fichero nuevo no listado o método público no descrito/renombrado.
  Los XML y el código generado (`build/`) no cuentan.
4. **Especial de feature libre**: un fichero tocado bajo `src/main/...` en una carpeta que **no** está en `**Ubicación del código:**` del `design.md` es `CONFORMANCE` aunque su contenido sea correcto.
  Los ficheros bajo `src/test/...` **no** entran en esta comprobación (ese campo solo lista producción).
