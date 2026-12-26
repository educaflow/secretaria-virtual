---
description: Refactorizar el Marco de los trámites (tramites/marco) para que se entienda sin conocerlo - seis carpetas con las dependencias en un solo sentido, lo que se escribe separado de lo que se recuerda y de lo que se ejecuta, y nombres claros - sin cambiar nada de lo que hace.
---

# La arquitectura del Marco

Reordenar `src/main/java/com/educaflow/tramites/marco` para que una persona que no lo conoce entienda qué hay, para qué sirve y dónde se toca cada cosa.
Es una refactorización pura: no cambia lo que hace el Marco, ni lo que se guarda, ni quién puede hacer qué, y los 81 ficheros generados quedan idénticos.

## Intención

El Marco son hoy 57 clases en 31 ficheros de una misma carpeta.
Nadie que llegue sabe cuáles son para quien escribe un trámite y cuáles son de dentro, varias hacen dos o tres trabajos, y muchos métodos solo se entienden si ya se conoce la arquitectura.
Se quiere que eso deje de pasar:
- que la carpeta en la que está algo diga para qué es;
- que un nombre diga lo que es o lo que devuelve;
- que se pueda seguir una petición de arriba abajo, sin ir y volver.

El número de clases sube (de 57 a 68), y es a propósito: lo que baja es lo que hay que mirar para hacer algo.

## Contexto

**De dónde sale.**
El dueño del proyecto pidió que seis agentes propusieran cada uno una arquitectura entera, que otros las atacaran, que lectores que no conocían el Marco dijeran qué entendían, y que un último agente decidiera.
Este plan implementa esa decisión, que está completa en el anexo [`tareas/arquitectura.md`](tareas/arquitectura.md).
Las tareas dicen qué apartado usan; en caso de duda manda el anexo.

**Cómo queda**, en una línea por carpeta (el detalle, en los apartados 1 a 3 del anexo):

| Carpeta | Qué hay |
|---|---|
| raíz | Las tres maneras de entrar: `TramiteConSolicitud`, de la que hereda todo trámite; `BotonesDisponiblesController`, que llaman las pantallas; y `GeneradorDeTramites`, que lanza Gradle |
| `bloques` | Lo que se puede escribir dentro de cada `{ }` |
| `vocabulario` | Lo que se nombra en todas partes: quién, cuándo, avisos, reglas |
| `guion` | Lo que dice el trámite, guardado como un dato |
| `comprobacion` | Que esté bien escrito; `comprobacion/alcompilar`, lo que solo se puede mirar al compilar |
| `ejecucion` | Lo que pasa con un expediente de verdad |
| `generacion` | Los ficheros que se escriben solos |

**Lo que hay que saber del código de hoy.**
- Un `Tramite.kt` es un `object` que hereda del Marco. Hay cinco: `exencion_formacion_empresa`, `anulacion_matricula_ciclo_formativo`, `certificado_academico` y `convalidacion_modulos`, en `tramites/alumnos/<trámite>/v1/`, y `justificacion_falta_profesorado`, en `tramites/profesores/justificacion_falta_profesorado/actual/v1/`.
- De cada uno se generan clases, pantallas, un diagrama y `recorrido.txt`: 81 ficheros. Las clases generadas llaman a `Tramite.INSTANCE.alta`, `atiende`, `reglas` y `recibeLaFirma`, y esos cuatro nombres no cambian.
- Los tests del Marco son 205, en `src/test/java/com/educaflow/tramites/marco`, y comprueban casi todo lo que hace; el proyecto entero tiene 2034.
- Kotlin aplica `internal` por módulo, y el Marco, los trámites y los tests se compilan juntos: `internal` avisa a quien lee, pero no impide nada. Lo impedirán tres reglas de ArchUnit nuevas.
- Las citas `Guion:168` del anexo y de las tareas son del commit `bbe7cd57`. Si algo se ha movido, se busca por su nombre.

**Qué se ha comprobado** al preparar el plan, en una copia del repositorio ya borrada:
- `./gradlew clean build` acaba bien en `bbe7cd57`: 2034 tests, 0 fallos, 4 saltados, en 4 minutos y medio.
- [`tareas/referencia.sh`](tareas/referencia.sh) guarda y compara bien: con el código de hoy dice que los 81 ficheros son idénticos, y si se cambia uno lo señala y sale con error. La comparación tarda unos 40 segundos.
- `referencia.sh fase` y `cambiados` dicen bien qué ha cambiado desde la fase anterior: ficheros cambiados, nuevos, borrados y devueltos a como estaban, también si por medio se hace un commit.

