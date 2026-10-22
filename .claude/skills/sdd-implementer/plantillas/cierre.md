# Plantilla del mensaje de cierre (Fase 6)

```
Implementación completada en {raíz de drafts}/{carpeta-iniciativa}/

  - implementation/ : tareas e índice (+ ficheros de contrato propagados según la plantilla)
  - código real escrito en el árbol del proyecto (src/main/... y, si la plantilla lo prevé, src/test/...)

Tareas generadas e implementadas: N.
Build: {OK-COMPILA tras M iteración(es) | NO limpio tras M iteración(es) — ver implementation/log_build.txt}.
Erratas del diseño: {ninguna | {E} corregida(s) en design/, ver implementation/log_erratas_diseno.txt}.
Sugerencias no aplicadas: {ninguna | una línea por cada SUGERENCIA de los subagentes (`../SKILL.md` §2.5)}.

Los artefactos del draft se mantienen en {raíz de drafts}/{carpeta-iniciativa}/ — no se ha archivado nada en .sdd/archive/.
Si la plantilla propagó tests E2E a implementation/, puedes ejecutarlos contra la aplicación real con /sdd-debug-with-test-e2e-desc.

Para cerrar la iniciativa (archivar el draft verbatim en .sdd/archive/) ejecuta:
  /sdd-close
```

Ajusta la lista de ficheros a la estructura real que define la plantilla.

**CRITICAL**: si la Fase 5 acabó sin compilación limpia, **MUST** decirlo explícitamente:

> Atención: el proyecto no compila limpio tras {M} iteración(es). Revisa `implementation/log_build.txt` antes de lanzar `/sdd-close`, o relanza este skill tras corregir el diseño.
