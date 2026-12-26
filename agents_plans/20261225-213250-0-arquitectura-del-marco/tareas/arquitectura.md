---
description: La arquitectura del Marco que implementa este plan, entera - carpetas, dependencias permitidas, a dónde va cada clase y cada función, los nombres nuevos, la API, cómo se sigue una petición, lo descartado y los riesgos.
---

> **Qué es esto.**
> Es el anexo del plan [`tareas.md`](../tareas.md): la decisión completa, con todas sus tablas.
> Las citas a `ataque-*.md` y `novato-*.md`, casi todas en el apartado 11, son los papeles del debate del que salió: no se conservan y no hacen falta para aplicarla.
> «Paso 1» a «paso 10» son los del apartado 9.3. En el plan están repartidos en ocho fases: la 1 son los pasos 1 y 2; la 2, los pasos 3 y 4; y las fases 3 a 8, los pasos 5 a 10, uno cada una.

# Arquitectura definitiva del Marco

Las citas `Guion:168` son del código de hoy: `src/main/java/com/educaflow/tramites/marco/Guion.kt`, línea 168.
Cuando la cita es de otra carpeta, se dice la ruta.

## 0. Qué se decide, en cinco frases

1. El Marco se reparte en **seis carpetas**, cada una con un trabajo, y **tres ficheros sueltos en la raíz**, que son las tres maneras de entrar en él.
2. Lo que se **escribe** en un trámite y lo que el Marco **recuerda** de él dejan de ser la misma clase: hoy `Estado` y `Documento` son las dos cosas a la vez.
3. Lo que **recuerda** deja de llamar a quien lo **ejecuta**: hoy lo hacen cada destino y cada firma. Un botón todavía sabe rellenar y vaciar sus propios campos, pero no cambia de estado, ni firma, ni registra, ni avisa.
4. Los nombres pasan a decir lo que son para alguien que no conoce el Marco.
5. No cambia nada de lo que el Marco hace, ni de lo que se guarda, ni quién puede hacer qué, y los 81 ficheros generados quedan idénticos.

## 1. La idea en un párrafo

El Marco sirve para programar un trámite escribiendo un solo fichero, `Tramite.kt`.
Ese fichero dice qué documentos tiene el trámite, por qué estados pasa y qué hace cada botón; escribirlo no hace nada todavía: solo rellena un **guion**, que es la descripción del trámite guardada como un dato.
Después, tres partes que no se conocen entre sí más de lo imprescindible leen ese guion: la **comprobación** mira que esté bien escrito, la **generación** escribe las pantallas y las clases que la aplicación necesita, y la **ejecución** hace lo que dice cuando alguien pulsa un botón.
Por eso hay una carpeta para lo que se escribe dentro de las llaves (`bloques`), otra para las palabras sueltas (`vocabulario`), otra para el dato (`guion`) y una para cada una de las tres partes que lo leen.

```
          LO QUE CORRE EN LA APLICACIÓN               │      SOLO AL COMPILAR
                                                      │
 quien escribe             quien mira                 │      la orden de Gradle
 un trámite                una pantalla               │      y los tests
      │                         │                     │            │
      ▼                         ▼                     │            ▼
 TramiteConSolicitud   BotonesDisponiblesController   │   GeneradorDeTramites       ← la raíz: las tres entradas
      │        │                │                     │            │
      │        ▼                │                     │            ▼
      │      ejecucion ◄────────┘                     │       generacion
      │          │                                    │            │
      ▼          ▼                                    │            ▼
   bloques     comprobacion ◄─────────────────────────┼── comprobacion/alcompilar
      │          │                                    │
      ▼          ▼                                    │
         guion            lo que dice el trámite, como dato
           │
           ▼
      vocabulario         quién, cuándo, qué avisos, qué reglas
```

Las flechas dicen quién usa a quién, y ninguna sube.
`TramiteConSolicitud` llama también a `ejecucion` porque es a ella a quien llaman las clases generadas.
Para que se vea la forma, el dibujo solo pone las flechas principales; todas las permitidas están en el apartado 3.

### Las palabras que hay que saber

| Palabra | Qué es |
|---|---|
| **Trámite** | Lo que se puede pedir en la secretaría: un certificado, una convalidación. Es un fichero `Tramite.kt` |
| **Expediente** | Lo que pide una persona concreta. Hay un trámite y muchos expedientes |
| **Guion** | Lo que dice un `Tramite.kt`, ya leído y guardado como dato |
| **Estado** | Dónde está un expediente: esperando el pago, esperando una firma, cerrado |
| **Fase** | Un grupo de estados seguidos, con nombre propio: la entrada, la verificación, el cierre. Es el `<fase>` del `TipoExpedienteInstance.xml`, y cada una tiene sus clases y su pantalla generadas |
| **Ficha** | `TramiteInstance.xml`: a quién va dirigido el trámite, si se puede presentar en nombre de otro y qué cargos entran en él |
| **Turno** | A quién le toca hacer algo en un estado |
| **Destino** | En qué acaba un botón: pasa a otro estado, emite un documento, devuelve la solicitud, se cierra |
| **Bloque** | Lo que se puede escribir dentro de unas llaves `{ }` |

### Qué se ejecuta cuándo

Es la duda que más se repite al leer un `Tramite.kt`, y la respuesta es una regla:

> Si la función que se escribe **recibe el expediente, o lo que alguien ha tecleado en él**, se ejecuta con cada expediente. Si no, se ejecuta **una sola vez**, cuando la aplicación lee el trámite, y solo sirve para rellenar el guion.

- Con cada expediente: `prepara { expediente -> … }`, `alCrear { … }`, `cumple("mensaje") { valor -> … }` y `cuando("en palabras") { expediente -> … }`.
- Una sola vez, al leer el trámite: `en(…) { }`, `boton(…) { }`, `pide { }`, `documento…(…) { }` y `alCompletarse { }`.
- La excepción que hay que recordar: `segun(campo) { valor -> … }` y `pideYDecide(campo) { valor -> … }` se ejecutan al leer el trámite, una vez **por cada valor posible** del campo. Ese `valor` no es lo que ha elegido nadie: es para que el guion tenga todas las ramas y se puedan comprobar.
- Al compilar, además, lo que recibe el expediente se ejecuta con **expedientes inventados**, para ver que no falla y qué campos rellena. Lo que consulte la base de datos o un servicio no se puede ensayar así, y sale como advertencia.

Esta regla **MUST** ir en `marco/CLAUDE.md`, en la documentación de `TramiteConSolicitud` y en el skill `developer-create-expediente`.

## 2. Árbol de paquetes y ficheros

Todo cuelga de `src/main/java/com/educaflow/tramites/marco/`.
Son 52 ficheros Kotlin (hoy 31) y 68 clases (hoy 57).

**Sobre «tiene demasiadas clases».**
El número sube, y es a propósito: lo que hoy no se entiende no es cuántas hay, sino que están las 57 en la misma carpeta, que ninguna dice si es para quien escribe un trámite o por dentro, y que varias hacen dos o tres trabajos.
Lo que baja es lo que hay que mirar para hacer algo: quien escribe un trámite mira la raíz, `bloques/` y `vocabulario/`; quien investiga por qué falló un botón mira `ejecucion/`; y ninguna carpeta tiene más de diez ficheros a la vista.

### Raíz: por dónde se entra

| Fichero | Qué es | ¿Público? |
|---|---|---|
| `TramiteConSolicitud.kt` | La clase de la que hereda todo `Tramite`: las palabras de primer nivel, la fase de entrada y el estado de verificación, y las cuatro funciones que llaman las clases generadas | Sí |
| `BotonesDisponiblesController.kt` | Lo que llama una pantalla al abrirse para saber qué botones enseñar | Sí, lo nombra un XML |
| `GeneradorDeTramites.kt` | La orden que busca todos los trámites y escribe sus ficheros; y lo que los tests exigen de todos ellos | No |
| `tramites.gradle` | La tarea de Gradle que lanza el fichero anterior | |
| `CLAUDE.md` | Cómo está hecho el Marco, para quien lo cambia | |

### `bloques/`: lo que se escribe dentro de cada `{ }`

| Fichero | Dentro de qué llaves | ¿Público? |
|---|---|---|
| `BloqueDeEstado.kt` | `en(…) { }`: `boton`, `sePuedeReasignar` | Sí |
| `BloqueDeBoton.kt` | `boton(…) { }`: `pide`, `prepara`, `pideYDecide` y todo lo de un destino | Sí |
| `BloqueDeDestino.kt` | `alCompletarse { }` y `alPresentarla = { }`: `vaA`, `emite`, `devuelveA`, `cierraSinDocumento`, `segun`, `si`… | Sí |
| `BloqueDeCampos.kt` | `pide { }`: `campo`, `texto`, `adjunto`, `elige`, `soloSi`, `interesado`. También `interesado { }` | Sí |
| `BloqueDeDocumento.kt` | `documento…(…) { }`: quién firma, qué anexos lleva y `alCompletarse` | Sí |

Regla para saber qué se puede escribir dentro de unas llaves:
- si dentro van **palabras nuevas del Marco**, son las de la clase `BloqueDe…` de esa tabla (`BloqueDePersona`, la de `interesado { }`, está en `BloqueDeCampos.kt`);
- `segun(…) { }` y `pideYDecide(…) { }` no traen palabras nuevas: valen las del bloque en el que están;
- las que reciben el expediente o lo tecleado (`prepara`, `alCrear`, `cumple`, `cuando("…")`) son código propio del trámite.

### `vocabulario/`: lo que se nombra en todas partes

| Fichero | Qué es | ¿Público? |
|---|---|---|
| `Quien.kt` | A quién le toca o quién puede pulsar, y cómo se comprueba que lo es (`exigeSerlo`); la persona que alguien elige | Sí |
| `Condicion.kt` | `cuando`, `cuandoNo`, `siempre`, `nunca` | Sí |
| `Aviso.kt` | Un correo y un SMS además de los que se mandan solos | Sí |
| `Reglas.kt` | `hoy()`, los plazos, las reglas sobre las personas y los tipos de fichero que se admiten: `PDF` y `PDF_O_FOTO` | Sí |
| `LecturaDeGetters.kt` | De `Expediente::getFechaPago`, el nombre del campo, su tipo y si es una casilla | No |

### `guion/`: lo que dice el trámite, como dato

| Fichero | Qué es | ¿Público? |
|---|---|---|
| `Guion.kt` | El trámite entero y las preguntas que se le pueden hacer | No |
| `EstadoDelGuion.kt` | Un estado: a quién le toca, qué se lee en él y qué botones tiene | No |
| `Boton.kt` | Un botón: quién lo pulsa, qué pide, qué calcula y en qué acaba. Y los nombres que comparten el servidor y la pantalla: `FIRMAR`, `BACK`, `leToca`… | No |
| `CampoPedido.kt` | Un campo que pide un botón: cuándo se pide, si es obligatorio y con qué reglas | No |
| `Destino.kt` | Las diez maneras de acabar, como datos | Solo el nombre del tipo |
| `Documento.kt` | Un documento, de qué clase es y en qué campos de la entidad se guarda | Solo el nombre del tipo |
| `Firma.kt` | Las tres maneras de firmar, como datos | No |
| `EstadosQueEsperanFirma.kt` | Los estados que nadie escribe: los pone el Marco por cada firma que hay que esperar | No |
| `PlantillaDePdf.kt` | Qué campos del expediente imprime una plantilla | No |
| `LineaEnElFichero.kt` | En qué línea de `Tramite.kt` está escrito algo, para los mensajes | No |

### `comprobacion/`: que el trámite esté bien escrito

**Qué va aquí y qué va en `alcompilar/`:**
- `comprobacion/` solo **lee**: el guion y las plantillas de los PDF, que viajan con la aplicación. Por eso corre también en ella.
- `comprobacion/alcompilar/` lee los **ficheros fuente** del trámite, **o ejecuta su código** con expedientes inventados. Nunca corre en la aplicación.

| Fichero | Qué es | ¿Público? |
|---|---|---|
| `ComprobacionDelGuion.kt` | **La puerta.** Lee el guion y dice lo que está mal. Se ejecuta al compilar y también en la aplicación, la primera vez que se da de alta un expediente de cada trámite | No |
| `MapaDelTramite.kt` | De cada estado, a cuáles se puede ir y en qué casos | No |
| `SalidasDelBoton.kt` | Todos los sitios en los que puede acabar un botón, sin ejecutar nada | No |
| `ValoresPosibles.kt` | Qué valores puede tener todavía un campo cuando se llega a un sitio | No |
| `internal/ComprobacionDeEstados.kt` | Estados sin escribir, a los que no se llega o de los que no se sale | No |
| `internal/ComprobacionDeDocumentos.kt` | Documentos que nadie firma o nadie emite, columnas que les faltan, plantillas mal escritas | No |
| `internal/ComprobacionDeCamposPedidos.kt` | Campos que no se pueden pedir, reglas mal usadas, adjuntos que no van en ningún documento, motivos de devolución que no se enseñan | No |

### `comprobacion/alcompilar/`: lo que necesita los ficheros fuente o ejecutar el código del trámite

Nunca se ejecuta en la aplicación.

| Fichero | Qué es | ¿Público? |
|---|---|---|
| `ComprobacionAlCompilar.kt` | **La puerta.** Junta `ComprobacionDelGuion` y las de `internal/` | No |
| `PanelesEscritosAMano.kt` | Qué campos hay en los paneles que el trámite escribe a mano en su `views.xml` | No |
| `internal/ComprobacionDeCamposVacios.kt` | Si por algún camino se llega a usar un campo que nadie ha rellenado. Para saber qué rellena un `prepara`, lo prueba con expedientes inventados. Del mismo recorrido salen dos fallos más: los botones que nunca se podrían pulsar y las ramas con `aquiNoSeLlega()` a las que sí se llega | No |
| `internal/ComprobacionDePaneles.kt` | Que la pantalla deje rellenar lo que se pide y exija lo mismo que el servidor | No |
| `internal/ComprobacionDeAvisos.kt` | Que por correo no se le mande a quien solicita algo que no es para él | No |
| `internal/ComprobacionDeFichaYCodigo.kt` | Que la ficha (`TramiteInstance.xml`) diga lo mismo que `Tramite.kt`, y que el código no use lo prohibido | No |
| `internal/EnsayoDelCodigo.kt` | Ejecuta las reglas, los cálculos y los PDF con expedientes inventados | No |
| `internal/ExpedientesInventados.kt` | Los fabrica, y prueba con ellos qué campos rellena un cálculo | No |

### `ejecucion/`: lo que pasa con un expediente de verdad

