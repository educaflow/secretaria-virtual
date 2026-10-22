## 2. Qué exigen los tests ya existentes

Criterio de «bien hecho» del implementador y clave de lectura de un fallo del corrector-build (`catalogo-errores.md`).
Los IDs son los del mensaje de error de cada test.

### 2.1 Estructura y ubicación

| ID | Qué exige |
|---|---|
| **H1** | Toda clase de fase (`PhaseEventManagerImpl`, `StateEventValidatorImpl`) **MUST** vivir en la subcarpeta de una fase **declarada**, con el nombre de la fase **en minúsculas**. Fuera de ella es código muerto |
| **T1** | El `<defaultTipoExpediente>` del `TramiteInstance.xml` **MUST** ser el **nombre de una carpeta de versión** que exista bajo el trámite (a cualquier profundidad) y contenga un `TipoExpedienteInstance.xml`, y **MUST** ser único. Omitirlo es la forma declarada de decir «aún no hay versión vigente» y **no** incumple nada |

### 2.2 Máquina de estados generada (`States`)

| ID | Qué exige |
|---|---|
| **S1** | `States` tiene **las fases del XML**, con su código y su nombre, **en orden de declaración** |
| **S2** | Cada fase de `States` tiene **los estados de esa fase** en el XML, **en orden de declaración** |
| **S3** | Cada estado lleva el `name`, el `profile`, los `events` (en su orden literal) y el `closed` del XML. Un `state/@profile` **MUST** ser un valor del enum `Profile` |
| **S4** | Las constantes `CODE` y `NAME` de `States` son el `code` y el `name` del tipo de expediente |
| **R1** | Ninguna clase del tipo **MUST** referenciar la clase `States` de **otro** tipo de expediente. Típico al duplicar una versión: **compila** y revienta en runtime |

### 2.3 Modelo

| ID | Qué exige |
|---|---|
| **M1** | **MUST** existir el `domains.xml`, y la entidad del tipo es **la primera `<entity>`** del fichero en orden de documento. Las clases del tipo (`InitialEventManagerImpl`, `PhaseEventManagerImpl`) **MUST** estar parametrizadas con **esa** entidad, nunca en crudo |

### 2.4 `InitialEventManagerImpl`

| ID | Qué exige |
|---|---|
| **I1** | **MUST** existir **exactamente uno por tipo**, con FQCN `<basePackageName>.InitialEventManagerImpl`, **en la raíz de la carpeta de versión, NO en una subcarpeta de fase**, implementando `InitialEventManager<<Entidad>>` |
| **I2** | **MUST** declarar **exactamente un** `triggerInitialEvent(<Entidad>, InitialEventContext): void`. **No** lleva anotación |

### 2.5 `PhaseEventManagerImpl`

| ID | Qué exige |
|---|---|
| **E0** | **MUST** existir la clase `<basePackageName>.<fase>.PhaseEventManagerImpl` **compilada**, extendiendo `PhaseEventManager`. Si falla: falta compilar o la carpeta no se llama como la fase en minúsculas |
| **E1** | Por cada evento de la fase (**la unión sin repetir de los `events` de todos sus estados**, incluido `DELETE` si está declarado) **MUST** haber **exactamente un** `trigger<Evento>`, anotado **`@WhenEvent`**, con firma `(<Entidad>, <Entidad>, EventContext): void` — **DOS** parámetros de entidad |
| **E2** | **MUST NOT** sobrar ningún `@WhenEvent` cuyo nombre no corresponda a un evento de **la propia fase** |
| **E3** | Por cada estado de la fase **MUST** haber **exactamente un** `onEnter<Estado>`, anotado **`@OnEnterState`**, con firma `(<Entidad>, EventContext): void` — **UN** parámetro de entidad. **Incluidos los estados sin eventos y los `closed`** |
| **E4** | **MUST NOT** sobrar ningún `@OnEnterState` que no corresponda a un estado de la propia fase |
| **E5** | **MUST NOT** declararse `triggerInitialEvent` (ninguna firma) en un `PhaseEventManagerImpl` |
| **A1** | **MUST NOT** nombrarse un estado o un evento de forma que el método derivado (`onEnter<Estado>`, `trigger<Evento>`, `getForState<Estado>InEvent<Evento>`) coincida con el nombre de un método público de `PhaseEventManager`, `StateEventValidator` o `InitialEventManager`. Se compara **solo el nombre, sin firmas** |

