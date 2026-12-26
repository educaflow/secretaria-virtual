---
description: Guarda cómo está todo antes de empezar, pone los tests que faltan para que un cambio no pase sin ruido y prepara el Marco para tener subcarpetas.
---

# Fase 1 · La referencia y la red de tests

Al acabar hay con qué comparar durante todo el plan, los tests avisan de tres cosas que hoy se romperían en silencio y el Marco ya no da por hecho que está entero en un paquete.
`M/` es `src/main/java/com/educaflow/tramites/marco/`; `T/`, `src/test/java/com/educaflow/tramites/marco/`. Las reglas para todas las tareas y «la comprobación de siempre» están en [`tareas.md`](tareas.md).

- [✅] Guardar la referencia de lo que hoy se genera y de los tests que hoy pasan
  No se cambia ningún fichero del proyecto.
  1. `git status --short` no puede enseñar nada fuera de `agents_plans/`: si hay cambios en `tramites/marco`, en un trámite o en sus tests, acabar mal y decir cuáles.
  2. `just build`. Tiene que acabar bien; al preparar el plan fueron 2034 tests, 0 fallos y 4 saltados. Si falla algo, acabar mal y contarlo: el plan parte de un proyecto en verde.
  3. `agents_plans/20261225-213250-0-arquitectura-del-marco/tareas/referencia.sh guarda`, que deja en `.run/marco-referencia/` los 81 generados, el recuento de tests y el commit. Se lanza una sola vez, y después de `just build`, porque cuenta los tests de sus informes.
     Si `.run/marco-referencia` ya existe, `git status` sigue limpio fuera de `agents_plans/` y su `commit.txt` es el `HEAD` de ahora, es de un intento anterior: se comprueba que tiene `lista.txt` con 81 líneas y `tests.txt`, y se sigue por el punto 4.
     Comprobar que `.run/marco-referencia/tests.txt` dice `mal 0` y `marco 205` o más.
  4. Los e2e que pasan por el Marco, con la aplicación de hoy: `just start` y después `npx playwright test src/test/e2e/smoke-test-desarrollador src/test/e2e/tramites src/test/e2e/system/ventanilla --reporter=list`, en segundo plano si tarda más de diez minutos. Guardar la salida en `.run/marco-referencia/e2e.txt`. Al acabar, `just stop`.
     Si alguno falla, repetir solo esos una vez y añadir al final del fichero cuáles siguen fallando. **MUST NOT** arreglarse ninguno: solo se apunta, para comparar en la fase 8.
  5. Lo último, `agents_plans/20261225-213250-0-arquitectura-del-marco/tareas/referencia.sh fase 0`, que guarda el punto de partida con el que se compara la fase 1.
  Hecho cuando existen `.run/marco-referencia/lista.txt` con 81 líneas, `tests.txt`, `commit.txt`, `e2e.txt` y `fase-0.txt`, y `referencia.sh comprueba` dice que son idénticos.

- [✅] Hacer que MundoDePrueba falle si le llaman a un método de Oficina que no conoce
  Hoy `T/MundoDePrueba.kt` (propiedad `oficina`) simula `Oficina` con un `when` sobre el **nombre** del método y contesta `null` a lo que no conoce: si en la fase 6 cambia un nombre, el test seguiría en verde sin mirar nada.
  - Nombrar los seis que hoy caen a propósito en el `else -> null`, con el mismo resultado: `poneAFirmar`, `avisa`, `avisaDelTurno`, `explicaLaDevolucion`, `daElAcceso` y `quitaElAcceso`.
  - El `else` pasa a fallar con un mensaje que diga el método y que hay que añadirlo aquí. Los métodos de `Object` que Mockito o Guice puedan llamar (`toString`, `hashCode`, `equals`) siguen contestando lo de hoy.
  - Hacer lo mismo en `T/CentroDePrueba.kt` **solo** si también simula `Oficina` por el nombre del método; si usa la de verdad, no se toca.
  Comprobar que sirve: renombrar un momento `"registra"` en el `when`, ver que `RecorridoTest` falla con ese mensaje, y deshacerlo.
  Hecho con la comprobación de siempre.

- [✅] Añadir un test de que existe lo que nombra system-template-views.xml
  `src/main/java/com/educaflow/tramites/shared/system-template-views.xml:85` llama, en la acción `tramites-loQuePuede-action`, a la clase `com.educaflow.tramites.marco.LoQuePuedeController` y a su método `loQuePuede`, y ningún test lo mira: un cambio de nombre dejaría sin botones todas las pantallas.
  Crear `T/AccionDeLasPantallasTest.kt`, que lea ese XML, busque el `<action-method>` con ese nombre y compruebe que la clase de su `<call>` existe y tiene un método público con el nombre de `method`, dos parámetros (`ActionRequest` y `ActionResponse`) y la anotación `@CallMethod`.
  El nombre de la clase y del método se leen del XML; **MUST NOT** escribirse en el test.
  Comprobar que sirve: cambiar un momento el nombre en el XML, verlo en rojo y deshacerlo.
  Hecho con la comprobación de siempre.

