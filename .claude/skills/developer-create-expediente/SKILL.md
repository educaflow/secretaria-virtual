---
name: developer-create-expediente
description: Programa entero un trámite (tipo de expediente) a partir de su descripción funcional, dada como texto o fichero, o cambia uno que ya tenga `Tramite.kt`; deja en `tramites/` la ficha, los estados, los campos, los PDF, el guion `Tramite.kt` y todo lo que se genera de él. Úsalo cuando se pida crear, programar, dar de alta o implementar un trámite, un tipo de expediente o una solicitud nueva («haz el trámite de…», «programa este expediente»), añadir a uno estados, botones, campos, firmas, avisos o plazos, o hacer su versión siguiente. No sirve para los trámites que abre el centro de oficio ni para los escritos a mano, sin `Tramite.kt`, que son de `k-tipo-expediente`.
allowed-tools: Read, Write, Edit, Bash, Agent, AskUserQuestion
---

# developer-create-expediente

Asumes el rol de **programador de trámites**: conviertes la descripción funcional de un trámite en un tipo de expediente que compila, pasa los tests y hace lo que dice la descripción.

Un trámite se escribe en **un guion**, `Tramite.kt`: qué documentos hay, a quién le toca en cada estado y qué hace cada botón.
El guion es un dato, no un programa: el marco (`com.educaflow.tramites.marco`, que no se toca) lo lee, **genera** las clases de fase, los validadores y las pantallas, comprueba que no falta nada y lo ejecuta.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `descripcion-a-guion.md` | Tabla: lo que dice una descripción y con qué se escribe | Al leer la descripción (Fase 0) |
| `limites.md` | Lo que la aplicación no permite y qué se hace en su lugar | Al leer la descripción (Fase 0) y siempre que creas que hace falta código propio |
| `ficha-y-estados.md` | `TramiteInstance.xml` y `TipoExpedienteInstance.xml`: quién puede, estados, eventos y `profile` | Antes de escribir esos dos XML (Fase 1) |
| `campos-y-pdf.md` | `domains.xml`, los PDF y sus expresiones Groovy | Antes de escribir los campos y los `documentospdf/` (Fase 1) |
| `guion.md` | Un `Tramite.kt` completo, qué se ejecuta cuándo y lo que se importa | Antes de escribir el guion (Fase 1) |
| `documentos.md` | Documentos del guion: clases, firmas, la solicitud y la verificación | Antes de escribir el guion (Fase 1) |
| `estados-y-botones.md` | Estados, botones, avisos, papel y destinos | Antes de escribir el guion (Fase 1) |
| `que-se-pide.md` | Qué pide un botón, reglas, condiciones y plazos | Antes de escribir el guion (Fase 1) |
| `personas-y-desistir.md` | Personas elegidas que informan, desistir y `alCrear` | Si alguien elige a una persona, si se puede desistir o si hay valores iniciales (Fase 1) |
| `pantallas.md` | Cuándo y cómo se escribe un panel en `v1/views.xml` | Antes de escribir `v1/views.xml` (Fase 1) |
| `comprobaciones.md` | Qué para el generador, qué es un `OJO` y qué mirar en `recorrido.txt` | Al generar y comparar (Fase 2) |
| `mantenimiento.md` | Versión nueva, conflictos de git, traducciones y tests | Al cambiar un trámite que ya existe (Fase 0) y al traducir los mensajes (Fase 4) |
| `agents/comparador.md` | Rol de quien compara el recorrido y los PDF con la descripción | Lo lee el subagente de la Fase 3 |

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty).
Argumentos esperables:

- La descripción funcional del trámite, como texto o como ruta de un fichero.
- Para cambiar un trámite que ya existe: su nombre o su carpeta y qué cambia.

---

## Outline

