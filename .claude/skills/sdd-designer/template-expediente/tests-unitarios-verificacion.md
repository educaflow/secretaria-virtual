# Comprobaciones de coherencia de `test-unit-desc.md` (`tests-unitarios.md` §4)

Las §N citadas sin fichero son de `tests-unitarios.md`, salvo las de los apartados que este fichero contiene.

La **fuente de verdad** es el `design.md`: si algo no cuadra, se corrige `test-unit-desc.md`, **nunca** el diseño.

**CRITICAL — qué NO se comprueba.** **MUST NOT** reportarse como incoherencia que `test-unit-desc.md` no referencie reglas `V-`/`R-`/`CC-` (este diseño no las define), ni exigirse una «cobertura de reglas server-side», ni una sección por clase Java del diseño (la ausencia de tests de clases **es** el contrato).

| ID | Qué se comprueba | Qué es incoherencia | Severidad | Corrección esperada |
|---|---|---|---|---|
| **U-01** | Que `design/test-unit-desc.md` **existe** | No existe, o está vacío | `BLOCKING` | Crearlo con la plantilla §3 |
| **U-02** | Que declara que **no aplica** | Falta `## No aplican tests unitarios de clases`, o describe tests de clases del tipo como si procedieran | `BLOCKING` | Reescribirlo con la plantilla §3 |
| **U-03** | Que da el **motivo** | No explica los dos motivos (§1.1, §1.2) | `IMPORTANT` | Añadir los dos motivos |
| **U-04** | Que **no** contiene código Java | Incumple la regla de forma de §3 sin código Java | `BLOCKING` | Borrar el código; dejar solo descripción |
| **U-05** | Que **no** inventa clases | Nombra una clase que el `design.md` **no** define (ni crea ni modifica) | `BLOCKING` | Quitarla o sustituirla por la clase real del diseño |
| **U-06** | Que **no** inventa métodos | Nombra un método que no existe en esa clase según el `design.md` | `BLOCKING` | Reasignarlo al método real o quitarlo |
| **U-07** | Que **no** propone tocar los tests existentes | Propone algo de lo que prohíbe §1.1 | `BLOCKING` | Quitar la propuesta y dejar la remisión a los tests existentes |
| **U-08** | Las remisiones | Falta la remisión a `src/test/java/com/educaflow/tiposexpedientes/` o a `design/test-e2e-desc.md` (donde se verifica el comportamiento real) | `IMPORTANT` | Añadir la que falte |
| **U-09** | La tabla de exclusiones | Incumple la regla de forma de §3 sobre la tabla, o lista una fase que el diseño no declara | `IMPORTANT` | Sincronizarla con las fases del `design.md` |
| **U-10** | El apartado `## Tests nuevos a crear` | No existe; o dice `Ninguno` habiendo descrito una clase auxiliar; o enumera ficheros de test sin cumplirse la excepción de §2 | `IMPORTANT` | Ajustarlo al contenido real del fichero |
| **U-11** | La excepción de §2, si se usó | Describe una clase auxiliar que no cumple alguna de las cuatro condiciones de §2 | `BLOCKING` | Moverla a la tabla de exclusiones con su motivo |
| **U-12** | La forma de los tests de la excepción | Un test sin `Arrange`, `Act` o `Assert`, o cuyo `Assert` de error no da el mensaje exacto | `IMPORTANT` | Completarlo según la plantilla §3 |
| **U-13** | La estructura general | No sigue la plantilla §3 (otros títulos u otro orden) | `MINOR` | Ajustar títulos y orden |

**Tarea del corrector-test-unitarios:**
aplicar **en sitio** sobre `design/test-unit-desc.md` cada incoherencia reportada, ajustándose a la plantilla §3.
**MUST NOT** modificar `design.md` ni ningún otro fichero del diseño.
**MUST NOT** introducir clases, métodos ni tests que el diseño no defina.
