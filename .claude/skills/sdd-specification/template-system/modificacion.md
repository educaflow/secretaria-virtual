# Especificar una modificación de un sistema existente

Se declara con la línea opcional `**Modifica:** <subsystem|system>/<nombre>` bajo `# Objetivo` (el nombre **MUST** existir en `src/main/java/com/educaflow/{subsystem,system}/`). Sin esa línea la iniciativa es greenfield y nada de este apartado aplica.

- **Delta + conservación por defecto.** Un `entity-*.md` marcado `**Modelo existente:** sí` (o un `screen-*.md` marcado `**Pantalla existente:** sí`) declara **SOLO** lo nuevo o cambiado; todo lo no mencionado **MUST** conservarse tal cual. **MUST NOT** copiar en la spec el as-is: el código es su fuente de verdad (el diseñador lo lee de `src/main/...`).
- **Excepción — `Input AllowProperties`.** En cada `## Acción:` de una entidad existente que el delta toque, la línea declara la lista **resultante completa** (whitelist cerrada de seguridad, sin semántica aditiva). Las acciones no declaradas se conservan. Las propiedades **preexistentes** de esa lista no se re-declaran en «Campos»: la regla «las propiedades listadas deben existir en Campos» aplica solo a las **nuevas**.
- **IDs locales a la iniciativa.** La numeración empieza en `001` como siempre; **MUST NOT** referenciar IDs de iniciativas archivadas.
- Los modelos y pantallas **nuevos** de la misma iniciativa se especifican completos, como en greenfield.
