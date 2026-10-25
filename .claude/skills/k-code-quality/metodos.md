# Calidad de métodos

## Índice

- Descomposición de métodos (historia entera en el público, trocear por cosa, pocos casos)
- ¿Hace falta el método?
- Extraer solo lo que aporta
- Responsabilidad única
- Cálculo puro y efectos secundarios
- Nombrado de métodos
- Tamaño y número de parámetros
- Complejidad ciclomática y CRAP
- Operaciones sobre colecciones
- La guarda de cortesía

---

## Descomposición de métodos

Cuando un método tiene N ≥ 2 pasos o responsabilidades distintas (validar, parsear, extraer, verificar, procesar, construir…):
- Crea N métodos privados con nombres descriptivos, uno por paso.
- No basta con enumerar los pasos como puntos numerados en el comentario del método público.
- Nombra cada privado con verbo de acción del dominio (ver «Nombrado de métodos»).
- No cuentes un paso que ya es **una única llamada con nombre** (a un servicio, a un colaborador, a una utilidad): ya está extraído (ver «Extraer solo lo que aporta»).

### El método público cuenta la historia entera

Quien lee el método público **MUST** ver todos los pasos sin bajar a ningún privado: cada línea es un paso con nombre.
**MUST NOT** haber un privado intermedio de orquestación que esconda parte de la historia (un «publicar» que por dentro hace dos exportaciones): los pasos que ese intermedio esconde se llaman desde el público.

### Trocear por cosa, no por fase

Cuando el método hace lo mismo para varias **cosas** (varios formatos, varios documentos, varios destinos), se extrae **un privado por cosa**, y cada privado hace su trabajo de principio a fin (crear, rellenar, guardar).
**MUST NOT** trocearse por **fase** (un `crearX` para cada cosa y un `guardar` común) solo para poder meter un método compartido en medio.

### Pocos casos: un método lineal por caso

Antes de abstraer, cuenta cuántos casos puede haber **en el dominio real**, no en teoría.
Si son pocos (**LIMIT**: 4), un método lineal por caso con algo de repetición es la forma correcta: se lee de arriba abajo y un LLM no se salta ninguno al cambiarlos.
**MUST NOT** introducirse un genérico (`<T extends …>`), una interfaz, un parámetro de tipo función ni un bucle sobre una lista de casos para evitar repetir una llamada de dos o tres líneas en dos o tres sitios.

- ✅ CORRECTO: `exportarPdf(...)` y `exportarCsv(...)`, cada uno con su create → rellenar → insert, llamados uno tras otro desde el público
- ❌ INCORRECTO: `publicar(...)` que llama a `crearPdf` y `crearCsv` y pasa los dos a un `insertarSiEsValido<T extends Documento>(...)` (fase en vez de cosa, y un genérico para ahorrar una línea)

---

## ¿Hace falta el método?

Antes de escribir un método, **MUST** preguntarse si el **dueño del concepto** ya lo expone, aunque con otro nombre: la clase que define ese concepto (el motor para los estados, `DocumentoPdf` para las firmas de un PDF) es donde se busca primero.
Escribir uno nuevo cuando el dueño ya lo tiene deja dos formas de hacer lo mismo.

**MUST NOT** crearse un método para que CPD no rompa el build.
Si CPD marca una repetición, es una de estas dos cosas:

- Una **decisión repetida** de verdad: se extrae a su dueño (→ `disenyo.md`, «Dónde va un método»).
- Un **idioma del proyecto** (una guarda, una comparación que se escribe igual en todas partes): se deja en línea y la repetición se declara deliberada con `// CPD-OFF` … `// CPD-ON`.

Un javadoc que diga «escrito en línea CPD rompería el build» es la señal de que el método no debía existir.

- ❌ INCORRECTO: `static boolean estaEn(Expediente expediente, State estado)` en un helper de `tramites/shared`, cuando el motor ya tenía `ExpedienteUtil.getState(expediente)` (el dueño ya lo expone: dos formas de hacer lo mismo)
- ✅ CORRECTO: `ExpedienteUtil.getState(original) == States.Entrada.ENTRADA_DATOS` en línea en el `triggerBack`

---

## Extraer solo lo que aporta

Un método privado se justifica por lo que **nombra u oculta**, no por existir: al revisar, «podría extraerse» no es un defecto.

Se extrae cuando el método nuevo cumple al menos una:

- Nombra un concepto del dominio que la expresión original no dice.
- Oculta varios pasos o una decisión que puede cambiar.
- Elimina una duplicación real de lógica.

**MUST NOT** extraerse:

- Un método cuyo cuerpo es una única llamada que solo reenvía sus parámetros.
- Una expresión que es un **idioma del proyecto**: la que se escribe igual en todo el código y cualquier desarrollador reconoce; que se repita no la convierte en duplicación (p. ej. resolver el `ModelService` → `proyecto.md`, «Controladores Axelor»).
- Una condición o guarda de **una línea** cuyo nombre no dice más que el propio código, aunque se repita en varios métodos o clases.
- Un genérico o un parámetro de tipo función para no repetir una llamada corta → «Pocos casos: un método lineal por caso».
- Un `fireActionRule_` (o cualquier privado) que solo existe para compartir el **cuerpo** de una acción entre dos acciones de un `*ServiceImpl`, o un helper con lambda en el que las acciones delegan su esqueleto: cada acción escribe el suyo aunque se repita (`k-validaciones` `reglas-negocio.md` §1.0).
- Un método que envuelve una consulta que el dueño del concepto ya ofrece con otro nombre → «¿Hace falta el método?».

**MUST** comprobar cómo resuelven lo mismo las clases hermanas antes de dar a un código una forma distinta: la coherencia con el resto del proyecto gana a la preferencia genérica de estilo.

