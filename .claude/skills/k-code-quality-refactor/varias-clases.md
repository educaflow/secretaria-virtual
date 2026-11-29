# Refactorizaciones entre varias clases

Cambios que redistribuyen métodos y campos entre clases para que el nombre de cada clase diga qué hace.
La pregunta de todas → `SKILL.md` §1: ¿el nombre de la clase ayuda a entender qué hace?, y para cada método, ¿esto es *<nombre de la clase>*?

## Índice

- Mover un método o un campo de clase
- Mover una clase de paquete
- Partir una clase
- Unir dos clases
- Recomponer varias clases
- Introducir una abstracción que falta
- Quitar una clase que no aporta
- Límites comunes

---

## Mover un método o un campo de clase

Se mueve cuando, tras moverlo, **origen y destino se describen en una frase más corta y más exacta** que antes.
El criterio de a dónde va es `k-code-quality-disenyo` `disenyo.md` «Dónde va un método: cuatro preguntas, en este orden»: **MUST** aplicarse antes de proponer el movimiento, y con él la advertencia sobre la envidia de datos (leer datos de otro objeto no basta para moverlo).

Señales para detectar candidatos:

- El método no cumple la función que dice el nombre de su clase, y otra clase existente sí lo describe.
- Un método no usa ningún campo ni colaborador de su clase y es una primitiva del concepto de otra (pregunta 2).
- Una pieza genérica (`base`, un `*Util` de `subsystem`) tiene un método que solo tiene sentido para un llamador concreto (pregunta 3: baja a su llamador).
- El mismo privado está copiado en dos clases (pregunta 4: sube a la carpeta de su propósito).
- Un **campo** solo lo leen y escriben métodos de otra clase: el campo va con ellos.
- Un método está en la capa equivocada de la arquitectura (lógica de dominio en un controlador, consulta del motor en un trámite): ver `agent_docs/architecture.md`.

- ✅ CORRECTO: `estaFirmadoPorTodos()` sale de un `*PhaseEventManagerImpl` a `DocumentoPdf` si cualquier llamador lo querría igual (identidad del concepto)
- ❌ INCORRECTO: mover `getFechaUltimaFirma` a `DocumentoPdf` porque solo lee sus datos (es la decisión de un llamador: `disenyo.md` pregunta 3)

---

## Mover una clase de paquete

El paquete también es un nombre: dice el propósito de lo que contiene.
Una clase se mueve de paquete cuando su función no es el propósito de la carpeta donde está.

Señales:

- La clase está junto a un helper que ya existía cerca, no junto a lo que comparte su propósito (→ `k-code-quality-disenyo` `disenyo.md` «Dónde va un método», pregunta 4).
- La usan sobre todo clases de otro paquete, y ninguna del suyo.
- Su paquete es de un trámite concreto y la usan varios: sube a `tramites/actos/` si es una operación que invocan los `trigger*`, a `tramites/operaciones/` si es pegamento de bajo nivel para los actos, a `tramites/shared/<propósito>/` si es modelo o panel; al revés, una pieza de `actos`, `operaciones` o `shared` que solo usa un trámite baja a su carpeta.

Dónde va cada cosa lo fijan `agent_docs/architecture.md` y los `CLAUDE.md` de `subsystem/tramitador`, `subsystem/expedientes`, `tramites/actos`, `tramites/operaciones` y `tramites/shared`: **MUST** leerse antes de proponer el destino.

---

## Partir una clase

El nombre de una clase define su función, y **cada** método **MUST** cumplir esa función.
Una clase se parte cuando algunos de sus métodos hacen otra cosa que la que dice su nombre: esos métodos salen de ella.
Que los métodos se llamen o no entre sí no decide nada: un método que llama a otro de la clase también sale si no cumple la función del nombre.

Para cada método, pregúntate: ¿esto es *<nombre de la clase>*?

- Sí → se queda.
- No, y hay otra clase cuyo nombre sí lo describe → se mueve a ella («Mover un método o un campo de clase»).
- No, y varios de ellos cumplen juntos otra función → van a una clase nueva **nombrada por esa función** (→ `k-code-quality-estructura` `clases.md` «Clases colaboradoras» y SRP).

Señales:

