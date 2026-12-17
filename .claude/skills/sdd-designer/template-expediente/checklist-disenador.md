# Checklist del diseñador (`design-contract.md` §17)

Las §N citadas sin fichero son de `design-contract.md`, salvo las de los apartados que este fichero contiene.

El diseñador la aplica y **corrige antes de terminar**: **MUST NOT** dar el diseño por terminado con algún punto sin cumplir.
**LIMIT**: 5 pasadas de autocorrección sobre este checklist (el diseño de un expediente es el más largo; sustituye al LIMIT común de 3).
Lo que siga sin cumplir tras la 5.ª se anota en «Notas y supuestos».

La sección `## 15. Checklist del diseñador` del `design.md` **MUST** reproducir esta lista con sus checkbox marcados.

**Estructura y materialización**

- [ ] ¿Existen todos los ficheros de §1 y **ninguno más**? ¿Ni un `.java`, ni un `.kt`, ni un `i18n_*.csv`, ni un `estados.png`, ni un `.pdf` dentro de `design/`?
- [ ] ¿Hay un `design/fases/<fase>/views.xml` por **cada** fase declarada, con la fase en minúsculas?
- [ ] ¿Hay un `design/documentospdf/<doc>.xml` por cada documento y un `_<fragmento>.xml` por cada fragmento, y ninguno de más?
- [ ] ¿Todos los XML materializados están **completos**, sin `TODO`, sin `...`, sin `<button name="">`?
- [ ] ¿El `design.md` tiene el frontmatter `type: design` con la clave `template:` copiada de la spec, y las 15 secciones de §2, con esos títulos y en ese orden?
- [ ] **Iniciativa de MODIFICACIÓN:** ¿«Identidad del trámite y del tipo», «Ficheros a crear o modificar» y «Pasos» van **completas**, sin `*(sin cambios)*` (§8)?
- [ ] ¿La fila `| Modificación de | … |` está **si y solo si** la línea **Versión** de la spec declara una modificación de una versión existente, y nombra una carpeta de versión que **existe** en el árbol (§4)? Es el interruptor del modo delta.

**Máquina de estados**

- [ ] ¿Ningún `<state>` lleva `initial`, y el `triggerInitialEvent` fija el estado inicial con `updateState` en todas sus ramas?
- [ ] ¿Todo `<state>` lleva escrito su `events`, aunque sea `events=""`?
- [ ] ¿`EXIT` **no** aparece en ningún `events`?
- [ ] ¿Todo `profile` de un estado es un valor del enum `Profile`?
- [ ] ¿Ningún nombre de estado ni de evento produce un método que pise la API base (`STATE`, `INITIAL_EVENT`…)?
- [ ] ¿La tabla de transiciones tiene una fila por cada pareja (estado, evento) declarada, más el arranque, más las de `DELETE` hacia `[*]`?
- [ ] ¿Todo evento ramificado declara sus guardas y su `default`?

**Diagrama**

- [ ] ¿El `estados.puml` dibuja **todos** los estados, cada uno con alias `<FASE>_<ESTADO>`, agrupados por fase como estado compuesto?
- [ ] ¿No hay ningún alias que no corresponda a un estado declarado?
- [ ] ¿Cada transición del `.puml` coincide con una fila de la tabla de transiciones, guarda incluida? ¿Y cada `closed` está anotado?

**Modelo**

- [ ] ¿La entidad es la **primera** `<entity>` del `domains.xml`, con `name="<Entidad>"` y `extends="Expediente"` **o** `extends="ExpedienteResoluble"` según el trámite (§6.3)?
- [ ] ¿El `<module>` es `expedientes` / `com.educaflow.subsystem.expedientes.db`?
- [ ] ¿Ningún campo heredado de `Expediente` —ni de `ExpedienteResoluble`, si extiende de ella (§6.3)— está redeclarado?
- [ ] ¿Todo enum propio lleva `<Entidad>` como sufijo?
- [ ] ¿Ningún campo lleva `required="true"`?
- [ ] ¿Todo campo de la tabla de §6.1 tiene su columna «quién lo rellena» resuelta a `usuario` o `servidor`?
- [ ] ¿Todo campo `servidor` está asignado por alguna acción de las secciones «Especificación del InitialEventManagerImpl» o «Especificación de los PhaseEventManagerImpl» del `design.md`?
- [ ] ¿El `<extra-code-model>` existe si y solo si hay documentos PDF, con una constante por documento y su ruta de recurso correcta?

**Clases**

