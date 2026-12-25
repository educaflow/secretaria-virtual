# Lo que habría que cambiar fuera de `tramites`

La solución compila, pasa `clean build` y genera sin nada de esto, pero **no sale gratis**: sin el punto 1 nada impide que un cambio del marco deje pasar a quien no debe, el 2 deja ocho tests e2e y tres guiones de Bombadil en rojo hasta que se cambien, y sin el 3 una persona elegida que no tenga cargo no encuentra su expediente.
Cada punto dice qué pasa si la respuesta es no. **El 1 no es optativo**; los demás se pueden decidir uno a uno.

## 1. Los tests del marco: obligatorios (aquí, escritos y pasados)

En `src/test/java/com/educaflow/tramites/marco/` y `src/test/resources/com/educaflow/tramites/marco/prueba/`, 201 tests.

**Por qué no son optativos.** Quién puede pulsar, qué se exige, qué accesos se dan y en qué orden se firma, se registra y se avisa ya no está escrito en cada trámite: está una vez, en el marco.
Quien quite por error la línea que comprueba quién pulsa se la quita a **todos los trámites a la vez**, y ni la compilación, ni el generador, ni los demás tests del proyecto lo ven: el validador lo hizo y todo seguía en verde.
Con una validación posterior y roturas nuevas, 22 de 57 seguían pasando: los tests de quien lo escribe ven sobre todo lo que se le ha ocurrido a él. De esas 22, repetidas, quedan tres: una que no cambia nada (el último paso del historial es siempre el que trajo el expediente a su estado) y dos de avisos sin test (que no quede nota al devolver a la oficina, y que se avise de lo recibido aunque el guion diga que no).
**No demuestran que lo vean todo**: solo que ven esas. Quien cambie la parte del marco que tramita tiene que escribir su caso.
Muchas roturas cambian además lo generado, y `TramitesTest` pide regenerar. Quien lo haga sin mirar el diff la tapa: por eso su mensaje dice «si no ha tocado Tramite.kt, lo ha cambiado el marco: revise el diff», y por eso quién puede y qué se exige se comprueba también sin los ficheros generados.

| | |
|---|---|
| `ServidorTest` | un centro con su gente tramita un expediente de principio a fin con el motor de verdad: quién puede y quién no, qué se exige, qué se vacía, qué accesos se dan y se quitan, qué se firma, registra y avisa y en qué orden |
| `ServidorConOtrosGuionesTest` | lo mismo con lo que ese trámite no tiene: plazos que vencen antes de firmar, papel en un paso posterior, avisos con motivo, y qué contesta el servidor cuando se llega a donde el generador avisó con un `OJO` |
| `PantallaDePruebaTest` | qué se ve, qué se rellena y qué cuenta el recorrido |
| `CaminosTest` | guiones que se quedarían parados y cómo lo dice el generador, y cuándo solo puede avisar |
| `GuionesCorrectosTest` | los trámites correctos y rebuscados del validador: se generan todos. Uno de ellos, de ocho estados en círculo, tarda unos 25 segundos |
| `PanelesTest` | un campo que en la pantalla se exige o se enseña de otra manera que en el servidor |
| `RepasoTest`, `ReglasTest`, `GeneradorTest` | cada error sembrado da su mensaje; las reglas propias y los plazos; que lo generado tenga lo que busca el motor |
| `PantallasTest`, `RecorridoTest` | en todos los trámites, estados y tipos de persona, la pantalla ofrece lo que el servidor deja y el recorrido cuenta lo que pasa |
| `TramitesTest` | lee, ensaya y compara con lo generado cada `Tramite.kt`. Un trámite nuevo entra solo |

En los seis primeros **lo esperado está escrito a mano**, leyendo un trámite inventado (`prueba/Tramite.kt`), y no se le pregunta al marco: si se le preguntara, un error suyo se daría la razón.
`CentroDePrueba`, `MundoDePrueba` y `GuionDeMuchos` son su apoyo: el motor de verdad con lo de fuera de mentira.

`RepasoTest`, `GeneradorTest`, `ReglasTest` y `GuionDeMuchos` usan los estados de la anulación de matrícula: si un día se borra ese trámite, hay que pasarlos a los de `prueba/States.kt`.
Mientras los dos trámites reales sigan escritos a mano, estos tests hacen falta además para `crapCheck`.

## 2. Tests e2e que hay que cambiar

Leídos uno a uno contra las pantallas nuevas; **no se han ejecutado**, porque piden la aplicación arrancada. En todos cambia lo que se busca, no lo que hace el trámite.

