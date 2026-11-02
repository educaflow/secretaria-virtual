# Calidad de diseño — los olores que distinguen un diseño senior de una chapuza

Aplica a cualquier diseño o código que introduzca una **pieza nueva** (una regla, una rama, un campo, un patrón), aunque cumpla la especificación.

## Índice

- La prueba del segundo desarrollador
- Una decisión con varios dueños
- Dónde va un método: cuatro preguntas, en este orden
- Una regla que decide sola si aplica
- El retorno defensivo que delega
- La validación del servicio no es control de flujo
- Dos piezas que se conocen entre sí
- Ramas que no cubren todos los casos
- Defensa solo en la vista
- Inventar un patrón sin declararlo
- Complejidad heredada por «incorporar ventajas»

---

## La prueba del segundo desarrollador

Antes de dar por bueno un diseño, escribe cómo lo reproduciría el **siguiente** desarrollador en el **siguiente** caso parecido (otro trámite, otra entidad).
Si la explicación contiene «acuérdate de poner X, Y y Z» o «esto solo funciona si también haces W», el diseño exige conocimiento tácito y **falla la prueba**: hay que empaquetar X, Y y Z en una sola pieza o en una receta, hasta que la explicación quepa en una frase.
Entre dos diseños que cubren lo mismo, **gana el que exige recordar menos cosas**, no el que tiene más piezas.

---

## Una decisión con varios dueños

Una clasificación o una decisión (qué casos van por un camino y cuáles por otro) **MUST** vivir en un único sitio, y todo lo demás **MUST** preguntárselo a ese sitio en lugar de repetirla.
Se reconoce porque la misma lista de valores aparece en el validador, en la vista y en el trigger, y el que se olvida de tocar uno falla en silencio.
Corrección: el dueño expone un método y los demás lo llaman; la vista recibe del servidor el boolean ya calculado.

- ❌ INCORRECTO: `ifValueIn(listOf(Situacion.A, Situacion.B, Situacion.C))` en el validador y `showIf="situacion=='A' || situacion=='B' || situacion=='C'"` en la vista (dos copias de la misma clasificación)
- ✅ CORRECTO: `ifSituacion({ it.isEnServidor() })` y `showIf="enServidor"` (un dueño, dos consultas)

---

## Dónde va un método: cuatro preguntas, en este orden

Dónde va un método **MUST** decidirlo **quién es dueño del concepto** que expresa o **quién toma la decisión** que encarna, nunca de qué objeto lee los datos ni dónde había ya un helper a mano.
La primera pregunta que responde «sí» decide.

1. **¿Ya existe?** → `k-code-quality-estructura` `metodos.md`, «¿Hace falta el método?».
2. **¿Es la identidad o una primitiva de un concepto que ya tiene dueño?**
   Va con el dueño, aunque hoy solo la llame un trámite.
   **Prueba:** cualquier llamador la querría exactamente igual; no cabe una variante.
   - ✅ CORRECTO: «estar en un estado» es del motor, porque la identidad de un estado la define `State` y la pareja `(codePhase, codeState)` la escribe `ExpedienteUtil`
3. **¿Es una decisión de un llamador?**
   Va con el llamador, como método privado suyo, aunque solo lea datos de una pieza genérica.
   **Prueba de la variante contraria:** si mañana hiciera falta la variante opuesta («la primera firma» en vez de «la última»), ¿crecería la clase genérica? Si sí, el método no es suyo.
   Una pieza genérica (`base`, una interfaz o un `*Util` de `subsystem`) expone **primitivas** y **MUST NOT** crecer con la consulta de un llamador concreto.
4. **¿Hay un segundo llamador, actual o previsto en la misma iniciativa?**
   Sube a la carpeta de su **propósito** (en código de trámites, a `tramites/actos/` si es una operación que invocan los `trigger*`, a `tramites/operaciones/` si es pegamento de bajo nivel para los actos, a `tramites/shared/<propósito>/` si es modelo o panel; fuera, con el dueño del propósito en su sistema o subsistema); **MUST NOT** colgarse del helper que ya existía cerca por comodidad.
   La ubicación física la fija la tabla «Dónde va cada cosa» del `CLAUDE.md` de `subsystem/tramitador`.

- ❌ INCORRECTO: `DocumentoPdf.getFechaUltimaFirma()` o `DocumentoPdfUtil.getFechaUltimaFirma(doc)` (pregunta 3: la infraestructura carga con un caso de uso de expedientes)
- ✅ CORRECTO: `PdfOperaciones.getFechaUltimaFirma` hace el `max` sobre `doc.getFirmasPdf()` (la decisión y su cálculo, juntos en la operación que la necesitan los actos)
- ❌ INCORRECTO: `RegistroActos.estaEn(expediente, estado)` (pregunta 2: es identidad del motor, y se colgó de `RegistroActos` porque la clase ya existía, no por propósito)

**No confundir con la «envidia de datos»:** que un método lea solo datos de otro objeto **no** basta para moverlo a ese objeto; solo se mueve si la consulta es intrínseca a él (pregunta 2), no si es la decisión de un llamador (pregunta 3).

---

## Una regla que decide sola si aplica

La **condición** de cuándo aplica una regla va en la **rama** que la envuelve, visible en el sitio donde se declaran las reglas; una regla **MUST NOT** preguntar por dentro «¿estoy en el caso que me toca?» y callarse si no.
Se reconoce porque para saber cuándo actúa una regla hay que abrir su clase.
Dentro de la rama, reglas tontas que dan por hecho que están en su caso.

