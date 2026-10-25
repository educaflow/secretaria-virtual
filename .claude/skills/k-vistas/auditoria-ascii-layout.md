# Dirección de auditoría: reconstruir el ASCII Layout de un XML existente

Para auditar un `<form>` ya escrito:

1. Por cada `<panel>`, `<panel-related>` y `buttons-panel`, **reconstruye el ASCII Layout** desde los `colSpan`/`colOffset` reales del XML, con la notación de `maquetacion-ascii-layout.md` §"Representar `colOffset` en el ASCII Layout"; el flujo de celdas puede hacer saltar un campo de fila. Con `showIf`, un ASCII Layout **por estado**, con los paneles condicionales en bloques separados.
2. Pasa sobre el dibujo reconstruido el «Checklist de maquetación» de `maquetacion-ascii-layout.md`.
3. **Imagina el render** de cada estado (`maquetacion-ascii-layout.md` §"Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML (REQUIRED)", paso 7): un campo solo a mitad de pantalla, una fila en 9 con un relacionado en la siguiente, o un panel anidado con **un solo campo** son fallos aunque el dibujo declarado coincida con el XML: **coincidir no es cumplir**.
4. Una nota en prosa que «explique» un hueco, una fila corta o un campo solo **no exime**: el dibujo manda.
5. Reporta cada incumplimiento **citando la regla del checklist** e incluyendo el **ASCII Layout reconstruido** como evidencia.

**MUST NOT** auditar un layout «a ojo» leyendo los `colSpan` sueltos: sin reconstruir el dibujo no se ven los huecos ni los inicios desalineados.