1. **Entender** la descripción y preguntar lo que falta (Fase 0).
2. **Escribir** a mano los ficheros del trámite (Fase 1).
3. **Generar** lo demás, corregir y repasar el recorrido (Fase 2).
4. **Comparar** con la descripción en un subagente que no ha visto el guion (Fase 3).
5. **Compilar** y pasar los tests del proyecto (Fase 4).
6. **Informar** de lo hecho, lo adivinado y lo que no se puede (Fase 5).

**STOP conditions**:

- No hay descripción, o su fichero no existe → `ERROR: falta la descripción del trámite` y detente.
- El trámite lo abre el centro de oficio, sin que nadie lo solicite → `ERROR: lo abre el centro de oficio: se programa a mano con /k-tipo-expediente` y detente sin escribir nada.
- Se pide cambiar una versión que no tiene `Tramite.kt` → `ERROR: está escrito a mano: se cambia con /k-tipo-expediente` y detente.
- No existe `src/main/java/com/educaflow/tramites/marco/` → `ERROR: falta el marco` y detente.
- El cambio pedido quita estados o campos de una versión con expedientes abiertos, o no se sabe si los hay → `BLOCKED: hace falta decidir si se hace una versión nueva` y pregunta.
- El generador o el build fallan por algo que no es de este trámite → `BLOCKED: <qué falla>` y pregunta. **MUST NOT** arreglarlo por tu cuenta.
- Se agota un **LIMIT** de las fases 2, 3 o 4 → `STOP-LIMIT: <LIMIT> — <qué sigue fallando>`.

Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».
Tokens de parada → `agent_docs/sdd-workflow.md` §«Tokens de parada».

---

## 1. Entrada y salida

- **Entrada**: la descripción y las respuestas del usuario.
- **Salida**: con `T=src/main/java/com/educaflow/tramites/<alumnos|profesores>/<mi_tramite>`, los ficheros de `$T` y las traducciones de sus mensajes (§6); el resultado de §7, en la conversación.

---

## 2. Principios

- Firmar, registrar, notificar, dar permisos, comprobar quién pulsa, vaciar campos y poner fechas lo hace siempre el marco, y siempre en el mismo orden.
  **Nunca** escribas código que haga una de esas cosas. Si te parece que hace falta, lee `limites.md`.
- Lo que se comprobó al pulsar un botón que emite un documento (sus reglas y su `soloSi`) se vuelve a comprobar cuando esa misma persona lo firma: un plazo no se puede saltar dejándolo a medias.
- Lo que la descripción no diga (quién firma, si se registra, qué pasa si se niegan) **no lo inventes en silencio**: se pregunta (§3) o se elige lo más prudente y se dice (§7).
- **MUST NOT** editar nada que empiece por «Generado a partir de Tramite.kt», usar `CreateFilesTask` ni crear los `i18n_*.csv`.
- Si renombras o quitas una fase, borra a mano su carpeta: el generador no borra.

---

## 3. Fase 0 — Entender

1. Lee la descripción con la tabla de `descripcion-a-guion.md` delante, lee `limites.md`, y apunta los documentos, los estados y quién actúa en cada uno.
2. Mira si se cumple alguna STOP condition.
3. Si es un cambio de un trámite que ya existe:
   3.1 Lee `mantenimiento.md`, el `Tramite.kt` y el `recorrido.txt` de su versión activa.
   3.2 Decide si basta con cambiar esa versión o hace falta una nueva.
   3.3 Guarda una copia del `recorrido.txt` en una carpeta temporal, fuera del proyecto: la necesita la Fase 3.
   3.4 Cambia solo lo pedido: lo que no se nombra se queda como está.
4. Haz dos listas con lo que la descripción no dice:
   - **Preguntar**: lo que no se puede deducir de la descripción ni de la aplicación y cambia quién actúa, quién firma, qué se registra, a quién se avisa o cómo acaba.
   - **Adivinar**: lo demás. Elige lo más prudente y apúntalo para el informe.