**Qué no ha comprobado nadie:** la refactorización entera, `cpdCheck` y `crapCheck` sobre ella, las reglas de ArchUnit nuevas y la aplicación arrancada con el código cambiado.
Por eso va en pasos pequeños y cada fase acaba compilando y con los tests en verde.

**Con qué modelo se aplica.**
El dueño pidió que todo este trabajo, también la implementación, se hiciera con Opus.
`do-plan-aplicar` recomienda Sonnet: aquí se sigue con Opus.

**Los anexos:**

| Fichero | Para qué |
|---|---|
| [`tareas/arquitectura.md`](tareas/arquitectura.md) | La decisión: carpetas, dependencias, a dónde va cada clase y función, nombres, API y riesgos |
| [`tareas/referencia.sh`](tareas/referencia.sh) | Guarda cómo está todo antes de empezar y dice, cuando se le pregunta, si lo generado o los tests han cambiado y qué ficheros ha tocado cada fase |
| [`tareas/nombres-viejos.sh`](tareas/nombres-viejos.sh) | Busca los nombres de antes, para la comprobación final |

### Reglas para todas las tareas

Quien haga una tarea **MUST** cumplirlas:

1. **No cambia nada de lo que se ve desde fuera**: ni lo generado, ni los textos que lee un usuario, ni el orden en que se hacen las cosas, ni los permisos, ni lo que se guarda.
   Los mensajes de error para quien escribe un trámite solo cambian en la fase 7, y solo por los nombres nuevos.
2. **Los tests no se adaptan al resultado.** De un test solo se cambian los nombres, los `import` y la manera de llegar a una pieza que se ha movido, cuando la tarea lo dice o el compilador lo exige. **MUST NOT** quitarse, relajarse ni reescribirse una comprobación. Si un test falla, lo que está mal es el código.
3. **Lo generado no se acepta cambiado.** Si `referencia.sh comprueba` señala una diferencia, se arregla el Marco; `referencia.sh restaura` deja los ficheros como estaban. **MUST NOT** editarse a mano un fichero generado.
4. **Se mueve sin mejorar.** Al mudar código se copia tal cual, con su comentario. Lo que se vea mal y no esté en la tarea, no se toca: se dice al acabar.
5. **Renombrar y mover, con el IDE**: `ide_refactor_rename` y `ide_move_file` del MCP de IntelliJ (`mcp__intellij-index__`), que actualizan los usos. Si no aparecen entre las herramientas, se cargan con `ToolSearch` (`select:mcp__intellij-index__ide_refactor_rename,mcp__intellij-index__ide_move_file`). Después se busca el nombre viejo **como texto**, porque el IDE no cambia comentarios, XML, Gradle, Markdown ni textos entre comillas. Si el MCP no responde, se hace a mano y lo dice el compilador.
6. **El código se escribe como el que hay**: cada sentencia en una sola línea, aunque sea larga; sin `// CPD-OFF`; y ningún método gana ramas, porque el build falla si uno pasa de 30 de CRAP.
   Los skills de estilo son `k-code-quality`, `k-code-quality-refactor` y `k-code-quality-formato`.
7. **Un nombre nuevo solo se pone en la tarea que lo dice.** Una clase que nace al partir otra nace ya con su nombre definitivo; sus métodos conservan el de hoy hasta la fase 6, salvo los que la tarea nombre.
8. **No se hacen commits**, ni se toca este plan, ni sus fases ni sus anexos.
   Por eso los ficheros nuevos y los movidos están sin seguir en git: se busca con `git grep --untracked`, y `git diff` no los enseña.

**Cómo se comprueba una tarea**, salvo que ella diga otra cosa; en este orden y desde la raíz del repositorio:

```bash
./gradlew compileKotlin compileJava compileTestKotlin compileTestJava
./gradlew test --tests 'com.educaflow.tramites.marco.*'
agents_plans/20261225-213250-0-arquitectura-del-marco/tareas/referencia.sh comprueba
```

En las tareas esto se llama **la comprobación de siempre**.
Las tres órdenes tienen que acabar con 0, y la última, decir «OK: los 81 ficheros generados son idénticos a la referencia».

Cada fase acaba con **la comprobación de fase**:

```bash
just build
agents_plans/20261225-213250-0-arquitectura-del-marco/tareas/referencia.sh tests
agents_plans/20261225-213250-0-arquitectura-del-marco/tareas/referencia.sh comprueba
agents_plans/20261225-213250-0-arquitectura-del-marco/tareas/referencia.sh cambiados <número de la fase>
```