| Fichero | Qué es | ¿Público? |
|---|---|---|
| `EjecucionDelTramite.kt` | **La puerta.** Las cuatro cosas que pide la aplicación: dar de alta, atender un botón, decir sus reglas y recibir una firma | No |
| `BotonesDisponibles.kt` | Qué puede pulsar quien está mirando la pantalla | No |
| `HistorialDelExpediente.kt` | Lo que solo se sabe mirando por dónde ha pasado: dónde se emitió un documento, a dónde se vuelve si no se firma, quién lo pulsó, qué día se presentó | No |
| `internal/PermisoParaPulsar.kt` | Si alguien puede pulsar un botón ahora. **Es la única guarda**: la usan los dos primeros | No |
| `internal/EjecucionDelBoton.kt` | Lo que se hace al pulsar un botón, en orden, y el `when` que hace cada destino | No |
| `internal/EmisionDeDocumentos.kt` | Lo que hace la palabra `emite`: dibujar un documento, pasarlo por sus firmas, si las tiene, registrarlo y decir a dónde va el expediente después | No |
| `internal/RespuestaDeLaBandeja.kt` | Alguien ha firmado, o se ha negado, en su bandeja de firmas | No |
| `internal/FirmasRegistroYAvisos.kt` | Lo único que habla con las firmas, el registro, los correos y los permisos de acceso | No |

### `generacion/`: los ficheros que se escriben solos

Nunca se ejecuta en la aplicación.

| Fichero | Qué es | ¿Público? |
|---|---|---|
| `FicherosGenerados.kt` | **La puerta.** Qué ficheros salen de un guion, si están al día, y escribirlos | No |
| `internal/ClasesDeFase.kt` | Las clases que busca el motor de tramitación | No |
| `internal/PantallasDeFase.kt` | El `views.xml` de cada fase | No |
| `internal/CampoEnPantalla.kt` | Un campo de esas pantallas | No |
| `internal/DiagramaDeEstados.kt` | `estados.puml` | No |
| `internal/RecorridoEnFrases.kt` | `recorrido.txt`: el trámite contado con palabras | No |

### Qué es público y qué lo hace cumplir

Tres clases de cosas:

- **Público**: lo que puede escribir un trámite. Está en `TramiteConSolicitud.kt`, `bloques/` y `vocabulario/`, y dos tipos de `guion/` que solo se nombran: `Documento` y `Destino`.
- **De puertas adentro del Marco**: lleva `internal` de Kotlin. Lo pueden usar las carpetas que dice el apartado 3.
- **De puertas adentro de una carpeta**: está en su subcarpeta `internal/`. Significa siempre lo mismo: **solo lo usa la carpeta de la que cuelga**. No quiere decir que no haga falta leerlo: el `when` donde se entiende el Marco está en una de ellas.

En Kotlin, `internal` es por módulo de compilación, no por paquete, y aquí el Marco, los trámites y los tests se compilan juntos.
Así que la palabra `internal` avisa a quien lee, pero **no impide nada**.
Lo impiden tres reglas nuevas de ArchUnit, que se escriben en `agent_docs/architecture-rules.md` (la última de hoy es la C29) y se generan con `/developer-create-arch-tests`.
Las tres tienen que declarar que **no** se les aplica la exención general de `..tramites..`, como ya hacen la C26 y la C27.

| Regla | Qué exige |
|---|---|
| **C30** | Las carpetas del Marco solo se usan en el sentido del apartado 3; a una carpeta `internal` solo se entra desde la que la contiene; nada de lo que corre en la aplicación (`ejecucion`, `comprobacion` sin `alcompilar`, `bloques`, `guion`, `vocabulario`, `TramiteConSolicitud`, `BotonesDisponiblesController`) llega a `alcompilar` ni a `generacion` |
| **C31** | Una clase de `tramites/<tipo>` solo usa del Marco la raíz, `bloques`, `vocabulario`, `guion.Documento` y `guion.Destino`, y nada que en Kotlin sea `internal` |
| **C32** | El Marco no usa ninguna clase de un trámite concreto, y `tramites/shared` no usa ninguna del Marco. Lo primero es hoy una frase de `agent_docs/architecture.md:79` que nadie comprueba |

**Cómo sabe la C31 que algo es `internal`.**
Hacen falta tres señales, porque ninguna lo ve todo, y falla si se da cualquiera de ellas:
1. El nombre del miembro lleva `$secretaria_virtual`: es la marca que deja Kotlin en los miembros `internal` de una clase (`getBotones$secretaria_virtual`). Vale también para `Tramite.guion`, que se hereda.
2. Para lo que no lleva esa marca, que son las funciones sueltas (`alReves`, `conLaA`) y los constructores, `kotlinFunction` contesta `INTERNAL`. Se pregunta por el miembro donde está declarado (`resolveMember()` de ArchUnit) y con `kotlin-reflect`, que ya está en `build.gradle:96`.
3. Cuando lo que es `internal` es la clase entera, sus miembros son públicos y no llevan marca (`Destino.VaA(…)`, `GeneradorDeTramites`, `Quien.DeUnCargo`). Se mira la clase dueña del miembro y las que la contienen: `javaClass.kotlin.visibility` contesta `INTERNAL`.

`kotlinFunction` contesta `null` a los getters y a las llamadas con parámetros por defecto, que usan los cinco trámites: `null` **se da por bueno**.
Por eso se le escapan una propiedad `internal` suelta (`CargoCodigo.enFrase`) y un constructor `internal` llamado con parámetros por defecto; se dice en la propia regla.
Las constantes `const` tampoco dejan rastro en lo compilado, ni para la C30 ni para la C31.

**Cómo se sabe que las reglas miran algo.**
- Ninguna lleva `allowEmptyShould(true)`: si no encuentra ninguna clase, falla. Es lo que se hizo con la C28 en el commit `e2867553`.
- Al escribirlas, en el paso 7, se mete a mano una infracción de cada una, se ve el build en rojo y se quita. Para la C31 son tres: un miembro `internal`, una función suelta `internal` y una clase `internal`.
- El caso que las incumple **no** se queda como test: las clases de `src/test/java/com/educaflow/architecture` las escribe el generador a partir del catálogo, y un test añadido a mano se perdería.

## 3. Dependencias permitidas

| Carpeta | Puede usar del Marco | Y de fuera |
|---|---|---|
| `vocabulario` | nada | `tramites/shared/controlacceso`, `subsystem`, `base` |
| `guion` | `vocabulario` | `tramites/shared/firma` (las reglas de la firma en pantalla), `subsystem`, `base` |
| `comprobacion` (sin `alcompilar`) | `guion`, `vocabulario` | `subsystem`, `base` |
| `ejecucion` | `guion`, `vocabulario` y, de `comprobacion`, solo `ComprobacionDelGuion` | `tramites/shared/{firma,notificaciones,callback}`, `subsystem`, `base` |
| `bloques` | `guion`, `vocabulario` y, de `ejecucion`, solo `HistorialDelExpediente` | `subsystem`, `base` |
| `comprobacion/alcompilar` | `comprobacion`, `guion`, `vocabulario` | `subsystem`, `base` |
| `generacion` | `comprobacion`, `comprobacion/alcompilar`, `guion`, `vocabulario` | `subsystem`, `base` |
| raíz | todas | `subsystem`, `base` |

- **Nadie usa la raíz**: es por donde se entra, no donde se guardan cosas comunes.
- **Nadie usa `bloques`** salvo la raíz: el guion no sabe con qué palabras lo han escrito.
- No hay ciclos entre carpetas. El orden, de abajo arriba, es: `vocabulario`, `guion`, `comprobacion`, `ejecucion` y `alcompilar`, `bloques` y `generacion`, raíz.
- `bloques` usa `HistorialDelExpediente` por una sola razón: un plazo se cuenta desde el día en que se presentó la solicitud, aunque se haya devuelto para corregirla (Pide:80, Guion:298).
- `ejecucion` usa `ComprobacionDelGuion` por una sola razón: no se da de alta un expediente de un trámite mal escrito (Guion:168).
- Hacia fuera no cambia nada: `tramites/<tipo> → tramites/marco → tramites/shared → subsystem → base`, y dentro de `subsystem`, `tramitador → expedientes`.

Hoy 28 de los 31 ficheros se necesitan unos a otros en círculo.
Lo que rompe ese círculo son cuatro cortes:

| Hoy | Dónde está | Se corta así |
|---|---|---|
| El guion pide que lo comprueben | Guion:168 → `Tramites` → `Generador` | El alta la hace `EjecucionDelTramite`, que llama a `ComprobacionDelGuion` |
| Un botón pide una función al generador | Estado:89 usa `enCamello`, de Generador:184 | `enCamello` va a `guion/Boton.kt` |
| Un destino sabe ejecutarse | `Destino.cumple(actuacion)`, diez veces en Destino.kt | Lo hace un `when` en `EjecucionDelBoton` |
| Una firma sabe ejecutarse | `Firma.recibe(…, actuacion)`, tres veces en Documento.kt | Lo hace un `when` en `EmisionDeDocumentos` |

## 4. Tabla de correspondencia

### 4.1. Fichero a fichero

«Se parte» quiere decir que sus métodos se reparten; «se muda», que cambia de carpeta o de nombre con el mismo contenido.

#### Lo que se escribe

| Hoy | Clase o función | Va a | Qué le ocurre |
|---|---|---|---|
| `Solicitud.kt` | `GuionConSolicitud` | raíz, `TramiteConSolicitud` | Deja de heredar del guion: **tiene** uno. Recibe además las palabras de `Guion` |
| `Guion.kt` | `Guion` (sealed class, clase base) | `guion/Guion` | **Se parte en cinco**; ver 4.2 |
| | `Devolucion` | `guion/Guion.kt` | Se muda |
| | `Guion.de` (327) | `BotonesDisponiblesController.kt`, `internal fun guionDe` | En la aplicación solo la usa ese controlador (LoQuePuedeController:26). No puede ser privada: PantallasTest:39 comprueba con ella que se encuentra el trámite de un expediente |
| `Estado.kt` | `Estado` | `guion/EstadoDelGuion` y `bloques/BloqueDeEstado` | **Se parte** en lo que es y lo que se escribe. `boton(…)` y `seLePuedeCambiar(…)` van al bloque; el resto, al guion |
| | `Textos` | `guion/EstadoDelGuion.kt`, `TextosDelEstado` | Se muda |
| | `Boton` | `guion/Boton` | Recibe tres listas (campos, decisiones, cálculos) en vez de la `Accion` entera. `exigeQueSePueda`, `exigeElMomento` y `exigeQueSigaValiendo` (98-116) van a `PermisoParaPulsar` |
| | `ExpedienteResoluble.vacia` (136) | `guion/Boton.kt` | Se muda con quien más la usa |
| `Pide.kt` | `Pide` | `bloques/BloqueDeCampos` | Se muda |
| | `Comprobable` | `bloques/BloqueDeCampos.kt`, `CampoConReglas` | Se muda. «Comprobable» se confundía con la carpeta `comprobacion` |
| | `DatosDePersona` | `bloques/BloqueDeCampos.kt`, `BloqueDePersona` | Se muda. Es lo que se escribe en `interesado { }` |
| | `@Lenguaje` | `bloques/BloqueDeCampos.kt`, `@Bloque` | Se muda |
| | `PDF`, `PDF_O_FOTO` | `vocabulario/Reglas.kt` | Son valores que se nombran, como `nunca` u `hoy()`. Los usan `bloques` (`adjunto`) y `guion` (EstadosDeFirma:84), y los dos pueden mirar a `vocabulario` |
| | `Pregunta` | `guion/CampoPedido` | Se muda |
| | `tipoJava`, `esUnaCasilla`, `esUnTextoCorto`, `LETRAS_QUE_CABEN` | `vocabulario/LecturaDeGetters` | Se mudan |
| `Destino.kt` | `Aviso` | `vocabulario/Aviso` | Se muda |
| | `Destino` | `guion/Destino` | Pierde los diez `cumple(actuacion)`: dice, pero no hace |
| | `Salidas` | `bloques/BloqueDeDestino` | Se muda |
| | `Accion` | `bloques/BloqueDeBoton` | Se muda |
| | `Preparativo` | `guion/Boton.kt`, `CalculoDelBoton` | Se muda |
| `Documento.kt` | `Documento` | `guion/Documento` y `bloques/BloqueDeDocumento` | **Se parte** en lo que es y lo que se escribe. `dibuja` y sus tres ayudas, y `descarta`, van a `EmisionDeDocumentos`; `losAnexosDe`, a `FirmasRegistroYAvisos` |
| | `Clase` | `guion/Documento.kt`, `ClaseDeDocumento` | Se muda. «Clase» en un programa ya significa otra cosa |
| | `CamposDelDocumento` | `guion/Documento.kt` | Se muda |
| | `Firma` | `guion/Firma` | Fichero propio. Pierde los tres `recibe(…)`. `DeQuienLoEmite` pasa a `EnPantalla` |
| | `Papel` | `ejecucion/internal/EmisionDeDocumentos.kt`, `PdfEnCurso` | Se muda. «Papel» ya quiere decir otra cosa: lo que se presenta en papel |
| `Quien.kt` | `Quien`, `PersonaElegida`, `conLaA`, `CargoCodigo.enFrase` | `vocabulario/Quien` | Se mudan |
| | `Quien.datos` (24 y 85), `copiaSusDatosEn` (120) | `ejecucion/internal/FirmasRegistroYAvisos` | Solo sirven para escribirle un correo |
| `Condicion.kt` | `Condicion`, `siempre`, `nunca`, `cuando`, `cuandoNo`, `todas`, `alReves` | `vocabulario/Condicion` | Se mudan |
| | `Sabido`, `posibles`, `asegura`, `descarta`, `aseguraAlguna` (86-105) | `comprobacion/ValoresPosibles` | Solo las usan la comprobación y el recorrido en frases |
| | `nombreDelCampo` (108) | `vocabulario/LecturaDeGetters` | Se muda |
| `Reglas.kt` | `ReglasDePersonas`, `Plazo`, `NoHaceMasDe`, `DentroDeAlMenos`, `hoy`, `comprobandoUnCampo` | `vocabulario/Reglas` | Se mudan |
| | `RequeridoAunqueSeaCero` | `guion/CampoPedido.kt` | Se muda con quien la usa |
| | `Comprobacion` | `guion/CampoPedido.kt`, `ReglaPropia` | Se muda. Se confundía con la carpeta `comprobacion` |
| | `noSePuedeSeguir` | `ejecucion/internal/FirmasRegistroYAvisos.kt`, al final | La usan las tres clases que se llaman en cadena, `EjecucionDelBoton`, `EmisionDeDocumentos` y `FirmasRegistroYAvisos`: va con la de más abajo para que ninguna llame hacia arriba |
| `EstadosDeFirma.kt` | `EstadosDeFirma`, `quienesLoEmiten`, `reglasDelEscaneado` | `guion/EstadosQueEsperanFirma` | Se mudan |
| | `FIRMAR`, `RECHAZAR_FIRMA`, `BACK`, `RETOMAR` | `guion/Boton.kt` | Son nombres de botones |
| `LoQueImprime.kt` | `Impreso`, `loQueImprime` | `guion/PlantillaDePdf.kt`: `CampoImpreso`, `camposQueImprime` | Se mudan |
| `Lineas.kt` | `esDeUnTramite`, `lineaDelTramite` (las dos) | `guion/LineaEnElFichero` | `esDeUnTramite` tiene que reconocer las carpetas nuevas: ver 9.1 |