> **CRITICAL** — el nombre del estado en `onEnter<Estado>` y en `getForState<Estado>InEvent<Evento>` va **SIN la fase**: la clase ya vive en el paquete de su fase.

### 2.6 `StateEventValidatorImpl`

| ID | Qué exige |
|---|---|
| **V0** | **MUST** existir `<basePackageName>.<fase>.StateEventValidatorImpl` compilada e implementar `StateEventValidator` (interfaz **marcador**, sin métodos) |
| **V1** | Por cada **pareja (estado, evento)** declarada en la fase, **salvo las del evento `DELETE`**, **MUST** haber **exactamente un** `getForState<Estado>InEvent<Evento>`, anotado **`@BeanValidationRulesForStateAndEvent`**, con **cero parámetros**, devolviendo `BeanValidationRules`. Se recorre **estado a estado**: un mismo evento en tres estados son **tres** métodos (mientras que en el manager es **un solo** trigger) |
| **V2** | **MUST NOT** sobrar ningún método anotado cuya pareja no esté declarada en la propia fase. Asimetría deliberada: `getForState<Estado>InEventDelete` **no es obligatorio pero se tolera** si su pareja está en el XML |

### 2.7 Vistas del tipo

| ID | Qué exige |
|---|---|
| **X1** | **MUST** existir un `<form state="<ESTADO>">` **sin `profile`** por **cada** estado de la fase. Sin ella, navegar al estado lanza «No existe la vista en el expediente» |
| **X2** | **MUST** existir `<form state="<ESTADO>" profile="<PERFIL>">` en **todo estado que tenga `profile` y al menos un evento**. Sin ella **el expediente se queda atascado sin ningún error** |
| **X3** | **MUST NOT** haber dos forms de la misma fase con el mismo `(state, profile)`: **Axelor se queda con la última** |
| **Y1** | El `name` de **todo** `<button>` del `<footer>` **MUST** ser un evento declarado en **ese** estado, o uno de los comunes (`DELETE`, `EXIT`). Un `<button name="">` es **violación** |
| **Y2** | **Todo** evento declarado en un `<state>` **MUST** tener un botón que lo dispare en **alguno** de los forms de ese estado (se mira la **unión** genérico + perfil, no form a form) |
| **Y3** | El `onClick` de **todo** botón del footer **MUST** incluir `subsysTramitador-event-action` (una cadena `serial:` **MUST** terminar en ella) |

### 2.8 Diagrama de estados

| ID | Qué exige |
|---|---|
| **D1** | **MUST** existir un `estados.puml` en la raíz de la carpeta de versión, junto al `TipoExpedienteInstance.xml` |
| **D2** | **MUST NOT** usarse ningún alias que no sea un estado del XML: un alias sin declarar **crea un nodo nuevo en silencio** |
| **D3** | **MUST** aparecer **todo** estado del XML, con el alias `<FASE>_<ESTADO>` |

D1–D3 **no** comprueban las transiciones (su destino no está en el XML): mantenerlas fieles a la tabla de transiciones del diseño es responsabilidad del implementador.

### 2.9 Documentos PDF

| ID | Qué exige |
|---|---|
| **P1** | Toda expresión Groovy de los `documentospdf/` del tipo (cada `nombreCampo`, cada `${expresion}` inline y cada `visible`) **MUST** compilar con `@TypeChecked` contra la entidad del `domains.xml` como `self` y `java.time.LocalDateTime` como `now`: cada propiedad existe en la entidad o en la relación navegada, cada FQCN resuelve (el enum es el de **esta** versión) y la sintaxis es válida. Se leen del **XML resuelto que deja el build**, con los fragmentos `_*.xml` ya expandidos. El mensaje trae el tipo, el fichero, la expresión y el error de Groovy |
