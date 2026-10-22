# 3.3 Lo que hace fallar los tests (`./gradlew test`, y por tanto `./run.sh`)

Los tests de `src/test/java/com/educaflow/tiposexpedientes` comprueban, **fase a fase**, que lo escrito a mano concuerda con el `TipoExpedienteInstance.xml` y el `domains.xml`.
El mensaje de fallo dice qué tipo, fase, estado o evento falla y trae el código del método o del form que falta, listo para pegar.
Estos tests se escriben **a mano**: los `.java` son la fuente de verdad y se editan directamente; **MUST NOT** crearse un `agent_docs/*-rules.md` ni un skill generador para ellos, y este fichero **MUST** mantenerse coherente con ellos.

| Regla | Qué exige |
|---|---|
| E0–E5 | Por fase: existe `<paquete de la fase>.PhaseEventManagerImpl` y extiende `PhaseEventManager` (E0), con **exactamente un** `trigger<Evento>` por evento de la fase (de usuario o de sistema, E1) y **un** `onEnter<Estado>` por estado de la fase (E3), con la firma de `phaseeventmanager.md` §2; ningún `@WhenEvent`/`@OnEnterState` de más (E2/E4); ningún `triggerInitialEvent` (E5) |
| I1–I2 | Por tipo: existe `InitialEventManagerImpl` en la raíz con su `triggerInitialEvent` |
| T1 | El `<defaultTipoExpediente>` de cada `TramiteInstance.xml` nombra exactamente una carpeta de versión suya (por su nombre, no por el `code`) con un `TipoExpedienteInstance.xml` |
| V0–V2 | Por fase: existe `<paquete de la fase>.StateEventValidatorImpl` e implementa `StateEventValidator` (V0), con **exactamente un** `@BeanValidationRulesForStateAndEvent getForState<Estado>InEvent<Evento>(): BeanValidationRules` sin parámetros por cada pareja (estado, evento) de la fase (eventos de sistema incluidos) salvo las de `DELETE` (V1); ninguno cuya pareja no sea de la fase (V2) |
| M1 | El `InitialEventManagerImpl` y todos los `PhaseEventManagerImpl` usan como entidad la **primera** `<entity>` del `domains.xml` |
| M2 | La entidad no declara campos que se llamen como los de `Persona` (`modelo.md` §2.1) |
| S1–S4 | La clase `States` concuerda con el XML |
| A1 | Ningún nombre de estado o evento genera un método que pise uno de la clase base |
| R1 | Ninguna clase usa el `States` de **otro** tipo (típico al duplicar una versión: compila, pero falla en runtime) |
| H1 | No queda un `PhaseEventManagerImpl`/`StateEventValidatorImpl` en una carpeta que ya no es de ninguna fase |
| X1–X3 | Cada estado tiene su form genérico (X1) y, si tiene `profile` y **eventos de usuario**, el de su perfil (X2: los de `systemEvents` no cuentan); no hay dos forms con el mismo `(state, profile)` (X3) (`vistas.md` §2) |
| Y1–Y4 | Cada botón del footer es un evento **de usuario** del estado (`events`) o uno común: un evento de `systemEvents` **MUST NOT** tener botón (Y1); cada evento de `events` tiene botón, y a los de `systemEvents` no se les exige (Y2); todos usan `subsysTramitador-event-action` (Y3); todos llevan `colSpan="3"` (Y4, `vistas.md` §4) |
| W1–W3 | Ningún `<field>` de un `<form>` usa `widget="SwitchSelect"` (W1); los `<field>` de tipo enumerado editables de los forms llevan `widget="RadioSelect"` (W2) y todo `RadioSelect` de un enumerado va con `x-direction` `horizontal` hasta 4 valores y `vertical` con 5 o más (W3); qué cuenta como editable → `vistas.md` §6.3 |
| D1–D3 | Existe `estados.puml` y dibuja exactamente los estados del XML (`estados-puml.md`) |
| P1 | Toda expresión Groovy de `documentospdf/` compila contra la entidad (`documentos.md` §2.8) |

- Solo cuentan los métodos **declarados en la propia clase** de la fase: **MUST NOT** heredarlos de una superclase común.
- Al añadir, quitar o renombrar estados o eventos en el XML, ejecuta los tests y aplica lo que digan.
