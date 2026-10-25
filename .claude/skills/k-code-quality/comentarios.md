# Comentarios

## El código se explica solo

El comentario es la **excepción**, no el acompañamiento del código: nadie lo verifica, así que al primer cambio del código se queda mintiendo.
Aplica igual a Java, a Kotlin y a los XML del proyecto (dominios, vistas, documentos).

- **MUST NOT** escribirse Javadoc/KDoc ni comentarios que narren **lo que el código ya dice**: qué hace una clase, qué hace un método, qué asigna una línea, qué comprueba una rama.
- **MUST NOT** volcarse al código la justificación de una tarea o de un diseño, ni sus identificadores (`RN-…`, `VAL-…`, `RUI-…`, `CC-…`, `ESC-…`, `HU-…`): eso vive en `.sdd/` y **MUST NOT** copiarse al árbol del proyecto.
- **MUST NOT** comentarse una decisión de diseño «para que no se pierda»: si hay que dejarla escrita, va al artefacto que corresponda (`agent_docs/`, un skill, `CLAUDE.md`), nunca esparcida por los métodos.
- **LIMIT**: máximo **1** comentario explicativo por método; si parece necesitar más, pártelo o renombra sus variables. Los separadores de bloque no cuentan para este límite.

- ✅ CORRECTO: ningún comentario, y el nombre del método, de la variable o de la clase colaboradora diciendo lo que el comentario iba a decir
- ❌ INCORRECTO: `/** Servicio que gestiona los expedientes. */` (repite el nombre de la clase)
- ❌ INCORRECTO: `// Se marca la fecha de revisión y quién revisa` (narra las dos líneas que tiene debajo)
- ❌ INCORRECTO: `// VAL-REVISION-PENDIENTE_REVISION-SUBSANAR-004: el texto es obligatorio` (identificador de la spec)

---

## El único comentario que se escribe

El comentario admitido es el de un trozo que **leerlo no basta** para entender: un comportamiento del framework que el código no revela, un orden que parece arbitrario y no lo es, un acoplamiento con otro fichero que desde aquí no se ve, o algo contraintuitivo que el siguiente lector desharía.
Dice **por qué**, nunca **qué**.

- ✅ CORRECTO: `// Sin auto-flush: la consulta toca la misma tabla y persistiría datos aún sin validar.`

---

## Los separadores de bloque SÍ se escriben

No explican nada: **estructuran**, así que no pueden quedarse desalineados con el código y **MUST NOT** quitarse.

- **MUST** conservarse los que traen los esqueletos y plantillas del proyecto (los de `CreateFilesTask`; los del `*ServiceImpl` → `k-sistemas` `templates/service-impl.md`).
- **MUST** mantenerse el rótulo de cada zona de un fichero largo: el bloque de métodos de un servicio, el grupo de campos de un dominio, la sección de paneles o de acciones de una vista, el estado al que pertenece un grupo de forms.
- **MUST** ser un rótulo, no una frase: nombra la zona y nada más. En cuanto un separador empieza a explicar, es un comentario y le aplican las dos secciones anteriores.

- ✅ CORRECTO: `/*************************************** Estados ***************************************/`
- ✅ CORRECTO: `<!-- ************ PENDIENTE_REVISION ************ -->` sobre los forms de ese estado
- ❌ INCORRECTO: `<!-- Revisión: el sentido es obligatorio y cada texto lo es cuando el sentido lo pide -->` (ya no rotula: explica)