En `src/test/e2e/tramites/profesores/justificacion_falta_profesorado/actual/v1/`:

| Test | Qué busca | Qué hay ahora |
|---|---|---|
| `t-001` | el botón con `/Firmar .*y Presentar la solicitud/`, que distingue mayúsculas, y el aviso «…pendiente de que el profesor la firme y la presente» | «Firmar y presentar la solicitud»; «Falta firmar la solicitud» |
| `t-021` | el mismo botón, con la misma expresión | «Firmar y presentar la solicitud» |
| `t-015` | `panel:avisoEntradaDatosTramitador`; que a jefatura no le sale ningún botón; el aviso «…complete y guarde los datos de la falta» de la vista de consulta | `panel:aviso-ENTRADA_DATOS`; le sale «Salir»; el mismo aviso que ve jefatura |
| `t-016` | al presentar, «¿Esta seguro que desea presentar la documentación?» y «No podrá deshacer esta acción» | «Va a firmar la solicitud. Después no se podrá modificar» |
| `t-017` y `t-018` | lo mismo; al resolver, «¿Esta seguro que desea resolver el expediente?»; y en el cierre, `panel:resolucion-readonly` con la decisión y el motivo | al resolver, «Si acepta o rechaza, se firmará la resolución…»; en el cierre, `panel:muestra`, con lo mismo |

En `src/test/e2e/system/ventanilla/`:

| Test | Qué busca | Qué hay ahora |
|---|---|---|
| `t-018` y `t-019` | `panel:datos-profesor-readonly` y los campos `field:personaInteresada.nombre`… | `panel:datos-profesor`, con los campos dentro de un editor. El profesor puede además corregir su correo y su teléfono, que el servidor ya admitía |

`t-028`, de la misma carpeta, comprueba que **no** está `panel:datos-profesor-readonly`: seguirá pasando, pero sin comprobar nada; el nombre es ahora `panel:datos-profesor`.

Los de la anulación de matrícula y los demás no buscan nada que haya cambiado.

En `src/test/bombadil/`:

| Guion | Qué busca | Qué hay ahora |
|---|---|---|
| `spec-profesor.ts:102` | el botón «Firmar y Presentar la solicitud», letra por letra | «Firmar y presentar la solicitud», como ya lo busca `spec-alumno.ts:81` en la anulación |
| `spec-secretario.ts:16` y `spec-director.ts:16` | la tarea «Resolución de la solicitud de anulación de matrícula del expediente…» | «Firmar la resolución del expediente …» |

**Si no se cambian**: esos ocho fallan, y Bombadil no encuentra qué pulsar en esos tres.

## 3. El menú «Tramitación» de quien tiene un encargo (aquí, escrito y pasado)

En `src/{main,test}/java/com/educaflow/subsystem/security/`. Es la única parte de la solución que cambia código de fuera de `tramites`, aceptada por el dueño.

**Qué pasa hoy.** Elegir a alguien para un expediente le crea una fila `AceProfileExpediente`, y el expediente le sale en «Pendientes de mí». Pero ese menú cuelga de «Tramitación», que `MenuSecurityServiceImpl` solo enseña con `isTramitador`: quien tramita algún **tipo** de expediente. Un profesor sin cargo no llega.

**Qué se cambia.**
- `MenuSecurityServiceImpl`: «Tramitación» sale también con `tieneAlgunEncargo(user)`.
- `PerfilesUsuarioService.tieneAlgunEncargo`: tiene un perfil que no es el de creador en un expediente abierto de un centro suyo. Usa una consulta nueva de `AceProfileExpedienteRepository`, `existeEnUnExpedienteAbierto`. Todo dentro de `subsystem/security`, sin depender de `system`.
- Los hijos, uno a uno (`secretariavirtual/menus/menus.xml`):

| Hijo | A quien solo tiene un encargo |
|---|---|
| Pendientes de mí | le sale: es lo que se busca |
| Trámite en papel | **habría empezado a salir**, porque no tenía condición propia. Ahora pide lo mismo que pedía el menú que lo contiene, ser tramitador, y no sale |
| Jefatura de estudios, Secretaría | no salen: preguntan por su unidad |
| Todos los centros | no sale: es del grupo de administradores |

**Qué cuesta.** En cada pintado del menú, una consulta que se para en la primera fila y una vez más `isTramitador`. La entidad generada declara un índice en `usuario`. La consulta no se ha ejecutado contra una base de datos: los tests la simulan.

