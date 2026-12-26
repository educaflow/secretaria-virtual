# Arquitectura — secretaría virtual

Descripción de **cómo está organizado** el proyecto: paquetes, responsabilidades y
casos especiales. Es documentación de **orientación** (el *qué es* y *qué hace cada
parte*), no de reglas verificables.

> **Mantener coherencia con [`architecture-rules.md`](architecture-rules.md).** Este
> fichero **describe** la arquitectura; `architecture-rules.md` **cataloga como reglas
> verificables** (decisiones estilo ADR, sin código) las invariantes de esa misma
> arquitectura (dependencias entre capas, Controller→Service→Repository,
> nomenclatura/ubicación), de las que `/developer-create-arch-tests` genera los tests ArchUnit.
> Si cambias algo aquí,
> **MUST** comprobar si hay que actualizar `architecture-rules.md`, y viceversa. Los dos
> ficheros describen la misma arquitectura desde ángulos distintos y no deben divergir.

## Paquetes principales

Todo el proyecto cuelga del paquete `com.educaflow`. Bajo él existen 6 grandes paquetes:

- `base.util` — Utilidades de bajo nivel para no repetir pequeños trozos de código.
  Ejemplos: `JsonUtil`, `MetaFileUtil`, `ActionRequestHelper`, `AllowProperties`,
  `AxelorViewUtil`, `TextUtil`, `Convert`, `DniUtil`, `ReflectionUtil`, `SecurityUtil`,
  `CryptoUtil`, `XmlUtil`. El catálogo completo de clases y sus métodos está en
  [`src/main/java/com/educaflow/base/util/CLAUDE.md`](../src/main/java/com/educaflow/base/util/CLAUDE.md).
- `base.infrastructure` — Clases completas y reutilizables en cualquier proyecto (PDF,
  validación, criptografía, autofirma, mail, mapper, etc.). El catálogo de paquetes está
  en [`src/main/java/com/educaflow/base/infrastructure/CLAUDE.md`](../src/main/java/com/educaflow/base/infrastructure/CLAUDE.md).
