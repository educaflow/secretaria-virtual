# Parte del diseño — los tests unitarios

Contrato de **`design/test-unit-desc.md`**, que el motor genera **siempre** (fase fija con su propio bucle de coherencia).
Lo escribe **test-unitarios**, lo verifica **verificador-test-unitarios** (§4) y lo corrige **corrector-test-unitarios** (plantilla §3); quién no lo escribe → `README.md` §3.

Regla de generalidad (placeholders de `design-contract.md` §0.1, ejemplos en bloque) → `README.md` §0.

---

## 1. CRITICAL — en un tipo de expediente NO se describen tests unitarios de clases

Los dos motivos (§1.1, §1.2) **MUST** quedar escritos en el propio `test-unit-desc.md` (la plantilla §3 ya los redacta).
`test-unit-desc.md` es una declaración **explícita y breve** de que no procede, con su motivo y sus remisiones; **MUST NOT** ser una lista de tests inventados para rellenar.

### 1.1 La conformidad ya la dan tests existentes, escritos a mano

`src/test/java/com/educaflow/tiposexpedientes/` contiene tests genéricos escritos a mano que recorren todos los tipos → `tests-unitarios-familias.md` (cárgalo cuando necesites saber qué familia de tests cubre un invariante concreto): catálogo de familias H1…P1.

Esos tests **se escriben A MANO** y los `.java` son la **fuente de verdad**; por tanto **MUST NOT** proponerse:

- ningún test nuevo bajo `src/test/java/com/educaflow/tiposexpedientes/`;
- modificarlos, ampliarlos ni «adaptarlos» al trámite: son genéricos y ya lo cubren;
- un `agent_docs/*-rules.md` ni un skill generador para ellos, ni regenerarlos con `/developer-create-arch-tests` ni `/developer-create-view-tests`;
- tests de vistas bajo `com.educaflow.views`: las vistas de los tipos de expediente están **excluidas** de `agent_docs/view-rules.md`.

### 1.2 Las clases del tipo no son unitariamente testeables con sentido

`InitialEventManagerImpl`, `PhaseEventManagerImpl` y `StateEventValidatorImpl` no tienen lógica propia aislable; el comportamiento real se verifica E2E en `design/test-e2e-desc.md` (redacción → plantilla §3, motivo 2).

---

## 2. La excepción: una clase auxiliar propia con lógica de negocio aislable

Una clase propia del trámite **SÍ** se describe, con la profundidad habitual de un test unitario, **solo si cumple las cuatro condiciones**:

1. **El diseño la define**: está en la tabla «Ficheros a crear o modificar» del `design.md` con su propia especificación (**MUST NOT** describirse una clase que el diseño no declara).
2. **No es** `InitialEventManagerImpl`, `PhaseEventManagerImpl` ni `StateEventValidatorImpl` (ni subclase suya).
3. **Tiene lógica propia** (cálculo, transformación, decisión con ramas, formato) ejercible con entradas y salida.
4. **Es aislable**: sin `Tramitador`, `EventContext`, BD, generación de PDF ni `States`; sus colaboradores son mockeables sin que el test acabe verificando el mock.

Si alguna falla, **MUST NOT** describirse: va en el apartado de exclusiones con su motivo.

- ✅ CORRECTO (se describe): un helper propio del trámite que, dados unos valores de la entidad, **calcula** un dato derivado con reglas de negocio propias, sin tocar BD ni PDF.
- ❌ INCORRECTO (no se describe): un `PhaseEventManagerImpl`; un servicio que solo delega en un subsistema; una clase cuyo test exigiría mockear el `EventContext` o el `<Entidad>Repository` para que el aserto tenga sentido.

Cuando aplica, se sigue la estructura opcional de §3 («Clases auxiliares con lógica propia») con **solo descripción**: nombre del test, tipo, propósito, `Arrange` (entradas y qué devuelve cada mock), `Act` y `Assert` (retorno, o excepción con su mensaje exacto); sin código Java (§3, reglas de forma).

---

## 3. Plantilla literal de `design/test-unit-desc.md`

El rol **test-unitarios** escribe un fichero con **esta estructura exacta**, sustituyendo los `<…>` por los valores reales del diseño.