- [ ] ¿El `InitialEventManagerImpl` está en la **raíz** de la versión, parametrizado con la entidad, con exactamente un `triggerInitialEvent`, y sin reasignar lo que ya rellena el `Tramitador`?
- [ ] Si hay `createRegistroEntrada`, ¿deja `personaSolicitante` y `personaInteresada` no nulos?
- [ ] Por cada fase: ¿un `trigger<Evento>` por cada evento de la **unión** de los `events` de sus estados, y ninguno de más?
- [ ] Por cada fase: ¿un `onEnter<Estado>` por **cada** estado, incluidos los sin eventos y los `closed`, y ninguno de más?
- [ ] ¿Ningún `PhaseEventManagerImpl` declara `triggerInitialEvent` ni `triggerExit`?
- [ ] ¿Cada `trigger*` tiene su lista **numerada** de acciones, y el `UPDATE_STATE` de cada una coincide con la tabla de transiciones?
- [ ] ¿`triggerDelete` (si existe) **no** llama a `UPDATE_STATE`?
- [ ] ¿Cada fase declara sus `@Inject`, sus constantes y el `import` de `States` de **su propia** versión?
- [ ] ¿Ningún `trigger*`/`onEnter*` se factoriza en una superclase compartida?

**Validador**

- [ ] Por cada fase: ¿un `getForState<Estado>InEvent<Evento>` por **cada pareja** (estado, evento) **salvo `DELETE`**, y ninguno de más?
- [ ] ¿Cada método tiene sus `field(...)` con las reglas y **argumentos literales**, o un `rules { }` vacío declarado explícitamente?
- [ ] ¿Ningún `field(...)` menciona un campo `servidor`, salvo el campo destino de una firma en cliente (`design-contract.md` §12.4)?
- [ ] ¿Todo campo editable en la vista de un estado aparece en el `field(...)` del evento que se dispara desde esa vista?
- [ ] ¿Los enums usados en `ifValueIn` tienen su `import` declarado?

**Vistas**

- [ ] ¿El diseño pasa el **checklist de vistas** de `vistas.md` §8?

**Permisos y pasos**

- [ ] ¿El perfil del estado inicial lo da el `<acl>` del trámite, el de la versión activa o security (preferentemente el del trámite)?
- [ ] ¿Todo perfil usado por algún estado tiene actor desde un origen de §14.1, sin contar con `AceProfileCentro` ni `AceProfileExpediente`?
- [ ] ¿Cada `<ace>` lleva `perfil` y un `<usuario>` con exactamente uno de `tipoUsuario`/`cargo`, sin repetir lo que ya dan `AceProfileGlobal.xml`/`AceProfileTipoUsuarioTramite.xml` y sin tocar esos ficheros?
- [ ] ¿La tabla «Ficheros a crear o modificar» lista **todos** los ficheros reales y ninguno generado? (En una iniciativa de modificación: ¿solo los ficheros tocados por el delta, con el fichero maestro como `Modificar` si el delta añade perfiles? — §8)
- [ ] ¿Los pasos siguen el orden obligatorio de §9, con el paso de **`CreateFilesTask` en la posición 3** y su comando exacto?
- [ ] **Iniciativa de MODIFICACIÓN:** ¿hay **exactamente un paso de fichero por fila** de la tabla §6 del `design.md`, en su orden relativo y renumerados sin huecos, sin `CreateFilesTask` salvo que el delta añada fases nuevas, y con `just stop build start` como último paso (§9)?
- [ ] ¿Cada paso de un XML dice «cópialo literalmente» con origen y destino, y cada paso de un `.java`/`.kt` apunta a su sección de especificación sin duplicarla?
- [ ] ¿El paso final lleva `just stop build start` y la comprobación en runtime de los agujeros que el build no ve?

**Tests**

- [ ] ¿`design/test-e2e-desc.md` existe, menciona **cada estado** y **cada transición**, y no lleva código ni selectores?
- [ ] **Iniciativa de MODIFICACIÓN:** ¿los `T-NNN` de `test-e2e-desc.md` empiezan en el **primer número libre** de la carpeta espejo de la versión, no en `001` (`tests-e2e.md` §2.1)?
- [ ] **Iniciativa de MODIFICACIÓN:** ¿está la subsección `### Tests E2E supersedidos` dentro de `## 13. Tests` con **cada** test que el delta invalida a propósito —y **solo** esos, todos de la carpeta espejo de esta misma versión, cada uno con su ID de spec y su motivo— o ausente porque no invalida ninguno (§15.3)?