**Si no**: el elegido solo llega al expediente si tiene además un cargo. Se le avisa por correo, pero no encuentra dónde entrar.

## 4. Otros tests

Ningún test de Java o de Kotlin se rompe.
`shared/registro/RegistroEntradaSalidaExpedienteHelper` y el panel `firma-solicitud` solo los usa ya un trámite escrito a mano. Se conservan para que uno de esos siga compilando junto al marco; con los dos trámites reales convertidos no los llama nadie más que `RegistroEntradaSalidaExpedienteHelperTest`.

Se pueden borrar cuando se decida que todo trámite nuevo se escribe con el marco; como los de oficio se siguen programando a mano, hoy hacen falta.

## 5. Una tarea en `build.gradle`

```groovy
apply from: 'src/main/java/com/educaflow/tramites/marco/tramites.gradle'
```

Con eso el generador se lanza con `./gradlew -q generaTramites -Ptipo=mi_tramite`.

**Si no**: hay que escribir `-I src/main/java/com/educaflow/tramites/marco/tramites.gradle` delante, que es lo que dicen las instrucciones.

## 6. `CLAUDE.md` y los skills

- `CLAUDE.md`: donde manda a `k-tipo-expediente` para «cualquier fichero bajo una carpeta de versión», mandar a las `INSTRUCCIONES.md`, y decir que `CreateFilesTask` ya no se usa con los trámites del marco.
- `k-tipo-expediente`: dejarlo solo para los trámites que abre el centro de oficio, que no se escriben con un guion, y para lo demás mandar a `INSTRUCCIONES.md`. Hoy enseña a escribir los `trigger*`, los validadores y las pantallas a mano. `k-tramite` puede quedarse, corrigiendo que el `<acl>` añade perfiles y no los quita.
- `agent_docs/architecture.md`: nombrar `tramites/marco`.

**Si no**: un agente que cargue el skill escribirá a mano la clase de fase, y el generador la pisará o el build fallará por no ser lo generado. Habría que darle `INSTRUCCIONES.md` en cada encargo.

## 7. Traducciones

Los mensajes que escribe el marco en Kotlin (avisos, errores, correos) pasan por `I18n.get`, pero el build no los recoge: su valenciano se añade a mano en `src/main/resources/i18n/messages_ca.csv`, como los de cualquier otra clase de hoy.

**Si no**: salen en castellano.

## 8. `CreateFilesTask`

Crea esqueletos que el marco genera completos. No choca, porque solo crea lo que falta, y el generador los sustituye.

**Si no se retira**: nada, mientras no se use en trámites del marco. Un trámite escrito a la antigua (`prueba`) sigue valiendo y conviviendo.

## Lo que no se puede arreglar sin tocar el motor

- El asistente ofrece «presentar en papel» también en los trámites de solo web: se rechaza al crear, con su explicación.
- Una firma pendiente no se puede retirar de la bandeja: `TareaFirmaService` no tiene con qué. Mientras tanto nadie puede desistir, corregir ni cerrar, ni la oficina puede poner a otro firmante aunque el que hay esté de baja. Si ni firma ni se niega, el expediente se queda parado y **nadie** lo puede desbloquear desde la aplicación. Pasa hoy igual en los trámites escritos a mano.
- Una solicitud en papel devuelta para subsanar solo la puede seguir quien la registró: el motor compara con el usuario, no con la oficina.
- Una solicitud devuelta para subsanar que el interesado no corrige nunca la cierra la oficina con un botón que el generador pide (o se dice en el guion por qué no lo hay, como en los dos trámites reales, que nunca lo han tenido), pero no le sale en «Pendientes de mí»: tiene que buscarla en la lista de su unidad. Un estado tiene un solo `profile`, y abrirle ese a la oficina metería en su bandeja todos los borradores sin presentar (`BandejaServiceImpl.java:36`).
- Los trámites que abre el centro de oficio quedan fuera del lenguaje, por decisión del dueño.
- No hay recordatorios ni plazos que venzan solos.
- A la oficina no le llega ningún correo cuando le toca: lo ve en sus pendientes. Un trámite puede avisar a un cargo con `Aviso(…, a = …)`.
- En papel los avisos van al interesado, o a su representante si la presentó él: ninguno de los dos puede abrir el expediente, porque lo abrió quien lo registró.
- `UserService.getByCentroAndCargo` falla si dos personas tienen el mismo cargo en el centro: un documento que firma en bandeja «la jefatura de estudios» no se puede emitir en un centro con dos jefes.
- Quien puede abrir el expediente puede leerlo entero por la API.