#### Lo que se ejecuta

| Hoy | Clase o función | Va a | Qué le ocurre |
|---|---|---|---|
| `Actuacion.kt` | `Actuacion` | `ejecucion/internal/EjecucionDelBoton` y `ejecucion/internal/EmisionDeDocumentos` | **Se parte** por donde ya tiene los rótulos: hasta la línea 101 y desde la 103 |
| `AvisoDeFirma.kt` | `AvisoDeFirma` | `ejecucion/internal/RespuestaDeLaBandeja` | Se muda. No avisa de nada: es una respuesta que llega |
| `Oficina.kt` | `Oficina` | `ejecucion/internal/FirmasRegistroYAvisos` | Se muda entera |
| `LoQuePuedeController.kt` | `LoQuePuedeController` | raíz, `BotonesDisponiblesController` | Se muda. Hay que cambiar `tramites/shared/system-template-views.xml:85` |
| | `LoQuePuede` | `ejecucion/BotonesDisponibles` | Se muda |
| | `LE_TOCA`, `ES_DEL_CENTRO` | `guion/Boton.kt` | Las usan la ejecución y las pantallas |

#### Lo que se comprueba

| Hoy | Clase o función | Va a | Qué le ocurre |
|---|---|---|---|
| `Tramites.kt` | `Tramites` | Desaparece | **Se parte**: buscar los trámites y exigir que estén todos bien, a `GeneradorDeTramites`; exigir el del alta, a `ComprobacionDelGuion`. `exige` (43), que escribe «Hay trámites mal escritos», queda en `ComprobacionDelGuion.kt` como función `internal`, y la raíz la usa desde ahí. `seEstaCompilando` (46) desaparece |
| `Repaso.kt` | `Repaso` | `comprobacion/internal/ComprobacionDeEstados` | Se muda. Quien suma las tres partes, en el orden de hoy, es `ComprobacionDelGuion` |
| `RepasoDeDatos.kt` | `RepasoDeDatos` | `comprobacion/internal/ComprobacionDeDocumentos` y `comprobacion/internal/ComprobacionDeCamposPedidos` | **Se parte** por el rótulo que ya tiene (152-154): las dos mitades solo comparten `guion`. De las constantes, `EN_BRUTO` y `UN_ANYO` van con los documentos; `DE_UN_DIA_FIJO` y `DE_DEVOLUCION`, con los campos |
| `Pulsacion.kt` | `Pulsacion`, `Paso`, `HaceFalta`, `rellenas`, `entreParentesis` | `comprobacion/SalidasDelBoton.kt`: `SalidasDelBoton`, `Salida`, `CampoNecesario` | Se mudan |
| `Recorrido.kt` | `Recorrido` | `comprobacion/MapaDelTramite` | Se muda. `recorrido.txt` es otra cosa |
| | `diagrama` y sus ayudas (63-90) | `generacion/internal/DiagramaDeEstados` | Se separa: es escribir un fichero |
| `Caminos.kt` | `Caminos`, `Momento` | `comprobacion/alcompilar/internal/ComprobacionDeCamposVacios` | Se mudan **sin tocar el algoritmo**. Se le añade un ejemplo pequeño en su documentación |
| `Ensayo.kt` | `Ensayo` | `comprobacion/alcompilar/internal/EnsayoDelCodigo` | Se muda |
| | `enUnaLinea`, `causas` (153-160) | `guion/LineaEnElFichero` | También las usa `GeneradorDeTramites` |
| `Inventados.kt` | `Inventados`, `Efecto` | `comprobacion/alcompilar/internal/ExpedientesInventados` | Se mudan |
| `Paneles.kt` | `PanelesDeLaRaiz` | `comprobacion/alcompilar/PanelesEscritosAMano` | Fichero propio. Recibe `orientacion`, de Campos:61, como función suelta: también la usa `CampoEnPantalla`, que no tiene los paneles |
| | `RepasoDePaneles` | `comprobacion/alcompilar/internal/ComprobacionDePaneles` | Fichero propio. Recibe `falloDelEnumerado`, de Campos:64, que no puede ser privada: GeneradorTest:34-36 la llama |
| `RepasoDeAvisos.kt` | `RepasoDeAvisos` | `comprobacion/alcompilar/internal/ComprobacionDeAvisos` | Se muda |
| `Fuentes.kt` | `Fuentes` | `comprobacion/alcompilar/internal/ComprobacionDeFichaYCodigo` | Se muda. `quienTramita` se pide a través de `ComprobacionAlCompilar` |

#### Lo que se genera

| Hoy | Clase o función | Va a | Qué le ocurre |
|---|---|---|---|
| `Generador.kt` | `Generador` | Desaparece con ese nombre | **Se parte en cuatro**: qué se comprueba (20-30), a `ComprobacionAlCompilar`; qué ficheros salen, si están al día y escribirlos (32-61), a `FicherosGenerados`, con `AVISO` y `ORDEN` (144-145), que también usa Pantallas:27; el texto de las clases (63-141), a `ClasesDeFase`, con `CONSTRUCTOR`, `RECIBE_LA_FIRMA` y `MOTOR` (147-149) privadas; el `log`, el `main` y sus ayudas (146 y 151-180), a `GeneradorDeTramites` |
| | `enCamello` (184) | `guion/Boton.kt` | Se muda |
| `Pantallas.kt` | `Pantallas` | `generacion/internal/PantallasDeFase` | Se muda. No se parte: es una plantilla larga que se lee de arriba abajo |
| `Campos.kt` | `Campos`, `enAtributos`, `enXml` | `generacion/internal/CampoEnPantalla` | Se mudan |
| `EnFrases.kt` | `EnFrases` | `generacion/internal/RecorridoEnFrases` | Se muda |

Clases nuevas, sin equivalente hoy: `BloqueDeEstado`, `BloqueDeDocumento`, `EjecucionDelTramite`, `PermisoParaPulsar`, `HistorialDelExpediente`, `EmisionDeDocumentos`, `ComprobacionDelGuion`, `ComprobacionDeCamposPedidos`, `ComprobacionAlCompilar`, `ClasesDeFase` y `DiagramaDeEstados`.
Ninguna trae código nuevo: todas salen de partir una que hacía varias cosas.

### 4.2. A dónde va cada parte de `Guion.kt`

Es el fichero que más se reparte, porque hoy es la clase de la que se hereda, el dato, quien atiende y quien vigila.

| Líneas | Qué es | Va a |
|---|---|---|
| 39-93 | Lo escrito y cómo se completa | `guion/Guion` |
| 99-160 | Las palabras: `documento…`, `persona`, `datos`, `alCrear`, `rechaza`, `en`, `final` | `TramiteConSolicitud`. Lo que rechaza la ejecución con `rechaza` (181, 184 y 285) escribe allí `throw BusinessException(I18n.get(…))`, con el mismo texto, que es la clave de la traducción |
| 166-175 y 179-215 | `alta`, `atiende`, `recibeLaFirma`, `reglas` | `EjecucionDelTramite`. En `TramiteConSolicitud` quedan con el mismo nombre, de una línea |
| 177 | `ponLosValoresIniciales` | `guion/Guion`, junto a `alCrear`. La llaman la ejecución y las comprobaciones que ejecutan código (Caminos:34, Ensayo:36), que no pueden usar `ejecucion` |
| 98-116 de `Estado.kt`, y 200-208 y 281-287 de `Guion.kt` | Quién puede pulsar y si todavía vale | `PermisoParaPulsar` |
| 221-235, 239-254 y 268-279 | Preguntas sobre lo escrito: botones, campos, turnos, quién emite, devoluciones. Con las devoluciones va `olvidaLoDevueltoA` (268-272), que borra el motivo: solo usa el guion y el expediente, y RepasoTest:293-304 la prueba sin nada más. La llama `EjecucionDelBoton` | `guion/Guion` |
| 256-266 y 289-319 | Dónde se emitió, a dónde se vuelve, quién lo pulsó, qué día se presentó. `origenDe` y `dondeSeEmitio` siguen siendo **dos** funciones: ver 7.2 | `HistorialDelExpediente` |
| 237 | Si la persona a la que se sustituye ha dejado un borrador a medias | `EjecucionDelBoton` |
| 322 | La clase que recibe la firma | `EmisionDeDocumentos` |
| 327 | De un expediente, su guion | `BotonesDisponiblesController` |

`Guion` deja de ser abstracta.
Hoy lo es porque los estados de la fase de entrada los pone su única hija (Solicitud:16-26); pasan a ser cinco propiedades suyas (`estadoDeEntradaDeDatos`, `estadoDePresentacion`, `estadoDelEscaneado`, `estadosIniciales` y `estadosSinPresentar`), que calcula al crearse a partir de los estados del trámite.

### 4.3. Fuera del Marco

| Qué | Cambio |
|---|---|
| `tramites.gradle:9` | `mainClass` pasa a `com.educaflow.tramites.marco.GeneradorDeTramites`. La orden que se escribe a mano (`generaTramites`) no cambia |
| `tramites/shared/system-template-views.xml:85` | `class` y `method`. El nombre de la acción, `tramites-loQuePuede-action`, **no** cambia: lo nombran las pantallas generadas |
| Los 5 `Tramite.kt` | Imports y palabras. `convalidacion_modulos/v1/Tramite.kt:136` escribe `Estado<Expediente>`, que pasa a `BloqueDeEstado<Expediente>` |
| `AnulacionMatriculaCicloFormativoV1Util.java` | El import de `ReglasDePersonas` |
| `src/test/java/com/educaflow/tramites/marco` | Los 16 ficheros de tests y el trámite de `prueba/`. Se quedan en su paquete, y los que llevan el nombre de una clase cambian con ella |
| Skill `developer-create-expediente` | Sus ficheros `SKILL.md`, `guion.md`, `ficha-y-estados.md` (31, `enRepresentacion`), `estados-y-botones.md`, `que-se-pide.md`, `documentos.md`, `personas-y-desistir.md`, `descripcion-a-guion.md`, `comprobaciones.md`, `pantallas.md`, `campos-y-pdf.md`, `limites.md` y `mantenimiento.md`, mirados con `/k-skill` |
| `k-tipo-expediente`, `k-tramite/SKILL.md` (69, `enRepresentacion`), `CLAUDE.md` de la raíz, `tramites/shared/CLAUDE.md` (nombra `datos(…)` en la línea 10 y `Oficina` en la 50), `agent_docs/architecture.md` y `agent_docs/architecture-rules.md` | Los nombres, y las tres reglas nuevas |
| Los 81 ficheros generados | **Nada** |

## 5. Cambios de nombre

### 5.1. El lenguaje de `Tramite.kt`

Solo cambia lo que confundió a alguien que lo leía por primera vez, o un nombre que sirve para dos cosas.

| Hoy | Nuevo | Motivo |
|---|---|---|
| `GuionConSolicitud` | `TramiteConSolicitud` | Lo que se escribe es un trámite. «Guion» queda para el dato |
| `enPapel =`, `enRepresentacion =` | `admitePapel =`, `admiteRepresentacion =` | Dicen qué se permite, no cómo es un expediente |
| `datos(…)` | `panelesDeDatos(…)` | Recibe nombres de paneles, no datos |
| `documentoDeEntrada`, `documentoDeSalida` | `documentoConRegistroDeEntrada`, `documentoConRegistroDeSalida` | Lo que los distingue es el registro, que tiene consecuencias legales |
| `documentoRecibido` | `documentoDeOtroOrganismo` | El de entrada también se recibe |
| `fichero =` | `ficheroSubido =` | Es el que ha subido alguien, frente al que se dibuja con una `plantilla` |
| `hueco =` | `recuadroDeFirma =` | El sitio de la plantilla donde va la firma |
| `espera =` | `estadoDeEspera =` | Es un estado, no un tiempo |
| `detras =`, `conDetras(…)` | `alFinalDelPdf =`, `alFinalDelPdf(…)` | Dice dónde va |
| `noSeLeManda(…)` | `noSeLeMandaAlInteresado(…)` | Faltaba a quién |
| `firmaQuienLoEmite(…)` | `firmaQuienPulsaElBoton(…)` | «Emitir» lo hace el centro; aquí también puede firmar quien solicita |
| `entrada(…)` | `faseDeEntrada(…)` | Escribe la fase entera, con sus estados y sus botones |
| `verificacion(…)` | `estadoDeVerificacion(…)` | Escribe **un** estado, no una fase: la de verificación puede tener más, como `PENDIENTE_FIRMA_INADMISION` en `convalidacion_modulos` |
| `en(estado) { }`, sin turno | `masBotonesEn(estado) { }` | Hoy el mismo nombre crea un estado o añade botones a uno que ya existe |
| `mientras =` | `losDemasLeen =` | Dice quién lee ese texto. `ayuda` es lo que lee quien tiene el turno |
| `nadieMasPuede =` | `puedeQuedarseAbiertoPorque =` | Es una explicación, no un sí o un no, y dice qué se está aceptando: que el expediente se quede ahí para siempre |
| `quien =` | `loPulsa =` | Quién hace qué |
| `panel =` | `tituloDelPanel =` | Es un título; los nombres de paneles van en `panelesDeDatos` |
| `seLePuedeCambiar(…)` | `sePuedeReasignar(…)` | No decía qué se cambia. El botón que pone es `REASIGNAR` |
| `decide(…)` | `pideYDecide(…)` | Es lo que lo distingue de `segun`: este, además, pide el campo |
| `devuelve(…, porque =)` | `devuelveA(…, motivo =)` | Ver la regla de abajo |
| `pideSubsanar(porque)` | `pideSubsanar(motivo)` | Igual |
| `noPuedeSer()` | `aquiNoSeLlega()` | Es una rama por la que no se pasa nunca |
| `concuerda("…") { valor, expediente -> }` | `cumple("…") { valor, expediente -> }` | Nadie distinguía los dos nombres. Es la misma comprobación, con el expediente a mano o sin él |
| `Aviso(…, con =, a =)` | `Aviso(…, motivo =, paraElCargo =)` | Fuera de la frase, `con` y `a` no dicen nada |

Que `cumple` tenga las dos formas lo he compilado con el compilador del proyecto (Kotlin 2.2.21): distingue `{ it > 0 }`, `{ valor -> … }`, `{ valor, expediente -> … }` y las dos clases de función con nombre.

**Regla para lo que se escriba a partir de ahora.**
- `porque` es una explicación para quien **revisa** el trámite: solo sale en `recorrido.txt`.
- `motivo` es un **campo** que escribe una persona y lee otra.

