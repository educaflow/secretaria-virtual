# Fase 4 — Reparar, verificar, comprobar y deshacer

Lo carga el orquestador cuando el diagnóstico de un test es `TEST` o `APP`; las § y las STOP conditions sin fichero son de `SKILL.md`, y §5–§6.3 de `fase-4-diagnosticar.md`.

### 6.4 Arreglar el código (APP)

1. Toma la foto `ANTES` (§2.6) y lanza un subagente (`subagent_type: claude`) que lea `agents/implementador.md`; pásale `test` y, como `diagnostico`, el bloque `APP` del diagnóstico.
   Su respuesta empieza por `CORREGIDO` o `UNRESOLVED:`; sin token literal, trátala como `UNRESOLVED`.
2. `UNRESOLVED` → deshacer (§6.8), `$E marcar ko "<test>" "no reparado: <motivo>"` y siguiente test.
3. `CORREGIDO` → verifica (§6.6) y, si es conforme, reinicia la app: para por puerto y arranca de nuevo (§4.2, pasos 2 a 4).
   - **LIMIT**: 3 builds por test en total (cada reinicio es un build), sin reiniciar la cuenta en el 2.º intento de reparación (§6.7).
     Única excepción: el 2.º intento dispone de los builds que queden y, si no queda ninguno, de 1 garantizado (el 4.º del test).
   - El reinicio falla si el log trae `BUILD FAILED` o la app no llega a `200` (aquí no es el **ERROR** de §4.2).
     Si falla y quedan builds, reanuda al implementador (§2.4) con el extracto del log; esa reanudación no cuenta como intento de reparación.
     - `CORREGIDO` → repite este paso (verificar y reiniciar).
     - `UNRESOLVED`, respuesta sin token o falla el último build disponible → deshacer (§6.8), `$E marcar ko "<test>" "no reparado: el arreglo no compilaba — <error del build>"` (o `la app no arrancaba — <error del log>` si compiló sin llegar a `200`) y siguiente test.
       El build **MUST NOT** quedar roto.

### 6.5 Sanar o borrar el test (TEST)

Toma la foto `ANTES` (§2.6) y lanza el subagente de reparación (**LIMIT**: 1 por test) con el bloque `TEST` del diagnóstico: el borrador si el bloque trae una línea que empieza por `BORRAR:`, el sanador si no.

- **Sanador**: subagente `playwright-test-healer` (→ `k-playwright/test-agents.md` §"3. Healer — arreglar tests rotos") que lea `agents/sanador.md`; pásale `test`, `fichero`, `APP_PORT` y el bloque `TEST` como `diagnostico`.
- **Borrador**: subagente `claude` (necesita Bash) que lea `agents/borrador.md`; pásale `test`, `fichero` y el bloque `TEST` como `diagnostico`.
- Respuesta sin token literal, o el token del otro rol (`BORRADO` del sanador, `SANADO` del borrador) → trátala como `UNRESOLVED`.
- `SANADO` o `BORRADO` → verificar (§6.6).
- `UNRESOLVED` → como §6.4 paso 2.

### 6.6 Verificar la reparación

Lo que el runner no ve lo comprueba alguien distinto de quien reparó, sobre el diff de esta reparación:

1. Toma la foto `DESPUES` y lista los ficheros que cambian de `ANTES` a `DESPUES` (§2.6).
2. `APP`: alguno bajo `src/test/e2e` → rechazada; si no → conforme.
3. `TEST`:
   - Alguno fuera de `src/test/e2e` → rechazada.
   - Alguno nuevo (`git diff --name-only --diff-filter=A <ANTES> <DESPUES>` no sale vacío) → rechazada.
   - Si no, lanza un subagente (`subagent_type: claude`) que lea `agents/verificador.md` y pásale `test`, `ANTES`, `DESPUES`, el bloque `TEST` como `diagnostico` y como `respuesta` la línea `SANADO`/`BORRADO` de quien reparó.
   - Su respuesta es el veredicto: `CONFORME` o `RECHAZADO:`; sin token literal → `RECHAZADO`.
4. Rechazada → deshacer (§6.8), `$E marcar ko "<test>" "no reparado: reparación rechazada — <incumplimiento>"` y siguiente test; **MUST NOT** pedir otro intento.
5. Conforme en `TEST` → resincroniza siempre con la suite entera: `E2E_MANUAL=1 npx playwright test --list --reporter=json > "<scratchpad>/list.json"` y `$E sync "<scratchpad>/list.json"`.
   - El `--list` falla → rechazada (paso 4), sin lanzar `$E sync`.
   - Únicas salidas válidas de `sync` (sin contar los recuentos `AÑADIDOS`/`ELIMINADOS` ni el resumen); cualquier otra línea `AÑADIDO` o `ELIMINADO` → rechazada (paso 4):
     - `SANADO`: ninguna línea `AÑADIDO` ni `ELIMINADO`, o bien `ELIMINADO <test>` con exactamente un `AÑADIDO` (renombre).
     - `BORRADO`: solo `ELIMINADO <test>`.
   - Si se renombró, desde aquí `<test>` es el de esa línea `AÑADIDO` (para `$E aplicar`, `$E marcar`, §6.7 y el informe); conserva el original: lo necesitan §6.8 y el informe.
6. Conforme → comprobar (§6.7); en `APP`, tras reiniciar la app (§6.4, paso 3).

### 6.7 Comprobar

