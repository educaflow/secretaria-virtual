# Contexto del proyecto a cargar (`README.md` §4)

Las §N citadas sin fichero son de `README.md`, salvo las de los apartados que este fichero contiene.

Lo carga el **diseñador**; cada **crítico** solo lo que declare su fila (§2.9).

### 4.1 Skills técnicos

- **Siempre** `k-code-quality` (en `k-code-quality-tests`, tests sin copiar los valores del código) y `k-secure-coding`.
- **Según lo que la feature toque** («Contexto y alcance» de la spec, confirmado explorando §4.2): `k-sistemas` (servicios, controladores, modelos), `k-vistas` (vistas, menús, acciones), `k-validaciones` (reglas), `k-guice` (DI no trivial), `k-scheduler` (jobs), `k-datainit` (datos iniciales), `k-i18n` (textos), `k-tramite`/`k-tipo-expediente` (si roza un trámite, con la prohibición de §4.2 sobre el motor).
- **MUST NOT** cargar `k-seguridad` (OBSOLETO → `CLAUDE.md` del proyecto: roles/permisos en `src/main/java/com/educaflow/subsystem/security/`).
- **MUST NOT** cargar todos «por si acaso»: solo los necesarios, **anotando en `decisiones.md`** cuáles y por qué (el crítico `skills` lo contrasta).

### 4.2 Código existente a explorar

- `CLAUDE.md` del proyecto, `agent_docs/architecture.md` y `agent_docs/architecture-rules.md`.
- Si la feature roza los expedientes, los `CLAUDE.md` de `src/main/java/com/educaflow/subsystem/tramitador/`, `subsystem/expedientes/`, `tramites/actos/`, `tramites/operaciones/` y `tramites/shared/`.
- `src/main/java/com/educaflow/base/` entero: **MUST** conocer qué hay para no reinventarlo y para decidir si la feature va ahí.
- A fondo, las carpetas de **cada parte afectada** de «Contexto y alcance» de la spec: son la base de toda fila `Modificar`.
- `src/test/java/com/educaflow/`: estilo de los tests unitarios (JUnit 5 + Mockito, `JUnitHelper`, `mockStatic` de `SecurityUtil`) y los tests de arquitectura/vistas/orden de métodos que deben seguir pasando.
- `src/test/e2e/`: para elegir la carpeta destino (`design-contract.md` §2) y numerar los `T-NNN` desde el siguiente al mayor `NNN` de la carpeta destino (`tests-e2e.md` §1).
- **MUST NOT** proponer crear ni modificar nada en `subsystem/tramitador` salvo que la feature sea **del motor mismo** y lo justifique `decisiones.md`; lo de un expediente va a un acto de `tramites/actos/` (o a una operación de `tramites/operaciones/` si es pegamento de bajo nivel), a `tramites/shared/` si es modelo o panel, o a su carpeta de versión.
- **MUST NOT** usar `design.md` de otras iniciativas como plantilla, **salvo lectura** de las archivadas que cite `design-guidelines.md`.
