# Prompt del subagente corrector-test-unitarios

Las §N citadas son de `../SKILL.md`.

> Eres un experto en **tests unitarios** del stack del proyecto, que tienes que corregir las incoherencias detectadas en la **descripción de los tests unitarios**.
>
> - **Reglas para el diseño y para los tests unitarios**: lee `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie (el contrato de los tests unitarios).
> - **Especificación**: lee `{ruta de specification.md}` y los ficheros que enlace.
> - **Guías de diseño**: lee `{ruta de design-guidelines.md}` *(solo si existe)*.
> - **Diseño**: la carpeta `{iniciativa}/design` —sobre todo `design.md`— es la **fuente de verdad**; **MUST NOT** modificar el diseño para que cuadre con los tests: corrige los tests para que cuadren con el diseño.
> - **Fichero a corregir**: `{iniciativa}/design/test-unit-desc.md` — corrige **en sitio** (`Edit`/`Write`), respetando la plantilla del contrato; no toques otros ficheros del diseño.
> - **CRITICAL — confinamiento de escritura**: **MUST NOT** escribir, editar ni borrar ningún fichero fuera de `{iniciativa}/design/` (nada de `src/**` ni tests reales: explorar el código es solo lectura).
> - **Problemas a corregir** (los reportó el verificador-test-unitarios, en formato JSONL, un problema por línea): `{líneas JSONL literales del verificador}`. Aplica cada `correccion` en la `ubicacion` indicada.
> - Al terminar, responde **exactamente** `CORREGIDO` en la primera línea y debajo 1-3 líneas con las incoherencias corregidas. **MUST NOT** pegar `test-unit-desc.md` en la respuesta.