- [✅] Añadir tests de esDeUnTramite con lo que ya cumple
  `esDeUnTramite()` (`M/Lineas.kt:6`) dice si una clase es de un trámite o del Marco. De ella salen las líneas de los mensajes y saber qué cálculos ha escrito el trámite.
  Crear `T/LineaEnElFicheroTest.kt` (es el nombre que tendrá el fichero que prueba) con estos casos, que tienen que pasar sin tocar el código:
  - no es de un trámite `com.educaflow.tramites.marco.Guion`, `com.educaflow.tramites.shared.firma.FirmaExpedienteHelper` ni `com.educaflow.subsystem.tramitador.service.TramitadorService`;
  - sí lo es `com.educaflow.tramites.marco.prueba.Tramite`, que es el trámite de los tests, y `com.educaflow.tramites.alumnos.certificado_academico.v1.Tramite`.
  Hecho con la comprobación de siempre.

- [✅] Reconocer el Marco también en las seis carpetas que va a tener
  Es lo que pide el apartado 9.1 de `tareas/arquitectura.md`, primeras dos filas. Todavía no se crea ninguna carpeta.
  - `M/Lineas.kt`, `esDeUnTramite`: no es de un trámite lo que está en la raíz exacta `com.educaflow.tramites.marco` ni lo que empieza por uno de estos prefijos, **acabados en punto**: `com.educaflow.tramites.marco.bloques.`, `.vocabulario.`, `.guion.`, `.comprobacion.`, `.ejecucion.` y `.generacion.`. `marco.prueba` sigue contando como trámite.
  - `T/LineaEnElFicheroTest.kt`: un caso por cada una de las seis carpetas y otro para `comprobacion.alcompilar.internal`; y uno que vea que `com.educaflow.tramites.marco.guionista.Tramite` sí es de un trámite, por el punto final.
  - `M/Tramites.kt:14`: el filtro que quita los trámites de los tests deja de sacar el paquete de `Guion::class.java` y lo escribe: `com.educaflow.tramites.marco`.
  Hecho con la comprobación de siempre; antes de cambiar `esDeUnTramite`, los casos nuevos tienen que fallar.

- [✅] Separar en el alta comprobar el trámite de empezar el expediente
  Hoy `Guion.alta` (`M/Guion.kt:167`) llama a `Tramites.exigeQueEsteBien`, que adivina con `seEstaCompilando` (`M/Tramites.kt:46`) si está en un test. Apartado 7.4 de `tareas/arquitectura.md`.
  - En `Guion`: `alta` llama a `Tramites.exigeQueEsteBien(this)` y a una función nueva, `internal fun empieza(contexto: InitialEventContext<T>)`, que tiene todo lo demás de `alta`, igual y en el mismo orden. `alta` y `empieza` llevan su `@Throws(BusinessException::class)`.
  - En `Tramites`: `exigeQueEsteBien` se queda con lo que hoy hace la rama de la aplicación, `exige(fallosDeUno.computeIfAbsent(guion) { Repaso(it).fallos() })`; desaparecen `seEstaCompilando` y lo que se quede sin uso.
  - En los tests: `T/prueba/Fases.kt:22` (`enCurso.alta(contexto)`) y `T/ServidorTest.kt:386` (`soloWeb.alta(…)`), que usan trámites a medias, llaman a `empieza`; y se quita la llamada `Tramites.exigeQueEsteBien(Tramite)` de `T/CentroDePrueba.kt:172`, que solo servía para adelantarse a la adivinanza.
  - Test nuevo, en `T/ServidorTest.kt`, al lado de `alta_comoElTramiteNoAdmite_seRechaza`: dar de alta con `alta` un trámite mal escrito (vale el mismo tipo de `object` a medias de ese test) lanza `IllegalStateException` con «Hay trámites mal escritos» y no deja puesto ningún estado.
  Hecho con la comprobación de siempre y cuando `seEstaCompilando` no sale en ningún fichero de `src/`.

- [✅] Comprobar que la fase 1 funciona
  La comprobación de fase de `tareas.md`, con el número 1. `referencia.sh tests` tiene que decir más tests del Marco que antes.
  Los únicos ficheros cambiados son `M/Guion.kt`, `M/Lineas.kt`, `M/Tramites.kt` y tests de `T/`.
