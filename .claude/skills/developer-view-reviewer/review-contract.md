# review-contract — developer-view-reviewer

Contrato que consume el motor `/skill-orquestador-reviewer`: declara **qué** se revisa; el **cómo** lo pone el motor.

## Alcance

Entran: las vistas Axelor bajo `**/views/*.xml` y los `menus.xml`.

**MUST NOT** entrar ni corregirse:

- Código Java/Kotlin → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-code-reviewer`.
- Modelos de dominio (`**/domains/*.xml`, `**/domains.xml`) → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-model-reviewer`.
- Los `.java` de test bajo `src/test/java/com/educaflow/views` (ver `CLAUDE.md` §«Tests de convenciones») → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-create-view-tests`.
- Ficheros cuya raíz es `<domain-models>` aunque la carpeta se llame `views-models/` o `view_models/`: **no son vistas**, son modelos → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-model-reviewer`. **MUST** mirar el elemento raíz, no el nombre de la carpeta.
- Otros ficheros con raíz `<object-views>` que **no** están en una carpeta `views/`: los `views.xml` de los tipos de expediente, `shared/common-template-views.xml` y los `actions-*.xml` de controladores. Quedan fuera **a propósito**: el alcance normativo de `agent_docs/view-rules.md` y de sus tests es `**/views/*.xml` + `menus.xml`, y ampliarlo aquí desalinearía revisor y tests → `ERROR: <sin revisor para este fichero>`, sin remitir a ningún skill.
- Cualquier otro artefacto (properties, `data-init`, recursos): no hay revisor para ese tipo de fichero → `ERROR: <sin revisor para este fichero>`, sin remitir a ningún skill.

## Skills obligatorios

1. **MUST** `k-vistas` — conocimiento normativo de las vistas y criterio de revisión y corrección.
2. **MUST** `k-secure-coding` si alguna vista revisada es un `<form>` que escribe en BD o expone acciones que llegan al servidor.
3. Los adicionales que indique el usuario.

## Ejes de revisión

**CRITICAL — antes de nada, mira si la vista está en un paquete exento.**

1. `agent_docs/view-rules.md` deja **fuera del sujeto de todas sus reglas** unos paquetes exentos.
2. **MUST** leer la lista en tiempo real de `PAQUETES_EXENTOS` en `src/test/java/com/educaflow/views/support/ViewFiles.java` (o de «Paquetes exentos» en `view-rules.md`), no de memoria.
3. Eso parte la revisión en dos:
   - Vista **no exenta** → las reglas del catálogo le aplican:
     - **MUST** comprobar qué sub-paquetes existen.
     - **MUST NOT** re-verificar a mano una categoría que tenga sub-paquete de test en `src/test/java/com/educaflow/views/`.
     - Sí quedan para ti las que `view-rules.md` marca como catalogadas **pero no testeadas**: ahí no hay red.
   - Vista **exenta** → **MUST NOT** reportar incumplimientos del catálogo: serían falsos positivos, y el corrector los "arreglaría" rompiendo el framework sin ningún test que lo detecte. Su revisión son **solo** los ejes de abajo.

En ambos casos, el núcleo de tu trabajo es lo que XPath no puede ver:

1. **Maquetación** — la auditoría ASCII Layout de cada `<form>` (ver `## Pasos obligatorios del revisor`). Un form con `colSpan`/`colOffset` disparatados es válido para el XSD y para los tests, y aun así se ve mal.
2. **Coherencia con los requisitos de la invocación** — solo si quien invoca aportó descripción/requisitos: que la vista muestre lo que piden, con los campos, filtros y acciones correctos. Si no los aportó, este eje **no aplica**: **MUST NOT** buscar una especificación en el proyecto ni inventarse la intención de la vista.
3. **Sensatez de acciones y condiciones** — `showIf`/`hideIf`/`requiredIf`/`readonlyIf`, `onNew`/`onLoad`/`onSave`, action-groups: que hagan lo que dicen y que no dejen estados imposibles.
4. **Frontera de confianza** — **CRITICAL**:
   - `readonly`/`showIf`/`hidden` en el XML **NO son defensa**; solo ocultan: el endpoint REST que Axelor expone por entidad no pasa por la vista ni por el controlador, así que un `curl` ignora esos atributos.
   - Todo campo o acción que el cliente no debe poder dictar **MUST** estar defendido en el servidor.
   - Una vista que dé por segura una restricción puramente visual es un hallazgo (`k-secure-coding`) si el servidor no lo defiende (ver `## Pasos obligatorios del revisor` y `## Clasificación específica`).

