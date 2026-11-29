# Contexto del proyecto a cargar (`README.md` §4)

Las §N citadas sin fichero son de `README.md`, salvo las de los apartados que este fichero contiene.

Lo carga el **diseñador** (§2.1) antes de generar; cada **crítico** solo lo que declare la fila de su lente (§2.9), y el **verificador** solo §4.3.

### 4.1 Skills técnicos

- **Siempre** `k-tipo-expediente` — el central: todo lo de la carpeta de versión (su `SKILL.md` indexa sus ficheros).
- **Siempre** `k-tramite` — `tramites/<tramite>/` y `TramiteInstance.xml`.
- **Siempre** `k-validaciones` — capa de cada `VAL-`, `RN-`, `RUI-`, `CC-` (reparto: `design-contract.md` §13).
  En un tipo de expediente no existe `RES-`: toda obligatoriedad llega como `VAL-` (cada dato se exige solo en su pareja estado/acción) y **MUST NOT** buscarse ni inventarse restricciones de entidad → `design-contract.md` §6.3.
- **Siempre** `k-secure-coding` — fija la columna «quién lo rellena» y qué campos pueden ir en un `field(...)` del validador → `design-contract.md` §6.1 y §12.3; incluye la advertencia del endpoint `POST /ws/rest/<FQN>`, que no pasa por el `Tramitador`.
- **Siempre** `k-datainit` — carga de los perfiles de security (`AceProfileGlobal.xml`, `AceProfileTipoUsuarioTramite.xml` y los que el build genera de los `<acl>`).
- **Siempre** `k-i18n` — `title`, `help`, `name`, `__!!`; **MUST NOT** escribirse ningún `i18n_*.csv` → `design-contract.md` §1.1.
- **Siempre** `k-code-quality` — calidad del Java/Kotlin especificado.
- **Condicional** `k-guice` — solo si el diseño cablea DI no trivial (config/runtime, `Provider`, binding explícito); inyectar `<Entidad>Repository` o `ModelServiceFactory` en un `PhaseEventManagerImpl` **NO** lo necesita.
- **CRITICAL — MUST NOT** cargar `k-seguridad` (OBSOLETO); roles y permisos: `src/main/java/com/educaflow/subsystem/security/` y `k-secure-coding`.

Los skills son fuente de verdad sobre qué piezas existen y cómo se llaman, no sobre el código exacto.

### 4.2 Código existente a explorar

- `CLAUDE.md` del proyecto — convenciones, tipos de usuario y cargos, multicentro.
- **CRITICAL — el código real de `src/main/java/com/educaflow/tramites/` SÍ es referencia legítima**: el diseñador **SHOULD** leer uno o varios trámites como referencia de forma (`TipoExpedienteInstance.xml`, reparto de `trigger*`, `views.xml` de fase, `documentospdf/<doc>.xml`).
  **MUST NOT** copiar sus nombres, estados, campos ni documentos: el diseño lo dicta la especificación.
- **CRITICAL — iniciativa de MODIFICACIÓN** (lo declara la línea «Versión» de la spec, que es un delta): la carpeta de versión es el as-is y **MUST** leerse entera; diseño = as-is + delta → `design-contract.md` §8.
- MODIFICACIÓN — la carpeta espejo `src/test/e2e/tramites/…/<vN>/` (E2E persistidos): **MUST** leerse, nunca escribirse → `tests-e2e.md` §2.1.
- `src/main/java/com/educaflow/subsystem/tramitador/` — `Tramitador`, `EventContext`, `ExpedienteLocator`, `TramitadorController`, `ExpedienteUtil`, las acciones globales de `controller/actions-tramitador.xml` y los paneles globales de `tramites/shared/` y los actos de `tramites/actos/`: donde se comprueba qué API existe realmente.
- `src/main/java/com/educaflow/subsystem/expedientes/` — el dominio del expediente (`domains/`, persistencia, datos iniciales); **MUST NOT** depender del tramitador (regla C25).
  **CRITICAL — para el diseño los dos son de SOLO LECTURA** (lo que se añade al motor lo heredan todos los tipos): **MUST NOT** proponerse crear ni modificar nada en ellos; lo del trámite va en su carpeta de versión, o, si lo comparten varios tipos, en un acto de `tramites/actos/` (lo que invocan los `trigger*`; su pegamento de bajo nivel, en `tramites/operaciones/`) o en `tramites/shared/<propósito>/` (modelo y paneles).
  **MUST** leerse `subsystem/tramitador/CLAUDE.md`, `subsystem/expedientes/CLAUDE.md`, `tramites/actos/CLAUDE.md` y `tramites/shared/CLAUDE.md` antes de decidir dónde vive cada pieza nueva.
  Si ampliar el motor parece inevitable, **MUST NOT** darse por hecho: se deja explícito en el `design.md` como decisión de arquitectura pendiente de aprobar.
