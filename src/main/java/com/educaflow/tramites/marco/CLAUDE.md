# `tramites/marco` — lo que hace que un trámite sea un solo fichero

Un trámite se escribe en `Tramite.kt` como un dato: documentos, estados y botones.
Aquí está lo que lo lee, lo comprueba, genera de él las clases y las pantallas que pide el motor, y lo cumple.
Cómo se escribe un trámite está en el skill `developer-create-expediente` (`.claude/skills/developer-create-expediente/`); esta página es para quien cambia el marco.

## Qué hace cada fichero

| | |
|---|---|
| **El lenguaje**: lo que se puede escribir en un `Tramite.kt` | |
| `Guion.kt`, `Solicitud.kt` | el trámite entero; las fases ENTRADA y VERIFICACION, iguales en todos |
| `Estado.kt`, `Pide.kt`, `Destino.kt` | qué hay en un estado y en un botón; qué pide y con qué reglas; en qué acaba |
| `Documento.kt`, `Quien.kt` | de dónde sale un documento, quién lo firma y sus campos; quién puede actuar |
| `Condicion.kt`, `Reglas.kt` | una condición, a la vez para el servidor, la pantalla y las frases; plazos y reglas propias |
| **Tramitar**: lo único que se ejecuta con un expediente de verdad | |
| `Actuacion.kt` | cumple el botón pulsado: vaciar, dar acceso, dibujar, firmar, registrar, avisar, cambiar de estado |
| `Oficina.kt` | lo único que habla con firmas, registro, avisos y permisos |
| `EstadosDeFirma.kt` | los estados en los que se espera una firma, con sus botones y sus reglas |
| `AvisoDeFirma.kt` | alguien firma, o se niega, en su bandeja |
| `LoQuePuedeController.kt` | al abrir una pantalla, qué botones puede pulsar quien la mira |
| **Comprobar**: al compilar | |
| `Tramites.kt` | encuentra todos los guiones y decide cuándo se miran |
| `Repaso.kt`, `RepasoDeDatos.kt` | lo que está mal escrito, sin ejecutar nada |
| `RepasoDeAvisos.kt` | que por correo no se le mande al interesado algo que no es para él: para si no lo ve en ningún sitio, y es un `OJO` si también lo escribe otro o va en un informe |
| `Pulsacion.kt`, `Caminos.kt` | los sitios en los que puede acabar un botón; el trámite recorrido sabiendo qué está relleno en cada punto (abajo) |
| `LoQueImprime.kt` | qué campos escribe cada plantilla de PDF, para ver si alguno puede salir en blanco |
| `Ensayo.kt`, `Inventados.kt` | ejecuta las reglas, los cálculos y los PDF con expedientes inventados |
| `Paneles.kt`, `Fuentes.kt` | lo que está mal en `views.xml`, en la ficha y en el código del trámite |
| **Generar** | |
| `Generador.kt` | las clases de fase, los validadores y los diagramas; `tramites.gradle` lo lanza |
| `Pantallas.kt`, `Campos.kt` | los `views.xml` de cada fase |
| `Recorrido.kt`, `EnFrases.kt` | `recorrido.txt`, el trámite contado para una persona |
| `Lineas.kt` | en qué línea del `Tramite.kt` está algo, para los mensajes |

## Por dónde pasa una petición

1. El motor comprueba el `uidEstado` y el `profile` del estado y busca las reglas en el validador generado, que las pide a `Guion.reglas(…)`.
   De ahí saca también **qué campos admite del navegador**: solo los que pide el botón.
2. Si se cumplen, la clase de fase generada llama a `Guion.atiende(…)`.
3. `Guion.exigeQuePueda(…)`: quién pulsa y si el botón se puede pulsar ahora, contra el expediente **guardado**.
   Es la única guarda, y la misma que usa la pantalla.
4. Si firma algo que emitió antes, se vuelve a comprobar lo que se comprobó al emitirlo.
5. `Actuacion.haz(…)`, siempre en este orden: vaciar lo que no toca, dar y quitar accesos, `prepara` y el destino.
   Un documento se dibuja, se firma, se guarda, se registra, se avisa y sigue por su `alCompletarse`.

La firma en bandeja vuelve por `Guion.recibeLaFirma(…)`, que dispara `FIRMAR` o `RECHAZAR_FIRMA` en el motor: pasa por lo mismo.

