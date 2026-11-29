# Calidad de métodos

## Índice

- Descomposición de métodos (historia entera en el público, trocear por cosa, pocos casos)
- ¿Hace falta el método?
- Extraer solo lo que aporta
- Responsabilidad única
- Cálculo puro y efectos secundarios
- Nombrado de métodos (un solo verbo por concepto)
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

**MUST NOT** crearse un método para que CPD no rompa el build.
Si CPD marca una repetición, es una de estas dos cosas:

- Una **decisión repetida** de verdad: se extrae a su dueño (→ `k-code-quality-disenyo` `disenyo.md`, «Dónde va un método»).
- Un **idioma del proyecto** (una guarda, una comparación que se escribe igual en todas partes): se deja en línea y la repetición se declara deliberada con `// CPD-OFF` … `// CPD-ON`.

Un javadoc que diga «escrito en línea CPD rompería el build» es la señal de que el método no debía existir.

- ❌ INCORRECTO: `static boolean estaEn(Expediente expediente, State estado)` en un acto de `tramites/actos`, cuando el motor ya tenía `ExpedienteUtil.getState(expediente)` (el dueño ya lo expone: dos formas de hacer lo mismo)
- ✅ CORRECTO: `ExpedienteUtil.getState(original) == States.Entrada.ENTRADA_DATOS` en línea en el `triggerBack`

---

## Extraer solo lo que aporta

Un privado se justifica por lo que **nombra u oculta**: al revisar, «podría extraerse» no es un defecto.

Se extrae cuando el método nuevo cumple al menos una:

- Nombra un concepto del dominio que la expresión original no dice.
- Oculta varios pasos o una decisión que puede cambiar.
- Elimina una duplicación real de lógica.

**MUST NOT** extraerse:

- Un método cuyo cuerpo es una única llamada que solo reenvía sus parámetros.
- Una expresión que es un **idioma del proyecto**: la que se escribe igual en todo el código y cualquier desarrollador reconoce; que se repita no la convierte en duplicación (p. ej. resolver el `ModelService` → `k-code-quality-proyecto` `proyecto.md`, «Controladores Axelor»).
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

Un método público no debe mezclar acciones de capas o entidades diferentes sin delegación explícita.

- Entre entidades distintas → clase colaboradora, o un paso con nombre por entidad llamado desde el público.
- Dentro de la misma entidad → métodos privados.
- En los dos casos el público sigue llamando a cada paso (→ «El método público cuenta la historia entera»).

---

## Cálculo puro y efectos secundarios

Separa el cálculo puro de los efectos secundarios (BD, ficheros, red, correo, logging): un método no calcula y además persiste, envía o escribe en el mismo cuerpo.

- Corrección: extrae el cálculo a un privado —o a una clase colaboradora— que recibe los datos ya leídos y devuelve el resultado; el llamante hace la E/S antes y después.
- La fecha/hora actual queda **fuera** de esta regla: llamar a `LocalDateTime.now(Convert.defaultZoneId)` allí donde se necesita es correcto (→ `k-code-quality-proyecto` `proyecto.md`, «Zona horaria») y **MUST NOT** marcarse como violación; no se inyecta reloj ni se pasa la hora como parámetro.
- Las integraciones externas (firma, correo, PDF, importación de ficheros) viven en clases frontera pequeñas y con nombre explícito, en el borde del subsistema, no repartidas por la lógica de negocio.

---

## Nombrado de métodos

Los métodos se nombran por **qué hacen** en el dominio del problema, no por cómo están organizados ni por su posición en el flujo.

- ✅ CORRECTO: `validarContraXSD`, `resolverCentroDelExpediente`
- ❌ INCORRECTO: `procesarPaso2`, `doWork`, `helper` (posición en el flujo o nada del dominio)

Un método tiene **un único nivel de abstracción**: los detalles (strings, bucles sobre bytes) se extraen a privados.

### Un solo verbo por concepto

Cuando un método privado es una variante de un método público de la misma clase (recibe algún parámetro extra, como el código de la fase, la clase esperada o un filtro), **MUST** nombrarse igual que el público, como sobrecarga; si sirve a varios públicos, con la parte común de sus nombres.
**MUST NOT** inventarse otro verbo para distinguirlos.

