# Fase 1 — Reducir al mínimo

El modelo que ejecuta los skills ya sabe lo general: explicarle lo obvio solo gasta tokens y diluye las reglas que sí importan.
Esta fase recorre cada paso, fase, regla y ejemplo de cada fichero del conjunto y lo deja en lo mínimo que hace falta para que la salida no cambie.

---

## 1. Criterio G/P

Clasifica cada fragmento (paso, explicación, motivo, ejemplo):

- **G — conocimiento general**: lo que un modelo capaz sabe sin que se lo cuenten (git, JPA, markdown, buenas prácticas genéricas, cómo leer o editar un fichero, cómo redactar).
  - Explicación y motivo → fuera; queda la instrucción sola, en una línea.
  - Paso que el modelo daría igual sin instrucción (leer antes de editar, comprobar que un fichero existe) → fuera, o fundido en una línea con el siguiente.
  - Ejemplos → fuera, salvo los que fijan un formato literal (token, plantilla, ID, comando): entonces un ✅ y un ❌.
- **P — propio del proyecto o de AOP**: arquitectura de la aplicación, internos de Axelor/AOP, EFBT, convenciones propias, decisiones cuyo motivo no es obvio, trampas conocidas.
  - Se conserva la explicación, el motivo y los ejemplos que aportan un caso distinto.
  - Solo se quita la repetición literal.
- **Duda entre G y P → P.**

- ✅ G que sobra entero: `Antes de editar el fichero, léelo y comprueba que existe; si no existe, avisa al usuario.`
- ✅ P que se conserva: `Usa SecurityUtil.getUser(), nunca AuthUtils.getUser(): es el único punto que se puede mockear en los tests.`
- ❌ Quitar el motivo de una regla P (sin él, el siguiente que lea la regla puede «arreglarla» mal).

**MUST NOT**, aunque el fragmento sea G:

- quitar una regla normativa: `MUST`/`MUST NOT`/`STOP`/`ERROR`/`LIMIT`, condiciones, valores, rutas, nombres; un fragmento G pierde la explicación, no la regla;
- tocar el frontmatter (salvo acortar `description` conservando qué hace, entrada y salida), las plantillas literales ni los tokens y marcadores parseables;
- hacer desaparecer una sección REQUIRED de `k-skill` §3 (puede acortarse).

---

## 2. Subagente reductor

1. Toma el snapshot `antes_reduccion` (SKILL.md §2.3).
2. **REQUIRED**: exactamente **un subagente por fichero del conjunto**, todos en **una única respuesta** con N invocaciones a `Agent`.
   Los subagentes **MUST NOT** usar `AskUserQuestion`: la duda se resuelve como P.
3. Prompt: carga `k-skill` y los skills adicionales, la ruta de su fichero, la lista del conjunto (para no borrar lo que otro fichero referencia) y el §1 de este fichero literal.
4. Responde exactamente `SIN-CAMBIOS <fichero>`, o:

   ```text
   REDUCIDO <fichero> — <palabras antes> → <palabras después>
   CORTE: <ubicación> — <qué se quitó o condensó>
   ```

   con una línea `CORTE:` por fragmento tocado.

---

## 3. Subagente verificador de la reducción

1. Toma el snapshot `despues_reduccion`.
2. **REQUIRED**: exactamente **un subagente por fichero con `REDUCIDO`**, en una única respuesta; sin `AskUserQuestion`.
3. Prompt: la ruta del fichero, los dos snapshots, sus líneas `CORTE:` y el §1 literal.
4. Sobre `diff antes_reduccion/<fichero> <fichero>`, comprueba por cada corte que:
   - (a) lo quitado era G, o repetición literal de algo P;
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