`just build` ejecuta todos los tests, `cpdCheck` y `crapCheck`.
`referencia.sh tests` cuenta los informes que haya en `build`: solo vale justo después de `just build`, que empieza por borrarlos.
`referencia.sh cambiados` enseña los ficheros que no están como al acabar la fase anterior, sin contar `agents_plans/`: no puede salir ninguno que no sea de los que la fase dice que toca.
No sirve `git status`, que enseña lo de todas las fases, porque no se hacen commits.
Cuando todo lo de esa tarea está bien, y no antes, `referencia.sh fase <número de la fase>` guarda cómo queda, para comparar la siguiente.
Si `cpdCheck` encuentra código repetido o `crapCheck` un método pasado, se arregla en esa misma tarea, extrayendo o simplificando, sin cambiar lo que hace.

**Abreviaturas de las tareas:** `M/` es `src/main/java/com/educaflow/tramites/marco/` y `T/`, `src/test/java/com/educaflow/tramites/marco/`.

## Fases

Los ficheros van seguidos y se aplican en orden.
Se puede parar al final de cualquiera: el proyecto queda funcionando y con el skill `developer-create-expediente` al día.
`M/CLAUDE.md` cuenta el Marco de antes hasta la fase 8: si se para antes y no se va a seguir, hay que hacer su primera tarea con lo que haya.

1. [Fase 1 · La referencia y la red de tests](tareas-001.md): queda guardado cómo está todo hoy; los tests avisan de lo que hoy pasaría sin ruido, y el Marco deja de depender de estar en un solo paquete.
2. [Fase 2 · Lo que recuerda deja de ejecutar](tareas-002.md): los destinos y las firmas pasan a ser solo datos, y ejecutar, vigilar y mirar el historial salen de `Guion` y de `Actuacion`.
3. [Fase 3 · El trámite tiene un guion](tareas-003.md): `Tramite` hereda de `TramiteConSolicitud`, que solo le da palabras; lo que se escribe y lo que se guarda dejan de ser la misma clase.
4. [Fase 4 · Una responsabilidad por clase](tareas-004.md): se parten las demás clases que hacen varias cosas, y cada función queda en el fichero que le toca.
5. [Fase 5 · Las carpetas](tareas-005.md): cada clase con su nombre definitivo y en su carpeta, y tres reglas de arquitectura que lo hacen cumplir.
6. [Fase 6 · Los nombres por dentro](tareas-006.md): los métodos y los datos dicen lo que devuelven.
7. [Fase 7 · El lenguaje de los trámites](tareas-007.md): las palabras de `Tramite.kt` que no se entendían, con su documentación, en los cinco trámites y en el skill.
8. [Fase 8 · La documentación y la comprobación final](tareas-008.md): `CLAUDE.md`, `agent_docs/` y los skills cuentan lo que hay, un lector nuevo lo entiende y todo funciona con la aplicación arrancada.

Con las fases 1 a 3 ya está arreglado lo que más cuesta entender.

## Decisiones

Todas las ha tomado el enjambre de agentes, por delegación del dueño del proyecto: él pidió que se decidiera sin preguntarle.
El porqué de cada una está en el anexo, en los apartados que se citan.