- Para describir lo que hace la clase hay que añadir «y además…» a lo que dice su nombre.
- Prefijos o sufijos repetidos ajenos al nombre de la clase (`firma*`, `*Correo` en un `MatriculaServiceImpl`): suelen nombrar la clase que falta.
- **Nombre que no define ninguna función**: `<Entidad>Helper`, `<Entidad>Manager`, `<Entidad>Common`, `<Entidad>Support`. Sin función en el nombre no hay contra qué comparar cada método, y la clase acaba siendo un cajón de sastre: se parte o se recompone («Recomponer varias clases») hasta que cada trozo tenga un nombre con función.
  Quedan fuera los nombres que fija una convención del proyecto, como el `<Code>Util` de un tipo de expediente (→ `k-tipo-expediente`) y, en `tramites/actos` y `tramites/operaciones`, los sufijos `Actos` (actos), `Expediente` (pasos del expediente) y `Operaciones`: son el patrón declarado de esas capas (`tramites/actos/CLAUDE.md`, `tramites/operaciones/CLAUDE.md`).

Si todos los métodos cumplen una función más amplia que el nombre, el problema es el nombre: se renombra la clase (→ `una-clase.md` «Renombrar»), no se parte.

- ✅ CORRECTO: `GeneradorResguardo` con métodos que construyen, rellenan y firman el PDF del resguardo (todos son generar el resguardo)
- ❌ INCORRECTO: `GeneradorResguardo` con además `enviarResguardoPorCorreo` (enviar no es generar: va a la clase que notifica)

---

## Unir dos clases

Dos clases se unen en una cuando **cumplen el mismo cometido** aunque se llamen distinto: describir lo que hace cada una da la misma frase.
Tener dos deja dos sitios donde buscar y dos donde cambiar lo mismo, y el siguiente que llega añade el método en cualquiera de las dos.

Señales:

- Sus nombres son sinónimos del mismo concepto (`FirmaHelper` y `FirmanteUtil`, `GestorPlazos` y `PlazoService`).
- Los llamadores usan una u otra para lo mismo según quién escribió el código.
- Métodos de una tienen su casi gemelo en la otra (→ `una-clase.md` «Juntar»).

Al unir:

- Se queda la clase cuyo nombre describe mejor el cometido, o la del dueño del concepto; la otra desaparece y sus llamadores pasan a la que queda.
- Los métodos duplicados entre las dos se juntan en uno.
- La clase resultante **MUST** seguir cumpliendo «Partir una clase»: cada método es lo que dice su nombre.

**MUST NOT** unirse clases que se parecen pero cumplen cometidos distintos: el parecido de nombre no basta.

- ✅ CORRECTO: `FirmaHelper` y `FirmanteUtil` del mismo paquete, ambas para «quién debe firmar un documento» → una sola `Firmantes`
- ❌ INCORRECTO: unir `GeneradorResguardo` y `ValidadorResguardo` porque los dos tratan el resguardo (generar y validar son cometidos distintos)

---

## Recomponer varias clases

A veces ningún movimiento suelto arregla el problema: varias clases mezclan entre ellas varias funciones, y ninguna tiene un nombre que diga lo que hace.
Entonces se **recomponen**: se toman sus métodos y se redistribuyen en clases nuevas, cada una con una función coherente y un nombre que la dice.

Señales:

- Un grupo de clases que siempre se usan juntas y en el que cada una tiene «un poco de todo» (`ExpedienteHelper`, `ExpedienteUtil`, `ExpedienteSupport`).
- Para saber dónde está un método hay que abrirlas todas, porque el nombre de ninguna lo predice.
- Partir cada clase por separado daría clases que luego habría que unir entre sí.

Pasos:

1. Lista todos los métodos y campos de las clases implicadas.
2. Escribe para cada método, en una frase, la función que cumple (no la clase donde está).
3. Agrupa los métodos por función.
4. Nombra cada grupo por su función: ese nombre es la clase; si un grupo no admite un nombre honesto y corto, no es un grupo, repártelo.
5. Comprueba cada clase resultante con «Partir una clase» y cada pareja con «Unir dos clases».
6. Coloca cada clase según «Mover un método o un campo de clase» (dueño del concepto, carpeta de su propósito).

Se recompone solo si **el resultado tiene menos clases o nombres más exactos** que el origen; si solo cambia los nombres de sitio, no compensa.

- ✅ CORRECTO: `ExpedienteHelper` + `ExpedienteUtil` (cada una con plazos, firmas y estados mezclados) → `PlazosExpediente`, `FirmasExpediente` y los métodos de estado al motor, donde ya está `ExpedienteUtil.getState`
- ❌ INCORRECTO: `ExpedienteHelper` + `ExpedienteUtil` → `ExpedienteHelperA` y `ExpedienteHelperB` con los métodos repartidos por tamaño (los nombres siguen sin decir qué hacen)

---

## Introducir una abstracción que falta

A veces el problema no es que una pieza esté mal nombrada o mal colocada, sino que **falta una pieza**: el código maneja un concepto del dominio que no tiene nombre, y por eso está repartido entre varias clases.
Es la refactorización más difícil de decidir y la que más fácil empeora el código: va contra la máxima de `k-code-quality` (la repetición pequeña gana a la abstracción).