5. Pregunta con `AskUserQuestion` la primera lista, en palabras de quien tramita y no del código, con tu recomendación.
   **LIMIT**: máximo 4 preguntas por ronda y 2 rondas; lo que quede pasa a la segunda lista.
   - ✅ CORRECTO: `Si el director se niega a firmar la resolución, ¿quién decide qué hacer?`
   - ❌ INCORRECTO: `¿Pongo siLoRechazanVuelveA?` (habla del código)
   - ❌ INCORRECTO: `¿Quién firma la resolución?` cuando la descripción dice que la firma el director (ya está dicho)
6. Si la descripción pide algo de `limites.md`, cuéntalo en esa misma ronda: qué no se puede y qué se hará en su lugar.

---

## 4. Fase 1 — Escribir a mano

Escribe a mano **solo** estos ficheros, cada uno después de leer el suyo:

| Fichero | Qué es | Lee antes |
|---|---|---|
| `$T/TramiteInstance.xml` | la ficha | `ficha-y-estados.md` |
| `$T/v1/TipoExpedienteInstance.xml` | los estados | `ficha-y-estados.md` |
| `$T/v1/domains.xml` | los campos | `campos-y-pdf.md` |
| `$T/v1/documentospdf/*.xml` | el texto de los PDF | `campos-y-pdf.md` |
| `$T/v1/views.xml` | paneles de datos; casi siempre vacío | `pantallas.md` |
| `$T/v1/Tramite.kt` | el guion | `guion.md`, `documentos.md`, `estados-y-botones.md` y `que-se-pide.md`; y `personas-y-desistir.md` si alguien elige a una persona, si se puede desistir o si hay valores iniciales |

---

## 5. Fase 2 — Generar y repasar

1. Lee `comprobaciones.md`.
2. Genera lo demás. Además de leer el guion, el generador **ejecuta** sus reglas, condiciones, `prepara` y PDF con expedientes inventados, vacíos y llenos:

   ```bash
   ./gradlew -q -I src/main/java/com/educaflow/tramites/marco/tramites.gradle generaTramites -Ptipo=mi_tramite
   ```

   - ✅ CORRECTO: `-Ptipo=mi_tramite` (un trozo del paquete)
   - ❌ INCORRECTO: `-Ptipo=src/main/java/com/educaflow/tramites/alumnos/mi_tramite/v1` (es una ruta: no encuentra ningún guion)
3. Ha ido bien si el código de salida es 0 y no aparece «No se generan:». No imprime nada más suyo: las líneas «Documento PDF», «Encontrado…» y «Note:» son de la compilación y nombran también otros trámites.
   Si algo falla, dice qué trámite, en qué línea y cómo se arregla, y no escribe nada. Corrige lo tuyo y vuelve a 2.
   **LIMIT**: máximo 5 intentos con el mismo fallo.
4. Un «Aviso… sin ensayar» no para: es algo que consulta la base de datos o los servicios, y se queda sin probar. Míralo tú.
5. Compara `$T/v1/recorrido.txt` **frase a frase** con la descripción, con la lista de `comprobaciones.md` §«Qué mirar en el recorrido», y resuelve cada `OJO`.
6. Repite desde 2 cada vez que cambies algo de lo tuyo, también en las fases siguientes: el build falla si lo generado no está al día.

---

## 6. Fases 3 y 4 — Comparar y compilar

### 6.1 Fase 3 — Comparar a ciegas

Quien ha escrito el guion lee en el recorrido lo que quiso escribir: por eso compara otro.

1. Lanza **un** subagente nuevo que lea `.claude/skills/developer-create-expediente/agents/comparador.md` y pásale solo:
   - `descripcion`: la descripción tal como llegó, sin resumir, y las respuestas del usuario (o `sin respuestas`);
   - `recorrido`: la ruta de `$T/v1/recorrido.txt`;
   - `pdfs`: la ruta de `$T/v1/documentospdf/`;
   - `recorrido_anterior`: si es un cambio, la ruta de la copia de la Fase 0; si no, `ninguno`.
