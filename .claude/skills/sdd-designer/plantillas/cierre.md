# Plantilla del mensaje de cierre (Fase 10)

Las §N citadas son de `../SKILL.md`.

```
Diseño guardado en {iniciativa}/design/

  - design.md
  - {resto de ficheros y carpetas según la estructura que define la plantilla}
  - test-unit-desc.md (lo que la plantilla activa declare para los tests unitarios)

Crítica del diseño: {OK-SIN-CRITICAS tras {R} ronda(s) | quedan {M} crítica(s) IMPORTANT sin aplicar, ver design/log_critica.txt | no ejecutada: la plantilla no declara lentes}.
Verificación del diseño: OK-CORRECTO (tras {N} iteración(es) de verificar/corregir).
Erratas de la especificación: {ninguna | {E} corregida(s) en la spec, ver las decisiones con «Cambio en la especificación: APLICADO» de design/decisiones.md}.
Tests unitarios: descritos en design/test-unit-desc.md (coherencia con el diseño: OK-CORRECTO).

Si quieres iterar sobre este diseño, puedes:
  1. Editar (o crear) {iniciativa}/design-guidelines.md con guías
     adicionales. Debe empezar con:
       ---
       type: design-guidelines
       ---
  2. Re-ejecutar:
     /sdd-designer {iniciativa}/specification.md
     (preguntará Regenerar o Revisar/Modificar; pasa los cambios puntuales
      como texto tras la ruta).

Para implementar este diseño tal cual ejecuta:
  /sdd-implementer {iniciativa}/design/design.md
```

- Ajusta la lista de ficheros a la estructura real que define la plantilla.
- Si `test-unit-desc.md` no se generó (§12 paso 3), quítalo de la lista y sustituye la línea `Tests unitarios: …` por `Tests unitarios: test-unit-desc.md NO se generó (el subagente test-unitarios falló tras 1 reintento); re-ejecuta en modo Revisar/Modificar para describirlos.`