- ❌ INCORRECTO: `field(x) { +ReglaQueMiraLaSituacionPorDentro() }` (la condición no se ve: para saber cuándo actúa hay que abrir su clase)
- ✅ CORRECTO: `field(x) { +ifSituacion({ it.isEnServidor() }) { +ReglaTonta() } }`

---

## El retorno defensivo que delega

Una pieza **MUST** ser **total dentro de su rama**: para cada entrada que le llega, o la acepta con motivo o la rechaza con motivo.
Se reconoce por un `return null` / `return true` «por si acaso» ante un caso que no sabe tratar: un hueco que confía en que otra pieza lo tape.
Corrección:
- Si falta lo que necesita, **falla** con un mensaje que lo diga.
- Si el caso no le corresponde, es la rama quien la excluye, no ella.
- Si el caso solo puede darse por error de programación, recházalo con `IllegalStateException`, no con una excepción de negocio.

- ❌ INCORRECTO: `if (dni.isNullOrBlank()) return null` dentro de `FirmaPdf` (delega en que alguien haya comprobado antes el DNI)
- ✅ CORRECTO: `if (dni.isNullOrBlank()) return error("no se puede comprobar la firma sin DNI")` (total: sin DNI nunca puede dar válido)

**No confundir con la guarda de cortesía** (`k-code-quality-estructura` `metodos.md`): el retorno defensivo responde «válido» a algo que **no ha podido comprobar**; la guarda de cortesía responde «no aplica» a algo que **sí ha comprobado** (sin destino configurado no hay envío).

---

## La validación del servicio no es control de flujo

Los `validate*` de un `*Service` existen para la **pantalla**: en código del programador (un `trigger*`, un helper, un proceso) nadie corrige nada en caliente.

- **MUST NOT** capturarse el `Optional<BusinessMessages>` de un `validate*` para loguear y seguir adelante: convierte un error de programación en un silencio.
- Si el código sabe que en algún caso la acción **no procede**, la condición se escribe como guarda explícita sobre el dato (`k-code-quality-estructura` `metodos.md`, «La guarda de cortesía»), no como «si no valida, no lo hago».
- Lo que pase la guarda **MUST** insertarse directamente; si entonces el servicio rechaza la entidad, **MUST** propagarse como `RuntimeException` para que se vea.

- ❌ INCORRECTO: `Optional<BusinessMessages> errores = service.validateInsert(entidad); if (errores.isPresent()) { log.info(…); return; } service.insert(entidad);` (la regla de cuándo no se inserta vive en otra clase)
- ✅ CORRECTO: `if (TextUtil.isNullOrBlank(destino)) { return; } … service.insert(entidad);` (cualquier otro fallo revienta)

---

## Dos piezas que se conocen entre sí

Si una pieza tiene que saber qué hace otra para comportarse (se calla para no duplicar el mensaje de la otra, o da por hecho que la otra ya se ejecutó), **son un solo concepto partido en dos** y **MUST** fundirse.

- ❌ INCORRECTO: `ClaveRequerida` y `ClaveCorrecta` por separado (la segunda tiene un `if` especial para no repetir el mensaje de la primera)
- ✅ CORRECTO: una única `ClaveValida` que decide en un solo sitio si la clave hace falta y si es correcta

---

## Ramas que no cubren todos los casos

Cuando un flujo se divide en ramas por una condición, las ramas **MUST** ser **complementarias**: todo caso posible cae en exactamente una.

- ❌ INCORRECTO: rama «servidor» si `isEnServidor()` y rama «AutoFirma» si `situacion == SIN_CERTIFICADO` (el caso `SIN_DNI` no cae en ninguna y pasa limpio)
- ✅ CORRECTO: `isEnServidor()` / `!isEnServidor()` (complementarias por construcción)

---

## Defensa solo en la vista

`readonly`, `showIf`, `hidden`, `required` de la vista son comodidad, no defensa: toda restricción que importe **MUST** existir en el servidor → `k-secure-coding`.

- ❌ INCORRECTO: el diseño justifica que un campo «no se puede cambiar» porque la vista lo pinta `readonly` (por el endpoint REST el campo se cambia igual)

---

## Inventar un patrón sin declararlo

Si la especificación pide algo que **ninguna receta ni patrón documentado cubre**, el diseño está creando un patrón nuevo, y eso es una decisión que **MUST** declararse, no improvisarse en silencio.
El diseño declara:

- que es un **patrón nuevo**, marcado explícitamente;
- dónde va la pieza común (p. ej. un acto de `tramites/actos/` si la invocarán los `trigger*` de varios tipos —con su operación de `tramites/operaciones/` si es pegamento de bajo nivel—, `tramites/shared/<propósito>/` si es modelo o panel, o `base`/`subsystem` si es genérica);
- qué receta faltaría escribir;
- por qué no encaja en las existentes.

- ❌ INCORRECTO: el diseño resuelve el caso nuevo con piezas ad hoc dentro del trámite, sin decir que es la primera vez que se hace ni dónde debería vivir (el siguiente caso parecido reinventa el patrón en otro sitio)

---

## Complejidad heredada por «incorporar ventajas»

Una ventaja de otro diseño **MUST** incorporarse solo si **no** introduce ninguno de los olores anteriores; si lo hace, la ventaja es aparente.
Tras incorporar algo, vuelve a pasar la prueba del segundo desarrollador: si la explicación se alargó, la incorporación fue un error.