El veredicto lo da el runner, no el subagente:

1. `BORRADO` y `src/test/e2e/<fichero>` ya no existe → nada que reejecutar: sigue en el paso 5 como si no hubiera salido ninguna línea.
2. Solo antes de la 1.ª reejecución de este test, anota los tests de su fichero que están en `[ ]`, con su nota (lectura directa permitida por §2.1): `grep -F -- "- [ ] <fichero .spec.ts relativo a src/test/e2e> ›" repair-e2e-test.md > "<scratchpad>/pendientes-antes.txt"`.
3. Reejecuta el fichero del test (§2.5) y lee el resultado con `$E aplicar`. `BORRADO` → paso 5.
   - `SANADO` o `CORREGIDO`, en cualquier intento, con alguna línea `VUELVE-A-FALLAR <otro test>` (se mira antes que si pasa o falla) → deshacer (§6.8), `$E marcar ko "<test>" "no reparado: <test desactualizado|bug de app> — la reparación hace fallar «<título del otro test>»"` y siguiente test; **MUST NOT** pedir otro intento.
   - Pasa → `$E marcar ok "<test>" "<test desactualizado|bug de app>: <qué se cambió>"` y, por cada otra línea `PASA <test>` de los `$E aplicar` de este test, `$E marcar ok "<test>" "<la misma causa>: lo arregló la reparación de «<título del test en curso>»"`.
4. Falla u `OMITIDO` → reanuda al subagente de reparación (§2.4) con el error nuevo (si es `OMITIDO`: que el test ahora se omite y **MUST** ejecutarse) y trata su respuesta como la primera (§6.4, pasos 2 y 3, o §6.5).
   **LIMIT**: 2 intentos de reparación por test, contando el primero; después deshacer (§6.8), `$E marcar ko "<test>" "no reparado: <causa diagnosticada> — <error que persiste>"` y siguiente test.
5. `BORRADO` (el veredicto son los tests que quedan en su fichero):
   - Alguna línea `VUELVE-A-FALLAR <otro test>` → deshacer (§6.8), `$E marcar ko "<test>" "no reparado: test desactualizado — el borrado hace fallar «<título del otro test>»"` y siguiente test; **MUST NOT** pedir otro intento.
   - Si no → por cada línea `PASA <otro test>`, `$E marcar ok "<otro test>" "test desactualizado: lo arregló el borrado de «<título del test en curso>»"` (las `FALLA` siguen en `[ ]` hasta su turno); conserva `<test>` y el motivo del borrador para el informe (§7) y siguiente test.

### 6.8 Deshacer una reparación fallida

**CRITICAL**: un test que acaba en `[ ] no reparado` **MUST** quedar sobre el árbol de `ANTES`, o una reejecución posterior podría marcar `[x]` un test debilitado.
Lo deshace el subagente que editó: tú **MUST NOT** editar los ficheros, salvo borrar con `rm` los que creó el sanador (paso 2).

1. Toma una foto `AHORA` y lista los ficheros que cambian de `ANTES` a `AHORA` (§2.6).
   Ninguno → pasa al paso 4.
2. Si el subagente de reparación es el sanador (no tiene Bash), borra tú con `rm` cada fichero de `git diff --name-only --diff-filter=A <ANTES> <AHORA>` y vuelve a tomar `AHORA` (ninguno cambia ya → pasa al paso 4); en su mensaje quita «borra los que creaste».
   Guarda el diff (`git diff <ANTES> <AHORA> -- . ':!repair-e2e-test.md' > "<scratchpad>/deshacer.diff"`) y reanuda al subagente de reparación (§2.4):
   ```text
   La reparación de este test se descarta. Deshaz TODAS tus ediciones, que son exactamente las de <scratchpad>/deshacer.diff: deja cada fichero como estaba antes, borra los que creaste y recrea los que borraste (el diff trae su contenido). MUST NOT usar git restore, git checkout ni git stash.

   Responde SOLO con la línea literal: DESHECHO
   ```
   - ✅ CORRECTO: `DESHECHO`
   - ❌ INCORRECTO: `He deshecho casi todo` (sin token literal: el paso 3 decide igualmente por la foto)
3. Repite el paso 1, responda lo que responda.
   **LIMIT**: 2 peticiones; si siguen cambiando ficheros → `STOP-LIMIT` (STOP conditions).
4. Si en algún intento de este test §6.6 (paso 5) llegó a lanzar `$E sync`, repite su `--list` (con `E2E_MANUAL=1`) y su `$E sync`: la línea de un test renombrado o borrado vuelve en `[ ]` con su nombre original (y la del nombre nuevo desaparece).
   Desde aquí `<test>` es otra vez el nombre original: con él se anota el `no reparado`.
   Si el `--list` falla → `ERROR` (STOP conditions).
5. Si §6.7 llegó a reejecutar, devuelve a `[ ]` los otros tests que pasaron a `[x]` gracias a esas ediciones: por cada línea `PASA <test>` de sus `$E aplicar` que no sea el test en curso (con ninguno de sus nombres), `$E marcar ko "<test>" "<nota que tenía en pendientes-antes.txt>"` (`""` si no tenía nota; **MUST** pasar siempre el argumento).
6. Si la app se reinició, o se intentó reiniciar, con esas ediciones (`APP`), reiníciala (§4.2, pasos 2 a 4).
   Si el build falla o la app no llega a `200` → `BLOCKED` (STOP conditions).