## Pasos obligatorios del revisor

1. **MUST** aplicar a cada `<form>` `k-vistas/auditoria-ascii-layout.md` completo.
2. Ante un posible hallazgo de frontera de confianza, **MUST** leer antes el `<Entidad>ServiceImpl.insert/update` y sus `validate*` (solo lectura).
   - El campo ya está defendido → no se reporta.
   - No lo está o no se puede determinar → `UNCLEAR` (ver `## Clasificación específica`).

## Pasos obligatorios del corrector

1. Si la corrección toca los `colSpan`/`colOffset` de un `<form>`, **MUST** volver a dibujar el ASCII Layout resultante y pasarle el «Checklist de maquetación» de `k-vistas/forms.md` **antes** de dar la corrección por buena. **MUST NOT** reajustar anchuras "a ojo": produce un layout nuevo igual de incumplidor que solo se detecta en la iteración siguiente.
2. **MUST** comprobar por **regresión** contra el XSD cada XML que toques: que tu corrección **no introduce errores nuevos**, no que el fichero valide del todo.
   1. Desde la raíz del proyecto (`secretaria-virtual`; la ruta del esquema es relativa a ella), ejecuta este comando **antes** y **después** de tu cambio:

      ```bash
      xmllint --noout --schema ../axelor-open-platform/axelor-core/src/main/resources/object-views.xsd <fichero.xml>
      ```

   2. Compara los errores de ambas ejecuciones:
      - Errores **nuevos** respecto al estado previo → los ha introducido tu corrección y son **BLOCKING**: **MUST NOT** dejarlos. Corrige hasta volver al conjunto de errores previo, o revierte y repórtalo como `PUSHBACK`.
      - Errores **preexistentes** → **MUST NOT** tocarlos ni reportarlos: el XSD de `axelor-open-platform` es más estricto que el runtime real, así que hay ficheros del proyecto que lo incumplen y funcionan.
      - Si el comando falla porque **no encuentra el esquema**, es un problema de directorio de trabajo, **no** un XML inválido: corrige el directorio y repite. **MUST NOT** emitir `PUSHBACK` por ese caso.

## Puertas

Comando (puerta de entrada y cada puerta de salida):

```bash
./gradlew test --tests 'com.educaflow.views.*'
```

Los fallos se leen en `build/test-results/test/*.xml`. Clasifica cada fallo aplicando estas reglas **en este orden**; la primera que case gana:

1. El test es correcto pero **la regla de `agent_docs/view-rules.md` es discutible**, no la vista → `BLOCKED: <regla discutible>` y pregunta al usuario (cómo se cambia una regla y sus tests: `CLAUDE.md` §«Tests de convenciones»). **MUST NOT** gastar reentradas intentando "corregir" una vista que está bien. Esta regla se evalúa **primero**, también cuando el fichero es de la ubicación revisada.
   - ✅ CORRECTO: `BLOCKED: VAR-6.6 prohíbe SwitchSelect también en un booleano de solo lectura`
   - ❌ INCORRECTO: `BLOCKED: el test falla` (no nombra la regla ni por qué es discutible)
2. Afecta a un fichero **de la ubicación revisada** → problema `BLOCKING`, con el nombre del test y el mensaje de fallo.
3. Afecta a otra vista → **informativo**; anótalo para el informe y **MUST NOT** corregirlo (está fuera del encargo).

## Clasificación específica

**Hallazgos de frontera de confianza (`k-secure-coding`)**: **MUST** emitirse como `UNCLEAR`, nunca con severidad, aunque la vista se renderice bien.

- Motivo: la defensa real vive en `*ServiceImpl.insert/update` y en `validate*`, **fuera del `## Alcance`**; con severidad irían al corrector, que no puede tocar Java y devolvería un `PUSHBACK` (un ciclo perdido).
- El texto del bloque **MUST** nombrar el elemento de servidor a verificar y el siguiente paso concreto, no quedarse en el diagnóstico.
  - ✅ CORRECTO: «`readonly` en `estado` no es defensa y `<Entidad>ServiceImpl.update` no sobrescribe ese campo incondicionalmente. Ejecuta `/developer-code-reviewer <ruta del servicio> k-secure-coding`.»
  - ❌ INCORRECTO: «El campo `estado` es inseguro.» (sin elemento de servidor ni siguiente paso)
- Si además la vista tiene un defecto propio y corregible en el XML (p. ej. expone un campo que no pinta nada en ese formulario), eso **sí** va aparte con su severidad normal: son dos hallazgos distintos.

## Lentes

NINGUNA.

## Informe

NADA
