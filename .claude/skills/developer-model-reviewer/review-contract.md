# review-contract — developer-model-reviewer

Contrato que consume `/skill-orquestador-reviewer`: declara **qué** se revisa; el **cómo** lo pone el motor.

## Alcance

Entran: **todo** XML bajo `src/main/java/com/educaflow/**` cuyo elemento raíz sea `<domain-models>` (la fuente de la que Axelor genera las entidades JPA), localizados en tiempo real.
Incluye los de fuera de `domains/` (p.ej. `views-models/`): pese al nombre **no son vistas**.

**MUST NOT** restringir el alcance por ruta ni por nombre de carpeta: el criterio es el elemento raíz, y cualquier paquete puede declarar dominios.

**MUST NOT** entrar ni corregirse:

- Las clases generadas (`build/src-gen/**`): se regeneran a partir del dominio → `ERROR: <ubicación fuera del alcance>` y remite a revisar con `/developer-model-reviewer` el XML `<domain-models>` del que se generan.
- Código Java/Kotlin escrito a mano → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-code-reviewer`.
- Vistas (`**/views/*.xml`, `menus.xml`) → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-view-reviewer`.
- Cualquier otro artefacto (properties, `data-init`, recursos) → `ERROR: <sin revisor para este fichero>`, sin remitir a ningún skill.

## Skills obligatorios

1. **MUST** `k-sistemas` — su `modelos.md` es el conocimiento normativo de los dominios.
2. **MUST** `k-validaciones` — qué restricciones (`RES-`) viven en el modelo XML y cuáles en el servicio o la vista.
3. **MUST** `k-secure-coding` — el modelo decide qué campos existen y cuáles son del servidor.

## Ejes de revisión

1. **Campos del sistema** — un campo que rellena el servidor **MUST NOT** llevar `required="true"` (`k-sistemas/modelos.md` §«CRITICAL — Campos rellenados por el sistema sin `required="true"`»); sigue el patrón estándar de campos del sistema y el checklist de campo nuevo.
2. **Tipo y atributos de cada campo** — tipo acorde al dato, sin `<string>` como sumidero (cantidades, importes, fechas, booleanos, listas cerradas y referencias tienen su tipo), y `large="true"` solo para texto realmente largo.
   Tabla de tipos y excepciones (DNI, teléfono, código postal): `k-sistemas/modelos.md`.
3. **`<module>`** — su `name` **MUST** coincidir con el final del paquete que contiene el dominio (`k-sistemas/modelos.md` §«CRITICAL — `name` del `<module>` debe coincidir con el final del paquete»).
4. **Ubicación de las restricciones** — cada `RES-` expresable en el modelo (`required`, `unique`, `<unique-constraint>`, `min`/`max` —valor o longitud—, `precision`/`scale`) está en el modelo y no duplicada en el servicio, y lo no expresable **no** se fuerza en el XML (`k-validaciones`).
5. **Frontera de confianza** — todo campo que el cliente **MUST NOT** poder dictar está identificado como campo servidor, y las entidades multicentro tienen su relación con el centro (`k-secure-coding`).
6. **Relaciones e integridad** — cardinalidades, `mappedBy`, `orphanRemoval`, borrados en cascada y `nameColumn` expresan el requisito y no dejan huérfanos.
7. **Repositorios y extra code** — si el dominio los declara, siguen los patrones de `k-sistemas/modelos.md`.

## Pasos obligatorios del revisor

NINGUNO más allá de recorrer los ejes de revisión.

**MUST NOT** validar los dominios contra `domain-models.xsd` en la revisión: el XSD de `axelor-open-platform` es **más estricto que el generador real**, y varios dominios del proyecto lo incumplen mientras generan entidad y compilan sin problema (`primary-key`, `sequence`, `description` en `<item>`, nombres con tilde).
Reportarlos llenaría cada revisión de `BLOCKING` falsos, y corregirlos exigiría renombrar campos de entidades existentes, que es un cambio destructivo de esquema.
El XSD se usa solo como chequeo de **regresión** del corrector.

## Pasos obligatorios del corrector

**MUST** comprobar por **regresión** contra el XSD cada XML que toques: que tu corrección **no introduce errores nuevos**, no que el fichero valide del todo.

1. Ejecuta, **desde la raíz del proyecto** (la ruta del esquema es relativa a ella), **antes y después** de tu cambio, y compara los errores:

   ```bash
   xmllint --noout --schema ../axelor-open-platform/axelor-core/src/main/resources/domain-models.xsd <fichero.xml>
   ```

2. Errores **nuevos** respecto al estado previo → **MUST NOT** dejarlos: corrige hasta volver al conjunto previo, o revierte y repórtalo como `PUSHBACK`.
3. Errores **preexistentes** → **MUST NOT** tocarlos ni reportarlos: el XSD es más estricto que el generador real y varios dominios del proyecto los tienen mientras compilan; arreglarlos exigiría renombrar campos de entidades existentes, un cambio destructivo de esquema (ver `## Clasificación específica`).
4. Si el comando no encuentra el esquema, es un problema de directorio de trabajo, **no** un XML inválido: corrige el directorio y repite.
   **MUST NOT** emitir `PUSHBACK` por ese caso.

## Puertas

NINGUNA.
La regeneración de entidades y la compilación las lanza quien invoca este skill, con `just build` (ver `agent_docs/deploy.md`).

## Clasificación específica

**CRITICAL — cambios destructivos de esquema.**
Un dominio XML genera el esquema de BD: un cambio destructivo sobre una entidad ya existente —renombrar o borrar un campo o entidad, cambiar su tipo, reducir el tamaño de la columna (quitar `large`, bajar `max`/`precision`/`scale`), o endurecer `required`/`unique` sobre datos ya cargados— puede perder datos o impedir el arranque.

- El revisor **MUST** emitirlo como `UNCLEAR`, nunca con severidad, y la **primera línea del cuerpo**, justo después de `FICHERO:`, **MUST** ser exactamente `CAMBIO DE ESQUEMA: SI`; en los demás `UNCLEAR`, exactamente `CAMBIO DE ESQUEMA: NO`.
  Se compara carácter a carácter:
  - ✅ CORRECTO: `CAMBIO DE ESQUEMA: SI`
  - ✅ CORRECTO: `CAMBIO DE ESQUEMA: NO`
  - ❌ INCORRECTO: `CAMBIO DE ESQUEMA: SÍ` (con tilde no casa, y el aviso de pérdida de datos no llega al informe)
  - ❌ INCORRECTO: omitir la línea en un `UNCLEAR` que no es de esquema (el informe no puede distinguirlos)
- El revisor **MUST NOT** pasárselo al corrector.
- Si aun así le llega uno, el corrector **MUST NOT** aplicarlo → `PUSHBACK` indicando que es un fallo de clasificación del revisor.
- Añadir un campo nuevo **opcional** no es destructivo: se corrige con normalidad.

Además:

- Toda violación de `k-secure-coding` es **BLOCKING**.
- Un incumplimiento de los ejes 4 o 5 que solo se corrige fuera del XML (restricción duplicada en el servicio, campo servidor en `AllowProperties`) el revisor **MUST** emitirlo como `UNCLEAR` con `CAMBIO DE ESQUEMA: NO`, indicando el fichero y que se corrige con `/developer-code-reviewer`, y **MUST NOT** pasárselo al corrector.

## Lentes

NINGUNA.

## Informe

Destaca aparte los bloques `UNCLEAR` con `CAMBIO DE ESQUEMA: SI` y su impacto en los datos existentes.
Recuerda que los dominios modificados requieren regenerar las entidades al compilar (ver `agent_docs/deploy.md`).
