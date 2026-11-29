# 3.3 Lo que hace fallar los tests (`./gradlew test`, y por tanto `./run.sh`)

Los tests de `src/test/java/com/educaflow/tiposexpedientes` (fuente de verdad: esos tests, léelos en tiempo real) comprueban, **fase a fase**, que lo escrito a mano concuerda con el `TipoExpedienteInstance.xml` y el `domains.xml`.
- El mensaje de fallo dice qué tipo, fase, estado o evento falla y trae el código del método o del form que falta, listo para pegar.
- Cómo se mantienen estos tests → `CLAUDE.md` §«Tests de convenciones»; este fichero **MUST** seguir coherente con ellos.

| Regla | Qué exige |
|---|---|
| E0 | Por fase: existe `<paquete de la fase>.PhaseEventManagerImpl` y extiende `PhaseEventManager` |
| E1 | `trigger<Evento>` (**LIMIT**: 1 por evento de la fase, de usuario o de sistema), con la firma de `phaseeventmanager.md` §2 |
| E3 | `onEnter<Estado>` (**LIMIT**: 1 por estado de la fase), con la firma de `phaseeventmanager.md` §2 |
| E2/E4 | Ningún `@WhenEvent`/`@OnEnterState` de más |
| E5 | Ningún `triggerInitialEvent` |
| E6 | Única puerta: el `InitialEventManagerImpl`, los `PhaseEventManagerImpl` y la `<Code>Util` solo importan lo permitido; si falta algo, falta un acto. Lista blanca de imports → `actos.md` §4 (prohibidos completos: `tramites/actos/CLAUDE.md` §«Lista blanca de imports de un tipo»). Además fija la dirección `tipo → actos → operaciones`, y `shared` no depende de `actos` ni de `operaciones` |
| I1–I2 | Por tipo: existe `InitialEventManagerImpl` en la raíz con su `triggerInitialEvent` |
| T1 | El `<defaultTipoExpediente>` de cada `TramiteInstance.xml` nombra una carpeta de versión suya (**LIMIT**: 1; por su nombre, no por el `code`) con un `TipoExpedienteInstance.xml` |
| V0 | Por fase: existe `<paquete de la fase>.StateEventValidatorImpl` e implementa `StateEventValidator` |
| V1 | `@BeanValidationRulesForStateAndEvent getForState<Estado>InEvent<Evento>(): BeanValidationRules` sin parámetros (**LIMIT**: 1 por cada pareja (estado, evento) de la fase, eventos de sistema incluidos, salvo las de `DELETE`) |
| V2 | Ninguno cuya pareja no sea de la fase |
| M1 | El `InitialEventManagerImpl` y todos los `PhaseEventManagerImpl` usan como entidad la **primera** `<entity>` del `domains.xml` |
| M2 | La entidad no declara campos que se llamen como los de `Persona` (`modelo.md` §2.1) |
| S1–S4 | La clase `States` concuerda con el XML |
| A1 | Ningún nombre de estado o evento genera un método que pise uno de la clase base |
| R1 | Ninguna clase usa el `States` de **otro** tipo (típico al duplicar una versión: compila, pero falla en runtime) |
| H1 | No queda un `PhaseEventManagerImpl`/`StateEventValidatorImpl` en una carpeta que ya no es de ninguna fase |
| X1–X3 | Forms de cada estado: el genérico (X1), el del perfil (X2), sin `(state, profile)` repetidos (X3) → `vistas.md` §2 |
| Y1–Y4 | Botones del footer: solo eventos de usuario o comunes (Y1), cada evento de usuario con botón (Y2), `subsysTramitador-event-action` (Y3), `colSpan` según el `title` (Y4) → `vistas.md` §4 |
| W1–W3 | Los widgets de los enumerados de los forms: `SwitchSelect` prohibido (W1), `RadioSelect` en los editables (W2) y su `x-direction` (W3) → `vistas.md` §6.3 |
| D1–D3 | Existe `estados.puml` y dibuja exactamente los estados del XML (`estados-puml.md`) |
| P1 | Toda expresión Groovy de `documentospdf/` compila contra la entidad (`documentos.md` §2.8) |

- Solo cuentan los métodos **declarados en la propia clase** de la fase: **MUST NOT** heredarlos de una superclase común.
- Si quitas un evento del XML, quita su método del `PhaseEventManagerImpl` y los del validador.
- Si **mueves un estado de fase**, sus `trigger*`/`onEnter*`/`getForState…` se mudan con el mismo nombre a las clases de la nueva fase.
