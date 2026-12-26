# `tramites/marco` — el Marco: un trámite en un solo fichero

**Para escribir un trámite, o cambiarlo, ve al skill `developer-create-expediente`** (`.claude/skills/developer-create-expediente/`); esta página es para quien cambia el Marco.

## La idea

Un **trámite** es algo que se puede pedir en la secretaría virtual: un certificado, una convalidación.
El Marco sirve para programarlo escribiendo un solo fichero, `Tramite.kt`, que dice qué documentos tiene, por qué estados pasa y qué hace cada botón.
Lo acompañan unos pocos XML, también escritos a mano, que no dicen qué pasa: la ficha del trámite, sus fases y estados (`TipoExpedienteInstance.xml`), sus campos (`domains.xml`), las plantillas de sus PDF (`documentospdf/`) y, si los necesita, paneles propios (`views.xml`); cómo se escriben lo dice el skill.
Escribirlo no hace nada todavía: solo rellena un **guion**, que es la descripción del trámite guardada como un dato.
Después, tres partes leen ese guion:
- la **comprobación** mira que esté bien escrito;
- la **generación** escribe las pantallas y las clases que necesita la aplicación;
- la **ejecución** hace lo que dice el guion cuando alguien pulsa un botón.

Un `Tramite.kt` es así (el de `tramites/alumnos/certificado_academico/v1/`, recortado y sin sus `import`):

```kotlin
object Tramite : TramiteConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, admitePapel = true, admiteRepresentacion = true) {
    init {
        val certificado = documentoConRegistroDeSalida(Expediente::getPdfCertificado, "el certificado", TipoDocumentoPdf.CERTIFICADO.fileName) {
            firmaEnBandeja(CargoCodigo.SECRETARIO, recuadroDeFirma = "firmaSecretario", estadoDeEspera = States.Firma.PENDIENTE_FIRMA_SECRETARIO)
            alCompletarse { vaA(States.Cierre.EMITIDO) }
        }
        val solicitud = faseDeEntrada(TipoDocumentoPdf.SOLICITUD.fileName, pide = { campo(Expediente::getTipoCertificado) }, alPresentarla = { vaA(States.Verificacion.PENDIENTE_VERIFICACION) })
        en(States.Verificacion.PENDIENTE_VERIFICACION, turno = Quien.UNIDAD_TRAMITADORA, aLaVista = solicitud) {
            boton("VERIFICAR", "Siguiente") {
                prepara { expediente -> expediente.fechaVerificacion = hoy() }
                pideYDecide(ExpedienteResoluble::getResultadoVerificacion) { valor ->
                    when (valor) {
                        ResultadoVerificacion.CORRECTO -> emite(certificado)
                        ResultadoVerificacion.SUBSANAR -> { pide { texto(ExpedienteResoluble::getTextoSubsanacion) }; pideSubsanar(ExpedienteResoluble::getTextoSubsanacion) }
                    }
                }
            }
        }
    }
}
```

Por eso hay una carpeta para lo que se escribe dentro de las llaves (`bloques`), otra para las palabras que se usan en todas partes (`vocabulario`), otra para el dato (`guion`) y una para cada una de las tres partes que lo leen.

