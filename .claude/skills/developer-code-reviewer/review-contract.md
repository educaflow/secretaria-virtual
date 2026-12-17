# review-contract — developer-code-reviewer

Contrato de revisión que consume el motor `/skill-orquestador-reviewer`. Declara **qué** se revisa; el **cómo** (bucle, tokens, severidades, límites) lo pone el motor.

## Alcance

Entran: el código Java/Kotlin escrito a mano bajo `src/main/java/**` y `src/test/java/**` (entidades no generadas, servicios, controladores, repositorios, módulos Guice, utilidades, tests).

**MUST NOT** entrar ni corregirse:

- Vistas XML (`**/views/*.xml`, `menus.xml`) → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-view-reviewer`.
- Modelos de dominio: **todo** XML con raíz `<domain-models>`, se llame como se llame su carpeta (`**/domains/*.xml`, `**/domains.xml`, y también los modelos auxiliares tipo `views-models/`, `view_models/`) → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-model-reviewer`. **MUST** mirar el elemento raíz, no la ruta.
- Entidades generadas (`build/src-gen/**`): son un artefacto derivado; lo que hay que revisar es el modelo del que salen → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-model-reviewer`.
- `src/test/java/com/educaflow/views` → `ERROR: <ubicación fuera del alcance>` y remite a `/developer-create-view-tests`; `src/test/java/com/educaflow/architecture` → ídem a `/developer-create-arch-tests` (son proyecciones: ver `CLAUDE.md` §Tests de convenciones).
- Cualquier otro artefacto (properties, `data-init`, recursos) → `ERROR: <sin revisor para este fichero>`, sin remitir a ningún skill.

## Skills obligatorios

- Los que indique el usuario en la invocación: este contrato **no tiene lista fija de conocimiento** (si no aporta ninguno, para la STOP condition de `SKILL.md`).
- `k-code-quality` es el paraguas de los skills `k-code-quality-*`: sus reglas las aplican las lentes de `## Lentes`, no se cargan en el revisor general.
- **REQUIRED** `k-secure-coding`: si la revisión toca entidades, servicios, controladores o cualquier endpoint nuevo, **MUST** añadirlo aunque la invocación no lo liste. Solo se omite si la revisión es estrictamente sobre código sin frontera de confianza (p. ej. utilidad pura sin acceso a entidades).
- **REQUIRED** `k-validaciones`: si la revisión toca un `*ServiceImpl`, **MUST** añadirlo aunque la invocación no lo liste.

## Ejes de revisión

1. **Requisitos** — si la invocación trae descripción/requisitos, que el código haga lo que dicen; este eje va por delante de los demás.
2. **Cumplimiento del conocimiento cargado** — comparar el código con los skills que se han pasado (convenciones de estructura, nombres, patrones y arquitectura que declaren).
3. **Corrección funcional** — errores reales (nulos, transacciones, concurrencia, recursos, excepciones tragadas…).
4. **Frontera de confianza** — lo que exija `k-secure-coding` cuando aplique.
5. **Calidad técnica** — lo que exija el skill de calidad que se haya pasado (métodos, clases, idiomas modernos del stack); con `k-code-quality` lo revisan las lentes.
6. **ActionRules** — si se revisa un `*ServiceImpl`, todo `fireActionRule_` pasa las dos pruebas de `k-validaciones` `reglas-negocio.md` §1.0 (no es el cuerpo de la acción ni mecánica técnica).

## Pasos obligatorios del revisor

Antes de reportar un hallazgo que pida **cambiar la forma** del código sin cambiar lo que hace (extraer, envolver, mover, renombrar, reordenar):

1. Busca cómo resuelven lo mismo las clases hermanas (las del mismo tipo en otros sistemas/subsistemas: otros controladores, otros servicios…). **LIMIT**: al menos 3 clases hermanas, o todas si hay menos.
2. Si la forma actual es la que usan las clases hermanas → **MUST NOT** reportarlo: es una convención del proyecto, no un defecto.
3. Si la forma actual se aparta de las clases hermanas → repórtalo citando una de ellas como referencia (`ruta:línea`).
4. Escribe en la descripción del hallazgo qué coste tiene el código actual (qué se duplica, qué se rompe al cambiarlo, qué no se puede probar). Si no puedes escribirlo → **MUST NOT** reportarlo.

- ✅ CORRECTO: `IMPORTANT … obtiene el servicio con Beans.get(...); los demás controladores lo resuelven con modelServiceFactory (src/…/OtroController.java:25). Coste: oculta la dependencia y dificulta los tests. Incumple k-sistemas controladores.md «obtener servicios con Beans.get(...) cuando hay inyección».`
- ❌ INCORRECTO: `MINOR … extraer modelServiceFactory.resolve(...) a un método privado para mejorar la legibilidad` (no comprobó las clases hermanas: es el idioma que usan todas)

## Pasos obligatorios del corrector

NINGUNO.

## Puertas

NINGUNA. La compilación y los tests del proyecto no se ejecutan dentro de este skill: los lanza quien lo invoca, con `just build` (ver `agent_docs/deploy.md`).

## Clasificación específica

- Toda violación de `k-secure-coding` es **BLOCKING**, aunque el código funcione.
- Una corrección **MUST NOT** añadir un método, una clase o una indirección que las clases hermanas no tienen para resolver lo mismo.

## Lentes

Cada fila es una revisión especializada de solo lectura (rol en `.claude/skills/developer-code-reviewer/agents/<x>.md`). Condición común: `k-code-quality` está en la lista de skills de la invocación.

| Skill | Agente | Modelo | Réplicas | Se lanza cuando |
|---|---|---|---|---|
| `k-code-quality-estructura` | `agents/estructura.md` | principal | 3 | hay Java/Kotlin en la ubicación |
| `k-code-quality-estilo` | `agents/estilo.md` | `haiku` | 1 | hay Java/Kotlin en la ubicación |
| `k-code-quality-formato` | `agents/formato.md` | `haiku` | 1 | hay Java/Kotlin en la ubicación |
| `k-code-quality-proyecto` | `agents/proyecto.md` | principal | 3 | hay Java/Kotlin bajo `src/main/java/**` en la ubicación |
| `k-code-quality-tests` | `agents/tests.md` | principal | 3 | hay Java/Kotlin bajo `src/test/java/**` en la ubicación |
| `k-code-quality-disenyo` | `agents/disenyo.md` | principal | 3 | hay Java/Kotlin en la ubicación |
| `k-code-quality-refactor` | `agents/refactor.md` | principal | 3 | hay Java/Kotlin en la ubicación |

`Réplicas 3` son las lentes de juicio subjetivo (nombres, responsabilidades, olores, indirecciones): el motor las lanza tres veces y pasa sus hallazgos por su consenso con falsadores; cada hallazgo de estas lentes **MUST** llevar `ELEMENTO:` y una justificación verificable (`ruta:línea`, qué dice la regla, qué hace el código, coste). `estilo` y `formato` son mecánicas y van con 1 réplica.

## Informe

NADA que añadir al informe estándar del motor.