**No cambian**, porque se entendieron a la primera o porque el cambio que se probó no mejoraba: `en`, `turno`, `boton`, `confirma`, `soloSi`, `pide`, `campo`, `obligatorio`, `texto`, `adjunto`, `elige`, `interesado`, `prepara`, `alCrear`, `rechaza`, `persona`, `vaA`, `emite`, `borra`, `segun`, `si`, `final`, `alCompletarse`, `cierraSinDocumento`, `noLoFirmaNadie`, `siLoRechazanVuelveA`, `firmaEnBandeja`, `firmaConCertificado`, `documentoInterno`, `conAnexos`, `puedeDesistir`, `aLaVista`, `ayuda`, `cuando`, `cuandoNo`, `siempre`, `nunca`, `hoy`, los `Quien.*`, y `NoHaceMasDe` y `DentroDeAlMenos`, cuyo nombre de clase lee `recorrido.txt` (EnFrases:223-224).
Tampoco cambian `alta`, `atiende`, `reglas` ni `recibeLaFirma`, porque están escritos en los ficheros generados.

### 5.2. Lo que tiene que decir la documentación de cada palabra

Hay dudas que no quita ningún nombre.
Las resuelve una frase en la propia función, que es donde el editor la enseña:

| Palabra | Lo que falta por decir |
|---|---|
| `emite` | Dibuja el documento, lo pasa por todas sus firmas, lo registra, avisa y después hace su `alCompletarse` |
| `faseDeEntrada` | Escribe los estados `ENTRADA_DATOS`, `PENDIENTE_PRESENTACION` y, si se admite papel, `PENDIENTE_DOCUMENTO_ESCANEADO`. También es a donde se vuelve si se pide subsanar |
| `estadoDeVerificacion` | Escribe `PENDIENTE_VERIFICACION`, con las dos salidas ya puestas: es correcta (`siEsCorrecta`) o se devuelve para subsanar. `pideSubsanar` va ya dentro: solo se escribe para devolver la solicitud desde otro estado |
| `pideSubsanar` | Es el `devuelveA` de la solicitud: vuelve a los datos o, si se presentó en papel, al escaneado. Escribir a mano `devuelveA(States.Entrada.ENTRADA_DATOS, …)` se salta lo segundo |
| `siLoRechazanVuelveA` | Sin ella, se vuelve a donde se emitió el documento. Vale también para «Atrás» y «Seguir sin esperar», no solo para quien se niega en su bandeja |
| `rechaza` | No es un destino ni rechaza la solicitud: corta lo que se está haciendo con una excepción, y quien lo ha pulsado lee el mensaje |
| `puedeQuedarseAbiertoPorque` | No cambia lo que hace el trámite: quita el aviso de que nadie más puede sacar el expediente de ahí. Lo lee quien revisa `recorrido.txt` |
| `devuelveA` | El `motivo` se lo manda el Marco a quien tiene que corregir, lo ve en la pantalla y se borra cuando lo atiende |
| `vaA` | El comentario de hoy dice que no puede ser un final (Destino:89) y no es verdad: sí puede, si antes se ha completado un documento que se notifica (Repaso:24-34) |
| `segun`, `pideYDecide` | Se llaman una vez por cada valor, al leer el trámite |
| `firmaQuienPulsaElBoton` | Es el botón que emite el documento; firma en la pantalla siguiente, que es el `estadoDeEspera` |
| `soloSi` | En un botón: si no se cumple, no se ve ni se admite. En una firma: esa firma no hace falta. En `pide { }`: esos campos no se piden y se vacían |
| `conAnexos`, `alFinalDelPdf` | Los anexos son ficheros aparte que se registran con el documento; lo otro va dentro del mismo PDF, después de lo escrito, y se firma con él. Lo que se sube se escribe dos veces, en `pide` y aquí: si falta aquí, la comprobación lo dice |
| `panelesDeDatos` | Los paneles que se ven en todas las pantallas: por su nombre los del `views.xml` del trámite (`"ciclo"`), y con su carpeta delante los de `tramites/shared` (`"solicitanteinteresada.persona-interesada"`) |

### 5.3. Por dentro

**El dato se llama como la palabra que lo escribe.**
Quien ha aprendido `estadoDeEspera` en un `Tramite.kt` tiene que encontrar `firma.estadoDeEspera`, y no `firma.espera`.
Vale para lo que se guarda **tal cual**; una lista de lo que se ha ido apuntando se llama como lo que contiene (`prepara` apunta un cálculo y se guarda en `calculos`).
Estos nombres cambian en el mismo paso que su palabra:

| Se escribe | Se guarda hoy en | Se guardará en |
|---|---|---|
| `loPulsa` | `Boton.quien` | `Boton.loPulsa` |
| `tituloDelPanel` | `Boton.panel` | `Boton.tituloDelPanel` |
| `prepara` | `Boton.preparativos` | `Boton.calculos` |
| `recuadroDeFirma`, `estadoDeEspera` | `Firma.hueco`, `espera` | `Firma.recuadroDeFirma`, `estadoDeEspera` |
| `firmaQuienPulsaElBoton` | `Firma.DeQuienLoEmite` | `Firma.EnPantalla`, que es donde firma; su comentario nombra la palabra que la escribe |
| `panelesDeDatos` | `Guion.paneles` | `Guion.panelesDeDatos` |
| `ficheroSubido`, `alFinalDelPdf` | `Documento.fichero`, `detras` | `Documento.ficheroSubido`, `alFinalDelPdf` |
| `siLoRechazanVuelveA` | `Documento.alRechazar` | `Documento.siLoRechazanVuelveA` |
| `noLoFirmaNadie(porque)`, `noSeLeMandaAlInteresado(porque)` | `Documento.sinFirma`, `sinAviso` | `Documento.porqueNoLoFirmaNadie`, `porqueNoSeLeMandaAlInteresado` |
| `documentoConRegistroDeEntrada`, `documentoConRegistroDeSalida`, `documentoDeOtroOrganismo` | `Clase.ENTRADA`, `SALIDA`, `RECIBIDO` | `ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA`, `CON_REGISTRO_DE_SALIDA`, `DE_OTRO_ORGANISMO` |
| `ayuda`, `losDemasLeen`, `aLaVista` | `Textos.aQuienLeToca`, `aLosDemas`, `documentoALaVista` | `TextosDelEstado.ayuda`, `losDemasLeen`, `aLaVista`; y `aQuienLeTocaEnPapel` pasa a `ayudaEnPapel` |
| `puedeQuedarseAbiertoPorque` | `Estado.nadieMasPuede`, `Guion.nadieMasPuedeCorregirla` | `EstadoDelGuion.puedeQuedarseAbiertoPorque`, `Guion.porqueLaDevueltaPuedeQuedarseAbierta` |
| `paraElCargo` | `Aviso.a` | `Aviso.paraElCargo` |
| `motivo` | `Devuelve.porque`, `Devolucion.porque` | `DevuelveA.motivo`, `Devolucion.motivo`; el **nombre** de ese campo, que hoy se llama `motivo` en `Aviso` y en `Devolucion`, pasa a `campoDelMotivo` |

**Lo que se usa desde otra clase dice qué devuelve.**
Nada de `loQue…` ni `losQue…`: en la lista que enseña el editor no dicen si contestan campos, botones o un documento.
Lo privado, que se lee al lado de su uso, puede quedarse (`Caminos.loQueToca`, `Oficina.loQueDice`).

Las dos reglas **MUST** ir en `marco/CLAUDE.md`.

El resto de lo que cambia por dentro:

| Hoy | Nuevo | Motivo |
|---|---|---|
| `Destino.AlOrigen`, `Firmado`, `NoPuedeSer`, `Devuelve` | `VuelveAtras`, `FirmaRecibida`, `AquiNoSeLlega`, `DevuelveA` | Cada destino se llama como la palabra que lo escribe, y los dos que nadie escribe dicen lo que son. El primero no siempre vuelve a donde se emitió: también a lo que diga `siLoRechazanVuelveA` (Guion:256) |
| `Guion.origenDe` | `HistorialDelExpediente.aDondeVuelve` | Por lo mismo. `dondeSeEmitio` conserva su nombre |
| `Guion.emisores`, `Estado.losQueEmiten` | `estadosQueLoEmiten`, `botonesQueLoEmiten` | «Emisor» suena a persona y es un estado. Con `quienesLoEmiten`, que ya dice que son personas, quedan los tres iguales |
| `Estado.deAlguien` | `botonesQuePulsaAlguien` | Devuelve botones: los que no dispara el sistema |
| `Boton.loQueFirmaEnPantalla` | `documentoQueFirmaEnPantalla` | Es un documento |
| `Documento.lasQueTocan(expediente)` | `firmasQueHacenFalta(expediente)` | «Las», ¿qué? |
| `Documento.loQueImprime` | `camposQueImprime` | Como la función que lo calcula |
| `Guion.loQueEscribe(persona)` | `camposQueSoloRellena(persona)` | Son campos, y solo los que no rellena nadie más |
| `Devolucion.loQueSeOlvida` | `camposQueSeVacian` | |
| `Pregunta.esObligatorio`, `hayQueRellenarloSiempre` | `CampoPedido.esObligatorioSiSePide`, `esObligatorioSinCondiciones` | Con los nombres de hoy no se sabe cuál usar ni leyendo su comentario |
| `Inventados.loQueHace(calculo)` | `ExpedientesInventados.efectosDe(calculo)` | Un `Efecto` por campo |
| `Caminos.vacios`, `sinTocar` | `camposQuePuedenFaltar`, `camposQueFaltan` | Lo que quizá no se ha rellenado y lo que es seguro que no |
| `Recorrido.alcanzables`, `quePuedenAcabar` | `estadosAlcanzables`, `estadosQuePuedenAcabar` | |
| `Guion.avisoDeFirmaDe(espera)` | `claseQueRecibeLaFirma(estado)`, en `EmisionDeDocumentos` | Devuelve una clase, y un «aviso» es un correo |
| `Generador.AVISO` | `CABECERA_DE_LO_GENERADO` | Lo mismo |
| `Destino.cumple(actuacion)` | `EjecucionDelBoton.acabaEn(destino)` | «Cumplir» eran tres cosas: hacer un destino, que se dé una condición y que un campo valga. Un destino es en qué acaba un botón |
| `Boton.prepara(expediente)` | `haceSusCalculos(expediente)` | `prepara { }` **apunta** un cálculo; esto los **hace** |
| `Destino.hojas()` | `destinosPosibles()` | «Hojas» supone saber que hay un árbol |
| `Actuacion.haz(boton)` | `EjecucionDelBoton.ejecuta(boton)` | |
| `Actuacion.emite`, `recogeLaFirma` | `EmisionDeDocumentos.emiteYDiceAdondeVa`, `recogeLaFirmaYDiceAdondeVa` | Contestan el destino siguiente, y es lo que hay que entender de ellos |
| `Actuacion.reparte` | `pasaALaSiguienteFirma` | |
| `Actuacion.elige`, `olvidaA` | `cambiaLaPersonaElegida`, `quitaAlAnterior` | `elige` ya es otra palabra del lenguaje |
| `quitaLosEncargos` | `quitaLosAccesos` | Es lo que quita |
| `Guion.olvidaLoDevueltoA` | `Guion.borraElMotivoDeLaDevolucion` | |
| `AvisoDeFirma.llega`, `dispara` | `disparaElEvento`, privada para las dos | |
| `Oficina.firmante` | `quienTieneQueFirmar` | |
| `Guion.exigeQuePueda`, `Boton.exigeQueSePueda` | `PermisoParaPulsar.exige` | Una sola función |
| `Boton.exigeQueSigaValiendo` | `PermisoParaPulsar.exigeQueSigaValiendo` | |
| `Guion.primero(expediente)`, `primeros()`, `primeros().drop(1)` | `estadoInicial(expediente)`, `estadosIniciales`, `estadoDelEscaneado` | El tercero estaba dicho por su posición en una lista (Repaso:86, Pantallas:48) |
| `Guion.sinPresentar`, `esperas` | `estadosSinPresentar`, `estadosDeEspera` | |
| `Guion.preguntas`, `Boton.preguntas` | `camposPedidos` | «Pregunta» ya no existe |
| `Guion.esEnPapel(expediente)` | `vaEnPapel(expediente)` | |
| `Guion.usa(destino)`, `sueltos`, `malPuestos` | `marcaUsado(destino)`, `destinosSinUsar`, `erroresAlEscribirlo` | |
| `Estado.boton(evento)`, que busca | `botonDelEvento(evento)` | Hoy `boton` es escribir uno y también buscarlo |
| `Boton.puede` | `campoDePantalla` | Es el nombre de un campo de la pantalla (`puedeResolver`), no un permiso |
| `Boton.enPapel: Pair<String, String>?` | `tituloEnPapel`, `confirmaEnPapel` | Una pareja sin nombres |
| `boton.quien == null` | `boton.loDisparaElSistema` | Hay que saber qué significa ese nulo. Salvo en `salidasDeLaOficina` (Recorrido:40) y en `Caminos.sigue` (137): usan el valor justo detrás y con la propiedad no compila. Ahí se sigue comparando con `null`; **MUST NOT** arreglarse con `!!` |
| `Pregunta.seHace` | `CampoPedido.sePideSi` | |
| `condicion === siempre`, `=== nunca` | `condicion.esSiempre`, `esNunca` | |
| `Condicion.sobre`, `admite`, `todos`, `partes` | `deQueHabla`, `valoresQueLaCumplen`, `valoresPosibles`, `condicionesUnidas` | `deQueHabla` no siempre es un campo: en una condición escrita con palabras es la propia frase (Condicion:15), y así lo dice su comentario |
| `Paso.desde`, `hasta`, `ultimo`, `completados` | `Salida.estadoDePartida`, `estadoDeLlegada`, `ultimoDestino`, `documentosCompletados` | |
| `Recorrido.salidasDeLaOficina(estado)` | `MapaDelTramite.botonesConLosQueLaOficinaLoSaca(estado)` | Devuelve botones |
| `Generador.desfasados` | `FicherosGenerados.desfasados` | |
| `Tramites.exigeQueEstenBienTodos` | `GeneradorDeTramites.exigeQueTodoEsteAlDia` | También mira los generados, y no lo decía |
| `RepasoDePaneles.avisos()`, `Ensayo.sinEnsayar()` | Los dos salen por `ComprobacionAlCompilar.advertencias()` | Un «aviso» es un correo |
| `destinos()`, `estados()`, `turnos()`, `atascos()`… en las comprobaciones | `fallosDeLosDestinos()`, `fallosDeLosEstados()`… | Devuelven mensajes de error, no destinos ni estados |
| `Efecto.SIEMPRE`, `A_VECES` | `LO_RELLENA_SIEMPRE`, `LO_RELLENA_A_VECES` | |

Los tres resultados de comprobar se llaman siempre igual:
- **fallos**: paran la generación y el build;
- **dudas**: no paran; salen con `OJO` en `recorrido.txt`;
- **advertencias**: no paran; se escriben en la consola al generar.

## 6. La API

### 6.1. Lo que ve quien escribe un trámite

