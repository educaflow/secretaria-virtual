# k-secure-coding — Adjuntos / MetaFile

## 7.1 Validación de tipo (por contenido, no por extensión)

- **MUST NOT** confiar en la extensión del nombre, en el `Content-Type` declarado ni en `URLConnection.guessContentTypeFromName(nombre)`.
- **MUST** validar el tipo por **magic bytes** cuando el tipo importa para el flujo: usa el helper de `base/util/` o `base/infrastructure/` si existe; si no, añádelo antes de implementar el flujo sensible.

## 7.2 Tamaño y memoria

- **MUST** imponer un límite de tamaño por fichero (configurable, documentado en `design.md`).
- **MUST** imponer un límite agregado por request si se permiten varios adjuntos.
- **MUST** comprobar el tamaño **antes** de cargar el fichero en memoria como `byte[]`; ficheros grandes con `InputStream`/streaming.

## 7.3 Nombre de fichero (path traversal)

- **MUST NOT** usar el `filename` del cliente como ruta en disco.
- **MUST** sanitizar el `filename` antes de mostrarlo o guardarlo: solo nombre base, sin separadores ni caracteres de control, Unicode normalizado.
- Si se almacena en disco, el nombre real lo genera el servidor (UUID o id); el `filename` original solo como metadato visible.
