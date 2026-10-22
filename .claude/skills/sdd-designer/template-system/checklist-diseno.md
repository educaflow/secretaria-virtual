# Checklist del diseño (`design-contract.md` §9)

Las §N citadas sin fichero son de `design-contract.md`, salvo las de los apartados que este fichero contiene.

El diseñador revisa y corrige contra esta lista antes de terminar; con algún punto sin cumplir **MUST NOT** dar el diseño por terminado.
El verificador la vuelve a aplicar (`validacion.md`).

- [ ] ¿Cada paso tiene toda la información para que un implementador entienda qué crear sin leer el resto del diseño?
- [ ] ¿Los nombres de clases, métodos, ficheros y acciones son coherentes entre todos los pasos?
- [ ] ¿Ningún paso contiene placeholders ("TBD", "similar a", "según convenga")? (si los hay, sustituir por contenido concreto)
- [ ] ¿El paso de verificación final incluye el comando exacto de compilación? (§8)
- [ ] ¿Existe un `design_<n>/domains/<Entidad>.xml` por entidad, completo y válido contra `domain-models.xsd`?
- [ ] ¿El paso de servicios contiene SOLO firmas con comentarios del cuerpo, sin código Java real? (§1.1; si lo hay, pasarlo a comentario)
- [ ] ¿Existe un `design_<n>/views/<Fichero>.xml` por `<action-view>`, completo y válido contra `object-views.xsd`, con su resumen estructural en el `design.md`?
- [ ] ¿Existe `design_<n>/menus.xml`, válido contra `object-views.xsd`?
- [ ] ¿Cada `views/*.xml` y `menus.xml` cumple `vistas.md` §1 y pasa su checklist (`vistas.md` §2)?
- [ ] ¿Los parámetros de los métodos del controlador se llaman `actionRequest` y `actionResponse`? (§6)
- [ ] ¿Cada V/R/U tiene su columna **`Origen spec`** con IDs que existen en el spec, o `—`? (§2)
- [ ] ¿Cada campo está clasificado `cliente`/`servidor` coherente con `Input AllowProperties` y los `CC-`, cada `servidor` respaldado por una R-Antes (salvo derivados de solo lectura) y ningún `cliente` asignado por una R-Antes-de-Crear? (§3)
- [ ] ¿Cada `CC-` está reflejado como campo `servidor` + R-Antes (escritura) o campo derivado de solo lectura (lectura)? (§2)
- [ ] ¿Cada método del paso de servicios comenta qué `V-`/`R-` aplica (con `Origen spec`), qué lógica ejecuta y qué transmiten sus mensajes de error? (§8.1)
- [ ] ¿Cada acción de vista declarada comenta su propósito y los campos/condiciones que intervienen?
- [ ] ¿Las reglas están mapeadas a la capa correcta? (§5)
- [ ] ¿Está la sección `## Frontera de confianza — AllowProperties por acción` con una tabla por acción del servicio invocada desde un `@CallMethod`, en el formato de §8.3 y cumpliendo `[[k-secure-coding]]` §3?
- [ ] ¿Cada R-<Entidad>-NNN `Antes` que asigna un campo `servidor` documenta asignación **incondicional** y referencia `[[k-secure-coding]]` §3.3? (§8.2)
- [ ] ¿Ningún cuerpo de método contiene el anti-patrón `if (campo == null) setCampo(...)` para campos `servidor`? (§8.2)
- [ ] ¿TODAS las `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` del spec están mapeadas a una V/R/U ubicada (o a un campo, para `CC-` de lectura) **o** en "Reglas del spec descartadas" con justificación? (§2)
- [ ] ¿La matriz de trazabilidad tiene una entrada por V/R/U, que apunta a clase + método o fichero XML + acción/atributo y declara su `Origen spec`?
- [ ] ¿Ningún paso crea un módulo Guice para un `ModelService`? (si lo crea, eliminarlo — §6)
- [ ] ¿Ningún paso crea un listener JPA para lógica de negocio? (si lo crea, moverlo al servicio como `fireActionRule_*` — §6)
- [ ] ¿Cada paso se implementa y verifica en ≤ 30 minutos? (§8)
- [ ] ¿Los pasos respetan el orden obligatorio de §8?
- [ ] ¿El `design.md` lleva frontmatter `type: design` con `template:` copiada **verbatim** del `specification.md` (incluido `external`)? (§10)
- [ ] ¿El diseño referencia el `specification.md` en la cabecera?
- [ ] ¿El `design.md` tiene la sección `## Tests` que referencia `test-unit-desc.md`? (§7)
- [ ] ¿El diseño respeta todas las guías de `design-guidelines.md` (si existe)? La que no se pueda respetar por incompatibilidad con el spec, ¿está documentada en "Notas y supuestos"?
- [ ] (Solo si modifica un sistema existente, §1.3) ¿Cada XML de una fila `Modificar` parte del fichero real y conserva todo lo no cubierto por el delta o por "Eliminaciones declaradas"?
- [ ] ¿Ninguna fila `Crear` colisiona con un fichero existente en el árbol real? (si colisiona, pasarla a `Modificar` y aplicar §1.3)
- [ ] (Solo si modifica) ¿El diseño minimiza la superficie de cambio, ampliando piezas existentes en vez de crear paralelas? (§1.3)
