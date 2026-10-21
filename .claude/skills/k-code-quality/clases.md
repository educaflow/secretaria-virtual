# Calidad de clases

## SOLID

- **S — SRP**: una clase debe tener una única razón para cambiar; si hace A y B, y A puede cambiar por motivos distintos a B, son dos clases.
  - ✅ CORRECTO: un `*ServiceImpl` con una única responsabilidad (gestionar el ciclo de vida de una entidad); un algoritmo complejo y cohesivo que nada tiene que ver con ese ciclo de vida se extrae a una clase colaboradora (§"Clases colaboradoras")
  - ❌ INCORRECTO: lógica de dominio mezclada con infraestructura (E/S, persistencia, formato de presentación) (varias razones no relacionadas para modificar el mismo fichero: dividir en clases enfocadas, cada una con un propósito único)
  - ❌ INCORRECTO: no se puede describir el propósito de la clase en una sola frase (son dos clases)
- **O — OCP**: no añadir `if (tipo == X)` ni `switch (tipo)` en métodos existentes para manejar nuevos casos; añadir el comportamiento con clases nuevas y composición, no con condicionales.
  - ✅ CORRECTO: el tipo de la entidad es una jerarquía con el comportamiento en cada subclase
  - ❌ INCORRECTO: cadenas de `switch`/`if-else` que crecen con cada caso nuevo (añadir un comportamiento nuevo obliga a modificar código existente)
  - ❌ INCORRECTO: un `switch` sobre el tipo de una entidad para ejecutar lógica diferente (valorar si ese tipo debería ser una jerarquía con el comportamiento en cada subclase)
- **L — LSP**: los métodos sobreescritos no deben reducir las garantías de los métodos que sobreescriben ni lanzar excepciones que la interfaz no declara; preferir interfaces a jerarquías profundas.
  - ✅ CORRECTO: una implementación sustituye a su interfaz sin alterar el comportamiento esperado
  - ❌ INCORRECTO: subtipos que lanzan excepciones en operaciones heredadas que el tipo base no declara (rompen la sustituibilidad)
  - ❌ INCORRECTO: subtipos que dejan vacíos o ignoran métodos heredados (jerarquía profunda que debería ser una interfaz)
- **I — ISP**: una interfaz no debe tener métodos que los clientes no necesitan; si tiene muchos métodos y la mayoría de clientes solo usan unos pocos, dividirla en interfaces pequeñas y específicas.
  Qué declara una interfaz `*Service` → `k-sistemas/servicios.md` §"Estructura de la interfaz".
  - ✅ CORRECTO: una interfaz pequeña que todos sus consumidores usan entera
  - ❌ INCORRECTO: interfaces "gordas" que obligan a implementaciones vacías (dividirla)
  - ❌ INCORRECTO: consumidores que solo usan un subconjunto de la interfaz (dividirla)
- **D — DIP**: los servicios siempre se inyectan como interfaz (`@Inject MiEntidadService service`), nunca como `MiEntidadServiceImpl`; el binding lo hace `ModelServiceFactory` por convención o un `AxelorModule` cuando es necesario (cableado → `[[k-guice]]`).
  - ✅ CORRECTO: `Beans.get(MiEntidadService.class)` donde no llega la inyección (sigue resolviendo por interfaz y no cuenta como dependencia cableada)
  - ❌ INCORRECTO: `new MiEntidadServiceImpl(...)` o inyección del tipo concreto (depender de la interfaz e inyectarla)
  - ❌ INCORRECTO: dependencias cableadas en el código en vez de inyectadas (depender de la interfaz e inyectarla)

---

## Composición frente a herencia

- Prefiere tipos pequeños y enfocados que se compongan entre sí, en lugar de árboles de herencia profundos: antes de extender una clase, pregúntate si el mismo resultado se consigue delegando en un colaborador inyectado o construido.
- Violación: una jerarquía propia de tres o más niveles creada solo para reutilizar código, o una clase base con métodos que solo usan algunas subclases.
  Corrección: extraer el código común a una clase colaboradora y que cada clase delegue en ella.
- Las jerarquías que impone Axelor o el motor de expedientes son puntos de extensión del framework y **MUST NOT** marcarse como violación: subclases de `Expediente`, `DefaultModelService`, `PhaseEventManagerImpl`, `StateEventValidatorImpl`, `AxelorModule`.

---

## Clases colaboradoras

- Si un servicio tiene un método que describe un algoritmo cohesivo y autocontenido (más de ~10 líneas de descripción funcional, o que opera sobre un subconjunto de datos bien delimitado), valorar si merece una clase colaboradora propia.
- Criterio: la merece si **ya** lo usa, o lo va a usar en la misma iniciativa, más de un llamador; si es lógica puntual y específica del servicio, no.
  Un cálculo con un solo llamador se queda con él → `disenyo.md` §"Dónde va un método".
