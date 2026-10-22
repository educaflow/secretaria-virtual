# Checklist del diseñador (`design-contract.md` §9)

Las §N citadas sin fichero son de `design-contract.md`, salvo las de los apartados que este fichero contiene.

**MUST NOT** devolver `ESCRITO:` si queda algún punto sin cumplir (**LIMIT** de autocorrección → `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes»).

- [ ] ¿La cabecera tiene `type: design`, `template:` copiado verbatim, `**Ubicación del código:**` con todas las carpetas y `**Carpeta de tests E2E:**` elegida por la regla de §2?
- [ ] ¿Están las 10 secciones de §3, en orden, ninguna vacía sin su `*(no aplica — motivo)*`?
- [ ] ¿«Dónde vive el código y por qué» justifica cada carpeta frente a sus alternativas citando la regla que lo respalda?
- [ ] ¿Cada fichero de la tabla tiene `Acción` correcta contra el árbol real (`Crear` no existe / `Modificar` existe) y sus skills?
- [ ] ¿Cada pieza tiene responsabilidad, firmas sin cuerpos, colaboradores y comportamiento con los `REQ-` y mensajes exactos?
- [ ] ¿Cada `REQ-` de la spec está en la trazabilidad (o en descartados con justificación)? ¿Cada `ESC-` tiene su `T-NNN` en la tabla 6.2?
- [ ] ¿La «Estrategia de verificación» cubre **todas** las piezas y **todos** los escenarios, y cada «no» lleva una justificación **válida** según §3 `## 6`?
- [ ] ¿Los pasos siguen la regla TDD (test inmediatamente antes de su pieza)?
- [ ] ¿Se respetan las reglas fijas de §5 y las guías de §6?
- [ ] Si hay XML materializados: ¿validan con `xmllint` (`validacion.md` §1)?
- [ ] ¿`test-e2e-desc.md` cumple `tests-e2e.md` (incluido el campo `Manual` y la numeración desde la carpeta destino)?
- [ ] ¿`decisiones.md` recoge al menos las decisiones de §8?
- [ ] ¿No hay cuerpos Java, JPQL real ni nada «a criterio del implementador»?
