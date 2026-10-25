# Familias de tests genéricos de `tiposexpedientes` (`tests-unitarios.md` §1.1)

`src/test/java/com/educaflow/tiposexpedientes/` contiene tests **genéricos** que recorren **todos** los tipos de expediente y comprueban que lo escrito a mano concuerda con `TipoExpedienteInstance.xml` y `domains.xml` (su redacción → `tests-unitarios.md` §3, motivo 1):

| Familia | Qué comprueba |
|---|---|
| **H1** | Que cada `PhaseEventManagerImpl` / `StateEventValidatorImpl` vive en la subcarpeta de una fase **declarada** |
| **D1–D3** | Que existe el `estados.puml`, que dibuja **todos** los estados con alias `<FASE>_<ESTADO>` y que no hay alias fantasma |
| **I1–I2** | Que hay **exactamente un** `InitialEventManagerImpl` por tipo, en la raíz de la versión, con **exactamente un** `triggerInitialEvent` |
| **M1** | Que la entidad es la **primera** `<entity>` del `domains.xml` y que con ella se parametrizan los managers |
| **E0–E5** | Que cada fase tiene su manager, con un `@WhenEvent trigger<Evento>` por evento y un `@OnEnterState onEnter<Estado>` por estado, ninguno de más, y sin `triggerInitialEvent` |
| **A1** | Que ningún nombre de estado ni de evento produce un método que pise la API base |
| **V0–V2** | Que cada fase tiene su validador, con un `@BeanValidationRulesForStateAndEvent getForState<Estado>InEvent<Evento>` por pareja (estado, evento) salvo `DELETE`, y ninguno de más |
| **S1–S4** | Que el XML maestro está bien formado semánticamente: fases y estados en orden, `events` siempre escrito, `profile` del enum `Profile` |
| **R1** | Que no se referencia la clase `States` de otro tipo o de otra versión |
| **T1** | Que el `<defaultTipoExpediente>` apunta al **nombre de una carpeta** de versión que existe |
| **X1–X3** | Que hay un `<form state>` genérico por estado, un `<form state profile>` en cada estado con perfil y eventos, y ningún `(state, profile)` duplicado |
| **Y1–Y4** | Que todo botón del footer es un evento de su estado o uno común, que todo evento tiene botón, que todo `onClick` incluye `subsysTramitador-event-action` y que todo botón lleva `colSpan="2"` si su título (sin `__!!`) tiene ≤ 15 caracteres y `colSpan="3"` si tiene más |
| **P1** | Que toda expresión Groovy de los `documentospdf/` (cada `nombreCampo`, cada `${expresion}` inline y cada `visible`, leídas del XML resuelto que deja el build) **compila** con `@TypeChecked` contra la entidad del tipo (`self`) y `now: LocalDateTime`: propiedades existentes, FQCN que resuelven, sintaxis válida. No ve lo que depende de los datos (relación a `null` en la cadena, patrón de fecha) |