- `subsystem` — Subsistemas con una función completa dentro de la aplicación.
- `system` — Sistemas completos con una función completa dentro de la aplicación.
- `tramites` — Los trámites y sus tipos de expediente, con **arquitectura propia** (ver [Expedientes](#expedientes)); en `tramites/marco`, el Marco con el que se escriben los que pide alguien.
- `secretariavirtual` — Donde están los menús y las tareas de inicialización.

El mapa de capas (`base/util ← base/infrastructure ← subsystem ← system ← secretariavirtual`)
y la convención de nombres por elemento (Controller/Service/Repository/Module/DTO) son la
base de las reglas verificables: el detalle canónico vive en
[`architecture-rules.md`](architecture-rules.md).
`tramites` **no aparece en ese mapa**: al ser paquete exento no se le aplica la estratificación (ver [Expedientes](#expedientes)).

## Sistemas y subsistemas

Un sistema y un subsistema siguen **exactamente la misma estructura** interna. La
diferencia es de **dependencias**:

- De un **sistema** no depende nadie.
- De un **subsistema** sí depende alguien: puede depender de él un sistema u otro subsistema.
- **No puede haber relaciones cíclicas** entre ellos.

Los **datos son privados** de la unidad que declara la entidad en su XML de dominio: un sistema/subsistema o un trámite (la entidad de un tipo de expediente es de su trámite, aunque se genere en `subsystem/expedientes`).
Solo esa unidad usa su repositorio (en un sistema/subsistema, desde sus servicios) y solo ella crea un `JpaRepository` sobre la entidad; las demás piden los datos a uno de sus servicios (reglas C26 y C27 de [`architecture-rules.md`](architecture-rules.md)).

## Expedientes

Los expedientes son la parte más importante de la secretaría virtual y la más compleja;
por ello siguen una **arquitectura diferente** al resto de la aplicación.

> **Deuda documental reconocida.** La arquitectura de expedientes **no** se describe en este fichero.
> Su fuente de verdad son los skills `k-tramite` (el trámite), `developer-create-expediente` (los tipos de expediente
> que se escriben con un `Tramite.kt`) y `k-tipo-expediente` (los escritos a mano, sin él: todo lo que hay
> bajo su carpeta de versión `tramites/<tramite>/<vN>/`: máquina de estados por fases, `PhaseEventManager`,
> `StateEventValidator`, modelo, vistas preprocesadas y documentos PDF); consúltalos antes de tocar
> `subsystem/expedientes`, `subsystem/tramitador` o `tramites/**`.
>
> Esta arquitectura propia es exactamente el motivo por el que [`architecture-rules.md`](architecture-rules.md)
> declara `..expedientes..` y `..tramites..` **paquetes exentos** de sus reglas, salvo de las que dicen expresamente que se les aplican.
> `subsystem/tramitador` **no** es exento: se le aplican todas.
>
> **Dos subsistemas, no uno.** El dominio del expediente (`subsystem/expedientes`: entidades, persistencia y datos
> iniciales) y el motor de tramitación (`subsystem/tramitador`: la máquina de estados y el servicio y los
> controladores que la mueven) son subsistemas hermanos, y la dependencia tiene un solo sentido:
> `tramites → subsystem/tramitador → subsystem/expedientes`.
> Dos reglas lo verifican, las dos levantando la exención donde hace falta:
> **C25**, que prohíbe que el dominio dependa del tramitador —con las entidades generadas de `..db..` dentro del
> sujeto, porque es por ahí por donde el ciclo entra: las entidades de todos los tipos de expediente se generan en
> `com.educaflow.subsystem.expedientes.db`, así que un `<extra-code-model>` que llame al motor acopla el dominio entero—,
> y **C24**, que dentro del tramitador prohíbe que el motor dependa de su servicio o de sus controladores.
>
> **El Marco de los trámites.** `tramites/marco` sirve para programar un trámite escribiendo un solo fichero, `Tramite.kt`.
> Lo lee como un dato, el guion; de él genera las clases de fase, los validadores y las pantallas que busca el motor, y cuando alguien pulsa un botón es el único que firma, registra, avisa y da accesos.
> Lo generado **MUST NOT** editarse a mano.
> Los trámites que abre el centro de oficio quedan fuera del Marco, por decisión del dueño, y se escriben a mano.
>
> En su raíz están las tres entradas: la clase de la que hereda todo `Tramite`, el controlador que llaman las pantallas y el generador que lanza Gradle.
> Lo demás está en seis carpetas:
> - `vocabulario` — lo que se nombra en todas partes: quién, cuándo, qué avisos, qué reglas.
> - `guion` — lo que dice el trámite, guardado como un dato.
> - `bloques` — las palabras que se pueden escribir dentro de cada `{ }`.
> - `comprobacion` — que el trámite esté bien escrito; en `comprobacion/alcompilar`, lo que solo se puede mirar al compilar.
> - `ejecucion` — lo que pasa con un expediente de verdad.
> - `generacion` — los ficheros que se escriben solos.
>
> La dirección de dependencias es `tramites/<tipo> → tramites/marco → tramites/shared → subsystem → base`.
> La hacen cumplir tres reglas de [`architecture-rules.md`](architecture-rules.md):
> - **C30** — las carpetas del Marco solo se usan en un sentido, y a una `internal` solo entra la carpeta que la contiene.
> - **C31** — un trámite solo usa del Marco lo que es para quien escribe trámites.
> - **C32** — el Marco no conoce ningún trámite concreto, ni `tramites/shared` conoce el Marco.
>
> Las decisiones que lo sostienen, y por qué:
> - **Un Marco, y no clases compartidas.** En cada trámite escrito a mano se mezclaban sus pasos con firmar, registrar o dar accesos; sacarlo a clases compartidas («actos» y «operaciones») se probó y se descartó, porque quien programaba seguía encadenándolo a mano.
> - **Seis carpetas y tres entradas en la raíz, con las dependencias en un solo sentido.** La carpeta dice para qué es cada cosa, y se puede leer una sin conocer las que la usan.
> - **El trámite tiene un guion; no es un guion.** Quien hereda de `TramiteConSolicitud` solo encuentra las palabras que puede escribir.
> - **Lo que se escribe, lo que se guarda y lo que se ejecuta son clases distintas** (`bloques`, `guion` y `ejecucion`). Un dato que no hace nada se puede comprobar, dibujar y contar sin ejecutar el trámite.
> - **Las carpetas las hacen cumplir reglas de ArchUnit.** El `internal` de Kotlin no impide nada entre clases que se compilan juntas.
>
> Cómo está hecho por dentro y dónde se añade cada cosa: [`src/main/java/com/educaflow/tramites/marco/CLAUDE.md`](../src/main/java/com/educaflow/tramites/marco/CLAUDE.md).
>
> **Invariante normativa del motor.** `subsystem/tramitador` es **solo el motor de tramitación** y **MUST** mantenerse lo más pequeño posible: todo lo que se le añade lo heredan todos los tipos de expediente.
> Lo que un expediente concreto necesita para implementarse **MUST NOT** ir ahí — si lo comparten varios tipos va a `tramites/marco/`, si es parte de cómo se escribe o se tramita un `Tramite.kt`, o a `tramites/shared/`, si no; y a su carpeta de versión si es de uno solo.
> La regla completa (dónde va cada cosa, las señales de que una pieza no es del motor, la dirección de dependencias y cuándo sí es legítimo ampliarlo) está en [`src/main/java/com/educaflow/subsystem/tramitador/CLAUDE.md`](../src/main/java/com/educaflow/subsystem/tramitador/CLAUDE.md), qué entra en el dominio en [`src/main/java/com/educaflow/subsystem/expedientes/CLAUDE.md`](../src/main/java/com/educaflow/subsystem/expedientes/CLAUDE.md), y el criterio de entrada al común de trámites en [`src/main/java/com/educaflow/tramites/shared/CLAUDE.md`](../src/main/java/com/educaflow/tramites/shared/CLAUDE.md).
>
> **Deuda pendiente**: el resto de la estructura interna de los dos subsistemas no la cubre ningún
> skill. Al documentarla, **MUST NOT** enumerar clases ni paquetes concretos —eso se deriva del código—:
> descríbela solo si aporta invariantes normativas, y en ese caso valora catalogarlas en
> `architecture-rules.md` levantando la exención.
