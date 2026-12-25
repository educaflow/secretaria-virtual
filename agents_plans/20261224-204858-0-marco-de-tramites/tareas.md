---
description: Marco para escribir cada trámite en un solo guion (Tramite.kt), conversión de los dos trámites reales, tres de ejemplo y el skill developer-create-expediente que los programa.
---

# Un lenguaje de expedientes: el marco de los trámites

Escribir cada tipo de expediente en **un guion** que se lee como el trámite, y que un marco común lo convierta en lo que pide la aplicación.

## Intención

En el código de cada expediente se mezclan el trámite (quién hace qué y cuándo) y las tareas informáticas: firmar, registrar, notificar, dar accesos, validar campos, vaciar los que sobran, pintar pantallas.
Para programar uno nuevo un agente tiene que saber casi 3000 líneas de skill y repetir todo eso sin olvidar nada. Es fácil que se equivoque y que nadie lo note.
Sacar los helpers a dos capas de clases («actos» y «operaciones») ya se probó y no gustó: el que programa sigue encadenando pasos a mano.

Se quiere que quien programe un trámite escriba solo el trámite, que sirva para casi cualquier tipo de expediente, y que un agente que solo conozca la descripción funcional y las instrucciones lo haga bien.

## Contexto

**Cómo funciona.**
- El guion es `Tramite.kt`: documentos, personas, estados, botones y finales. Es un dato, no un programa.
- El marco (`src/main/java/com/educaflow/tramites/marco`) lo lee para tramitar y para **generar** las clases de fase, los validadores, las pantallas, el diagrama y `recorrido.txt`, que cuenta el trámite en frases para compararlo con la descripción.
- El motor (`subsystem/tramitador`) no cambia: recibe las mismas clases de fase y los mismos validadores que hoy.
- El generador también ejecuta las reglas del guion con expedientes inventados y se para si algo falta o si el expediente se puede quedar parado. El build falla si lo generado no coincide con el guion.

**Qué se ha comprobado**, siempre sobre copias del commit `bf99c2ce`:
- `clean build` en verde al acabar cada fase: fase 1, 2025 tests; fases 2 y 3, 2030.
- Los dos trámites reales, viejo contra nuevo, con el motor real y los servicios simulados: solo las 22 diferencias de [`diferencias.md`](tareas/diferencias.md).
- Pruebas a ciegas: trece trámites que el autor no conocía, programados por agentes que solo tenían la descripción y las instrucciones.
  - Los seis primeros no se podían entregar; el marco y las instrucciones se corrigieron tras cada ronda.
  - El último, una autorización para que un alumno salga solo del centro, se programó ya con el skill `developer-create-expediente`. Otro agente lo revisó y se puede entregar sin cambiar nada. Después de esa prueba solo se han añadido aclaraciones al skill.
- Validadores que no participaron en la solución: en la versión final, ningún agujero de acceso.

**Qué no se ha comprobado nunca:** la aplicación arrancada, el navegador, la base de datos, las firmas, los correos y el registro reales, los tests e2e y Bombadil. Por eso cada fase acaba arrancando la aplicación.

**Tamaño.** El marco son unas 2650 líneas de código: unas 300 tramitan y el resto genera, comprueba y cuenta. Tiene 201 tests. Cómo está hecho lo explica `tramites/marco/CLAUDE.md`.

**El anexo** [`tareas/`](tareas/) lleva el código ya validado, con las rutas del proyecto:

| Qué | Contenido |
|---|---|
| [`fase-1/`](tareas/fase-1/), [`fase-2/`](tareas/fase-2/), [`fase-3/`](tareas/fase-3/) | los ficheros que copia cada fase (75, 39 y 80) |
| [`documentos.patch`](tareas/documentos.patch) | los skills, `CLAUDE.md` y `agent_docs/` |
| [`traducciones-ca.csv`](tareas/traducciones-ca.csv) | el valenciano que falta |
| [`diferencias.md`](tareas/diferencias.md) | en qué cambian los dos trámites reales |
| [`fuera-de-tramites.md`](tareas/fuera-de-tramites.md) | qué cambia fuera de `tramites` y por qué; en su §2, los e2e y Bombadil |

Cuando el plan esté aplicado, el anexo ya no hace falta.

## Fases