- ❌ INCORRECTO: `private Optional<BusinessMessages> validateDescargar(String csv) { return getMiEntidadService().validateDescargar(csv); }` (solo reenvía: el servicio ya le dio nombre)
- ✅ CORRECTO: `Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", ...);` en línea en cada `trigger*` que es de un solo modo
- ❌ INCORRECTO: `static void exigePresentadoEnPapel(Expediente expediente, boolean presentadoEnPapel) { if (...) throw new IllegalStateException(...); }` en un helper común (guarda de una línea: el nombre no dice más que el código)

---

## Responsabilidad única

Un método público no debe mezclar acciones que pertenezcan a capas o entidades diferentes («valida el fichero», «persiste la tarea», «actualiza usuarios registrados») sin delegación explícita.

- Si la mezcla es entre entidades distintas → clase colaboradora, o un paso con nombre por entidad llamado desde el público.
- Si es dentro de la misma entidad → métodos privados.
- En los dos casos el público sigue llamando a cada paso (→ «El método público cuenta la historia entera»).

---

## Cálculo puro y efectos secundarios

Separa el cálculo puro de los efectos secundarios (BD, ficheros, red, correo, logging): un método no calcula el resultado y además lo persiste, envía o escribe en el mismo cuerpo.

- Corrección: extrae el cálculo a un método privado —o a una clase colaboradora— que recibe los datos ya leídos y devuelve el resultado; el llamante hace la E/S antes y después.
- La fecha/hora actual queda **fuera** de esta regla: llamar a `LocalDateTime.now(Convert.defaultZoneId)` allí donde se necesita es correcto (→ `proyecto.md`, «Zona horaria») y **MUST NOT** marcarse como violación; no se inyecta reloj ni se pasa la hora como parámetro.
- Las integraciones externas (firma, correo, PDF, importación de ficheros) viven en clases frontera pequeñas y con nombre explícito, en el borde del subsistema, no repartidas por la lógica de negocio.

---

## Nombrado de métodos

Los métodos se nombran por **qué hacen** en el dominio del problema, no por cómo están organizados ni por su posición en el flujo.

- ✅ CORRECTO: `validarContraXSD`, `extraerAtributosCentro`, `resolverCentroDelExpediente`, `generarPDF`
- ❌ INCORRECTO: `procesarPaso2`, `doWork`, `ejecutarLogica`, `helper` (posición en el flujo o nada del dominio)

Un método tiene **un único nivel de abstracción**: si mezcla orquestación de alto nivel con detalle (manipulación de strings, bucles sobre bytes), extrae los detalles a métodos privados.

---

## Tamaño y número de parámetros

**LIMIT**: 20 líneas de implementación por método; si lo supera, valora una clase colaboradora (umbral de descripción funcional y criterio → `clases.md` «Clases colaboradoras»).

**LIMIT**: 3 parámetros (lo ideal, 0–2); con más, el método tiene demasiadas responsabilidades o hay que agruparlos en un objeto si están justificados (→ `clases.md` «DTOs y records»).

No uses parámetros booleanos que cambien el comportamiento del método.

---

## Complejidad ciclomática y CRAP

**CRITICAL**: por la tarea `crapCheck` (ver `CLAUDE.md`), un método con mucha CC y sin tests unitarios rompe el build aunque funcione.

- **MUST** diseñar e implementar cada método con una CC baja (la mide JaCoCo).
- **MUST** acompañar de tests unitarios todo método con ramas: con cobertura total `CRAP = CC`.
- Si la CC ya supera `crapUmbral`, los tests no bastan: **MUST** trocear el método (ver «Descomposición de métodos»).
- Métodos existentes → skill `developer-reduce-crap`.

---

## Operaciones sobre colecciones

Usa la API de streams para cualquier operación sobre una colección (filtrar, transformar, agrupar, reducir, buscar, contar); un bucle que «recorre», «acumula los que cumplen» o «busca el elemento que…» es una violación.
Si la colección ya tiene un método directo (`getFirst`, `getLast`, `contains`, `isEmpty`, `size`), se llama a ese método: un stream no es señal de calidad.
Si lo que el stream recalcula es una propiedad que la colección debería tener siempre (un orden), la propiedad va al modelo (→ `proyecto.md`, «Las invariantes del modelo se declaran en el modelo»).

---

## La guarda de cortesía

Cuando una acción es una **cortesía** que no se hace si falta un dato (no hay destino configurado, no hay nada que adjuntar), la decisión de no hacerla es una **condición explícita sobre ese dato**, al principio del método, con `return` temprano: la regla se lee donde se declara.

- **MUST** leer el dato **una vez** a una variable local y reutilizarla en la guarda y en el uso: **MUST NOT** repetir la misma cadena de getters dos veces.
- Un `String` se comprueba con `TextUtil.isNullOrBlank` (→ `java-idioms.md`).
- **MUST NOT** loguear el camino de la guarda: que el dato falte es un caso normal del negocio, no un incidente.
- **MUST NOT** sustituirla por capturar el resultado de `validate*` del servicio (→ `disenyo.md`, «La validación del servicio no es control de flujo»).

- ✅ CORRECTO: `String urlWebhook = integracion.getUrlWebhook(); if (TextUtil.isNullOrBlank(urlWebhook)) { return; } … peticion.setUrl(urlWebhook);`
- ❌ INCORRECTO: `if (TextUtil.isNullOrBlank(integracion.getUrlWebhook())) { return; } … peticion.setUrl(integracion.getUrlWebhook());` (lee el dato dos veces)
- ❌ INCORRECTO: `if (…) { log.info("No se llama al webhook…"); return; }` (loguea un camino normal del negocio)