```kotlin
// ---------- com.educaflow.tramites.marco ----------

abstract class TramiteConSolicitud<T : ExpedienteResoluble>(modelo: Class<T>, states: TipoExpedienteStates, admitePapel: Boolean, admiteRepresentacion: Boolean) {

    // Lo general
    protected fun panelesDeDatos(vararg paneles: String)
    protected fun persona(campo: KFunction1<T, User?>, enFrase: String, tipo: TipoUsuarioCodigo? = null, cargo: CargoCodigo? = null): PersonaElegida<T>
    protected fun alCrear(calculo: (T) -> Unit)
    protected fun rechaza(mensaje: String): Nothing

    // Los documentos
    protected fun documentoConRegistroDeEntrada(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String? = null, ficheroSubido: KFunction1<T, MetaFile?>? = null, circuito: BloqueDeDocumento<T>.() -> Unit): Documento<T>
    protected fun documentoConRegistroDeSalida(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String? = null, ficheroSubido: KFunction1<T, MetaFile?>? = null, circuito: BloqueDeDocumento<T>.() -> Unit): Documento<T>
    protected fun documentoDeOtroOrganismo(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, circuito: BloqueDeDocumento<T>.() -> Unit): Documento<T>
    protected fun documentoInterno(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String, circuito: BloqueDeDocumento<T>.() -> Unit): Documento<T>

    // Lo que es igual en casi todos los trámites
    protected fun faseDeEntrada(plantilla: String, recuadroDeFirma: String = "firmaSolicitante", anexos: List<KFunction1<T, MetaFile?>> = emptyList(), alFinalDelPdf: KFunction1<T, MetaFile?>? = null, ayuda: String? = null, losDemasLeen: String? = null, puedeQuedarseAbiertoPorque: String? = null, pide: BloqueDeCampos<T>.() -> Unit, alPresentarla: BloqueDeDestino<T>.() -> Destino<T>): Documento<T>
    protected fun estadoDeVerificacion(aLaVista: Documento<T>, turno: Quien<T> = Quien.UNIDAD_TRAMITADORA, ayuda: String? = null, losDemasLeen: String? = null, ademas: BloqueDeEstado<T>.() -> Unit = {}, siEsCorrecta: BloqueDeBoton<T>.() -> Destino<T>)
    protected fun BloqueDeDestino<T>.pideSubsanar(motivo: KFunction1<T, String?>): Destino<T>
    protected fun puedeDesistir(desistimiento: Documento<T>, vararg desde: State)

    // Los estados
    protected fun en(estado: State, turno: Quien<T>, ayuda: String? = null, losDemasLeen: String? = null, aLaVista: Documento<T>? = null, puedeQuedarseAbiertoPorque: String? = null, botones: BloqueDeEstado<T>.() -> Unit)
    protected fun masBotonesEn(estado: State, botones: BloqueDeEstado<T>.() -> Unit)
    protected fun final(estado: State, texto: String, aLaVista: Documento<T>? = null, vararg muestra: KFunction1<T, *>)

    // Lo que llaman las clases generadas. Un trámite no lo usa
    fun alta(contexto: InitialEventContext<T>)
    fun atiende(fase: String, evento: String, expediente: T, original: T, eventContext: EventContext)
    fun reglas(fase: String, estado: String, evento: String): BeanValidationRules
    fun recibeLaFirma(tareaFirma: TareaFirma, callBackData: Any)
}

class BotonesDisponiblesController {
    fun botonesDisponibles(request: ActionRequest, response: ActionResponse)
}

// ---------- com.educaflow.tramites.marco.bloques ----------

class BloqueDeEstado<T : ExpedienteResoluble> {
    fun boton(evento: String, titulo: String, confirma: String? = null, loPulsa: Quien<T>? = estado.turno, soloSi: Condicion<T> = siempre, tituloDelPanel: String = titulo, accion: BloqueDeBoton<T>.() -> Destino<T>)
    fun sePuedeReasignar(loPulsa: Quien<T> = Quien.UNIDAD_TRAMITADORA)
}

open class BloqueDeDestino<T : ExpedienteResoluble> {
    fun vaA(estado: State, avisando: Aviso? = null): Destino<T>
    fun emite(documento: Documento<T>): Destino<T>
    fun devuelveA(estado: State, motivo: KFunction1<T, String?>): Destino<T>
    fun cierraSinDocumento(estado: State, porque: String, avisando: Aviso? = null): Destino<T>
    fun borra(): Destino<T>
    open fun <V : Enum<V>> segun(campo: KFunction1<T, V?>, rama: (V) -> Destino<T>): Destino<T>
    fun si(condicion: Condicion<T>, entonces: Destino<T>, siNo: Destino<T>): Destino<T>
    fun aquiNoSeLlega(): Destino<T>
}

class BloqueDeBoton<T : ExpedienteResoluble> : BloqueDeDestino<T> {
    fun pide(pide: BloqueDeCampos<T>.() -> Unit)
    fun prepara(calculo: (T) -> Unit)
    fun <V : Enum<V>> pideYDecide(campo: KFunction1<T, V?>, alElegir: (V) -> Destino<T>): Destino<T>
}

class BloqueDeCampos<T : ExpedienteResoluble> {
    fun <V> campo(campo: KFunction1<T, V>, vararg reglas: ValidationRule, obligatorio: Condicion<T> = siempre): CampoConReglas<T, V>
    fun texto(campo: KFunction1<T, String?>, minimo: Int = 10, maximo: Int = 1000, obligatorio: Condicion<T> = siempre): CampoConReglas<T, String?>
    fun adjunto(campo: KFunction1<T, MetaFile?>, tipos: List<String> = PDF, maximoMB: Int = 10, obligatorio: Condicion<T> = siempre): CampoConReglas<T, MetaFile?>
    fun elige(persona: PersonaElegida<T>)
    fun soloSi(condicion: Condicion<T>, pide: BloqueDeCampos<T>.() -> Unit)
    fun interesado(masDatos: BloqueDePersona.() -> Unit = {})
    fun interesadoConSuContacto()
    fun fechaDePresentacion(expediente: T): LocalDate
}

class CampoConReglas<T : ExpedienteResoluble, V> {
    fun cumple(mensaje: String, vale: (V & Any) -> Boolean): CampoConReglas<T, V>
    fun cumple(mensaje: String, vale: (V & Any, T) -> Boolean): CampoConReglas<T, V>
}

class BloqueDePersona {
    fun campo(campo: KFunction1<Persona, *>, vararg masReglas: ValidationRule)
    fun opcional(campo: KFunction1<Persona, *>, vararg masReglas: ValidationRule)
}

class BloqueDeDocumento<T : ExpedienteResoluble> {
    fun firmaEnBandeja(cargo: CargoCodigo, recuadroDeFirma: String, estadoDeEspera: State, soloSi: Condicion<T> = siempre)
    fun firmaEnBandeja(persona: PersonaElegida<T>, recuadroDeFirma: String, estadoDeEspera: State, soloSi: Condicion<T> = siempre)
    fun firmaQuienPulsaElBoton(recuadroDeFirma: String, estadoDeEspera: State, evento: String = "PRESENTAR")
    fun firmaConCertificado(cargo: CargoCodigo, recuadroDeFirma: String, soloSi: Condicion<T> = siempre)
    fun noLoFirmaNadie(porque: String)
    fun noSeLeMandaAlInteresado(porque: String)
    fun conAnexos(vararg ficheros: KFunction1<T, MetaFile?>)
    fun alFinalDelPdf(fichero: KFunction1<T, MetaFile?>)
    fun siLoRechazanVuelveA(estado: State)
    fun alCompletarse(destino: BloqueDeDestino<T>.() -> Destino<T>)
}

// ---------- com.educaflow.tramites.marco.vocabulario ----------

sealed class Quien<in T : ExpedienteResoluble> {
    companion object {
        val SOLICITANTE: Quien<ExpedienteResoluble>
        val UNIDAD_TRAMITADORA: Quien<ExpedienteResoluble>
        val SECRETARIO: Quien<ExpedienteResoluble>
        val DIRECTOR: Quien<ExpedienteResoluble>
        val JEFATURA_ESTUDIOS: Quien<ExpedienteResoluble>
        val VICEDIRECTOR: Quien<ExpedienteResoluble>
        val VICESECRETARIO: Quien<ExpedienteResoluble>
    }
}
class PersonaElegida<T : ExpedienteResoluble> : Quien<T>

class Condicion<in T>
val siempre: Condicion<Any?>
val nunca: Condicion<Any?>
fun <T> cuando(casilla: KFunction1<T, Boolean?>): Condicion<T>
fun <T, V> cuando(campo: KFunction1<T, V>, valor: V, vararg otros: V): Condicion<T>
fun <T> cuando(enFrase: String, seCumple: (T) -> Boolean): Condicion<T>
fun <T> cuandoNo(casilla: KFunction1<T, Boolean?>): Condicion<T>
fun <T, V> cuandoNo(campo: KFunction1<T, V>, valor: V, vararg otros: V): Condicion<T>

class Aviso(asunto: String, texto: String, motivo: KFunction1<*, String?>? = null, paraElCargo: CargoCodigo? = null)

val PDF: List<String>
val PDF_O_FOTO: List<String>

fun hoy(): LocalDate
class NoHaceMasDe(dias: Number) : ValidationRule
class DentroDeAlMenos(dias: Number) : ValidationRule
object ReglasDePersonas {
    fun tieneIdentificadoAlSolicitante(expediente: Expediente): Boolean
    fun interesadoDistintoDelSolicitante(expediente: Expediente): Boolean
    fun sonDosPersonas(expediente: Expediente): Boolean
}

// ---------- com.educaflow.tramites.marco.guion (un trámite solo nombra estos dos tipos; por dentro no ve nada) ----------

class Documento<T : ExpedienteResoluble>
sealed class Destino<T : ExpedienteResoluble>
```

### 6.2. Las puertas de cada carpeta, por dentro del Marco

En `Guion`, lo que depende de lo que se va escribiendo (`estados`, `botones`, `camposPedidos`, `estadosDeEspera`) **MUST** ser `by lazy` o `get()`, como hoy (Guion:66 y 221-226): calculado al crear el guion saldría vacío.
Al crearlo solo se puede calcular lo que sale de `states` y `admitePapel`: `estadoDeEntradaDeDatos`, `estadoDePresentacion`, `estadoDelEscaneado`, `estadosIniciales` y `estadosSinPresentar`.

```kotlin
// guion
internal class Guion<T : ExpedienteResoluble>(val paquete: String, val modelo: Class<T>, val states: TipoExpedienteStates, val admitePapel: Boolean, val admiteRepresentacion: Boolean) {
    val estados: Map<State, EstadoDelGuion<T>>
    val documentos: List<Documento<T>>
    val personas: List<PersonaElegida<T>>
    val panelesDeDatos: List<String>
    val botones: List<Boton<T>>
    val camposPedidos: List<CampoPedido<T>>
    val estadoDeEntradaDeDatos: State
    val estadoDePresentacion: State
    val estadoDelEscaneado: State?
    val estadosIniciales: List<State>
    val estadosSinPresentar: Set<State>
    val estadosDeEspera: Set<State>
    val calculaAlCrear: Boolean
    fun ponLosValoresIniciales(expediente: T)
    fun estadoInicial(expediente: T): State
    fun turnoDe(estado: State): Quien<T>?
    fun perfilDe(estado: State): Profile?
    fun estadosQueLoEmiten(documento: Documento<T>): List<EstadoDelGuion<T>>
    fun devolucionesA(quien: Quien<T>?): List<Devolucion<T>>
    fun borraElMotivoDeLaDevolucion(quien: Quien<T>, expediente: T)
}

// ejecucion
internal class EjecucionDelTramite<T : ExpedienteResoluble>(guion: Guion<T>) {
    fun alta(contexto: InitialEventContext<T>)
    fun empieza(contexto: InitialEventContext<T>)
    fun atiende(fase: String, evento: String, expediente: T, original: T, eventContext: EventContext)
    fun reglas(fase: String, estado: String, evento: String): BeanValidationRules
    fun recibeLaFirma(tareaFirma: TareaFirma, callBackData: Any)
}
internal class BotonesDisponibles<T : ExpedienteResoluble>(guion: Guion<T>, expediente: T) {
    val botones: List<Boton<T>>
    fun camposDePantalla(): Map<String, Boolean>
    fun obligatorios(): List<String>
}
internal class HistorialDelExpediente<T : ExpedienteResoluble>(guion: Guion<T>) {
    fun dondeSeEmitio(documento: Documento<T>, expediente: T): State
    fun aDondeVuelve(documento: Documento<T>, expediente: T): State
    fun quienPulso(botones: List<Boton<T>>, expediente: T): User?
    fun fechaDePresentacion(expediente: T): LocalDate
}

// comprobacion
internal object ComprobacionDelGuion {
    fun fallos(guion: Guion<*>): List<String>
    fun exigeQueEsteBien(guion: Guion<*>)
}
internal fun exigeQueNoHayaFallos(fallos: List<String>) // Hoy, Tramites.exige: «Hay trámites mal escritos: …»

// comprobacion.alcompilar
internal class ComprobacionAlCompilar<T : ExpedienteResoluble>(guion: Guion<T>, carpeta: Path) {
    fun fallos(): List<String>
    fun dudas(): List<String>
    fun advertencias(): List<String>
    fun quienTramita(): String
}

// generacion
internal class FicherosGenerados<T : ExpedienteResoluble>(guion: Guion<T>, carpeta: Path, comprobacion: ComprobacionAlCompilar<T>) {
    fun ficheros(): Map<Path, String>
    fun desfasados(): List<String>
    fun escribe()
}

// raíz
internal fun <T : ExpedienteResoluble> guionDe(expediente: T): Guion<T>

internal object GeneradorDeTramites {
    val todos: List<Guion<*>>
    @JvmStatic fun main(args: Array<String>)
    fun exigeQueTodoEsteAlDia()
}
```

### 6.3. Cómo se escribe el guion

El guion existe desde la primera línea y cada palabra lo rellena en el momento.
No hay un borrador que convertir después, ni un «terminar» que se pueda olvidar.

```kotlin
abstract class TramiteConSolicitud<T : ExpedienteResoluble>(modelo: Class<T>, states: TipoExpedienteStates, admitePapel: Boolean, admiteRepresentacion: Boolean) {

    internal val guion: Guion<T> = Guion(javaClass.packageName, modelo, states, admitePapel, admiteRepresentacion)

    protected fun en(estado: State, turno: Quien<T>, ayuda: String? = null, losDemasLeen: String? = null, aLaVista: Documento<T>? = null, puedeQuedarseAbiertoPorque: String? = null, botones: BloqueDeEstado<T>.() -> Unit) {
        val nuevo = EstadoDelGuion(guion, estado, turno, TextosDelEstado(ayuda, losDemasLeen, aLaVista), puedeQuedarseAbiertoPorque)
        BloqueDeEstado(guion, nuevo).botones()
        guion.escribe(nuevo)
    }

    fun atiende(fase: String, evento: String, expediente: T, original: T, eventContext: EventContext) = EjecucionDelTramite(guion).atiende(fase, evento, expediente, original, eventContext)
}
```

El guion no conoce las palabras.
De lo que se escribe para más tarde guarda una función que no las menciona:

