# Fase 1 — Reducir al mínimo

El modelo que ejecuta los skills ya sabe lo general: explicarle lo obvio solo gasta tokens y diluye las reglas que sí importan.
Esta fase recorre cada paso, fase, regla y ejemplo de cada fichero del conjunto y lo deja en lo mínimo que hace falta para que la salida no cambie.

---

## 1. Criterio: explicación proporcional a lo poco obvio

La pregunta no es «¿es del proyecto?» sino «¿un modelo capaz que **no conoce este proyecto** acertaría con solo la regla?».
Asigna a cada regla, paso o bloque uno de estos tres niveles y déjalo con lo que ese nivel permite:

| Nivel | Qué es | Qué queda |
|---|---|---|
| **G — general** | Lo que el modelo sabe sin que se lo cuenten: git, JPA, markdown, buenas prácticas genéricas, leer antes de editar, redactar. | La instrucción sola, en una línea. Fuera explicación, motivo y ejemplos (salvo un ✅ y un ❌ si fija un formato literal). Un paso que el modelo daría igual sin instrucción → fuera. |
| **S — propio pero sencillo** | Convención del proyecto que se entiende al leerla: un nombre de fichero, una ruta, un token, un orden, un marcador. | La regla y, como mucho, **un** ejemplo (o un ✅ y un ❌). Fuera los párrafos que la justifican, los ejemplos que repiten la regla con otras palabras y los ejemplos que solo cambian el valor. |
| **D — propio y difícil** | Arquitectura de la aplicación, internos de AOP/Axelor, EFBT, decisiones con un motivo no obvio, trampas que el modelo cometería por defecto. | Explicación, motivo y un ejemplo por cada caso **distinto**. Solo se quita la repetición. |

- Duda entre S y D → D. Duda entre G y S → S.
- La longitud del fragmento no dice su nivel: un párrafo largo sobre algo S se queda en la regla y un ejemplo.

- ✅ G que sobra entero: `Antes de editar el fichero, léelo y comprueba que existe; si no existe, avisa al usuario.`
- ✅ S reducido: tres ejemplos XML que solo cambian el nombre del campo → uno.
- ✅ D que se conserva: `Usa SecurityUtil.getUser(), nunca AuthUtils.getUser(): es el único punto que se puede mockear en los tests.`
- ❌ Quitar el motivo de una regla D (sin él, el siguiente que lea la regla puede «arreglarla» mal).

**MUST NOT**, sea cual sea el nivel:

- quitar una regla normativa: `MUST`/`MUST NOT`/`STOP`/`ERROR`/`LIMIT`, condiciones, valores, rutas, nombres; un fragmento pierde la explicación, no la regla;
- tocar el frontmatter (salvo acortar `description` conservando qué hace, entrada y salida), las plantillas literales ni los tokens y marcadores parseables;
- hacer desaparecer una sección REQUIRED de `k-skill` §3 (puede acortarse).
- romper un check de `k-skill/checks.md` que antes pasaba (p. ej. quitar la tabla índice, un `## Índice` o una fila).

---

## 2. Subagente reductor

1. Toma el snapshot `antes_reduccion` (SKILL.md §2.3).
2. **REQUIRED**: exactamente **un subagente por fichero del conjunto**, en paralelo.
   **LIMIT**: 20 subagentes por respuesta (el máximo simultáneo); con más ficheros, lánzalos en tandas de 20 y espera a que acabe cada tanda.
   Los subagentes **MUST NOT** usar `AskUserQuestion`: la duda se resuelve hacia el nivel más alto (§1).
3. Prompt: empieza por «Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».»; carga `k-skill` y los skills adicionales, la ruta de su fichero, la lista del conjunto (para no borrar lo que otro fichero referencia) y el §1 de este fichero literal.
4. Responde exactamente `SIN-CAMBIOS <fichero>`, o:

   ```text
   REDUCIDO <fichero> — <palabras antes> → <palabras después>
   CORTE: <ubicación> — <G|S|D> — <qué se quitó o condensó>
   ```

   con una línea `CORTE:` por fragmento tocado.

---

## 3. Subagente verificador de la reducción

1. Toma el snapshot `despues_reduccion`.
2. **REQUIRED**: exactamente **un subagente por fichero con `REDUCIDO`**, en tandas de 20 como en §2; sin `AskUserQuestion`.
3. Prompt: la ruta del fichero, los dos snapshots, sus líneas `CORTE:` y el §1 literal.
4. Sobre `diff $TMPDIR/skill_reviewer/<nombre-skill>/antes_reduccion/<fichero> <carpeta>/<fichero>`, comprueba por cada corte que:
   - (a) el nivel asignado es correcto y lo que queda es lo que ese nivel permite (§1);
   - (b) no se perdió ninguna regla normativa ni nada intocable (§1);
   - (c) el texto que queda se entiende y conserva referencias y numeración.
5. Responde exactamente `VERIFICADO-OK`, o `REVISAR` seguido de:

   ```text
   BEGIN:----
   MOTIVO: <a|b|c> — <por qué>
   FICHERO: <ruta>
   <ubicación del corte>
   END:----
   ```

---

## 4. Control de la fase

- Todos `VERIFICADO-OK` o `SIN-CAMBIOS` → Fase 2.
- Algún `REVISAR` → reversión verificada (SKILL.md §2.4) con `antes_reduccion`/`despues_reduccion`, una sola vez, y Fase 2.
- La fase no se repite: la reducción se hace una vez por ejecución.
