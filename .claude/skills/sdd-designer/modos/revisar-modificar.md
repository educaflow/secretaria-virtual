# Modo Revisar/Modificar (§15)

Las §N citadas son de `../SKILL.md`.

Ruta desde §4.4 cuando el usuario elige «Revisar / modificar»; qué hace y qué no regenera → cabecera de `../SKILL.md` (lista de modos).
Sin diseñadores, torneo ni enriquecedor.

1. Ejecuta la **Fase 1 (§5)**.
2. Lee `design.md`:
   - sin `type: design` → **ERROR** y detente;
   - sin `template:` → añade `template: {template}` (§2.2; lo exigen §1.2 y `/sdd-implementer`);
   - `template:` distinto de `{template}` → **ERROR** y detente (STOP condition): **MUST NOT** mezclarse plantillas.
3. **Aplica los cambios pedidos** (si el usuario pasó texto de cambios; si no, salta este paso):
   - Envuelve cada cambio en una línea JSONL con los campos del verificador (§11, `../prompts/verificador.md`): `id` correlativo `U-NNN`, `severidad` `IMPORTANT`, `fichero`/`ubicacion` los del usuario o `null`, `origen` `usuario`, `problema` y `correccion` con su texto.
   - Lanza el **corrector** de §11 con esas líneas como «problemas a corregir» sobre `design/`; luego §8.1.
   - ✅ CORRECTO: `{"id":"U-001","severidad":"IMPORTANT","fichero":null,"ubicacion":null,"origen":"usuario","problema":"<texto del cambio pedido por el usuario>","correccion":"<texto del cambio pedido por el usuario>"}`
   - ❌ INCORRECTO: pasar al corrector el texto libre del usuario tal cual (no cumple el JSONL que espera su prompt)
   - **REQUIRED**: al pasarle la ruta de `../prompts/corrector-verificacion.md`, indícale la adaptación: sustituye «(los reportó el verificador, …)» por «(cambios pedidos por el usuario, `origen` `usuario`)», y la regla de no añadir piezas nuevas **MUST NOT** aplicarse a lo que el cambio pide explícitamente.
4. **Fase 6 (§10)**, **LIMIT** 4 rondas. Si el paso 3 aplicó cambios, pasa a cada crítico sus líneas `U-NNN` como **decisiones del usuario**: **MUST NOT** criticarlas.
5. **Fase 7 (§11)**, **LIMIT** 10, hasta `OK-CORRECTO`.
6. **Fase 8 (§12)**: (re)genera `design/test-unit-desc.md` con el diseño modificado.
7. **Fase 9 (§13)**, **LIMIT** 10, hasta `OK-CORRECTO`.
8. **Cierra** con un mensaje análogo al de §14 (`../plantillas/cierre.md`) con los cambios aplicados y el resultado de crítica y verificación. Si nada hubo que tocar (críticos `OK-SIN-CRITICAS` y verificador `OK-CORRECTO` a la primera): `El diseño ya estaba conforme; solo se ha regenerado test-unit-desc.md.`

**MUST NOT** reconstruir ni regenerar entero el diseño desde la spec en este modo: si el verificador detecta que falta una pieza estructural completa, repórtalo en el cierre.