- **Seis carpetas y tres ficheros en la raíz**, con las dependencias en un solo sentido y sin ciclos. Dentro de una carpeta, la subcarpeta `internal/` significa siempre «solo lo usa la carpeta de la que cuelga» (apartados 2 y 3). (Candidata a ADR)
- **El trámite tiene un guion; no es un guion.** Quien hereda de `TramiteConSolicitud` solo recibe las palabras que puede escribir (6.3 y 10). (Candidata a ADR)
- **Lo que se escribe, lo que se guarda y lo que se ejecuta son clases distintas**: `BloqueDe…`, `guion/` y `ejecucion/`. (Candidata a ADR)
- **Un destino y una firma son datos.** Lo que pasa con cada uno está en un `when` sin `else`, uno en `EjecucionDelBoton` y otro en `EmisionDeDocumentos` (7.1).
- **Tres reglas de ArchUnit nuevas**, C30 a C32, hacen cumplir las carpetas. Ninguna se da por cumplida si no encuentra clases, y cada una se ve en rojo una vez al escribirla (2). (Candidata a ADR)
- **El alta comprueba el trámite y después empieza el expediente**, en dos funciones, en vez de adivinar si está en un test (7.4).
- **El dato se llama como la palabra que lo escribe**, y lo que se usa desde otra clase dice qué devuelve, sin `loQue…` ni `losQue…` (5.3).
- **`porque` es una explicación para quien revisa el trámite, y `motivo`, un campo que escribe una persona y lee otra** (5.1).
- **Del lenguaje solo cambia lo que confundió a quien lo leía por primera vez** (5.1). Las palabras que no se cambian están en la lista del mismo apartado, y no se tocan.
- **No cambian `alta`, `atiende`, `reglas` ni `recibeLaFirma`**: están en los ficheros generados, y que esos 81 ficheros no cambien es la prueba más barata de que no se ha roto nada.
- **No cambia el nombre de la acción `tramites-loQuePuede-action`** ni el de las clases `NoHaceMasDe` y `DentroDeAlMenos`: los nombran lo generado y `recorrido.txt`.
- **Los tests del Marco se quedan en su paquete**, `com.educaflow.tramites.marco`; los que llevan el nombre de una clase cambian con ella.
- **`TramitesTest`, que busca los trámites y exige que estén al día, conserva su nombre** aunque desaparezca la clase `Tramites`: habla de los trámites, no de la clase.
- **`pasos` pasa a `salidas`** aunque no esté en las tablas del anexo: la clase `Paso` pasa a ser `Salida`, y el nombre viejo de la lista ya no diría nada.
- **El orden de las fases** es el del apartado 9.3 del anexo, partido para que renombrar o mover no vaya nunca en la misma tarea que partir una clase.

## Documentación

El proyecto no tiene wiki: su documentación son los `CLAUDE.md`, `agent_docs/` y los skills.
- Durante las fases 3, 5 y 7 se pone al día en el skill `developer-create-expediente` lo que cambia cada una, para que nunca enseñe a escribir un trámite que no compila.
- En la fase 5 se añaden las tres reglas a `agent_docs/architecture-rules.md`.
- En la fase 8 se escribe de nuevo `tramites/marco/CLAUDE.md` y se ponen al día `tramites/shared/CLAUDE.md`, el `CLAUDE.md` de la raíz, `agent_docs/architecture.md`, `k-tipo-expediente` y `k-tramite`.

Las candidatas a ADR quedan escritas en `agent_docs/architecture.md` y en `tramites/marco/CLAUDE.md`.

## Dudas pendientes

Ninguna.

## Descartado

El detalle está en los apartados 8 y 11.2 del anexo.
Al aplicar el plan no se vuelve a proponer nada de esto:

- **Solo mover los ficheros a carpetas**: 28 de los 31 se necesitan en círculo, y saldrían carpetas que dependen todas de todas.
- **Dejar juntas la palabra y el dato** (que `Estado` y `Documento` sean lo que se escribe y lo que se lee), que `Tramite` herede del guion, o escribir en un borrador que después se convierte.
- **Interfaz e implementación**: no hay ninguna pieza con dos implementaciones. Tampoco una interfaz común para las comprobaciones ni un visitante para los destinos.
- **Una carpeta por concepto** (documentos, estados, botones): cada una tendría de todo.
- **Partir `FirmasRegistroYAvisos`, `PantallasDeFase`, `ComprobacionDeCamposVacios` o `ComprobacionDeFichaYCodigo`.**
- **Llamar `lenguaje` a `bloques`, `compilacion` a comprobar y generar, `faseDeVerificacion` a `estadoDeVerificacion`, o cambiar `emite`.**
- **Comprobar el trámite del alta con una pieza de Guice.**
- **Cambiar lo que llaman las clases generadas.**
- **Dejar como tests los casos que incumplen las reglas de arquitectura**: esas clases se generan y se perderían.

## Fuera de alcance

- Cualquier cambio de comportamiento, aunque se vea algo mejorable: se apunta y se dice.
- Que falle escribir en un guion ya leído, y dar la vuelta a las comprobaciones para que la condición vaya delante del mensaje: son buenas ideas, pero otra cosa.
- Un módulo de Gradle para el Marco.
- El motor (`subsystem/tramitador`), `subsystem/expedientes` y `tramites/shared`, salvo la línea de `system-template-views.xml` que nombra el controlador y su `CLAUDE.md`.
- Los trámites escritos a mano, los datos de la base de datos y EFBT.
- La carpeta `.sdd/`, los skills `sdd-*` y los planes de `agents_plans`: ahí los nombres viejos se quedan.
- Los fallos que ya hubiera antes de empezar en los tests e2e: se apuntan en la referencia y no se arreglan aquí.