```kotlin
// bloques/BloqueDeDocumento.kt
fun alCompletarse(destino: BloqueDeDestino<T>.() -> Destino<T>) {
    documento.despues = { guion.marcaUsado(BloqueDeDestino(guion, "alCompletarse de ${documento.comoSeLlama}").destino()) }
}

// guion/Documento.kt
internal val alCompletarse: Destino<T>? by lazy { despues?.invoke() }
```

Con los botones que se añaden a un estado que pone el Marco pasa lo mismo: el guion guarda una lista de `Pair<State, (EstadoDelGuion<T>) -> Unit>`, que no menciona el bloque.

```kotlin
// TramiteConSolicitud.kt
protected fun masBotonesEn(estado: State, botones: BloqueDeEstado<T>.() -> Unit) {
    guion.anyadeBotonesEn(estado) { BloqueDeEstado(guion, it).botones() }
}
```

Al llamar a esa función, `Guion` pone **antes** el `siempreQue` del estado, como hoy (Guion:77-80): si no, los botones de más de la entrada saldrían antes de haberse presentado la solicitud.

Siguen siendo perezosas las dos cosas que ya lo son, y por la misma razón, que un documento puede emitir otro escrito más abajo: `Guion.estados` (Guion:66) y `Documento.alCompletarse` (Documento:74).

### 6.4. Un trámite entero

Es `src/main/java/com/educaflow/tramites/alumnos/certificado_academico/v1/Tramite.kt`.

```kotlin
package com.educaflow.tramites.alumnos.certificado_academico.v1

import com.educaflow.base.infrastructure.validation.rules.PastOrToday
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.CertificadoAcademicoV1.TipoDocumentoPdf
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.ResultadoVerificacion
import com.educaflow.tramites.marco.TramiteConSolicitud
import com.educaflow.tramites.marco.vocabulario.Aviso
import com.educaflow.tramites.marco.vocabulario.PDF_O_FOTO
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.nunca
import com.educaflow.subsystem.expedientes.db.CertificadoAcademicoV1 as Expediente

object Tramite : TramiteConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, admitePapel = true, admiteRepresentacion = true) {

    init {
        panelesDeDatos("solicitanteinteresada.persona-interesada")

        val certificado = documentoConRegistroDeSalida(Expediente::getPdfCertificado, "el certificado", TipoDocumentoPdf.CERTIFICADO.fileName) {
            firmaEnBandeja(CargoCodigo.SECRETARIO, recuadroDeFirma = "firmaSecretario", estadoDeEspera = States.Firma.PENDIENTE_FIRMA_SECRETARIO)
            firmaEnBandeja(CargoCodigo.DIRECTOR, recuadroDeFirma = "firmaDirector", estadoDeEspera = States.Firma.PENDIENTE_VISTO_BUENO_DIRECTOR)
            alCompletarse { vaA(States.Cierre.EMITIDO) }
        }

        val pago = documentoConRegistroDeEntrada(Expediente::getPdfPago, "el justificante del pago", ficheroSubido = Expediente::getJustificantePago) {
            noLoFirmaNadie(porque = "es un recibo del banco")
            alCompletarse { vaA(States.Verificacion.PENDIENTE_VERIFICACION) }
        }

        faseDeEntrada(
            plantilla = TipoDocumentoPdf.SOLICITUD.fileName,
            pide = {
                interesadoConSuContacto()
                campo(Expediente::getTipoCertificado)
                texto(Expediente::getFinalidad, obligatorio = nunca)
            },
            alPresentarla = { vaA(States.Verificacion.PENDIENTE_PAGO, avisando = Aviso("Tiene que pagar la tasa", "Pague la tasa del certificado y adjunte el justificante en este mismo expediente de la secretaría virtual.")) },
        )

        en(States.Verificacion.PENDIENTE_PAGO, turno = Quien.SOLICITANTE, ayuda = "Pague la tasa y adjunte aquí el justificante", losDemasLeen = "Falta que el interesado pague la tasa") {
            boton("APORTAR_PAGO", "Presentar el pago") {
                pide {
                    campo(Expediente::getFechaPago, PastOrToday())
                    adjunto(Expediente::getJustificantePago, PDF_O_FOTO)
                }
                emite(pago)
            }
            boton("CERRAR_SIN_PAGO", "Cerrar porque no ha pagado", confirma = "El expediente se cerrará y se le avisará al interesado", loPulsa = Quien.UNIDAD_TRAMITADORA) {
                cierraSinDocumento(States.Cierre.SIN_PAGAR, porque = "sin la tasa no hay nada que resolver y puede volver a pedirlo", avisando = Aviso("Se ha cerrado su solicitud de certificado", "No se ha recibido el pago de la tasa. Si todavía necesita el certificado, vuelva a pedirlo en la secretaría virtual."))
            }
        }

        en(States.Verificacion.PENDIENTE_VERIFICACION, turno = Quien.UNIDAD_TRAMITADORA, losDemasLeen = "El centro está comprobando el pago", aLaVista = pago) {
            boton("VERIFICAR", "Siguiente") {
                pideYDecide(ExpedienteResoluble::getResultadoVerificacion) {
                    when (it) {
                        ResultadoVerificacion.CORRECTO -> emite(certificado)
                        ResultadoVerificacion.SUBSANAR -> {
                            pide { texto(ExpedienteResoluble::getTextoSubsanacion) }
                            devuelveA(States.Verificacion.PENDIENTE_PAGO, motivo = ExpedienteResoluble::getTextoSubsanacion)
                        }
                    }
                }
            }
        }

        final(States.Cierre.EMITIDO, "El certificado se ha emitido", aLaVista = certificado)
        final(States.Cierre.SIN_PAGAR, "El expediente se cerró porque no se pagó la tasa")
    }
}
```

## 7. Cómo se sigue

### 7.1. Alguien pulsa un botón

1. El motor de tramitación comprueba el estado y el perfil, y pide las reglas del botón al validador generado, que llama a `Tramite.reglas(…)`. De ahí saca también qué campos admite del navegador.
2. Si se cumplen, la clase generada de la fase llama a `Tramite.atiende(fase, evento, …)`.
3. **`TramiteConSolicitud.atiende`** es una línea: lo pasa a `EjecucionDelTramite`.
4. **`EjecucionDelTramite.atiende`** busca el botón en el `Guion` y hace dos cosas: pregunta si se puede y, si se puede, lo ejecuta. Al salir, acabe como acabe, borra la clave del certificado del expediente (Guion:195-197).
5. **`PermisoParaPulsar.exige`** mira quién pulsa y si el botón se puede pulsar ahora, contra el expediente **guardado**, no contra lo que llega del navegador. Si lo que se hace es firmar algo emitido antes, `exigeQueSigaValiendo` vuelve a comprobar lo que se comprobó al emitirlo.
6. **`EjecucionDelBoton.ejecuta`** hace siempre lo mismo y en este orden:

```kotlin
fun ejecuta(boton: Boton<T>) {
    boton.vaciaLoQueNoSeHaPedido(expediente)
    boton.personasQueElige().forEach { cambiaLaPersonaElegida(it, boton) }
    boton.haceSusCalculos(expediente)
    acabaEn(boton.destino)
}

private fun acabaEn(destino: Destino<T>): Unit = when (destino) {
    is Destino.VaA -> pasaA(destino.estado, destino.aviso)
    is Destino.CierraSinDocumento -> pasaA(destino.estado, destino.aviso)
    is Destino.DevuelveA -> devuelveA(destino.estado, destino.motivo)
    is Destino.Borra -> quitaLosAccesos() // El expediente lo borra el motor, después.
    is Destino.VuelveAtras -> vuelveAtras(destino.documento)
    is Destino.Emite -> acabaEn(emision.emiteYDiceAdondeVa(destino.documento))
    is Destino.FirmaRecibida -> acabaEn(emision.recogeLaFirmaYDiceAdondeVa(destino.documento, destino.firma))
    is Destino.Segun -> acabaEn(destino.ramas[destino.campo(expediente)] ?: noSePuedeSeguir(expediente, "falta por decidir %s", destino.nombreCampo))
    is Destino.Si -> acabaEn(if (destino.condicion.seCumple(expediente)) destino.entonces else destino.siNo)
    is Destino.AquiNoSeLlega -> noSePuedeSeguir(expediente, "se ha llegado a algo que no estaba previsto")
}
```

Este `when` es el sitio donde se entiende el Marco: es la lista de todo lo que puede pasar al pulsar un botón.
No lleva `else`, así que el compilador avisa si se añade un destino y no se ejecuta.

7. Si hay que emitir un documento, **`EmisionDeDocumentos`** lo dibuja y mira a quién le toca firmar, con otro `when` sobre las tres maneras de firmar.
   - Si hay que esperar a alguien, guarda el borrador, lo pone a firmar y contesta «va al estado de espera».
   - Si firma el certificado del centro, lo firma en el acto y pasa a la siguiente firma.
   - Si no queda ninguna, guarda el documento, lo registra, avisa y contesta lo que diga su `alCompletarse`.

   Nunca cambia el expediente de estado: contesta a dónde tiene que ir y lo cambia siempre `EjecucionDelBoton`.
8. Todo lo que toca a las firmas, el registro, los correos o los accesos lo hace **`FirmasRegistroYAvisos`**.

Hoy ese paseo va y viene: `Actuacion` llama al destino, que llama a `Actuacion`, que llama a la firma, que llama a `Actuacion`.
Ahora va en un solo sentido: `EjecucionDelTramite`, `EjecucionDelBoton`, `EmisionDeDocumentos`, `FirmasRegistroYAvisos`.

**Lo que no se puede cambiar de orden al partir `Actuacion`:**
- guardar el borrador, ponerlo a firmar, cambiar de estado (Actuacion:139-143);
- guardar el documento completo, registrarlo, seguir (Actuacion:177-181);
- mirar que exista quien tiene que firmar **antes** de dibujar nada (Actuacion:109);
- de dónde sale la fecha de la firma: del escaneado (117 y 154) o del propio PDF (131 y 172).

### 7.2. Llega una firma de la bandeja

1. El subsistema de firmas llama a la clase generada, que llama a `Tramite.recibeLaFirma(…)`, y esta a `EjecucionDelTramite`.
2. **`RespuestaDeLaBandeja`** mira si han firmado o se han negado, y dispara en el motor el evento `FIRMAR` o `RECHAZAR_FIRMA`.
3. El motor vuelve a entrar por el 7.1, como si alguien hubiera pulsado un botón. Su destino es `FirmaRecibida` o `VuelveAtras`.

**Las dos preguntas que se parecen**, en `HistorialDelExpediente`, y **MUST NOT** juntarse:
- `aDondeVuelve`: a dónde va el expediente si no se firma. Es lo que diga `siLoRechazanVuelveA` y, si no dice nada, donde se emitió. La usa `VuelveAtras`.
- `dondeSeEmitio`: de dónde salió de verdad, diga lo que diga `siLoRechazanVuelveA`. La usa `PermisoParaPulsar` para volver a comprobar, al firmar, el botón que lo emitió (Guion:208).

### 7.3. Se abre una pantalla

`BotonesDisponiblesController` busca el guion del expediente y se lo da a **`BotonesDisponibles`**, que por cada botón pregunta a `PermisoParaPulsar`, el mismo que lo exigirá al pulsar.
Por eso la pantalla no puede ofrecer un botón que luego se rechace.

### 7.4. Se da de alta un expediente

1. La clase generada llama a `Tramite.alta(…)`, y esta a `EjecucionDelTramite.alta`.
2. **`ComprobacionDelGuion.exigeQueEsteBien(guion)`**: la primera vez lee el guion entero y después recuerda el resultado.
3. `EjecucionDelTramite.empieza`: que se pueda empezar así (en papel, en representación), los valores de `alCrear` y el estado inicial.

Que sean dos pasos separados sustituye a `seEstaCompilando` (Tramites:46), con el que hoy el Marco adivina si está en un test.
En la aplicación hace lo mismo que hoy; los tests que usan un trámite a medias llaman a `empieza`.

### 7.5. Se generan los ficheros

1. `./gradlew … generaTramites` ejecuta **`GeneradorDeTramites.main`**, que busca todos los `Tramite` y, si se le dice un nombre, se queda con esos.
2. De cada uno, **`ComprobacionAlCompilar`** dice los fallos:
   - primero `ComprobacionDelGuion`, la misma del alta;
   - después las que leen los ficheros del trámite: paneles, avisos, ficha y código;
   - también `ComprobacionDeCamposVacios`, que lee solo el guion pero prueba cada `prepara` y el `alCrear` con expedientes inventados para saber qué campos rellenan. Si uno falla ahí, no se dice nada todavía (Inventados:78);
   - y solo si no hay ningún fallo, `EnsayoDelCodigo`, que ejecuta todo el código del trámite, también con expedientes inventados, y sí dice lo que falla.
3. Si hay fallos, se escriben en la consola y de ese trámite no se toca ningún fichero.
4. Si no, **`FicherosGenerados.escribe`** los escribe: `ClasesDeFase`, `PantallasDeFase`, `DiagramaDeEstados` y `RecorridoEnFrases`, que lleva al final las dudas.

Las advertencias también tienen dos momentos, y hay que conservarlos (Generador:176-177): las de los paneles salen siempre; las del ensayo, solo si no hay fallos, porque pedirlas es ejecutarlo.
Por eso `ComprobacionAlCompilar` calcula los fallos una sola vez (`by lazy`) y `advertencias()` los mira antes de pedir el ensayo.

El build no escribe nada: `TramitesTest` llama a `GeneradorDeTramites.exigeQueTodoEsteAlDia`, que hace los pasos 1 y 2 y compara lo que saldría con lo que hay.

### 7.6. Qué se mira para cada cosa

| Quiero… | Miro |
|---|---|
| Escribir un trámite | `TramiteConSolicitud`, `bloques/` y `vocabulario/` |
| Saber por qué no deja pulsar un botón, o por qué no sale | `PermisoParaPulsar`: quién y `soloSi`. Cómo se comprueba cada quién (el centro, el perfil, el cargo, la persona elegida) está en `Quien`, `exigeSerlo`. Antes de preguntar nada de esto, `BotonesDisponibles` pregunta al motor |
| Cambiar lo que pasa al pulsar | `EjecucionDelBoton` |
| Cambiar cómo se dibuja un documento, en qué orden se firma o cuándo se registra | `EmisionDeDocumentos` |
| Cambiar el texto de un correo | `FirmasRegistroYAvisos` |
| Cambiar una pantalla | `PantallasDeFase`; un campo suelto, `CampoEnPantalla` |
| Entender «Hay trámites mal escritos» | Si ha salido en la aplicación, `comprobacion/internal/`; si ha salido en el build, también `comprobacion/alcompilar/internal/` |
| Añadir una comprobación | `comprobacion/internal/` si basta con leer el guion; `comprobacion/alcompilar/internal/` si hay que leer un fichero del trámite o ejecutar su código |
| Añadir un cargo con turno propio | `Quien`, en su `companion` |

**Añadir una manera de acabar** toca varios sitios, hoy y con cualquier reparto.
La lista **MUST** ir en `CLAUDE.md` y en la documentación de `Destino`:

