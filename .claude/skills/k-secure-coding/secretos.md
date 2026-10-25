# k-secure-coding — Secretos

Los `§N` remiten a `SKILL.md`.

- Contraseñas, tokens, claves privadas y secretos van en la config privada (→ `CLAUDE.md` §"Configuración") o en variables de entorno.
- Passwords de usuario con el hashing del framework (Axelor/Shiro); **MUST NOT** implementar hashing propio.
- Los secretos que la app gestiona en nombre del usuario (contraseñas de certificados, PIN, tokens externos) se cifran en reposo con `encrypted="true"` en el modelo (cifrado estándar de AOP); solo cifra si `encryption.password` está definida en la config privada, obligatoria en producción → `agent_docs/deploy.md`.
- Esos secretos son de **solo escritura** en el form:
  1. El form **MUST NOT** mostrar el campo real: muestra un campo `transient="true"` (p.ej. `nuevaContrasena`) con `widget="password"`.
  2. El campo real queda **fuera** de `allowPropertiesInsert/Update`; el transitorio va dentro.
  3. `insert/update` copian el transitorio al real solo si viene relleno (vacío en `update` = se conserva; excepción a §3.3: el real no está en la whitelist, así que el cliente no lo dicta) y después lo vacían para que la respuesta no lo devuelva.
  4. Si el secreto es obligatorio, `validateInsert` exige el transitorio.
- ✅ CORRECTO: `<string name="pin" encrypted="true"/>` + `<string name="nuevoPin" transient="true"/>`; la vista solo tiene `nuevoPin`.
- ❌ INCORRECTO: `<field name="pin" widget="password"/>` en el form (el JSON del form trae el valor descifrado; `widget="password"` solo lo oculta en pantalla).
- ❌ INCORRECTO: cifrar en reposo con una utilidad propia en lugar de `encrypted="true"` (duplica lo que ya da AOP y su migración `database encrypt`).
- No hardcodear, devolver en responses JSON ni loguear secretos → `SKILL.md` §8 y §6.
- **MUST NOT** dar por protegido un secreto por llevar `encrypted="true"`: se descifra al cargar y el REST automático lo devuelve igual (§1).
