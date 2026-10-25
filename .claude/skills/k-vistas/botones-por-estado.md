# Botones condicionales por estado (showIf en botones)

Un botón oculto con `showIf` reserva sus columnas → `maquetacion-ascii-layout.md` §"CRITICAL: Campos condicionales y el problema de los huecos en el grid".

- **MUST** (`VAR-7.5`): si el `buttons-panel` tiene botones con `showIf` (salvo la excepción), agrupa los botones de cada estado en un **panel anidado por estado**, con el `showIf` en el panel y los botones sin `showIf`.
- Los `showIf` de los paneles de estado **MUST** ser mutuamente excluyentes y cubrir entre todos los estados del form.
  - ✅ CORRECTO: `(id == null) && (cid == null)` / `(id != null) || (cid != null)` (negación exacta); también `((id != null) || (cid != null)) && (estado == 'FAIL')` / `… && (estado != 'FAIL')` (partición por el mismo campo)
  - ❌ INCORRECTO: `id == null` / `estado == 'FAIL'` (un registro nuevo en FAIL cumple ambas)
- Cada panel de estado cumple por sí solo `forms.md` §"Botones principales y secundarios".
- **Excepción**: un botón condicional al principio del panel y sin `colOffset` (el `btnDelete` canónico, un `btnReenviar` en primera posición) no necesita panel.
- Dentro de un panel de estado, `btnDelete*` conserva su `showIf` (`VAR-5.1`) y los `name` de botones gemelos siguen la regla de `VAR-7.1` (`btnSaveAlta`/`btnSaveEdicion`, `btnDelete`/`btnDeleteFail`) → `forms.md` §"Plantilla básica de un formulario".

- ✅ CORRECTO (form modal de detalle con dos estados):
  ```xml
  <panel name="buttons-panel" title="" colSpan="12" showFrame="false">
      <panel name="buttonsAlta" title="" colSpan="12" showFrame="false" showIf="(id == null) &amp;&amp; (cid == null)">
          <button name="btnCancelAlta" title="Cancelar" onClick="…-btnCancel-action" colSpan="2" colOffset="8" outline="true"/>
          <button name="btnSaveAlta" title="Guardar" onClick="…-btnSave-action" colSpan="2"/>
      </panel>
      <panel name="buttonsEdicion" title="" colSpan="12" showFrame="false" showIf="(id != null) || (cid != null)">
          <button name="btnDelete" title="Borrar" onClick="…-btnDelete-action" css="btn-danger" colSpan="2" outline="true" showIf="(id!=null) || (cid!=null)"/>
          <button name="btnCancelSalir" title="Salir" onClick="…-btnCancel-action" colSpan="2" colOffset="6" outline="true"/>
          <button name="btnSaveEdicion" title="Guardar" onClick="…-btnSave-action" colSpan="2"/>
      </panel>
  </panel>
  ```
  ASCII Layout por estado:
  ```
  Alta:    ........ccgg   ← Cancelar(2, offset8) + Guardar(2)
  Edición: bb......ssgg   ← Borrar(2) + offset(6) + Salir(2) + Guardar(2)
  ```
- ❌ INCORRECTO (gemelos con offset en panel plano: el oculto reserva offset+span y empuja a `btnSave` a una segunda fila):
  ```xml
  <panel name="buttons-panel" title="" colSpan="12" showFrame="false">
      <button name="btnCancelAlta"  title="Cancelar" colSpan="2" colOffset="6" showIf="id == null"/>
      <button name="btnCancelSalir" title="Salir"    colSpan="2" colOffset="6" showIf="id != null"/>
      <button name="btnSave"        title="Guardar"  colSpan="2" showIf="id == null"/>
  </panel>
  ```