## Cómo razona `Caminos`

Es lo único del marco que no es evidente. Parte de los estados en los que empieza un expediente y pulsa cada botón de cada estado al que se puede llegar, anotando en un `Momento`:
- **qué está relleno**, y con qué condiciones: un campo pedido con `soloSi(cuando(A))` lo está solo si se sabe que A se cumplía;
- **qué se ha decidido** por ese camino, para no contar una firma que solo toca al conceder cuando se ha denegado;
- **dónde se emitió** lo que espera firma, que es a donde se vuelve con «Atrás».

En cada paso pregunta si lo que hace falta (`Pulsacion.HaceFalta`) está relleno. Hay tres respuestas:
- **sí**: nada;
- **seguro que no**: fallo, y no se genera. Solo cuando todo lo que hay en medio son enumerados y casillas que alguien elige;
- **no se sabe**, porque hay una condición con palabras, un `prepara` o un campo optativo: una duda, que `EnFrases` escribe con `OJO`. En ejecución, si falta la persona, la decisión, el fichero o el firmante, `noSePuedeSeguir` rechaza el botón con un mensaje; si falta un **texto** (un motivo, un campo de un PDF), nada lo para y sale en blanco.

Lo que hace un `prepara` no se puede leer: `Inventados.loQueHace` lo ejecuta con varios expedientes inventados y mira qué campos cambia siempre, a veces o deja vacíos.

`Caminos` lo ejecutan el generador y los tests. Al dar de alta un expediente en la aplicación solo se pasa `Repaso`.

## Dónde se añade algo

| Hace falta | Se toca |
|---|---|
| un cargo con turno propio | `Quien`, en su `companion` |
| otra manera de firmar | una clase más de `Firma` en `Documento.kt`; si espera, su estado en `EstadosDeFirma.kt` |
| algo más en un aviso | `Aviso` en `Destino.kt` y `Oficina.avisa`; que nadie lea lo que no debe lo mira `RepasoDeAvisos` |
| otro destino | una clase más de `Destino` y su función en `Salidas`; el compilador señala el `when` de `Pulsacion.kt`, y hay que mirar también `Ensayo.sigue` y `EnFrases.motivo` |
| otra clase de documento | `Clase` en `Documento.kt`; el compilador señala `Oficina.registra` |
| una regla con nombre para muchos trámites | `base/infrastructure/validation/rules`; aquí solo las que necesitan el guion |
| otra comprobación de los guiones | `Repaso` si basta leerlo, `Caminos` si depende de por dónde se llega, `Ensayo` si hay que ejecutarlo |
| un campo que se pinta de otra manera | `Campos` |

Después, `generaTramites` de todos los trámites y revisar el diff de lo generado.

## Reglas

- Los tests de `src/test/java/com/educaflow/tramites/marco` son **obligatorios**: un fallo aquí es un fallo en todos los trámites a la vez, y es lo único que ve si alguien puede hacer lo que no debe.
- `ServidorTest` y `PantallaDePruebaTest` usan un trámite inventado, `prueba/Tramite.kt`; `ServidorConOtrosGuionesTest` y `CaminosTest`, otros más pequeños con sus mismos estados.
  Lo que esperan está escrito a mano y **MUST NOT** sacarse del marco: si no, un error se daría la razón a sí mismo.
  Una pieza nueva se añade a ese trámite, con su test de quién puede, qué se exige y qué pasa en qué orden.
- Lo que solo necesita un trámite no va aquí: va en su `Tramite.kt` o en un fichero de su carpeta.
- Un mensaje dice qué trámite, dónde y cómo se arregla.
- Una comprobación que a veces se equivoque **MUST NOT** parar: es un `OJO` en el recorrido (`Caminos.dudas`, `RepasoDeAvisos.dudas`). No se adivina por el parecido de los nombres.
  `GuionesCorrectosTest` tiene trámites correctos y rebuscados que se tienen que generar: si una comprobación nueva para alguno, la comprobación está mal.
- Si `TramitesTest` dice que lo generado no es lo que dice `Tramite.kt` y nadie ha tocado un `Tramite.kt`, lo ha cambiado el marco. Regenerar lo pone en verde también cuando está mal: primero se revisa el diff.