```markdown
# Tests unitarios — <nombre visible del trámite> (`<Entidad>`)

## No aplican tests unitarios de clases

Para este artefacto **no se describe ningún test unitario** de las clases del tipo de expediente, y <cláusula de tests nuevos: una de las dos literales de las «Reglas de forma»>. No es una omisión: es una decisión de contrato, por dos motivos.

**1. La conformidad ya la cubren tests existentes, escritos a mano.** Los tests genéricos de `src/test/java/com/educaflow/tiposexpedientes/` recorren automáticamente todos los tipos de expediente del árbol, así que cubren este tipo por construcción, sin tocar nada. Para este diseño comprueban:

- que cada fase declarada tiene su `PhaseEventManagerImpl` y su `StateEventValidatorImpl` en la carpeta de la fase en minúsculas;
- que hay exactamente un `InitialEventManagerImpl` en la raíz de la versión, con un único `triggerInitialEvent`, parametrizado con la entidad del `domains.xml`;
- que en cada fase hay un `trigger<Evento>` por cada evento de la fase y un `onEnter<Estado>` por cada estado, ninguno de más;
- que en cada fase hay un `getForState<Estado>InEvent<Evento>` por cada pareja (estado, evento) salvo las de `DELETE`, ninguno de más;
- que el `TipoExpedienteInstance.xml` tiene el `events` escrito en todos los estados y perfiles válidos;
- que el `estados.puml` dibuja todos los estados con el alias `<FASE>_<ESTADO>` y sin alias fantasma;
- que los `views.xml` de cada fase tienen el form genérico de cada estado, el form con perfil donde procede, sin duplicados, y que todo evento tiene su botón;
- que no se referencia la clase `States` de otro tipo ni de otra versión, y que el `<defaultTipoExpediente>` apunta a una carpeta de versión que existe;
- que toda expresión Groovy de los `documentospdf/` compila contra la entidad del tipo (propiedades existentes y FQCN que resuelven).

Esos tests **se escriben a mano** y los `.java` son su fuente de verdad: este diseño **no propone crearlos, modificarlos, ampliarlos ni regenerarlos**.

**2. Las clases del tipo no son unitariamente testeables con sentido.** `InitialEventManagerImpl`, `PhaseEventManagerImpl` y `StateEventValidatorImpl` no tienen lógica propia aislable: dependen del `Tramitador`, del `EventContext`, de la persistencia, de la generación y firma de PDF y de la clase `States` generada por el build. Un test unitario tendría que mockear todo eso y acabaría verificando el mock, no el trámite.

**Dónde se verifica el comportamiento real.** End-to-end, en `test-e2e-desc.md`: cada transición de la máquina de estados, cada perfil que la dispara, cada validación que debe impedir avanzar y cada estado de solo lectura. Y en el paso final del diseño, con `./run.sh` y el recorrido en runtime de todos los estados.

## Clases del tipo — excluidas y por qué

| Clase | Motivo de la exclusión |
|---|---|
| `<basePackageName>.InitialEventManagerImpl` | Sin lógica aislable: inicializa la entidad y su efecto lo ejerce el `Tramitador`. Cubierta por los tests existentes (forma) y por `test-e2e-desc.md` (comportamiento). |
| `<basePackageName>.<fase>.PhaseEventManagerImpl` | Sin lógica aislable: depende del `Tramitador`, del `EventContext`, de la persistencia y del PDF. (una fila por fase) |
| `<basePackageName>.<fase>.StateEventValidatorImpl` | Declarativa: no ejecuta nada; sus reglas las interpreta el `Tramitador`. (una fila por fase) |

## Tests nuevos a crear

**Ninguno.** Este diseño no añade ningún fichero bajo `src/test/`.
```

**Solo** cuando la excepción de §2 se cumple se añaden al final estos dos apartados opcionales:

```markdown
## Clases auxiliares con lógica propia

### Clase: `<FQN de la clase auxiliar>`

**Responsabilidad:** <qué hace, según el diseño>
**Por qué sí se testea:** <cumple las cuatro condiciones de §2: la define el diseño, no es uno de los tres managers, tiene lógica propia y es aislable>
**Colaboradores a mockear:** <lista, o «ninguno»>

#### Método: `<firma del método según el diseño>`

- **`<nombre_del_test>`** — Tipo: happy | error | borde.
  - **Arrange:** <entradas; mocks programados y qué devuelve cada uno>.
  - **Act:** <invocación>.
  - **Assert:** <retorno esperado, o excepción esperada con su mensaje exacto>.

## Cobertura

- Clases auxiliares descritas: <N>.
- Clases del tipo excluidas: <lista>.
- Tests nuevos a crear: <N ficheros bajo src/test/java/…>.
```

Reglas de forma:

- El fichero **MUST** empezar por el apartado `## No aplican tests unitarios de clases`: es lo primero que lee el verificador.
- El apartado `## Tests nuevos a crear` **MUST** existir siempre, y decir `**Ninguno.**` cuando la excepción de §2 no aplica.
- El marcador `<cláusula de tests nuevos: …>` del primer párrafo **MUST** sustituirse por **una** de estas dos frases, literal:
  - `**no se añade ningún test nuevo** al proyecto` — cuando la excepción de §2 **NO** aplica;
  - `los únicos tests nuevos son los de las clases auxiliares descritas en «Clases auxiliares con lógica propia»` — cuando **sí** aplica.
  **MUST NOT** quedarse la primera en un fichero que lleve «Clases auxiliares con lógica propia» o cuyo `## Tests nuevos a crear` no diga `**Ninguno.**`.
- La tabla de exclusiones **MUST** listar el `InitialEventManagerImpl` y, **por cada fase del diseño**, su `PhaseEventManagerImpl` y su `StateEventValidatorImpl`, con los nombres del `design.md`.
- **MUST NOT** contener el fichero ningún bloque de código Java: ni `@Test`, ni `import`, ni cuerpo de método, ni aserción en código.
- **MUST NOT** superar lo necesario: declaración **breve y explícita**.

---

## 4. Comprobaciones de coherencia (verificador-test-unitarios)

→ `tests-unitarios-verificacion.md` (cárgalo cuando actúes como verificador-test-unitarios o corrector-test-unitarios): comprobaciones U-01…U-13 y tarea del corrector.

---

## 5. Checklist del rol test-unitarios

Se aplica antes de responder `ESCRITO: test-unit-desc.md` (**LIMIT**: 3 pasadas de autocorrección).

- [ ] Reglas de forma de §3 (primer apartado con los **dos** motivos y su cláusula, tabla de exclusiones completa, `## Tests nuevos a crear`, sin código Java, breve).
- [ ] Remite a `src/test/java/com/educaflow/tiposexpedientes/` y a `design/test-e2e-desc.md`.
- [ ] Sin clases ni métodos que el `design.md` no defina, y sin proponer tocar los tests de §1.1.
- [ ] Si hay clase auxiliar: cumple **las cuatro** condiciones de §2 y cada test lleva `Arrange`, `Act` y `Assert` (mensaje exacto en los de error).