- `src/main/java/com/educaflow/tramites/actos/` — el vocabulario cerrado de los `trigger*`: actos (`RegistroActos`, `FirmaActos`, `TareaFirmaActos`, `VerificacionActos`, `ControlAccesoActos`) y pasos del expediente (`DocumentosExpediente`), que el tipo encadena en el orden de su trámite; única puerta de un tipo a los subsistemas (E6); **MUST** leerse su `CLAUDE.md` para no reinventar un acto ni crear actos compuestos por anticipación.
- `src/main/java/com/educaflow/tramites/operaciones/` — el pegamento de bajo nivel que solo llaman los actos; un tipo no lo importa.
- `src/main/java/com/educaflow/tramites/shared/` — el modelo y los paneles comunes de los trámites y el Java/Kotlin de sus vistas y del DSL de validación (p. ej. `firma/`: `FirmaClienteController` y `FirmaServidorRules`).
- `src/main/java/com/educaflow/base/infrastructure/` — `DocumentoPdf`, `MetaFileHelper`, `CampoFirma` y las reglas del DSL de validación (`validation/rules/`).
- `src/main/java/com/educaflow/subsystem/security/CLAUDE.md` — **MUST** leerse: cálculo de perfiles desde `AceProfile*` (`design-contract.md` §14).
- `AceProfileGlobal.xml` y `AceProfileTipoUsuarioTramite.xml` de `subsystem/security/data-init/input/` — **MUST** leerse para no duplicar perfiles en los `<acl>`; **MUST NOT** modificarse → `design-contract.md` §14.2.
- `src/main/resources/data-demo/input/usuarios-demo.xml` y `centros-demo.xml` — **MUST** leerse para los actores de `test-e2e-desc.md` → `tests-e2e.md` §2.
- `tiposUsuario.xml` (`subsystem/common/data-init/input/`), `UnidadesTramitadoras.xml` (`subsystem/expedientes/data-init/input/`) y `cargos.xml` — **MUST** leerse para comprobar que `<tipoUsuario>`, `<unidadTramitadora>` y el `cargo` de los `<acl>` existen → `design-contract.md` §4.
- `src/test/java/com/educaflow/tiposexpedientes/` — **MUST** leerse para saber qué se exigirá; ni tocarlos ni ampliarlos → `tests-unitarios.md` §1.1.

### 4.3 Qué NO aplica a este artefacto

- **CRITICAL — `agent_docs/view-rules.md`, los tests de `com.educaflow.views` y `k-vistas` NO aplican a estas vistas** → `vistas.md` §1.
- **MUST NOT** proponerse un `agent_docs/*-rules.md` ni un skill generador para los tests de `tiposexpedientes` → `tests-unitarios.md` §1.1.
- **MUST NOT** usarse `agent_docs/architecture-rules.md` ni `/developer-create-arch-tests`.
- **MUST NOT** usarse ningún `design.md` ni XML de diseños previos de `.sdd/` como plantilla de estructura, salvo leer las iniciativas archivadas que cite `design-guidelines.md`, solo para respetar sus decisiones.

Ficheros reales que puede leer el **verificador** → `validacion.md` §2.
