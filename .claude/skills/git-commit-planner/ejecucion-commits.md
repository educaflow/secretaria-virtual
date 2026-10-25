# Ejecución de los commits marcados (Fase 5, pasos 4-7)

Se carga cuando el usuario ha marcado al menos un commit; los pasos 1-3 están en `SKILL.md` §9.

4. Prepara el índice temporal sin tocar el real (el stage del usuario):
   1. Apunta como `<H0>` la salida de `git rev-parse HEAD` y las rutas staged con `git diff --cached --name-only`.
   2. Si hay algo staged, guarda una copia de seguridad con `git diff --staged --binary > <scratchpad>/staged-previo.patch`.
   3. `GIT_INDEX_FILE=<scratchpad>/index-planner git read-tree HEAD`.
   - **CRITICAL**: todo `git add`, `git apply`, `git diff` y `git commit` de los pasos 5.x lleva delante `GIT_INDEX_FILE=<scratchpad>/index-planner`; **MUST NOT** ejecutar ninguno sin él: tocaría el stage del usuario.
5. Por cada commit marcado que no dependa de uno no marcado (`SKILL.md` §9 paso 3), en el orden de la sección 7:
   1. Enteros: `git add -- <ruta>` (borrados: `git add -A -- <ruta>`; renombrados: `git add -A -- <origen> <destino>`).
   2. Repartidos (sección 5): parche en el scratchpad con solo los hunks de este commit, sacado de `git diff -- <ruta>` (antes `git add -N -- <ruta>` si es untracked), aplicado con `git apply --cached --recount <parche>`. **MUST NOT** usar `git add -p` (es interactivo).
   3. `git diff --cached --stat` debe mostrar exactamente los ficheros del commit.
   4. `git commit -m "<mensaje>"` con el `<mensaje>` de la sección 3 y las reglas de `SKILL.md` §7.2 (sin atribución).
   5. Falla algo (parche que no aplica, índice inesperado, hook que rechaza) → `ERROR`: no sigas, pasa a los pasos 6 y 7 con lo ya comiteado e informa con su salida.
6. Sincroniza el índice real solo en las rutas comiteadas (si no, `git status` las mostraría revertidas). Por cada ruta `R` (incluida la de origen de cada renombrado):
   - `R` no estaba staged → `git reset -q -- R`.
   - `R` estaba staged y está añadida, borrada o binaria en algún lado → `git reset -q -- R` y anótala en el resumen: su stage está en la copia de seguridad.
   - `R` estaba staged en otro caso → mezcla a tres bandas en el scratchpad lo staged sobre lo comiteado:
     1. `git show <H0>:R > base`, `git show :R > staged`, `git show HEAD:R > nuevo`.
     2. `git merge-file -p nuevo base staged > mezcla`.
     3. Código 0 → `git update-index --cacheinfo <modo>,$(git hash-object -w mezcla),R` (`<modo>` el de `git ls-files -s -- R`).
     4. Conflicto → `git reset -q -- R` y anótala en el resumen, como en el caso anterior.
   - Las rutas no comiteadas **MUST NOT** tocarse.
7. Termina con el resumen de `templates/resumen.md`, que cargas en este paso.
   - ✅ CORRECTO: ``- `a1b2c3d` Asignar las fechas de los PDF antes de generarlos``
   - ❌ INCORRECTO: `- Asignar las fechas de los PDF antes de generarlos` (sin hash corto: no se puede localizar el commit)