Señales de que falta un concepto:

- La misma palabra del dominio aparece en métodos de varias clases que no la tienen en su nombre (`calcularPlazo…`, `plazoVencido…`, `ampliarPlazo…` repartidos por tres servicios).
- La misma decisión o clasificación está repetida en varios sitios (→ `k-code-quality-disenyo` `disenyo.md` «Una decisión con varios dueños»).
- Explicar cómo se usa exige «acuérdate de hacer también X e Y» (→ `k-code-quality-disenyo` `disenyo.md` «La prueba del segundo desarrollador»).
- Unos datos y las reglas que los tratan viajan siempre juntos sin una clase que los agrupe.

Se introduce **solo si pasa las cuatro pruebas**:

1. **Nombre del dominio**: tiene un nombre honesto y corto que un experto del negocio reconocería; un `Helper`, `Manager`, `Processor` o `Util` genérico no cuenta.
2. **Usos reales**: hoy hay al menos dos sitios que la usarían; «por si mañana» no cuenta (→ `k-code-quality-estructura` `metodos.md` «Pocos casos: un método lineal por caso»).
3. **Menos que recordar**: tras introducirla, explicar el código exige recordar menos cosas, no tener más piezas.
4. **Sin precedente contrario**: las clases hermanas no resuelven lo mismo sin ella.

En la duda, **MUST NOT** introducirse: una abstracción de más cuesta más que la repetición que evita.

Al introducirla:

- Se reúnen en ella los métodos que operan sobre el concepto («Recomponer varias clases»), y se coloca según «Mover un método o un campo de clase».
- Si ninguna receta ni patrón del proyecto la cubre, **MUST** declararse como patrón nuevo (→ `k-code-quality-disenyo` `disenyo.md` «Inventar un patrón sin declararlo»).

- ✅ CORRECTO: `PlazoExpediente`, que reúne calcular, comprobar si venció y ampliar el plazo, antes repartidos en tres servicios que repetían la regla de días hábiles
- ❌ INCORRECTO: `ExpedienteProcessor` con una interfaz y una implementación para dos llamadas que hoy solo hace un trámite (nombre genérico, un solo uso)

---

## Quitar una clase que no aporta

Lo inverso de introducir una abstracción: una clase sobra cuando su nombre no explica nada que no diga ya la clase en la que delega.

Señales:

- **Intermediaria**: casi todos sus métodos solo reenvían a otra clase; los llamadores pasan a usar la de destino.
- **Interfaz con una sola implementación** que no exige ninguna convención y que nadie sustituye (ni en los tests): se queda la clase.
- **Jerarquía con un solo hijo**, o una clase base que solo usa una subclase: se funden (→ `k-code-quality-estructura` `clases.md` «Composición frente a herencia»).
- **Clase con un único método estático** que solo llama un sitio: el método vuelve a su llamador como privado (→ `k-code-quality-disenyo` `disenyo.md` «Dónde va un método», pregunta 3).

**MUST NOT** quitarse lo que exige una convención del proyecto o del framework, aunque hoy tenga una sola implementación: la pareja `*Service`/`*ServiceImpl` (→ `k-sistemas`), los puntos de extensión del motor (`PhaseEventManager`, `StateEventValidator`) ni los bindings de Guice (→ `k-guice`).

- ✅ CORRECTO: quitar `PlazoFacade`, cuyos tres métodos solo llaman a `PlazoExpediente`, y que los llamadores usen `PlazoExpediente`
- ❌ INCORRECTO: quitar `MatriculaService` porque solo tiene `MatriculaServiceImpl` (la pareja la exige `ModelServiceFactory`)

---

## Límites comunes

Aplican a todas las refactorizaciones de este fichero:

- **MUST NOT** llevarse hacia `subsystem/tramitador` lo que necesita un expediente concreto (`CLAUDE.md` §Arquitectura: el motor es lo más pequeño posible).
- **MUST NOT** ir en contra de la dirección de dependencias `tramites → subsystem/tramitador → subsystem/expedientes`, ni unir clases de sistemas o subsistemas distintos si eso crea una dependencia no permitida; en ese caso la que sobra pasa a usar la del dueño, si la dirección lo permite, o se deja.
- **MUST NOT** tocarse una entidad generada: se cambia su `domains.xml` (→ `k-sistemas`), no la clase de `build/src-gen`.
- **MUST NOT** partirse ni recomponerse un `*ServiceImpl`, un `*Controller` ni un `PhaseEventManagerImpl` en contra de la estructura que fijan `k-sistemas` y `k-tipo-expediente`: la colaboradora sale del servicio, el servicio se queda.
