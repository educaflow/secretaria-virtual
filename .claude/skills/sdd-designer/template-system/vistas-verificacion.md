# Verificación de las vistas (`vistas.md` §3)

Las §N citadas sin fichero son de `vistas.md`, salvo las de los apartados que este fichero contiene.

Lo aplica el **verificador** sobre `design/views/*.xml`, `design/menus.xml` y los resúmenes estructurales del `design.md` (lo invoca `validacion.md` §2.f).
Cada punto incumplido es un **fallo** a reportar con su ubicación; el **corrector** ajusta cada corrección a la regla de §1 correspondiente.
La validación XSD ya la cubre `validate.sh` (`validacion.md` §1).
En cada detector, cualquier coincidencia o línea impresa es un fallo a reportar.

- **a) Estructura de ficheros y PI** (§1.1, §1.2, §1.3).
- **b) Botones de formulario** (§1.4). Un `<form>` con algún `can(Back|Delete|Save)="true"` o con `onSave` es un **fallo bloqueante**, aunque funcione. Detector:
  ```bash
  grep -nE '<form .*can(Back|Delete|Save)="true"' .sdd/drafts/{iniciativa}/design/views/*.xml
  ```
- **c) Validación remota por entidad** (§1.5). Un `<action-method>` de validación por entidad para save/delete es un fallo (corrección: sustituirlo por la acción global). Detector:
  ```bash
  grep -nE 'Remote-validate(Save|Delete)-action' .sdd/drafts/{iniciativa}/design/views/*.xml
  ```
- **d) Coherencia acción ↔ método** (`k-vistas/actions.md` §"Convenciones de nombres para las acciones", patrón `Remote-{nombreFuncionJava}`). En cada `<action-method>` el segmento `Remote-{X}` del `name` **MUST** coincidir con el `method="X"` del `<call>`; la validación de una operación custom se llama `validate<Operacion>` (nunca `validarAntesDe<Operacion>` ni variantes). Detector:
  ```bash
  for f in .sdd/drafts/{iniciativa}/design/views/*.xml; do
    sed -n 's/.*-Remote-\([A-Za-z0-9_]*\)-action".*/A \1/p; s/.*<call [^>]*method="\([A-Za-z0-9_]*\).*/M \1/p' "$f" \
    | awk -v f="$f" '$1=="A"{e=$2} $1=="M"{if(e!="" && $2!=e) print f": la accion Remote-"e"-action llama al metodo "$2; e=""}'
  done
  ```
  Corrección: renombrar el método del controlador —en `design.md` y en el `<call>` si también estuviera mal— para que coincida con el `{nombreFuncionJava}` del nombre de la acción.
- **e) Cierre tras guardar** (§1.5): `save` → `force-back` en el form principal, nunca `back`; sin `<view type="grid">` en el `<action-view>` del fichero, `save` → `remote-refreshTab-action` → `close`. Detector:
  ```bash
  for f in .sdd/drafts/{iniciativa}/design/views/*.xml; do
    if grep -q '<view type="grid"' "$f"; then cierre=force-back; else cierre=close; fi
    awk -v f="$f" -v c="$cierre" '
      /<action-group name="[^"]*-btnSave-action"/{inbtn=1; save=0; refresh=0; next}
      inbtn && /<action name="save"\/>/{save=1; refresh=0; next}
      inbtn && save==1 && c=="close" && refresh==0 && /<action name="remote-refreshTab-action"\/>/{refresh=1; next}
      inbtn && save==1 && $0 ~ "<action name=\"" c "\"/>"{ if(c=="close" && refresh==0) print f": btnSave cierra con close sin remote-refreshTab-action tras save"; save=0; next}
      inbtn && save==1 && /<action name="(back|force-back|close)"\/>/{print f": btnSave cierra tras save sin "c; save=0; next}
      inbtn && save==1 && refresh==0 && /<action name=/{print f": btnSave ejecuta otra acción entre save y "c; save=0; next}
      inbtn && /<\/action-group>/{ if(save==1) print f": btnSave termina en save sin "c; inbtn=0; save=0 }
    ' "$f"
  done
  ```
  Corrección: `<action name="force-back"/>` tras `save`, o `<action name="remote-refreshTab-action"/>` + `<action name="close"/>` si el form no tiene grid.
- **f) Forms modales de detalle** (§1.6). En cada `<action-group>` que termine en `save-modal`/`delete-modal`: la presencia de `remote-validation*` es un fallo; la **ausencia** de un `Local-validate*` que cubra todas las V evaluables en cliente es un fallo.
- **g) Auditoría de layout (ASCII Layout)** (§1.7). **MUST** aplicarla a **cada `<form>`** (incluidos los modales de detalle y los `Ref@…-form`), siguiendo la «Dirección de auditoría» de `k-vistas/auditoria-ascii-layout.md` (léelo antes):
  1. Por cada `<panel>`, `<panel-related>` y `buttons-panel`, **reconstruye el ASCII Layout** desde los `colSpan`/`colOffset` reales del XML, con la notación de `forms.md` (una letra por campo repetida `colSpan` veces, `.` por columna vacía de `colOffset`; con `showIf`, **un dibujo por estado**, con los paneles condicionales en bloques separados).
  2. **Pasa sobre el dibujo reconstruido el «Checklist de maquetación» de `forms.md`**: cada fila suma 12, campos relacionados en la misma fila, ningún `colSpan` inflado, ningún campo solo con hueco injustificado, bordes alineados entre filas y con los paneles condicionales, botones secundarios a la izquierda y principales a la derecha.
  3. **Imagina el render** de cada estado. Un campo solo a mitad de pantalla, una fila que se queda en 9 con un campo relacionado en la siguiente, o un condicional suelto envuelto en un **panel anidado propio** (en vez de ir al borde de su fila con el `showIf` en el campo, `forms.md` §huecos en el grid) son fallos aunque el dibujo declarado coincida con el XML: **coincidir no es cumplir**. Una nota en prosa del `design.md` que «explique» el hueco **no exime**.
  4. **Comprueba la coherencia con el `design.md`**: los ASCII Layout declarados **MUST** coincidir con los `colSpan`/`colOffset` del XML (si no, fallo: el diseño miente sobre su layout); un panel no trivial sin ASCII Layout declarado es un fallo.
  5. Reporta cada incumplimiento **incluyendo el ASCII Layout reconstruido** como evidencia y citando la regla del checklist incumplida.

  **MUST NOT** validar el layout "a ojo" leyendo `colSpan` sueltos sin reconstruir el dibujo: sin él no se ven los huecos, los bordes desalineados ni las filas que no suman 12.