1. [Fase 1 · El marco y el skill](tareas-001.md): el trabajo sin comitear queda en su rama; el proyecto tiene el marco con sus tests, el arreglo del menú y el skill nuevo. Los trámites reales siguen como estaban.
2. [Fase 2 · Los dos trámites reales](tareas-002.md): anulación de matrícula y justificación de falta, convertidos, con sus e2e y Bombadil al día.
3. [Fase 3 · Los tres trámites de ejemplo](tareas-003.md): certificado académico, convalidación de módulos y exención de la formación en empresa, en la aplicación.

## Decisiones

Todas las ha tomado el dueño del proyecto.

- **Un guion por trámite y un marco que lo ejecuta y genera lo demás.** Se construyó con lo mejor de las seis soluciones que se estudiaron, y se corrigió hasta pasar las validaciones. (Candidata a ADR)
- **Los trámites que abre el centro de oficio quedan fuera del lenguaje.** Se programan a mano, con `k-tipo-expediente`. (Candidata a ADR)
- **Fuera de `tramites` solo se cambia** el menú «Tramitación», los tests del marco, los e2e y Bombadil, las traducciones y la documentación.
  - El menú, porque quien solo tiene un encargo en un expediente concreto no veía «Pendientes de mí».
  - Los tests del marco, porque un error en él afecta a la seguridad de todos los trámites a la vez.
- **El administrador no puede dar un paso que le toca a otro**, en ningún trámite.
- **Lo generado se guarda en git** y el build comprueba que está al día.
- **Los tres trámites de ejemplo se incluyen tal cual.** Sus reglas son inventadas y, como la aplicación no permite ocultar un trámite, el alumnado los podrá presentar.
- **No hay expedientes a medias** en preproducción ni producción: no hace falta migrar nada.
- **El trabajo sin comitear** (actos y operaciones) se guarda en una rama y el plan parte de `develop` limpio.
- **Skill nuevo `developer-create-expediente`**, que programa el trámite de principio a fin. `k-tipo-expediente` queda solo para los de oficio y vuelve a lo que decía antes de los «actos».
- **El generador se lanza con `-I`**: no se toca `build.gradle`.
- **El código va como anexo** y se copia, no se vuelve a escribir: es lo que se ha validado.

## Documentación

El proyecto no tiene wiki: su documentación son `CLAUDE.md`, `agent_docs/` y los skills, y se actualiza en la fase 1 con [`documentos.patch`](tareas/documentos.patch).
Las candidatas a ADR quedan escritas en `agent_docs/architecture.md` y en `tramites/marco/CLAUDE.md`.

## Dudas pendientes

Ninguna que impida aplicarlo.

Fallos que ya tiene la aplicación, vistos al probar y que este plan no corrige:
- Si una solicitud en papel se devuelve, el correo pide a la familia que la corrija en la secretaría virtual, donde no puede abrirla (`NotificacionesExpedienteHelper`; unas 3 líneas).
- Si un cargo no tiene certificado guardado, firmar en su nombre da un error interno en vez de un aviso.

## Descartado

- **Dos capas de clases, «actos» y «operaciones»:** la versión sin comitear. Sigue habiendo que encadenar los pasos a mano.
- **Los trámites de oficio dentro del lenguaje:** se intentó y complicaba el marco para muy pocos casos.
- **Reglas escritas con funciones sueltas de Java (`Lambda`):** compilaban con errores que dejaban el trámite roto con el build en verde.
- **Probar la seguridad comparando la pantalla con el servidor:** si se quita una comprobación, desaparece en los dos y nadie lo nota. Lo esperado se escribe a mano.
- **Comprobaciones del generador que adivinan por el nombre de los campos:** rechazaban guiones correctos.
- **No incluir los trámites de ejemplo, o dejarlos solo como tests.**
- **Una línea en `build.gradle` para acortar la orden del generador.**

## Fuera de alcance

- Los skills `sdd-*`. Sus plantillas siguen enseñando la forma antigua: con expedientes hay que usar `developer-create-expediente`.
- Lo que obliga a tocar el motor o el sistema de firmas:
  - retirar una firma pendiente de la bandeja (mientras está, no se puede desistir, y si nadie la atiende el expediente queda parado);
  - plazos que venzan solos y recordatorios;
  - que otro administrativo siga una solicitud en papel devuelta para corregir;
  - que quien puede abrir un expediente no lo lea entero por la API.
- Documentos que firma primero el centro y después el interesado.
- Avisar a los administrativos: un aviso va a un cargo o a una persona.
- Listas que ordenan varios expedientes, como un baremo.
