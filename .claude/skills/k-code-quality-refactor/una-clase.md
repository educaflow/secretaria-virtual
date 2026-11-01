# Refactorizaciones dentro de una clase

Cambios que no sacan nada de la clase: sus nombres, y cómo se reparte el trabajo entre sus métodos.
La pregunta de todas → `SKILL.md` §1: ¿el nombre ayuda a entender qué hace?

## Índice

- Renombrar: el nombre dice lo que hace
- Juntar: dos métodos que son lo mismo
- Separar: un método que hace dos cosas
- Quitar un método que no aporta

---

## Renombrar: el nombre dice lo que hace

El nombre de un método, clase o campo **MUST** describir lo que hace **hoy** su cuerpo, completo: quien lee solo la llamada no se lleva ninguna sorpresa al abrirlo.
La regla de cómo se forma un nombre (verbo del dominio, nada de `procesarPaso2`) → `k-code-quality-estructura` `metodos.md` «Nombrado de métodos»; aquí se detecta el **desajuste** entre nombre y cuerpo.

Señales de desajuste:

- **Promete menos de lo que hace**: un `get*`/`calcular*`/`es*` que además persiste, envía, modifica un parámetro o lanza un efecto.
- **Promete más de lo que hace**: un `validarYGuardar` que ya no guarda; un `enviarNotificaciones` que solo construye el mensaje.
- **Nombre fósil**: el cuerpo cambió y el nombre se quedó con lo de antes (`obtenerUltimaFirma` que ya devuelve todas).
- **Verbo genérico** que no dice nada del dominio: `procesar`, `gestionar`, `manejar`, `handle`, `doX`, `ejecutar`.
- **Nombre por consumidor o por posición**, no por naturaleza: `datosParaElPdf`, `paso2`, `auxiliar` (para campos de records → `k-code-quality-estructura` `clases.md` «Nombrar los campos por su naturaleza»).
- **Mismo concepto, dos palabras**: `Alumno…` en unas clases y `Estudiante…` en otras, `presentar` en un método y `registrar` en su hermano para la misma acción; se unifica con la palabra que ya usa el dueño del concepto.
- **Clase cuyo nombre se queda corto o largo**: todos sus métodos cumplen una función más amplia (o más estrecha) que la que dice su nombre; se renombra la clase, no se parte (→ `varias-clases.md` «Partir una clase»).

- ✅ CORRECTO: `crearYGuardarResguardo(expediente)` si crea el PDF y lo persiste (el nombre avisa del efecto)
- ❌ INCORRECTO: `getResguardo(expediente)` que genera el PDF y lo guarda en el registro (un `get` que escribe en BD)
- ❌ INCORRECTO: `procesarDocumento(doc)` (no dice si lo firma, lo valida o lo registra)

Si el nombre honesto necesita «Y» y las dos partes son tareas distintas → no se renombra, se **separa** («Separar»).

---

## Juntar: dos métodos que son lo mismo

Dos métodos se juntan en uno cuando son **partes de una misma tarea** o **la misma tarea dos veces**.

Señales:

- **Acoplamiento temporal**: todos los llamadores llaman a `A` e inmediatamente a `B`, en ese orden, y llamar a uno sin el otro deja un estado inválido.
- **Uno pasa al otro su estado intermedio** y nadie más usa ese intermedio (`prepararX` devuelve algo que solo consume `completarX`).
- **Duplicado semántico**: dos métodos con nombres distintos que calculan lo mismo (uno con stream, otro con bucle); se queda el del dueño del concepto (→ `k-code-quality-estructura` `metodos.md` «¿Hace falta el método?»).
- **Partido sin motivo**: un método que solo existe porque otro pasó de cierto tamaño, sin nombrar ningún concepto (`validarParte1`, `validarParte2`).

**MUST NOT** juntarse:

- Métodos que se trocearon **por cosa** (`exportarPdf`, `exportarCsv`): eso es correcto (→ `k-code-quality-estructura` `metodos.md` «Trocear por cosa, no por fase»).
- Si el método resultante necesita un parámetro booleano o un `switch` para decidir qué mitad ejecuta: eso es separar mal al revés.
- Si el resultado supera los límites de tamaño o CC (→ `k-code-quality-estructura` `metodos.md` «Tamaño y número de parámetros», «Complejidad ciclomática y CRAP»).

- ✅ CORRECTO: `registrarEntrada(expediente)` que crea el asiento y le asigna número, cuando antes eran `crearAsiento` + `numerarAsiento` llamados siempre seguidos
- ❌ INCORRECTO: `exportar(doc, boolean esPdf)` como fusión de `exportarPdf` y `exportarCsv` (un booleano que elige la mitad)

---

## Separar: un método que hace dos cosas

Un método se separa cuando contiene **tareas distintas**: se pueden describir por separado y cambiar una no obliga a tocar la otra.
La regla base → `k-code-quality-estructura` `metodos.md` «Responsabilidad única» y «Cálculo puro y efectos secundarios»; aquí, las señales para detectarlo.

Señales:

- El nombre honesto lleva «Y» uniendo dos verbos sin relación (`validarYEnviarCorreo`).
- **Consulta que modifica**: devuelve un valor y además cambia estado; se separa en una consulta y una orden.
- **Parámetro booleano o enum que elige la ruta**: cada valor es un método distinto.
- **Bloques que no comparten variables**: dos mitades del cuerpo sin ninguna variable local en común.
- **Un comentario que dice qué hace un bloque** dentro del método (`// calcular el plazo`): ese texto es el nombre del método que falta (→ `k-code-quality-estilo` `comentarios.md` «El código se explica solo»).
- **Llamadores que usan solo una parte**: unos ignoran el resultado y otros el efecto.

Al separar, el público sigue contando la historia entera (→ `k-code-quality-estructura` `metodos.md` «El método público cuenta la historia entera»).
Si las variables locales están tan entrelazadas que cada trozo necesitaría media docena de parámetros, el algoritmo entero va a una clase colaboradora nombrada por la operación, con esas variables como campos (→ `k-code-quality-estructura` `clases.md` «Clases colaboradoras»).
Si una de las partes no es la función de la clase, no se queda como privado: sale de la clase (→ `varias-clases.md` «Mover un método o un campo de clase»).

- ✅ CORRECTO: `calcularPlazo(expediente)` devuelve la fecha; `fijarPlazo(expediente, fecha)` la asigna
- ❌ INCORRECTO: `calcularPlazo(expediente)` que devuelve la fecha y de paso hace `expediente.setFechaLimite(...)` (consulta que modifica)
- ❌ INCORRECTO: `notificar(expediente, boolean porCorreo)` (el booleano elige entre dos métodos)

---

## Quitar un método que no aporta

Un método sobra cuando su nombre no explica nada que no diga ya su cuerpo o su llamador:

- **Inlinear** el que solo reenvía sus parámetros o cuyo nombre no dice más que su cuerpo (→ `k-code-quality-estructura` `metodos.md` «Extraer solo lo que aporta»).
- **Borrar** el que no tiene ninguna referencia.
  **MUST** comprobar antes que no se llama por nombre desde XML o por reflexión (→ `SKILL.md` §3).