- ❌ INCORRECTO: `getClasePhaseEventManager(tipoExpediente, phaseCode)` que hace `return cargar(tipoExpediente, phaseCode, CLASE_PHASE_EVENT_MANAGER, PhaseEventManager.class);` (un verbo nuevo solo porque es privado)
- ✅ CORRECTO: el mismo público con `return getClase(tipoExpediente, phaseCode, CLASE_PHASE_EVENT_MANAGER, PhaseEventManager.class);` y `private <T> Class<T> getClase(TipoExpediente tipoExpediente, String phaseCode, String simpleClassName, Class<T> tipoEsperado)` (la parte común de `getClasePhaseEventManager`, `getClaseStateEventValidator` y `getClaseInitialEventManager`)
- ❌ INCORRECTO: `validateInsert(fila)` y `validateUpdate(fila, original)` que delegan en `validarFila(fila)` (el mismo verbo en otro idioma)
- ✅ CORRECTO: `validateInsert`/`validateUpdate` que delegan en `validateCoherenciaGradoNivel(ciclo)` (`CicloServiceImpl`)

- Si en la clase ya existe `getX`, **MUST NOT** aparecer `leerX`, `obtenerX`, `cargarX`, `recuperarX`, `buscarX` ni `fetchX` para lo mismo, ni el mismo verbo en otro idioma (`validate*` y `validar*`).
  Un solo verbo por concepto.
- Lo privado sigue la misma convención que lo público de su clase (`get*` para devolver datos, `is*`/`has*` para booleanos, `create*` para construir objetos); no hay un vocabulario «interno» distinto.
- Un helper privado solo recibe un nombre nuevo cuando hace **otra cosa**, nunca para marcar que es privado o que accede a la base de datos.
  - ✅ CORRECTO: `getAlmacenCertificadosConfiables()` devuelve el almacén ya configurado y `createAlmacenCertificadosConfiables(config)` lo construye desde la config (`EntornoCriptografico`)
  - ✅ CORRECTO: `adjuntosDe(correo)` no consulta nada: devuelve los adjuntos o una lista vacía si son `null` (`CorreoServiceImpl`)
- Antes de crear un método, **MUST** mirarse cómo se llaman los que ya hay en la clase y en las clases hermanas (`*Impl` del mismo paquete), y usar el mismo nombre si el concepto es el mismo.

---

## Tamaño y número de parámetros

**LIMIT**: 20 líneas de implementación por método; si lo supera, valora una clase colaboradora (umbral de descripción funcional y criterio → `clases.md` «Clases colaboradoras»).

**LIMIT**: 10 parámetros; con más, el método tiene demasiadas responsabilidades o hay que agruparlos en un objeto si están justificados (→ `clases.md` «DTOs y records»).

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

Usa la API de streams para cualquier operación sobre una colección (filtrar, transformar, agrupar, reducir, buscar, contar); un bucle que recorre, acumula o busca es una violación.
Si la colección ya tiene un método directo (`getFirst`, `getLast`, `contains`, `isEmpty`, `size`), se llama a ese.
Si lo que el stream recalcula es una propiedad que la colección debería tener siempre (un orden), la propiedad va al modelo (→ `k-code-quality-proyecto` `proyecto.md`, «Las invariantes del modelo se declaran en el modelo»).

---

## La guarda de cortesía

Cuando una acción es una **cortesía** que no se hace si falta un dato (no hay destino configurado, no hay nada que adjuntar), la decisión de no hacerla es una **condición explícita sobre ese dato**, al principio del método, con `return` temprano: la regla se lee donde se declara.

- **MUST** leer el dato **una vez** a una variable local y reutilizarla en la guarda y en el uso: **MUST NOT** repetir la misma cadena de getters dos veces.
- Un `String` se comprueba con `TextUtil.isNullOrBlank` (→ `k-code-quality-estilo` `java-idioms.md`).
- **MUST NOT** loguear el camino de la guarda: que el dato falte es un caso normal del negocio, no un incidente.
- **MUST NOT** sustituirla por capturar el resultado de `validate*` del servicio (→ `k-code-quality-disenyo` `disenyo.md`, «La validación del servicio no es control de flujo»).

- ✅ CORRECTO: `String urlWebhook = integracion.getUrlWebhook(); if (TextUtil.isNullOrBlank(urlWebhook)) { return; } … peticion.setUrl(urlWebhook);`
- ❌ INCORRECTO: `if (TextUtil.isNullOrBlank(integracion.getUrlWebhook())) { return; } … peticion.setUrl(integracion.getUrlWebhook());` (lee el dato dos veces)
