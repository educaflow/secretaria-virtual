---
description: Guarda el trabajo sin comitear en una rama, copia el marco con sus tests, arregla el menú Tramitación e instala el skill nuevo.
---

# Fase 1 · El marco y el skill

Al acabar, el proyecto tiene el marco y el skill `developer-create-expediente`, y los trámites que ya había funcionan como antes.

- [✅] Guardar el trabajo sin comitear en la rama `actos-y-operaciones`
  En `develop` hay cambios sin comitear de una solución anterior (`tramites/actos`, `tramites/operaciones` y su documentación). Se guardan en una rama, sin perder nada:
  `git switch -c actos-y-operaciones`, `git add -A -- . ':!agents_plans' ':!.axelor-data'`, un commit y `git switch develop`.
  **No incluir `agents_plans/`** (ahí está este plan) ni `.axelor-data/` (datos locales de la aplicación): se quedan donde están. Antes del commit, mirar que no se cuela ningún secreto. No hacer push.
  Hecho cuando `git status --short` en `develop` solo enseña `agents_plans/` y `.axelor-data/`, y existe `agents_plans` con este plan. Si `develop` ya no está en `bf99c2ce`, ver qué ha cambiado bajo `src/main/java/com/educaflow/tramites`, `subsystem/security`, `.claude/skills`, `agent_docs` y `CLAUDE.md`: si algo choca con el anexo, acabar mal y contarlo.
- [✅] Copiar el marco, sus tests y el arreglo del menú
  Copiar el contenido de `tareas/fase-1/` (anexo de este plan) sobre la raíz del proyecto, respetando las rutas: 75 ficheros. Son `tramites/marco`, seis ficheros de `tramites/shared`, cuatro clases y dos tests de `subsystem/security`, y los tests del marco. No hay que borrar nada ni cambiar nada a mano.
  Hecho cuando `diff -r` entre el anexo y el proyecto no da ninguna diferencia en esos ficheros y `./gradlew compileTestKotlin compileTestJava` termina bien.
- [✅] Añadir las traducciones al valenciano
  Añadir al final de `src/main/resources/i18n/messages_ca.csv` las líneas de `tareas/traducciones-ca.csv`, sin su cabecera. Ese fichero no acaba en salto de línea: ponerlo antes. No repetir claves que ya estén. Mirar «Rebutge signar», que es la traducción menos segura.
  Hecho cuando el CSV se lee sin errores, con cuatro columnas en todas las líneas y sin claves repetidas nuevas.
- [✅] Instalar el skill nuevo y poner al día los documentos
  Aplicar `tareas/documentos.patch` desde la raíz con `git apply` (antes, `git apply --check`). Crea `.claude/skills/developer-create-expediente/`, devuelve `k-tipo-expediente` y `agent_docs/` a como estaban antes de los «actos», deja `k-tipo-expediente` solo para los trámites de oficio y actualiza `CLAUDE.md`, `k-tramite` y cuatro `k-code-quality-*`. Si no entra limpio, acabar mal y decir qué trozo choca.
  Hecho cuando `python3 .claude/skills/skill-reviewer/scripts/checks.py` no da fallos en los skills tocados y «tramites/actos» solo sale en los `sdd-*`, que no se tocan.
- [✅] Comprobar que todo funciona
  `just stop build start`: el build tiene que acabar sin fallos (al preparar el plan fueron unos 2025 tests) y la aplicación, arrancar. Después, `just test-online-fast` y los e2e de `src/test/e2e/tramites` y `src/test/e2e/system/ventanilla`: los trámites reales no han cambiado, así que tienen que dar lo mismo que antes de la fase.
  Con la aplicación arrancada, comprobar el menú, que solo se ha probado con la base de datos simulada: dar a un profesor sin cargo una fila en `AceProfileExpediente`, con un perfil que no sea el de creador, en un expediente abierto de su centro. Tiene que ver «Tramitación» con «Pendientes de mí» y **no** «Trámite en papel». Un profesor sin esa fila no tiene que ver «Tramitación». Borrar después la fila de prueba. Parar con `just stop`.