- Cuando aplica: mover el algoritmo a una nueva clase y que el servicio original delegue en ella; si la colaboradora no necesita inyección, aplicar «Utilidades sin estado».

---

## Coherencia entre interfaz e implementación

- Las firmas de los métodos declarados en la interfaz deben coincidir exactamente en nombre, parámetros y tipo de retorno con los métodos `@Override` de la implementación; cualquier divergencia es un error.
- Corrección: alinear las firmas divergentes según la descripción funcional del método y aplicarlo en ambos sitios.

---

## DTOs y records

Un record o DTO se justifica cuando:
- Agrupa **≥ 3 campos** de fuentes distintas que viajan juntos por varias capas.
- Desacopla la capa de servicio de la capa de presentación (evita exponer la entidad JPA directamente).
- Es el contrato de retorno de una operación compleja con múltiples valores de naturaleza heterogénea.

- ❌ INCORRECTO: un DTO que solo agrupa 1–2 campos simples del mismo tipo y se usa en un único punto de llamada (eliminar el DTO y pasar los parámetros individuales en la firma del método receptor)

### Un record agrupa solo lo homogéneo

- Un record tiene **un solo objetivo**, y la prueba es el nombre: si cuesta nombrarlo, es que mezcla cosas.
- Lo que es de otra naturaleza, o solo lo necesita **uno** de los receptores, **MUST** viajar como parámetro aparte: el coste de un parámetro más es mínimo.

- ✅ CORRECTO: `record TextosInforme(String titulo, String cabecera, String pie, String resumen)` y el logotipo como `MetaFile` aparte en el único formato que lo pinta
- ❌ INCORRECTO: `record Informe(String titulo, String cabecera, String pie, String resumen, MetaFile logotipo)` (textos y un fichero juntos: ya no hay nombre que lo describa, y el fichero solo lo usa un formato)

### Nombrar los campos por su naturaleza, no por su consumidor

- El nombre de un campo de un record o DTO dice **qué es**, no **quién lo va a usar**.
- Un nombre genérico que ya existe (`titulo`, `cabecera`) se mantiene aunque hoy solo lo use un receptor.

- ✅ CORRECTO: `resumen` (cualquier formato con poco espacio lo puede usar)
- ❌ INCORRECTO: `textoTweet` (solo sirve a ese destino; un formato nuevo con la misma necesidad no querría usarlo)

---

## Utilidades sin estado

Una clase cuyas operaciones cumplen **todas** estas condiciones no debe ser un servicio inyectable (`ModelService`, `@Inject`, constructor con repositorio):

1. No accede a repositorios JPA ni a otros servicios inyectados.
2. No tiene estado (no tiene campos de instancia mutables).
3. Sus métodos solo operan sobre sus parámetros de entrada y devuelven un resultado.

- Violación: el diseño prescribe un servicio inyectable para una clase que solo hace transformaciones sobre sus argumentos (parseo, validación de formato, construcción de strings, cálculos…).
- Corrección: convertir la clase en una utilidad con métodos `static`, siguiendo el patrón de `DniUtil`, `XMLUtil`, `TextUtil` del paquete `base/util/`; eliminar la interfaz si existe; sustituir las referencias `@Inject` por llamadas estáticas.
- Las utilidades se agrupan por propósito cohesivo, una clase por propósito; **MUST NOT** crear clases `Utils` cajón de sastre donde acabe cualquier método suelto sin relación con los demás.

### Los privados de una clase inyectable no se marcan `static`

- Dentro de una clase que ya es inyectable (tiene `@Inject` o la construye Guice), los métodos privados **MUST NOT** marcarse `static` aunque hoy no usen ningún campo: el `static` es ruido para el lector y ata el método si mañana necesita el colaborador inyectado.

- ✅ CORRECTO: `private void rellenarCabecera(…)` en un helper con `@Inject ModelServiceFactory`
- ❌ INCORRECTO: `private static void rellenarCabecera(…)` en ese mismo helper (señala que no usa campos, cosa que al lector no le importa)

---

## Checklist de referencia rápida

- [ ] ¿Se puede describir el propósito de cada clase en una sola frase?
- [ ] ¿Está la lógica de negocio libre de infraestructura (E/S, formato, persistencia directa)?
- [ ] ¿Se depende de interfaces inyectadas en vez de implementaciones cableadas?
- [ ] ¿Se respetan las fronteras entre subsistemas y la cadena Controller→Service→Repository (ver `proyecto.md`)?
- [ ] ¿Están los efectos secundarios empujados a las fronteras (ver `metodos.md`)?
- [ ] ¿Es la lógica de negocio testeable sin montar la E/S?
