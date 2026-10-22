# Partes del diseño: siempre vs. condicionales (`README.md` §5)

Las §N citadas sin fichero son de `README.md`, salvo las de los apartados que este fichero contiene.

El detalle de cada fichero → `design-contract.md` §1; aquí, cuándo existe cada parte.
El verificador comprueba las dos direcciones: lo obligatorio está, y lo condicional está si y solo si se cumple su condición.

**MODIFICACIÓN de una versión existente** (qué código existente explorar → `contexto-proyecto.md` §4.2): §5.1 NO aplica tal cual.
  Lo obligatorio es `design.md` (15 secciones con `*(sin cambios)*` donde el delta no toque, salvo «Identidad del trámite y del tipo», «Ficheros a crear o modificar» y «Pasos», siempre completas), `test-e2e-desc.md`, `test-unit-desc.md` y exactamente los ficheros que el delta toca (si añade perfiles, el fichero maestro que lleva sus `<ace>`).
  Un fichero de §5.1 ausente porque el delta no lo toca no es fallo → `design-contract.md` §8.
  La subsección `### Tests E2E supersedidos` de `## 13. Tests` existe si y solo si el delta invalida a propósito algún E2E ya persistido → `design-contract.md` §15.3.

### 5.1 Siempre

| Parte | Nota |
|---|---|
| `design.md` | El índice, con las 15 secciones de `design-contract.md` §2 |
| `TramiteInstance.xml` | Uno por trámite, con su `<acl>` (`design-contract.md` §14): un tipo de expediente sin perfiles asignados es inalcanzable |
| `TipoExpedienteInstance.xml` | Uno por versión, con **todas** sus fases |
| `domains.xml` | Con la entidad del tipo como **primera** `<entity>` |
| `views.xml` (raíz de la versión) | El form plantilla `exp-<Entidad>-Templates` |
| `estados.puml` | Proyección de la máquina de estados |
| `fases/<fase>/views.xml` | **Uno por CADA fase declarada**, con la fase en minúsculas |
| `test-e2e-desc.md` | Contrato en `tests-e2e.md` |
| `test-unit-desc.md` | Lo escribe el rol **test-unitarios**, no el diseñador |

### 5.2 Condicionales

| Parte | Se incluye **solo si** | Si no aplica |
|---|---|---|
| `documentospdf/<doc>.xml` | el trámite **genera** al menos un documento PDF | no existe la carpeta `documentospdf/`, y la sección «Documentos PDF» del `design.md` lo dice en una frase, sin tabla |
| `documentospdf/_<fragmento>.xml` | hay un **fragmento compartido** entre dos o más documentos | no se declara ningún fichero con prefijo `_` |
| El bloque `<extra-code-model>` del `domains.xml` | **si y solo si** hay al menos un documento PDF | **MUST NOT** aparecer el bloque |
| La pieza de **firma en cliente** (par de campos + `<action-method>` con botón `serial:` + `FirmaPdf` en el validador) | algún documento se firma con AutoFirma | las tres piezas no existen |
| Las acciones `FIRMAR_SERVIDOR` y sus constantes con el nombre del campo de firma | algún documento se firma en servidor por cargo | no se declaran |
| La acción `REGISTRO_ENTRADA` | el trámite registra entrada | el `triggerInitialEvent` **MUST** declarar explícitamente que no hace falta rellenar `personaSolicitante`/`personaInteresada` |
| La acción `REGISTRO_SALIDA` | el trámite registra salida | no se declara |
| Paneles gemelos `<panel>-readonly` | la vista de lectura necesita **otro layout** | se usa solo el prefijo `-` |
| `<action-method>` propias de una fase | esa fase encadena una acción antes de un evento | no se declaran |
| Grids y forms auxiliares de entidades hija | el `domains.xml` declara entidades hija (`one-to-many`) | no se declaran |
| Filas de la tabla de ficheros por fase | **una vez por fase** (`PhaseEventManagerImpl`, `StateEventValidatorImpl`, `views.xml`) | — |

Lo que **MUST NOT** existir nunca en `design/` (`.java`, `.kt`, `i18n_*.csv`, `estados.png`, `States.java`, data-init generado, `documentospdf/originales/`, `.pdf`) → `design-contract.md` §1.1.
