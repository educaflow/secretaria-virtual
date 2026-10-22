# Contrato del subagente inventariador (Fase 1 de skill-compact)

Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

Lo lee el subagente inventariador de la Fase 1; las §N citadas son de `../SKILL.md`.
Devuelve `inventario.md` con este formato exacto:

```
## <fichero>
- R-<fichero>-001 [L<línea>] <la regla en una frase, con su MUST/MUST NOT/LIMIT si lo lleva>
- R-<fichero>-002 [L<línea>] …

## Repetidas
- R-servicios-007 = R-SKILL-012 = R-validaciones-003 → DUEÑO: servicios.md

## Plantillas y bloques de código
- <fichero> L<ini>-L<fin>: <qué es: plantilla de salida / ejemplo / contrato>

## Candidatos a fichero aparte
- C-01 <fichero> L<ini>-L<fin> (<palabras> palabras) → <ruta relativa nueva>: <qué es> — cárgalo cuando: <condición> — reglas: R-<fichero>-NNN, …

## DUDA
- <fichero> L<línea>: <frase que no sabe si es regla o explicación>
```

Reglas del inventario:

- Una línea por regla, con el número de línea donde empieza.
  **MUST NOT** parafrasear hasta cambiar el sentido: si la regla dice `LIMIT 3`, el inventario dice `LIMIT 3`.
- Dos reglas son la misma si un lector cumpliría las dos haciendo lo mismo; se anotan en «Repetidas» con un `DUEÑO`: el fichero cuyo tema es esa regla, no el que la resume (la del `*ServiceImpl`, en `servicios.md`).
- Lo que no sabe clasificar va en `DUDA`, nunca se decide por su cuenta: las resuelve el orquestador según §2.5.
- Los candidatos solo se **proponen**, nunca se extraen.
  Con `--solo=`, solo los de ese fichero.
- Devuelve solo `escrito: <ruta de inventario.md>` y los contadores `reglas: <n>, repetidas: <n>, candidatos: <n>, dudas: <n>`.