| Sitio | Hoy | ¿Lo señala el compilador? |
|---|---|---|
| La palabra, en `BloqueDeDestino` | Destino:89 | No |
| Hacerlo, en `EjecucionDelBoton.acabaEn` | Los diez `cumple` | Sí |
| A dónde lleva, en `SalidasDelBoton` | Pulsacion:55 | Sí |
| Ensayarlo, en `EnsayoDelCodigo` | Ensayo:109-117, con `else -> Unit` | Sí: se quita el `else` y se nombran los que no hacen nada |
| Contarlo, en `RecorridoEnFrases` | EnFrases:133-139, con `else` | No |
| Si puede ir a un estado de espera, en `ComprobacionDeEstados` | Repaso:37-41, con `else` | No |

## 8. Ideas descartadas y por qué

| Idea | Por qué no |
|---|---|
| **Solo mover los ficheros a carpetas**, sin cortar nada | Hoy 28 de 31 ficheros están en un mismo círculo: saldrían carpetas que se necesitan todas entre sí y que no dicen nada |
| **Dejar juntas la palabra y el dato** (que `Estado` siga siendo lo que se escribe y lo que se lee) | Es la alternativa seria: ahorra dos clases. Pero la carpeta de esas piezas sería a la vez de quien escribe un trámite y de dentro, y quien la leyó sin conocer el Marco no supo si era suya. Además necesita al ejecutor y el ejecutor a ella. Hoy `Estado` tiene 2 funciones para el trámite y más de diez miembros que no son para él, y el editor los enseña todos juntos |
| **Escribir en un borrador** que luego se convierte en guion | Obliga a decidir cuándo se convierte, y si se pregunta antes de tiempo falta la mitad. Son además clases repetidas |
| **Que `Tramite` herede del guion** | El trámite hereda también todo lo que el Marco se pregunta a sí mismo. Con «tiene un guion» solo hereda palabras |
| **Una escalera de clases para el trámite** (lo escrito, lo ejecutable, el que tiene solicitud) | Quien llega ve varios nombres para lo que en su cabeza es una cosa |
| **Interfaz e implementación** | No hay ninguna pieza con dos implementaciones. Sería un fichero más por cada clase y un salto más al leer |
| **Un módulo de Gradle para el Marco** | Es lo único que haría cumplir `internal` de verdad, pero el Marco usa las entidades que genera Axelor en el mismo módulo que los trámites. Es otro proyecto |
| **Una carpeta por concepto** (documentos, estados, botones) | Cada concepto se escribe, se comprueba, se ejecuta y se dibuja: cada carpeta tendría de todo |
| **Patrón visitante** para los destinos | Más clases para lo que ya hace un `when` sobre una clase sellada |
| **Una interfaz común para todas las comprobaciones** | Cada una necesita cosas distintas y solo las llama un sitio: no hay nada que tratar por igual |
| **Llamar `lenguaje` a la carpeta de los bloques** | Al lado de `vocabulario` son casi la misma palabra, y nadie sabía en cuál mirar |
| **Llamar `compilacion` a comprobar y generar** | Una de las comprobaciones se ejecuta en la aplicación |
| **Llamar `OtrosSubsistemas` a lo que habla con firmas, registro y correos** | Es un cajón: nadie encontró ahí desde dónde se manda un correo |
| **Partir `FirmasRegistroYAvisos`, `PantallasDeFase` o `ComprobacionDeCamposVacios`** | La primera es un solo borde con rótulos; la segunda, una plantilla que se lee de arriba abajo; la tercera, un algoritmo difícil que partido se reparte pero no se entiende mejor |
| **Partir `ComprobacionDeFichaYCodigo`**, que también lleva una «y» | Son 69 líneas y una sola idea: lo que hay que mirar en los ficheros del trámite porque no está en el guion. `ComprobacionDeDocumentosYCampos`, que sí se ha partido, eran 223 y dos listas sin relación |
| **Llamar `faseDeVerificacion` a la palabra que escribe el estado de verificación** | «Fase» es aquí una palabra exacta, el `<fase>` del XML, y esa fase puede tener más estados |
| **`documentoDelInteresado` y `documentoDelCentro`** | El interno también es del centro: invita a registrar y mandar un informe que no debe salir |
| **Cambiar `emite`** | Extraña al principio, pero la alternativa que se probó tampoco se entendió. Se arregla con su documentación |
| **Un fichero para los nombres que comparten servidor y pantalla** | Es otro cajón. Son nombres de botones y de campos de botones: van con `Boton` |
| **Comprobar el trámite del alta con una pieza de Guice** | Añade una anotación, un `Beans.get` y el riesgo de que se cree en cada petición. Un `object` y una función aparte para los tests bastan |
| **Cambiar lo que llaman las clases generadas** | Se perdería la prueba más barata de que no se ha roto nada: que los 81 ficheros no cambien |
| **Que falle escribir en un guion ya leído** y **un `errorSi(condición) { mensaje }` en las comprobaciones** | Son buenas, pero la primera cambia lo que hace el Marco y la segunda es otra mejora. Aparte de esta refactorización |

## 9. Riesgos y coste

### 9.1. Riesgos

| Riesgo | Qué se hace |
|---|---|
| `esDeUnTramite` (Lineas:6) reconoce el Marco por su paquete **exacto**. En cuanto exista una subcarpeta, el Marco se tomaría por un trámite: fallarían las líneas de los mensajes y qué se da por calculado (Destino:125, Guion:48) | Se cambia antes de mover nada. Excluye la raíz exacta y, por prefijo **acabado en punto** (`…marco.guion.`), `bloques`, `vocabulario`, `guion`, `comprobacion`, `ejecucion` y `generacion`. `marco.prueba`, el trámite de los tests, tiene que seguir contando como trámite |
| `Tramites:14` sabe qué trámites son de los tests por el paquete de `Guion`, que se muda | El filtro pasa a ser el prefijo escrito `com.educaflow.tramites.marco` |
| `guion.javaClass.packageName` dice hoy el paquete del trámite (Generador:16 y 161, Tramites:28 y 48). Con el guion aparte diría el del Marco | `Guion.paquete`, que le da `TramiteConSolicitud` al crearlo, sustituye a las cuatro |
| Hoy un `Tramite` **es** un `Guion`. Cuando solo lo **tenga**, Tramites:13, que busca los subtipos de `Guion`, encontraría cero trámites, y las conversiones de Tramites:15 y Guion:329 compilarían y fallarían al ejecutarse; la segunda sostiene los botones de la pantalla | En el paso 5 se busca `TramiteConSolicitud` y se toma su `guion`, también en `guionDe`. Lo primero lo ve ya `TramitesTest`, que cuenta los `Tramite.kt`; lo segundo, PantallasTest:39 |
| `MundoDePrueba.kt` simula `Oficina` comparando **como texto** el nombre de cada método, y a lo que no conoce contesta `null`. Un cambio de nombre pasaría sin ruido | Antes de renombrar nada, que falle ante un nombre que no conoce. Hay que nombrar los seis que hoy caen a propósito en ese `null`: `poneAFirmar`, `avisa`, `avisaDelTurno`, `explicaLaDevolucion`, `daElAcceso` y `quitaElAcceso` |
| `system-template-views.xml:85` nombra el controlador y ningún test lo mira | En el mismo paso, un test que compruebe que esa clase y ese método existen, y abrir una pantalla |
| `tramites.gradle:9` nombra el `main` en un texto | Se cambia en el mismo paso que mueve el `main`, el 6, y se ejecuta la orden a mano: `just build` no usa ese fichero y no avisaría |
| Sin `seEstaCompilando`, los tests que dan de alta con un trámite a medias fallarían en la comprobación | `prueba/Fases.kt:22` y `ServidorTest.kt:386` llaman a `EjecucionDelTramite(elTramite.guion).empieza(contexto)`, porque `TramiteConSolicitud` no tiene `empieza`, y sobra la llamada previa de `CentroDePrueba.kt:172`. Y un test nuevo: `alta` con un trámite mal escrito se rechaza |
| `yaSeRegistro` y `sePresentoEnPapel` se comparan por ser **el mismo objeto** (EnFrases:113) | Una sola instancia de cada una, en `Guion` |
| `RecorridoEnFrases` lee por reflexión los nombres de las reglas y sus campos (EnFrases:182-191) | No se renombran `NoHaceMasDe`, `DentroDeAlMenos` ni sus campos |
| Se guardan en la base de datos el nombre de `PhaseEventManagerImpl` en cada tarea de firma (Guion:322) y `ReferenciaEstadoExpediente` | No se tocan |
| Muchos mensajes de error citan palabras del lenguaje: Guion:72, 84, 86 y 152, Solicitud:16, Repaso:38, 39, 51, 68, 111, 114 y 115, RepasoDeDatos:43, 50, 51, 67, 69, 78, 107, 108, 109, 149, 165, 188, 201, 208 y 214, Caminos:188, Fuentes:23, Paneles:85, 94 y 127, Campos:57 y Reglas:46 | El IDE no los cambia: se buscan a mano. Muchos los comprueba un test por su texto: GuionesCorrectosTest:37 busca `"hueco"`, que pasa a «recuadro». Ninguno sale hoy en los `recorrido.txt` generados, así que cambiarlos no los toca |
| Una lambda con un parámetro llamado `documento` hace caer al compilador (Kotlin 2.2.21) si la clase base tiene un `private fun documento(…)` | La función privada de `TramiteConSolicitud` se llama `anyadeDocumento` |
| Dentro de las llaves de una palabra, `guion` puede ser el del bloque de dentro y el compilador lo rechaza | En `faseDeEntrada` se escribe `this@TramiteConSolicitud.guion` |
| `just build` falla si hay código duplicado o un método pasa de 30 de CRAP, y `Generador.escribeSiEstaBien` está justo en 30 | No puede ganar ni una rama: al partirlo tiene que bajar |

**Qué está comprobado y qué no.**
- Comprobado leyendo el código: las citas de este documento.
- Comprobado compilando, en una carpeta temporal ya borrada, con el compilador del proyecto: un ejemplo mínimo del lenguaje con bloques separados del guion, y las dos formas de `cumple`.
- Dicho por quienes hicieron las propuestas, que lo probaron en copias del repositorio y yo no he repetido: que separar las palabras del guion con el trámite teniendo uno pasa los 205 tests del Marco y deja idénticos los 81 generados.
- Comprobado por quien atacó esta decisión: ha cruzado el reparto del apartado 4 con todas las llamadas del Marco compilado, y las dos que incumplían el apartado 3 (`ponLosValoresIniciales` y las constantes del generador) ya están corregidas. En la segunda ronda lo ha repetido y no sale ninguna más.
- Comprobado por él compilando: `boton.loDisparaElSistema` no deja usar después el valor sin `!!`, y una clase `internal` contesta `INTERNAL` aunque sus miembros contesten `PUBLIC`.
- Comprobado con el Marco compilado: `kotlinFunction` contesta `INTERNAL` a las funciones sueltas `internal` de `Condicion.kt` y `null` a sus getters.
- **No comprobado por nadie**: esta combinación exacta entera. Tampoco `cpdCheck`, `crapCheck`, las reglas C30 a C32 ni la aplicación arrancada. Por eso la migración va en pasos pequeños.

### 9.2. Coste

- 31 ficheros del Marco, los 5 trámites, 16 ficheros de tests más los del trámite de prueba, el skill `developer-create-expediente` y siete documentos.
- 0 ficheros generados, 0 cambios en la base de datos.
- Unas 3100 líneas antes y después, sin contar blancos ni imports: no se escribe código nuevo, se reparte.
- Lo que más se nota después es aprenderse los nombres. Por eso en el lenguaje solo cambian los de la tabla 5.1.

### 9.3. Orden de la migración

Cada paso acaba con `just build` en verde y con `generaTramites` de todos los trámites sin ningún cambio en los 81 generados.
Se puede parar al final de cualquiera: por eso cada paso actualiza en el skill lo que él cambia, que ningún test vigila.

1. **Red de tests.** `MundoDePrueba` falla ante un método que no conoce; test de la clase y el método que nombra `system-template-views.xml`; tests de `esDeUnTramite` con lo que ya se cumple: la raíz, `shared`, `marco.prueba` y un trámite de verdad.
2. **Lo que depende de dónde está el Marco.** `esDeUnTramite` por prefijo, con los tests de las seis carpetas que habrá (con la regla de hoy fallarían), el filtro de `Tramites:14` escrito, el alta en dos pasos y fuera `seEstaCompilando`.
3. **Los destinos y las firmas dejan de ejecutarse solos.** `Actuacion` se parte en `EjecucionDelBoton` y `EmisionDeDocumentos`.
4. **El guion deja de atender y de vigilar.** Salen `EjecucionDelTramite`, `PermisoParaPulsar` e `HistorialDelExpediente`.
5. **El trámite tiene un guion.** `TramiteConSolicitud`, `Guion` sin abstracto, `BloqueDeEstado` y `BloqueDeDocumento`. Quien busca los trámites busca `TramiteConSolicitud` y toma su `guion`, también en `guionDe`; y `guion.javaClass.packageName` pasa a `guion.paquete`. En el skill `developer-create-expediente`, los nombres de clase que cambian aquí.
6. **Los cortes pequeños.** `Generador` en cuatro, con el `mainClass` de `tramites.gradle` en el mismo cambio, `Tramites` desaparece, el diagrama, `Paneles` en dos, `RepasoDeDatos` en dos, los valores posibles, la lectura de getters y `Quien.datos`.
7. **Las carpetas.** Cada fichero a su sitio con su nombre de clase definitivo, el XML, las reglas C30 a C32, cada una vista en rojo una vez con su infracción, y, en el skill, los `import` del ejemplo y la lista de lo que hay en cada paquete (`guion.md`, líneas 13-17 y 79).
8. **Los nombres por dentro**, los de la segunda tabla de 5.3.
9. **El lenguaje**, los de la tabla 5.1, y el dato que guarda cada palabra, la primera tabla de 5.3: los 5 trámites, los tests, los mensajes de error, el skill con `/k-skill`, `k-tramite` y `shared/CLAUDE.md:10`, todo a la vez.
10. **La documentación.** `marco/CLAUDE.md` escrito de nuevo (en la primera línea, que para escribir un trámite se va al skill `developer-create-expediente`; la idea, el dibujo, qué se ejecuta cuándo, una tabla por carpeta, cómo se sigue una petición, dónde se añade cada cosa y, conservado de hoy con los nombres nuevos, «Cómo razona `Caminos`» y las reglas), lo que quede de `shared/CLAUDE.md`, el `CLAUDE.md` de la raíz, `agent_docs/architecture.md` y `k-tipo-expediente`. Al acabar, se le da a alguien que no conozca el Marco y se le pregunta para qué sirve y dónde tocaría cada cosa del 7.6.

Con los pasos 1 a 5 ya está arreglado lo que más cuesta entender.

## 10. Por qué esta y no las otras

