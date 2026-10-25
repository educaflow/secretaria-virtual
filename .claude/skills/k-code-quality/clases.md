# Calidad de clases

## Índice

- SOLID
- Composición frente a herencia
- Clases colaboradoras
- Coherencia entre interfaz e implementación
- DTOs y records
- Utilidades sin estado
- Checklist de referencia rápida

---

## SOLID

- **S — SRP**:
  - ✅ CORRECTO: un `*ServiceImpl` con una única responsabilidad (gestionar el ciclo de vida de una entidad); un algoritmo cohesivo ajeno a esa responsabilidad se extrae a una clase colaboradora aunque tenga un solo llamador (→ «Clases colaboradoras»)
  - ❌ INCORRECTO: lógica de dominio mezclada con infraestructura (E/S, persistencia, formato de presentación), o un propósito que no cabe en una frase (dividir en clases enfocadas)
- **O — OCP**:
  - ✅ CORRECTO: el tipo de la entidad es una jerarquía con el comportamiento en cada subclase
  - ❌ INCORRECTO: un `switch`/`if-else` sobre el tipo de una entidad que crece con cada caso nuevo (cada tipo nuevo reabre un método que ya funcionaba)
- **L — LSP**:
  - ❌ INCORRECTO: subtipos que lanzan excepciones no declaradas, o dejan vacíos métodos heredados (jerarquía que debería ser una interfaz)
- **I — ISP**: qué declara una interfaz `*Service` → `k-sistemas/servicios.md` «Estructura de la interfaz».
  - ✅ CORRECTO: una interfaz pequeña que todos sus consumidores usan entera
  - ❌ INCORRECTO: interfaces "gordas" que obligan a implementaciones vacías o cuyos consumidores solo usan un subconjunto (dividirla)
- **D — DIP**: los servicios siempre se inyectan como interfaz (`@Inject MiEntidadService service`), nunca como `MiEntidadServiceImpl`; quién hace el binding → `proyecto.md` «DI y módulos Guice».
  - ✅ CORRECTO: `Beans.get(MiEntidadService.class)` donde no llega la inyección (sigue resolviendo por interfaz y no cuenta como dependencia cableada)
  - ❌ INCORRECTO: `new MiEntidadServiceImpl(...)` o inyección del tipo concreto (depender de la interfaz e inyectarla)

---

## Composición frente a herencia

- Prefiere delegar en un colaborador inyectado o construido a extender una clase.
- Violación: una jerarquía propia, creada solo para reutilizar código, con más niveles de los permitidos (**LIMIT**: 2 niveles), o una clase base con métodos que solo usan algunas subclases.
  Corrección: extrae el código común a una clase colaboradora y que cada clase delegue en ella.
- Las jerarquías que impone Axelor o el motor de expedientes son puntos de extensión del framework y **MUST NOT** marcarse como violación: subclases de `Expediente`, `DefaultModelService`, `PhaseEventManagerImpl`, `StateEventValidatorImpl`, `AxelorModule`.

---

## Clases colaboradoras

- Un algoritmo cohesivo y autocontenido que no es la responsabilidad del servicio (su descripción funcional pasa de 10 líneas, u opera sobre un subconjunto de datos bien delimitado) extráelo a una clase colaboradora, aunque hoy tenga un solo llamador: prevalece SRP.
- Excepción: si es lógica puntual y específica del servicio con un solo llamador, ni previsto otro en la misma iniciativa, déjala como método privado de ese llamador; en cuanto haya un segundo llamador, actual o previsto en la misma iniciativa, extráela → `disenyo.md` «Dónde va un método: cuatro preguntas, en este orden».
- Al extraerlo, mueve el algoritmo a la nueva clase y haz que el servicio delegue en ella; si la colaboradora no necesita inyección, aplica «Utilidades sin estado».

---

## Coherencia entre interfaz e implementación

- Las firmas de la interfaz y de los `@Override` de la implementación deben coincidir exactamente (nombre, parámetros, retorno); si divergen, alinea ambas según la descripción funcional del método.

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
- Corrección: convierte la clase en una utilidad con métodos `static`, siguiendo el patrón de `DniUtil`, `XMLUtil`, `TextUtil` del paquete `base/util/`; elimina la interfaz si existe; sustituye las referencias `@Inject` por llamadas estáticas.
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
- [ ] ¿Se respetan las fronteras entre subsistemas y la cadena Controller→Service→Repository (ver `proyecto.md` y `agent_docs/architecture-rules.md` «Categoría 2»)?
- [ ] ¿Están los efectos secundarios empujados a las fronteras (ver `metodos.md`)?
- [ ] ¿Es la lógica de negocio testeable sin montar la E/S?