```
        LO QUE CORRE EN LA APLICACIÓN                 │      SOLO AL COMPILAR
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

Las flechas dicen quién usa a quién, siempre en un solo sentido: si una carpeta usa otra, esa no la usa a ella.
El dibujo solo pone las principales; todas están en «Quién puede usar a quién».

### Las palabras que hay que saber

| Palabra | Qué es |
|---|---|
| **Expediente** | Lo que pide una persona concreta. Hay un trámite y muchos expedientes |
| **Guion** | Lo que dice un `Tramite.kt`, ya leído y guardado como dato |
| **Estado** | Dónde está un expediente: esperando el pago, esperando una firma, cerrado |
| **Fase** | Un grupo de estados seguidos, con nombre propio: la entrada, la verificación, el cierre. Es el `<fase>` del `TipoExpedienteInstance.xml`, y cada una tiene sus clases y sus pantallas generadas |
| **Estado de espera** | El estado en el que un documento espera una firma. `Tramite.kt` solo dice cuál es, con `estadoDeEspera = …`; lo que se ve y se pulsa en él lo pone el Marco |
| **Ficha** | El `TramiteInstance.xml`: a quién va dirigido el trámite, si se puede presentar en nombre de otro y, en su `<acl>`, qué perfil se le da en él a un cargo que no lo tiene |
| **Turno** | A quién le toca hacer algo en un estado |
| **Botón** y **evento** | El evento es el nombre interno de un botón, como `VERIFICAR`. Hay botones que no pulsa nadie: los dispara el servidor cuando llega una firma |
| **Destino** | En qué acaba un botón: pasa a otro estado, emite un documento, devuelve la solicitud, se cierra |
| **Emitir** un documento | Hacer su PDF y llevarlo por todo su recorrido: firmas, registro y aviso |
| **Bloque** | Lo que se puede escribir dentro de unas llaves `{ }` |
| **Bandeja de firmas** | La pantalla en la que un cargo del centro encuentra los documentos que tiene que firmar. Es de `subsystem/firmas` |
| **La oficina** | Quienes tramitan desde el centro: la unidad tramitadora, la dirección, la secretaría. Un tutor al que se elige para que informe es del centro, pero no de la oficina: por eso se le avisa cuando le toca |
| **Perfil** | Con qué papel está alguien en un expediente: `CREADOR`, `TRAMITADOR`, `DIRECTOR`… Un estado puede pedir uno |
| **En papel** | La persona entrega la solicitud en el centro, firmada a mano, y la oficina la escanea y copia sus datos |
| **Panel** | Un recuadro de una pantalla con varios campos |
| **El motor** | `subsystem/tramitador`, que lleva cualquier expediente de un estado a otro. No conoce el Marco: busca unas clases por su nombre, y son las que genera el Marco |
| **`recorrido.txt`** | El trámite contado con frases. Se genera para que una persona lo compare con lo que se pidió |

### Qué se ejecuta cuándo

> Si la función que se escribe en `Tramite.kt` **recibe el expediente, o lo que alguien ha tecleado en él**, se ejecuta con cada expediente. Si no, se ejecuta **una sola vez**, cuando la aplicación lee el trámite, y solo sirve para rellenar el guion.
> Hay una excepción, `segun` y `pideYDecide`: aunque reciben un valor, se ejecutan al leer el trámite.

- **Con cada expediente:** `prepara { expediente -> … }`, `alCrear { … }`, `cumple("mensaje") { valor -> … }` y `cuando("en palabras") { expediente -> … }`.
  - `prepara` se ejecuta al pulsar el botón, y `alCrear`, al dar de alta el expediente.
  - `cumple` y `cuando` son preguntas, y se pueden hacer más de una vez: el `soloSi` de un botón se mira al abrir la pantalla y otra vez al pulsar, y lo que se comprobó al emitir un documento se comprueba de nuevo al firmarlo en pantalla. Por eso **MUST NOT** cambiar nada.
- **Una sola vez:** `en(…) { }`, `boton(…) { }`, `pide { }`, `documento…(…) { }` y `alCompletarse { }`.
  Una fecha de hoy calculada ahí se quedaría en la del día en que se leyó el trámite.
- **La excepción:** `segun(campo) { valor -> … }` y `pideYDecide(campo) { valor -> … }` se ejecutan al leer el trámite, una vez **por cada valor posible** del campo.
  Ese `valor` no es lo que ha elegido nadie: es para que el guion tenga todas las ramas y se puedan comprobar.
  Al pulsar ya no se ejecuta: se mira qué vale el campo en el expediente y se sigue la rama guardada de ese valor.
  Dentro de un `boton(…) { }` la rama puede llevar además sus `pide` y sus `prepara`, que solo cuentan con ese valor; en `alCompletarse { }` solo lleva destinos.
- **Al compilar**, lo que recibe el expediente se ejecuta además con **expedientes inventados**, para ver que no falla y qué campos rellena.
  Lo que consulta la base de datos o un servicio no se puede ensayar así, y sale como advertencia.

## Qué hay en cada carpeta

Una subcarpeta `internal/` significa siempre lo mismo: **solo la usa la carpeta de la que cuelga**.
No quiere decir que no haga falta leerla, ni tiene que ver con la palabra `internal` de Kotlin, que se explica más abajo.

**La raíz: por dónde se entra**

| Fichero | Para qué es |
|---|---|
| `TramiteConSolicitud.kt` | La clase de la que hereda todo `Tramite`. Da las palabras de primer nivel, escribe la fase de entrada y el estado de verificación, añade un destino, `pideSubsanar` (devolver la solicitud a quien la presentó para que la corrija), y tiene las cuatro funciones que llaman las clases generadas: `alta`, `atiende`, `reglas` y `recibeLaFirma` |
| `BotonesDisponiblesController.kt` | Lo que llama una pantalla al abrirse para saber qué botones enseñar |
| `GeneradorDeTramites.kt` | Busca todos los trámites y escribe sus ficheros, y dice si están al día |
| `tramites.gradle` | La tarea `generaTramites`, que lanza el fichero anterior |

**`bloques/`: las palabras que se pueden escribir dentro de cada `{ }`**

| Fichero | Dentro de qué llaves |
|---|---|
| `BloqueDeEstado.kt` | `en(…) { }`, que escribe un estado, y `masBotonesEn(…) { }`, que añade botones a uno que ya está, casi siempre de los que pone el Marco: `boton` y `sePuedeReasignar`, el botón para elegir a otra persona cuando la que tiene el turno no puede |
| `BloqueDeBoton.kt` | `boton(…) { }`: `pide`, `prepara`, `pideYDecide` (pide un campo y dice en qué acaba cada uno de sus valores) y todos los destinos |
| `BloqueDeDestino.kt` | `alCompletarse { }`: los destinos, que son `vaA`, `emite`, `devuelveA`, `cierraSinDocumento`, `segun`, `si`, `aquiNoSeLlega` (para una rama a la que no se puede llegar)… |
| `BloqueDeCampos.kt` | `pide { }`: `campo`, `texto`, `adjunto`, `elige`, `soloSi`, `interesado`. También lo de `interesado { }` |
| `BloqueDeDocumento.kt` | `documento…(…) { }`: quién lo firma, qué anexos lleva y `alCompletarse` |

**`vocabulario/`: lo que se nombra en todas partes**

| Fichero | Para qué es |
|---|---|
| `Quien.kt` | A quién le toca o quién puede pulsar, y cómo se comprueba que lo es (`exigeSerlo`). También la persona que alguien elige |
| `Condicion.kt` | `cuando`, `cuandoNo`, `siempre` y `nunca`: una condición dicha a la vez para el servidor, para la pantalla y para las frases |
| `Aviso.kt` | Un correo y un SMS, además de los que el Marco manda solo |
| `Reglas.kt` | `hoy()`, los plazos, las reglas sobre las personas y los tipos de fichero (`PDF`, `PDF_O_FOTO`) |
| `LecturaDeGetters.kt` | De un getter, como `Expediente::getFechaPago`, el nombre del campo y su tipo |

**`guion/`: lo que dice el trámite, como dato**

| Fichero | Para qué es |
|---|---|
| `Guion.kt` | El trámite entero y las preguntas que se le pueden hacer |
| `EstadoDelGuion.kt` | Un estado: a quién le toca, qué se lee en él y qué botones tiene |
| `Boton.kt` | Un botón: quién lo pulsa, qué pide, qué calcula y en qué acaba |
| `CampoPedido.kt` | Un campo que pide un botón: cuándo se pide, si es obligatorio y con qué reglas |
| `Destino.kt` | Las maneras de acabar |
| `Documento.kt` | Un documento, de qué clase es y en qué campos del expediente se guarda |
| `Firma.kt` | Las tres maneras de firmar: en la bandeja, en pantalla y con el certificado del centro |
| `EstadosQueEsperanFirma.kt` | Los estados de espera, con sus botones. Cada firma que hay que esperar tiene su propio estado |
| `PlantillaDePdf.kt` | Qué campos del expediente imprime una plantilla |
| `LineaEnElFichero.kt` | En qué línea del `Tramite.kt` está algo, para los mensajes |

**`comprobacion/`: que el trámite esté bien escrito**

Aquí va lo que solo **lee** el guion y las plantillas de los PDF, que viajan con la aplicación: por eso corre también en ella.

| Fichero | Para qué es |
|---|---|
| `ComprobacionDelGuion.kt` | **La puerta**: todo lo que está mal en un guion con solo leerlo |
| `MapaDelTramite.kt` | De cada estado, a cuáles se puede ir y en qué casos |
| `SalidasDelBoton.kt` | Todos los sitios en los que puede acabar un botón, sin ejecutar nada |
| `ValoresPosibles.kt` | Qué valores puede tener todavía un campo cuando se llega a un sitio |
| `internal/ComprobacionDeEstados.kt` | Estados sin escribir, a los que no se llega o de los que quizá no se sale; perfiles y eventos que no son los del XML |
| `internal/ComprobacionDeDocumentos.kt` | Documentos que nadie firma o nadie emite, campos que les faltan, plantillas mal escritas |
| `internal/ComprobacionDeCamposPedidos.kt` | Campos que no se pueden pedir, reglas mal usadas, adjuntos que no van en ningún documento |

**`comprobacion/alcompilar/`: lo que no se puede mirar en la aplicación**

Aquí va lo que lee los **ficheros fuente** del trámite o **ejecuta su código** con expedientes inventados.
Nunca corre en la aplicación.

| Fichero | Para qué es |
|---|---|
| `ComprobacionAlCompilar.kt` | **La puerta**: junta `ComprobacionDelGuion` y las de `internal/` |
| `PanelesEscritosAMano.kt` | Qué campos hay en los paneles que el trámite escribe a mano en su `views.xml`, y en los comunes de `tramites/shared` |
| `internal/ComprobacionDeCamposVacios.kt` | Si por algún camino se usa un campo que nadie ha rellenado (abajo se explica cómo lo sabe) |
| `internal/ComprobacionDePaneles.kt` | Que la pantalla deje rellenar lo que se pide y exija lo mismo que el servidor |
| `internal/ComprobacionDeAvisos.kt` | Que el correo de un `Aviso` no le cuente a quien presentó la solicitud algo que no puede ver en el expediente, como el informe de un tutor |
| `internal/ComprobacionDeFichaYCodigo.kt` | Que la ficha diga lo mismo que `Tramite.kt`, y que el código del trámite no use lo prohibido |
| `internal/EnsayoDelCodigo.kt` | Ejecuta las condiciones, las reglas, los cálculos y los PDF, para ver que no fallan |
| `internal/ExpedientesInventados.kt` | Los fabrica, y prueba con ellos qué campos rellena un cálculo |

**`ejecucion/`: lo que pasa con un expediente de verdad**

| Fichero | Para qué es |
|---|---|
| `EjecucionDelTramite.kt` | **La puerta**: dar de alta, atender un botón, decir sus reglas y recibir una firma |
| `BotonesDisponibles.kt` | Qué puede pulsar quien está mirando la pantalla |
| `HistorialDelExpediente.kt` | Lo que solo se sabe mirando por dónde ha pasado: dónde se emitió un documento, quién pulsó, qué día se presentó |
| `internal/PermisoParaPulsar.kt` | Si alguien puede pulsar un botón ahora |
| `internal/EjecucionDelBoton.kt` | Lo que se hace al pulsar un botón, en orden, y qué se hace con cada destino. **Es el sitio donde se entiende el Marco** |
| `internal/EmisionDeDocumentos.kt` | Dibuja un documento, lo pasa por sus firmas, lo manda registrar y contesta a dónde va después el expediente |
| `internal/RespuestaDeLaBandeja.kt` | Alguien ha firmado, o se ha negado, en su bandeja |
| `internal/FirmasRegistroYAvisos.kt` | Lo único que habla con las firmas, el registro, los correos y los accesos al expediente |

**`generacion/`: los ficheros que se escriben solos**

Tampoco corre nunca en la aplicación.

| Fichero | Para qué es |
|---|---|
| `FicherosGenerados.kt` | **La puerta**: qué ficheros salen de un guion, si están al día, y escribirlos |
| `internal/ClasesDeFase.kt` | Las clases que busca el motor: la del alta y, de cada fase, la de los botones y la de las reglas |
| `internal/PantallasDeFase.kt` | El `views.xml` de cada fase |
| `internal/CampoEnPantalla.kt` | Un campo de esas pantallas |
| `internal/DiagramaDeEstados.kt` | `estados.puml` |
| `internal/RecorridoEnFrases.kt` | `recorrido.txt` |

### Quién puede usar a quién

| Carpeta | Puede usar del Marco | Y de `tramites/shared` |
|---|---|---|
| `vocabulario` | nada | `controlacceso`: si alguien es quien creó el expediente, es de su centro o tiene un perfil |
| `guion` | `vocabulario` | `firma` |
| `comprobacion` | `guion`, `vocabulario` | nada |
| `ejecucion` | `guion`, `vocabulario` y, de `comprobacion`, solo `ComprobacionDelGuion`: no se da de alta un expediente de un trámite mal escrito | `firma`, `notificaciones` y `callback`: de qué expediente, y de qué momento suyo, es una tarea de firma |
| `bloques` | `guion`, `vocabulario` y, de `ejecucion`, solo `HistorialDelExpediente`: un plazo se cuenta desde el día en que se presentó la solicitud | nada |
| `comprobacion/alcompilar` | `comprobacion`, `guion`, `vocabulario` | nada |
| `generacion` | `comprobacion`, `comprobacion/alcompilar`, `guion`, `vocabulario` | nada |
| la raíz | todas; pero `comprobacion/alcompilar` y `generacion`, solo desde `GeneradorDeTramites` | nada |

- Dentro del Marco nadie usa la raíz, y a `bloques` solo la usa la raíz: el guion no sabe con qué palabras lo han escrito. Quien las usa desde fuera son los trámites.
- Las tres que leen el guion no se conocen más que por lo que dice la tabla: `generacion`, por ejemplo, no puede usar `ejecucion`.
- Una `internal/` puede usar su carpeta y lo mismo que ella.
- **Un trámite** solo puede usar la raíz, `bloques` y `vocabulario`. De `guion`, solo puede nombrar los tipos `Documento` y `Destino`. Y no puede usar nada que en Kotlin sea `internal`.
- El Marco no conoce ningún trámite concreto, y `tramites/shared` no conoce el Marco.

En Kotlin `internal` es por módulo, y el Marco, los trámites y los tests se compilan juntos: avisa a quien lee, pero **no impide nada**.
Lo impiden tres reglas de [`architecture-rules.md`](../../../../../../../agent_docs/architecture-rules.md), que hacen fallar el build: **C30** (las carpetas), **C31** (lo que puede usar un trámite) y **C32** (el Marco, los trámites y `tramites/shared`).
La tercera columna de la tabla no la comprueba ninguna.

## Cómo se sigue

### Alguien pulsa un botón

1. **El motor** mira que nadie haya movido el expediente mientras la pantalla estaba abierta y que quien pulsa tenga el perfil del estado, si el estado tiene uno.
   Después le pide las reglas del botón al validador generado de la fase (`StateEventValidatorImpl`), que llama a `Tramite.reglas(…)`.
   De ellas saca también **qué campos admite del navegador**: solo los que pide el botón.
   Al borrar un expediente se salta las reglas.
2. Si se cumplen, la clase generada de la fase (`PhaseEventManagerImpl`) llama a `Tramite.atiende(…)`, que lo pasa a **`EjecucionDelTramite.atiende`**.
   Esta busca el botón en el guion y hace los pasos 3 a 5. Al salir, acabe como acabe, borra la clave del certificado del expediente.
3. **`PermisoParaPulsar.exige`** mira quién pulsa y si el botón se puede pulsar ahora.
   Lo mira con lo que ya estaba **guardado**, no con lo que llega del navegador: nadie se da permiso a sí mismo cambiando un campo.
   Lo que alguien del centro ha emitido para firmarlo en pantalla solo lo puede firmar él, aunque otro tenga su mismo cargo.
4. Si el botón firma en pantalla algo emitido antes, **`PermisoParaPulsar.exigeQueSigaValiendo`** vuelve a comprobar lo que se comprobó al emitirlo.
5. **`EjecucionDelBoton.ejecuta`** hace siempre esto, en este orden:
   1. vacía lo que no tocaba pedir;
   2. si se ha elegido a otra persona, quita el acceso a la anterior, vacía lo que solo rellenaba ella y da acceso a la nueva;
   3. ejecuta los `prepara`;
   4. cumple el destino, en `acabaEn`: un `when` con todas las maneras de acabar.
6. Si el destino es emitir un documento, `acabaEn` se lo pide a **`EmisionDeDocumentos.emiteYDiceAdondeVa`**, que mira que exista quien lo tiene que firmar en su bandeja, lo dibuja y lo pasa a la primera firma:
   - si hay que **esperar** a que alguien firme, guarda el borrador, crea su tarea en la bandeja si se firma ahí, y contesta «al estado de espera»;
   - si firma **el certificado del centro**, lo firma en el acto y sigue con la firma siguiente;
   - si **no queda ninguna**, guarda el documento, lo registra, avisa y contesta lo que diga su `alCompletarse`.

   Nunca cambia el expediente de estado: contesta con otro destino, y `EjecucionDelBoton` lo cumple con el mismo `acabaEn`.
   De las firmas, el registro, los correos y los accesos se encarga siempre **`FirmasRegistroYAvisos`**, al que llaman las dos.
7. Al llegar al estado nuevo, `EjecucionDelBoton` cambia el estado y, si el turno pasa a otro, borra el motivo de la devolución que se acaba de atender y avisa a quien le toca, si es de fuera de la oficina.
   En una devolución ese aviso no se manda, porque ya se le ha mandado el motivo.
   Si el estado es un final, quita los accesos a las personas elegidas.

La **firma en pantalla** es otro botón, el del estado de espera, y hace este mismo camino: su destino es `Destino.FirmaRecibida`, que no se escribe en ningún `Tramite.kt` porque lo pone el Marco, y `EmisionDeDocumentos.recogeLaFirmaYDiceAdondeVa` recoge el documento firmado y sigue con las firmas que queden, o lo completa.

En papel, lo que tendría que firmar en pantalla quien presenta la solicitud no se firma: vale su escaneado, y con él se completa el documento.
La solicitud se completa en cuanto se emite, porque su escaneado se ha adjuntado antes de copiar los datos.
Los demás documentos pasan por su estado de espera, y el escaneado se adjunta ahí.

**Órdenes que MUST NOT cambiar:**
- comprobar que existe quien tiene que firmar, **antes** de dibujar nada;
- guardar el borrador, ponerlo a firmar, cambiar de estado;
- guardar el documento completo, registrarlo, avisar, seguir con `alCompletarse`;
- la fecha de la firma sale del propio PDF, y la de un escaneado, del día en que se subió.

### Llega una firma de la bandeja

1. `subsystem/firmas` llama a la clase generada de la fase, que llama a `Tramite.recibeLaFirma(…)`, y esta, a `EjecucionDelTramite`.
2. **`RespuestaDeLaBandeja`** mira si han firmado o se han negado, y dispara en el motor el evento `FIRMAR` o `RECHAZAR_FIRMA`.
   Si se han negado, antes apunta el motivo en las notas del expediente.
3. Desde ahí es como si alguien hubiera pulsado un botón: pasa por el motor y por `EjecucionDelTramite.atiende`.
   Pero ese botón no lo pulsa nadie (su `loPulsa` es `null`), así que `PermisoParaPulsar` no tiene a quién mirar: que firme quien debe ya lo ha mirado `subsystem/firmas`, y el motor no deja dispararlo desde el navegador.
   Si han firmado, el destino es `Destino.FirmaRecibida`, como en la firma en pantalla.
   Si se han negado, es `Destino.VuelveAtras`, que tampoco se escribe y es también el del botón «Atrás» de la firma en pantalla: se descarta el documento y el expediente vuelve atrás.

`HistorialDelExpediente` tiene dos preguntas que se parecen y **MUST NOT** juntarse:
- `aDondeVuelve`: a dónde va el expediente si **no** se firma. Es el estado que diga el documento con la palabra `siLoRechazanVuelveA` y, si no dice ninguno, donde se emitió. La usa `VuelveAtras`.
- `dondeSeEmitio`: de dónde salió **de verdad** el documento, diga lo que diga `siLoRechazanVuelveA`. La usa `PermisoParaPulsar`, que al firmar tiene que encontrar el botón que lo emitió para volver a comprobarlo. Con la otra podría mirar un estado en el que ese botón no está.

### Se abre una pantalla

1. La pantalla generada llama a la acción `tramites-loQuePuede-action`, que llama a **`BotonesDisponiblesController`**.
2. El controlador busca el guion del expediente y se lo da a **`BotonesDisponibles`**.
3. De cada botón pregunta primero al motor y después a `PermisoParaPulsar.exige`, **el mismo que lo exigirá al pulsar**.
   Por eso la pantalla no ofrece un botón que luego se rechace por no tener permiso.
4. La pantalla recibe un sí o un no por botón, si le toca a quien mira y si es del centro, y con eso enseña u oculta.

### Se da de alta un expediente

1. La clase generada llama a `Tramite.alta(…)`, que lo pasa a **`EjecucionDelTramite.alta`**.
2. **`ComprobacionDelGuion.exigeQueEsteBien`** se detiene si el trámite está mal escrito. Lo mira la primera vez y después recuerda el resultado.
3. **`EjecucionDelTramite.empieza`** mira que se admita empezar así (en papel, en nombre de otro), ejecuta el `alCrear` y pone el estado inicial.

`alta` y `empieza` van separadas para que los tests puedan empezar un expediente de un trámite a medias, llamando solo a `empieza`.

### Se generan los ficheros

`./gradlew -q -I src/main/java/com/educaflow/tramites/marco/tramites.gradle generaTramites -Ptipo=<mi_tramite>`; sin `-Ptipo`, todos.

1. **`GeneradorDeTramites.main`** busca todos los `Tramite` y se queda con los que se le piden.
2. De cada uno, **`ComprobacionAlCompilar`** dice lo que está mal:
   1. lo que ve `ComprobacionDelGuion`, la misma del alta;
   2. lo que ven las que recorren el trámite o leen sus ficheros: campos vacíos, ficha y código, paneles y avisos;
   3. **solo si no hay ningún fallo**, lo que ve `EnsayoDelCodigo`: con un guion a medias, el código fallaría por eso.
3. Si está bien, **`FicherosGenerados.escribe`** escribe:
   - en la carpeta del `Tramite.kt`, `InitialEventManagerImpl.java` (el alta), `estados.puml` y `recorrido.txt`;
   - dentro de ella, en la de cada fase (`entrada/`, `cierre/`…), `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt` y `views.xml`.

   Si está mal, no toca ninguno de sus ficheros, y al acabar con todos la orden falla y dice por qué.

El build no escribe nada: `TramitesTest` llama a `GeneradorDeTramites.exigeQueTodoEsteAlDia`, que comprueba lo mismo y compara lo que saldría con lo que hay.

### Los tres resultados de comprobar

- **Fallos**: paran la generación y el build. Los que ve `ComprobacionDelGuion` paran también el alta.
- **Dudas**: no paran. Salen al final de `recorrido.txt` con la palabra `OJO`, para que las resuelva quien lo lee. Junto a cada estado puede haber otros `OJO`, que pone `RecorridoEnFrases`: que el expediente se podría quedar ahí para siempre, por ejemplo.
- **Advertencias**: no paran. Se escriben en la consola al generar.

## Qué se mira o se toca para cada cosa

| Quiero… | Miro |
|---|---|
| escribir un trámite | el skill `developer-create-expediente`; las palabras están en `TramiteConSolicitud`, `bloques/` y `vocabulario/` |
| saber por qué no sale un botón, o no deja pulsarlo | `PermisoParaPulsar`: quién y `soloSi`. Cómo se comprueba cada quién, en `Quien.exigeSerlo`. Antes pregunta al motor, por el perfil del estado (`BotonesDisponibles`) |
| cambiar lo que pasa al pulsar | `EjecucionDelBoton` |
| cambiar cómo se dibuja un documento, en qué orden se firma o cuándo se registra | `EmisionDeDocumentos` |
| cambiar lo que pone en un PDF | su plantilla, en `documentospdf/`, junto al `Tramite.kt`: un XML (o un PDF con campos) que en `Tramite.kt` se nombra por su constante de `TipoDocumentoPdf`. Cómo se escribe, en `campos-y-pdf.md`, del skill |
| cambiar el texto de un correo | `FirmasRegistroYAvisos`. El que lleva un documento registrado y el de subsanar la solicitud, en `NotificacionesExpedienteHelper`, de `tramites/shared/notificaciones`. El de un `Aviso`, en su `Tramite.kt` |
| cambiar una pantalla | `PantallasDeFase` |
| pintar un campo de otra manera | `CampoEnPantalla` |
| entender un «Hay trámites mal escritos» | si sale en la aplicación, `comprobacion/internal/`; si sale en el build, también `comprobacion/alcompilar/internal/` |

| Quiero añadir… | Toco |
|---|---|
| una comprobación | `comprobacion/internal/` si basta con leer el guion; `comprobacion/alcompilar/internal/` si hay que leer un fichero del trámite o ejecutar su código. Dentro de esta: `ComprobacionDeCamposVacios` si depende de por dónde se llega, `EnsayoDelCodigo` si hay que ejecutar algo. Una clase nueva no corre hasta que se suma en su puerta: en `ComprobacionDelGuion.fallos`, o en los `fallos`, `dudas` o `advertencias` de `ComprobacionAlCompilar` |
| un cargo con turno propio | `Quien`, en su `companion`. Si en la aplicación ese cargo no tiene perfil propio, es un `DeUnCargo`, como `JEFATURA_ESTUDIOS`, y la ficha de cada trámite que lo use le tiene que dar uno en su `<acl>`: la comprobación dice qué línea falta |
| otra manera de firmar | una clase más en `Firma.kt` y su palabra en `BloqueDeDocumento`. El compilador señala `EmisionDeDocumentos.pasaALaSiguienteFirma` y `ComprobacionDeDocumentos`; no señala `EmisionDeDocumentos.loQueHaFirmado` ni, si hay que esperarla, `EstadosQueEsperanFirma` |
| algo más en un aviso | `Aviso`, `FirmasRegistroYAvisos.avisa` y, para contarlo, `RecorridoEnFrases`. Que nadie lea lo que no debe lo mira `ComprobacionDeAvisos` |
| otra clase de documento | `ClaseDeDocumento`, en `Documento.kt`, y su palabra en `TramiteConSolicitud`. El compilador señala `FirmasRegistroYAvisos.registra`; busca además dónde se pregunta por las otras clases |
| una regla con nombre para muchos trámites | `base/infrastructure/validation/rules`; en `vocabulario/Reglas.kt`, solo las propias de un expediente: las de sus personas y los plazos, que se cuentan desde el día en que se presentó (esa fecha se la da `BloqueDeCampos.campo`). Cómo se cuenta, en `RecorridoEnFrases` |
| una carpeta del Marco | la regla C30 y la lista `CARPETAS_DEL_MARCO` de `LineaEnElFichero.kt`: si falta ahí, el Marco cree que el código de esa carpeta lo ha escrito un trámite, y sus mensajes señalan una línea del Marco en vez de una de `Tramite.kt` |

Después, genera **todos** los trámites y revisa el diff de lo generado.
Si cambia algo del lenguaje, pon al día también el skill `developer-create-expediente`.

**Añadir una manera de acabar** es añadir una clase a `Destino`, y además toca estos seis sitios:

| Sitio | Para qué | ¿Lo señala el compilador? |
|---|---|---|
| `BloqueDeDestino` | la palabra con la que se escribe | no |
| `EjecucionDelBoton.acabaEn` | hacerlo | sí |
| `SalidasDelBoton.llegadas` | decir a dónde lleva | sí |
| `EnsayoDelCodigo.sigue` | ensayarlo, o decir que no hay nada que ensayar | sí |
| `RecorridoEnFrases.motivo` | contarlo en `recorrido.txt` | no |
| `ComprobacionDeEstados.esperaSinDocumento` | decir si puede ir a un estado que espera una firma | no |

Si lleva otros destinos dentro, como `Segun`, su clase tiene que decirlos en `destinosPosibles`; y si puede cerrar el expediente, mira también `ComprobacionDeEstados.falloDelFinal`.

## Cómo razona `ComprobacionDeCamposVacios`

Es lo único del Marco que no es evidente.
Parte de los estados en los que empieza un expediente y pulsa, sobre el papel, cada botón de cada estado al que se puede llegar.
En cada llegada anota en un `Momento`:
- **qué está relleno**, y con qué condiciones: un campo pedido con `soloSi(cuando(A))` lo está solo si se sabe que A se cumplía;
- **qué se ha decidido** por ese camino, para no contar una firma que solo toca al conceder cuando se ha denegado;
- **dónde se emitió** lo que espera firma, que es a donde se vuelve con «Atrás».

En cada paso, `SalidasDelBoton` le dice lo que hace falta (`CampoNecesario`), y mira si está relleno. Hay tres respuestas:
- **sí**: nada;
- **seguro que no**: un fallo, y no se genera. Solo si todas las condiciones que hay que mirar para saberlo (las de llegar hasta ahí y las de pedir el campo) son de enumerados o casillas que alguien elige libremente;
- **no se sabe**, porque hay una condición con palabras, un `prepara` o un campo optativo: una duda.

Una duda que nadie resuelve llega a la aplicación.
Ahí, si falta la persona, la decisión, el fichero o el firmante, `noSePuedeSeguir` rechaza el botón con un mensaje.
Si falta un **texto** (un motivo, un campo de un PDF), nada lo para y sale en blanco.

Lo que hace un `prepara` no se puede leer: `ExpedientesInventados.efectosDe` lo ejecuta con varios expedientes inventados y mira qué campos rellena siempre, a veces, o vacía.

Del mismo recorrido salen dos fallos más: los botones que nunca se podrían pulsar y las ramas en las que se ha escrito `aquiNoSeLlega()` y a las que sí se llega.

## Reglas

**Al nombrar**
- El dato se llama como la palabra que lo escribe: quien escribe `estadoDeEspera` tiene que encontrar `Firma.estadoDeEspera`.
  Una lista de lo que se va apuntando se llama como lo que contiene: cada `prepara` se guarda en `calculos`.
- Lo que se usa desde otra clase dice qué devuelve: `camposQueImprime`, `botonesQueLoEmiten`.
  **MUST NOT** empezar por `loQue…` ni `losQue…`, que no dicen si contestan campos, botones o un documento. En lo privado, que se lee al lado de su uso, vale.
- `porque` es una explicación para quien **revisa** el trámite, y solo sale en `recorrido.txt`.
  `motivo` es un **campo** que escribe una persona y lee otra.

**Al programar**
- Lo que solo necesita un trámite no va aquí: va en su `Tramite.kt` o en un fichero de su carpeta.
- Un mensaje dice qué trámite, dónde y cómo se arregla.
- Una comprobación que a veces se equivoque **MUST NOT** parar: es una duda (`ComprobacionDeCamposVacios.dudas`, `ComprobacionDeAvisos.dudas`). No se adivina por el parecido de los nombres.
- Lo generado **MUST NOT** editarse a mano.

**Los tests** (`src/test/java/com/educaflow/tramites/marco`; solo ellos, `./gradlew test --tests 'com.educaflow.tramites.marco.*'`)
- Son **obligatorios**: un fallo aquí es un fallo en todos los trámites a la vez, y es lo único que ve si alguien puede hacer lo que no debe.
- `ServidorTest` y `PantallaDePruebaTest` usan un trámite inventado, `prueba/Tramite.kt`; `ServidorConOtrosGuionesTest` y `ComprobacionDeCamposVaciosTest`, otros más pequeños con sus mismos estados.
  Lo que esperan está escrito a mano y **MUST NOT** sacarse del Marco: si no, un error se daría la razón a sí mismo.
- Una pieza nueva se añade a ese trámite, con su test de quién puede, qué se exige y qué pasa en qué orden.
- `GuionesCorrectosTest` tiene trámites correctos y rebuscados que se tienen que generar: si una comprobación nueva para alguno, la comprobación está mal.
- Si `TramitesTest` dice que lo generado no es lo que dice `Tramite.kt` y nadie ha tocado un `Tramite.kt`, lo ha cambiado el Marco.
  Regenerar lo pone en verde también cuando está mal: primero se revisa el diff.

## Decisiones

- **Seis carpetas y tres entradas en la raíz**, con las dependencias en un solo sentido: la carpeta dice para qué es cada cosa, y se puede leer una sin conocer las que la usan.
- **El trámite tiene un guion; no es un guion**: así, quien hereda de `TramiteConSolicitud` solo encuentra las palabras que puede escribir, y no los datos de dentro.
- **Lo que se escribe (`bloques`), lo que se guarda (`guion`) y lo que se ejecuta (`ejecucion`) son clases distintas**: un dato que no hace nada se puede leer entero para comprobarlo, dibujarlo y contarlo sin ejecutar el trámite.
- **Tres reglas de ArchUnit, C30 a C32, hacen cumplir las carpetas**, porque el `internal` de Kotlin no impide nada entre clases que se compilan juntas.