Había seis propuestas y se parecían en mucho.
Que varias coincidan no prueba nada, así que las he comparado por lo que entendió quien las leyó sin conocer el Marco, y después por lo que hay que recordar para usarlas.

**Había dos familias.**
Tres dejaban juntas la palabra y el dato, y tres las separaban.
Separarlas cuesta dos clases y da las tres cosas que se piden:
- **Se entiende desde fuera.** Se puede decir en una frase para quién es cada carpeta. Con lo otro, la carpeta de las piezas era de quien escribe el trámite y a la vez de dentro, y los lectores preguntaron de quién era.
- **Es más sencilla de recordar.** Una regla, «si dentro de unas llaves hay palabras nuevas, son las de un `BloqueDe…`», sustituye a saber qué parte de `Estado` es para uno.
- **Las dependencias van en un sentido.** Con lo otro queda un ciclo entre la carpeta del guion y la suya de dentro.

**La base es la que hace que el trámite tenga un guion**, por tres razones:
- El guion existe desde la primera línea: no hay nada que terminar ni que copiar, y por eso no hay errores de orden.
- Las tres maneras de entrar están a la vista en la raíz, que era lo que nadie encontraba en el Marco de hoy.
- Quien hereda de `TramiteConSolicitud` solo recibe palabras.

**De las demás tomo cinco cosas**, cada una porque arregla algo que en la base no se entendió:

| Qué | Qué arregla |
|---|---|
| Los nombres `BloqueDe…`, y que la carpeta se llame `bloques` | Con `lenguaje` y `vocabulario` nadie sabía en cuál mirar. Los `BloqueDe…` se entendieron con seguridad |
| `FirmasRegistroYAvisos` | Se encuentra desde dónde se manda un correo |
| `BotonesDisponibles` | «Lo que puede», ¿quién? |
| `alcompilar` colgando de `comprobacion`, sin una carpeta hermana para lo demás | Se ve qué no llega nunca a la aplicación, y todo `internal` significa lo mismo |
| `HistorialDelExpediente` en `ejecucion` | A quien leía `guion/` le extrañaba encontrar ahí algo de un expediente concreto |

**Lo que pago por ello:**
- Once clases y veintiún ficheros más que hoy.
- Una flecha que no es evidente, la de `bloques` a `HistorialDelExpediente`. Está justificada en el apartado 3 y vigilada por la C30.
- Cambiar `system-template-views.xml`, que la base evitaba dejando el nombre viejo del controlador. Prefiero un cambio de una línea con su test a que una de las tres entradas del Marco tenga un nombre que no se entiende.

**De la petición del dueño, lo que se aplica y lo que no:**

| Idea | ¿Se aplica? |
|---|---|
| Capas | Sí: seis, con las flechas en un solo sentido |
| Parte pública y carpeta «internal» | Sí, en las cuatro carpetas que tienen algo que esconder, y con reglas que lo hacen cumplir |
| Separar interfaz e implementación | No: no hay ninguna pieza con dos implementaciones. Lo que sí se separa es lo que se escribe, lo que se guarda y lo que se ejecuta |
| Cambiar nombres | Sí: casi todas las clases, las palabras de la tabla 5.1 y los métodos y datos del apartado 5.3 |
| Una responsabilidad por clase | Sí: se parten `Guion`, `Estado`, `Documento`, `Actuacion`, `Generador`, `Tramites` y `RepasoDeDatos`, que son las que hacían varias cosas |

## 11. Objeciones

### 11.1. Las que han cambiado la decisión

Ha habido dos rondas de ataques.
Ninguna cambia las carpetas ni las flechas entre ellas.

#### Primera ronda (`ataque-sencillez-1.md`, `ataque-viabilidad-1.md`, `novato-final-1.md`)

| Objeción | Qué se ha cambiado |
|---|---|
| `ponLosValoresIniciales` no puede ir a `ejecucion` (sencillez L5, viabilidad 1) | Se queda en `Guion`: 4.2 y 6.2 |
| El paso 1 no podía acabar en verde (viabilidad 2) | Los tests de las carpetas nuevas van en el 2, con la regla |
| La C31 no se podía escribir como se decía (viabilidad 3) | Las dos señales juntas, y lo que se escapa, dicho: apartado 2 |
| `guionDe` privada, y funciones que usan los tests y faltaban en la API (viabilidad 4) | 4.1 y 6.2 |
| `AVISO` y `ORDEN` en la raíz hacían un ciclo (viabilidad 5) | A `FicherosGenerados`: 4.1 |
| Entre los pasos 5 y 8 el skill enseñaba a escribir trámites que no compilan, y faltaban tres sitios por citar (viabilidad 6) | 9.3 y 4.3 |
| `tramites.gradle` iba un paso tarde (viabilidad 7) | Pasa al 6 |
| Los huecos menores: botones de más, `rechaza`, `advertencias()`, listas perezosas, `MundoDePrueba`, `orientacion` (viabilidad 8) | 6.3, 4.2, 7.5, 6.2, 9.1 y 4.1 |
| La frontera entre `comprobacion` y `alcompilar` estaba mal dicha, y el código se ejecuta antes de lo que se decía (sencillez I1 e I2, y el lector de la muestra) | La regla nueva, en 2, 1, 7.5 y 7.6 |
| La palabra cambiaba y el dato que la guarda no (sencillez I3) | «El dato se llama como la palabra que lo escribe»: 5.3 |
| Un botón sigue cambiando el expediente, y `prepara` era dos cosas (sencillez I4) | La frase 3 del apartado 0, y `haceSusCalculos` |
| `CircuitoDeFirmas` hace más que firmas (sencillez I5) | `EmisionDeDocumentos`. Los tres lectores que vieron ese nombre, o en singular, lo buscaron para el PDF (`novato-2.md:72`, `novato-5.md:60`, `novato-6.md:81`), y dos de ellos también para el registro y las firmas; quien vio el otro solo pensó en el orden de los firmantes (`novato-1.md:87`, `novato-3.md:74`, `novato-final-1.md:64`) |
| «Cumple» era tres cosas (sencillez I6) | El `when` se llama `acabaEn` |
| `campoDelQueHabla` no siempre es un campo; la regla de los bloques tenía excepciones; el dibujo; `noSePuedeSeguir` hacia atrás; «borrar» no borra (sencillez L2, L3, L4, L6 y L7) | 5.3, 2, 1, 4.1 y 7.1 |

#### Segunda ronda (`ataque-sencillez-2.md`, `ataque-viabilidad-2.md`, `novato-final-2.md`)

| Objeción | Qué se ha cambiado |
|---|---|
| Quedaban sin cambiar métodos que no dicen qué devuelven (sencillez I1) | Los de la lista, casi todos, y cuatro más del mismo tipo que no traía (`vacios`, `sinTocar`, `alcanzables`, `quePuedenAcabar`). Y la regla para que no vuelva a pasar: 5.3 |
| `VuelveDondeSeEmitio` no siempre vuelve ahí, y son dos funciones (sencillez I2) | `VuelveAtras`, `aDondeVuelve` y `dondeSeEmitio`: 4.2, 5.3, 6.2, 7.1 y 7.2. Y lo que `siLoRechazanVuelveA` hace de más, dicho en 5.2 |
| `faseDeVerificacion` escribe un estado, no una fase (sencillez I3) | `estadoDeVerificacion`: 5.1, 5.2 y 6.1. Los dos lectores de la muestra la habían evitado |
| `ComprobacionDeDocumentosYCampos` son dos clases (sencillez I4) | Se parte por el rótulo que ya tiene: 2, 4.1 y 9.3 |
| `PDF` y `PDF_O_FOTO` son vocabulario, no un bloque (sencillez L1) | A `vocabulario/Reglas.kt`. Desaparece la excepción que obligaba a escribir la constante de otra manera en `guion` |
| Quién lo es se decide en `Quien`; faltaban dos estados de la entrada; la regla de los nombres no la cumplía su tabla; `ComprobacionDeCamposVacios` dice más cosas; «ficha» y «fase» sin explicar (sencillez L2 a L6) | 2 y 7.6; 4.2 y 6.2; 5.3; 2; 1 |
| `loDisparaElSistema` no compila en dos sitios (viabilidad 1) | La excepción, en su fila de 5.3 |
| `borraElMotivoDeLaDevolucion` no puede ir a `ejecucion` (viabilidad 2) | Se queda en `Guion`: 4.2 y 6.2 |
| A la C31 se le escapan las clases `internal` enteras (viabilidad 3) | La tercera señal: 2 |
| El caso que incumple cada regla no tenía sitio (viabilidad 4) | Se comprueba una vez a mano, y ninguna regla se da por cumplida sin clases: 2 y 9.3 |
| Lo que depende de que el trámite sea un `Guion`; `shared` podía usar el Marco; `Tramites.exige`; los mensajes con «hueco»; `falloDelEnumerado`; `guion.paneles` y `Fases.kt` (viabilidad 5 a 10) | 9.1 y 9.3; la C32; 4.1 y 6.2; 9.1; 4.1; 5.3 y 9.1 |

### 11.2. Las que se rechazan, enteras o en parte

| Objeción | Por qué no |
|---|---|
| **Llamar `CaminosDelBoton` y `Camino` a `SalidasDelBoton` y `Salida`** (sencillez L1) | El problema es real, pero está en la otra palabra: lo que choca es `Clase.SALIDA`, que pasa a `CON_REGISTRO_DE_SALIDA`. `SalidasDelBoton` lo entendieron todos los que lo leyeron. Y «camino» es ya, en `ComprobacionDeCamposVacios` y en sus mensajes, el recorrido entero por varios estados, no lo que hace un botón |
| **Dar la vuelta a las comprobaciones, la condición delante y el mensaje detrás** (sencillez L8) | Sería mejor, pero son decenas de líneas reescritas a mano en el mismo cambio en el que esos ficheros se mudan, y se perdería ver que solo se han mudado. Que las funciones se llamen `fallosDeLasFirmas`, `fallosDelCircuito`… ya dice qué mira cada una. Es una mejora aparte, que se puede hacer cualquier otro día sin tocar nada más. Un paso «opcional» en un plan solo deja la decisión a quien lo aplica |
| **Quitar del código, y no solo del dibujo, la flecha de `bloques` a `ejecucion`** (lo que sugiere sencillez L4) | Nadie lo pide abiertamente, pero se ha mirado: `fechaDePresentacion(expediente)` se escribe dentro de `pide { }` y necesita el historial. Cortarla obligaría a pasar una función de una carpeta a otra solo por el dibujo |
| **Un fichero para `BloqueDePersona`** (una de las dos salidas de sencillez L3) | Son dos funciones que solo existen dentro de `interesado { }`. Basta con decir dónde está |
| **Un fichero para `noSePuedeSeguir`** (una de las dos salidas de sencillez L6) | Es una función de dos líneas |
| **Quitar en la C31 el sufijo `$default` y preguntar por la función de debajo** (viabilidad 3) | Los miembros de clase llevan la marca también en esa variante. Solo serviría para una función suelta `internal` con parámetros por defecto: más código en la regla para un caso que hoy no existe en el Marco |

De la segunda ronda:

| Objeción | Por qué no |
|---|---|
| **Cambiar `quienesLoEmiten` por `quienesEmiten`** (parte de sencillez I1) | El problema eran los otros dos. «Quiénes» ya dice que son personas; se deja, y los otros dos se ponen a juego: `estadosQueLoEmiten` y `botonesQueLoEmiten` |
| **Cambiar `nadaQueExigir`** (parte de sencillez I1) | Es privada y se lee al lado de donde se usa (Pide:52, 63 y 69). La duda era cuál de las tres usar desde fuera, y desde fuera quedan dos, con nombres que las distinguen |
| **Que nadie dice que `Guion.paquete` sustituye a las cuatro llamadas a `packageName`** (parte de viabilidad 5) | Ya estaba, con las cuatro citas, en la tabla de 9.1. Lo que sí faltaba, y se ha añadido, es buscar los trámites y convertirlos |
| **Poner en la C31 que `tramites/shared` no usa el Marco** (viabilidad 6) | Se acepta la regla, pero va en la C32: la C31 es sobre lo que ve quien escribe un trámite, y la C32, sobre quién no puede mirar a quién fuera del Marco |

**Del primer lector de la muestra (`novato-final-1.md`).**
Acertó para qué sirve el Marco, el ejemplo entero y los cuatro ficheros que se le pidieron, y no encontró ningún nombre que le impidiera usarlo.
Contra lo que es de verdad:
- Se quedó corto con `CircuitoDeFirmas`, y no supo situar `alcompilar`: las dos cosas se han corregido.
- Dudó de qué incluye `faseDeVerificacion` (hoy `estadoDeVerificacion`), de `soloSi`, y de `conAnexos` frente a `alFinalDelPdf`: no son nombres malos, falta una frase, y se ha añadido en 5.2.
- Dijo que `PermisoParaPulsar`, `BotonesDisponibles` y `BotonesDisponiblesController` son tres sitios para una pregunta. No se juntan: uno decide, otro hace la lista para la pantalla y el tercero es la entrada que nombra el XML. El 7.6 dice en cuál se mira.
- De `emite`, `en`, `borra`, `segun`, `interesado`, `guion` y `reglas` dice que le extrañaron, pero acertó con todos: no se cambian.

**Del segundo lector (`novato-final-2.md`).**
Tampoco encontró ningún nombre que le impidiera usarlo, y contó bien para qué sirve el Marco, el ejemplo entero y a dónde ir en los cuatro casos.
Lo que supuso, contra lo que es de verdad:
- Acertó con `sePuedeReasignar`, `puedeDesistir`, `aquiNoSeLlega`, `segun` frente a `pideYDecide`, `MapaDelTramite`, `ValoresPosibles` y `EnsayoDelCodigo`, que daba por dudosos: no se cambian.
- Para la beca evitó `faseDeVerificacion` y escribió `devuelveA(ENTRADA_DATOS)` a mano. Funciona, pero en papel volvería a los datos y no al escaneado: es la prueba de que faltaba decirlo, y está en 5.2 (`estadoDeVerificacion` y `pideSubsanar`).
- Puso `siLoRechazanVuelveA` con el estado al que se vuelve de todas formas, y no supo si `anexos` era obligatorio: las dos cosas están ahora en 5.2.
- Dudó de `rechaza`, que hoy no tiene ni una frase: se le pone.
- Dijo que `LecturaDeGetters` es fontanería y no vocabulario. Es verdad, pero la usan `Condicion` y `Aviso`, y `vocabulario` no puede mirar a ninguna otra carpeta. Una carpeta más solo para ese fichero sería peor; ya está marcado como no público.
- No supo si las comprobaciones de `comprobacion/internal/` se hacen también al compilar. Sí, y lo dicen el apartado 2 y el 7.6, que él no tenía delante: van a `marco/CLAUDE.md`.
- No supo dónde se declaran los estados, el modelo y las plantillas. No es del Marco: lo cuenta el skill `developer-create-expediente`, y la primera línea de `marco/CLAUDE.md` enviará a él: 9.3, paso 10.