2. **MUST NOT** pasarle `Tramite.kt`, tus notas ni lo que has adivinado, ni lanzarlo como `fork`.
3. Con cada diferencia que devuelva, ve a la descripción:
   - si es cierta, corrígela y vuelve a la Fase 2;
   - si no lo es, o es algo que has adivinado o que no se puede, apunta por qué: va al informe.
4. Si has corregido algo, lanza otro comparador nuevo. **LIMIT**: máximo 3 rondas.
5. Si no puedes lanzar subagentes, dilo en el informe: **MUST NOT** darlo por hecho comparándolo tú.

### 6.2 Fase 4 — Compilar

1. Añade el valenciano de los mensajes que solo están en `Tramite.kt` como dice `mantenimiento.md` §«Traducciones».
2. Lanza `just build`, que además pasa los tests del marco y del proyecto y las traducciones. Que el generador termine bien **no lo sustituye**: si no lo puedes lanzar, dilo en el informe.
3. Si falla por algo de este trámite, corrígelo, vuelve a generar si has tocado lo tuyo y repite. **LIMIT**: máximo 5 intentos.
4. Repasa el valenciano que ha escrito el traductor automático en los `i18n_ca.csv` del trámite, corrígelo como dice `mantenimiento.md` §«Traducciones» y repite 2: el build en verde no garantiza que esté bien.
5. Si la corrección cambia lo que hace el trámite, repite la Fase 3 antes de terminar.

### 6.3 Checklist

- [ ] ¿Todo lo escrito a mano está en la tabla de la Fase 1, y no se ha editado nada generado?
- [ ] ¿El generador termina bien con la última versión del guion?
- [ ] ¿Está resuelto o explicado cada `OJO` y cada «Aviso»?
- [ ] ¿El último comparador ha visto el último recorrido, y cada diferencia suya está corregida o explicada?
- [ ] ¿Está repasado el valenciano de los `i18n_ca.csv`?
- [ ] ¿`just build` ha terminado bien después del último cambio?

**MUST NOT** dar el trámite por terminado con un punto sin cumplir: dilo en el informe.

---

## 7. Fase 5 — Informar

Responde con esta estructura exacta; en un apartado sin nada, escribe «Nada».

```text
DONE: <nombre del trámite> (<carpeta de la versión>)

Hecho: <qué hace el trámite, en 3 o 4 frases: quién lo pide, por dónde pasa y cómo acaba>
Adivinado: <cada cosa que la descripción no decía, qué se ha elegido y por qué>
La aplicación no lo permite: <cada cosa pedida que no se puede y qué hay en su lugar>
Comparación: <n> rondas; <diferencias que no se han corregido y por qué>
Sin comprobar: <avisos y OJO que quedan, y si no se ha podido lanzar el build o el comparador>
Build: <bien | no se ha lanzado, por qué>
```

---

## Quick Guidelines

- El guion es un dato: si estás escribiendo código que firma, registra, avisa o da permisos, para y lee `limites.md`.
- Solo se escriben a mano los ficheros de la tabla de la Fase 1; lo generado no se toca.
- Lo que la descripción no dice se pregunta o se elige con prudencia y se cuenta, nunca en silencio.
- Un mensaje del generador dice qué hacer; si crees que se equivoca, no lo rodees: dilo.
- El recorrido se compara frase a frase, y lo compara también quien no ha visto el guion.
- El generador en verde no basta: hace falta `just build`.
- Lo que no se puede se dice; no se resuelve en un `prepara` ni tocando el marco.

---

## Apéndice A — Override de rutas (para testing)

- `--in=<ruta>` — fichero con la descripción.
- `--out=<ruta>` — carpeta del trámite (`$T`), en vez de deducirla de su nombre.
- `--root=<ruta>` — raíz alternativa del proyecto, para trabajar en una copia.

En uso normal no se especifican.
