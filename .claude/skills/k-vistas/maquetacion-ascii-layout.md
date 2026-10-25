# Maquetación de formularios con ASCII Layout

Cómo se maquetan los paneles de un `<form>` (`colSpan`/`colOffset`): campos condicionales, el procedimiento ASCII Layout y los principios de diseño visual.

## Índice

- CRITICAL: Campos condicionales y el problema de los huecos en el grid
- Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML (REQUIRED) — con su Checklist de maquetación
- Principios de diseño visual de formularios

## CRITICAL: Campos condicionales y el problema de los huecos en el grid

Los elementos ocultos con `showIf` —campos **y** botones— siguen ocupando sus columnas en el grid CSS: dejan huecos y, si lo que viene detrás ya no cabe, lo desplazan a la fila siguiente (botones: → `botones-por-estado.md`).

```xml
<!-- MAL: con campoA oculto, campoB aparece desplazado, con columnas vacías a su izquierda -->
<field name="campoA" colSpan="6" showIf="tipo == 'MODO_X'"/>
<field name="campoB" colSpan="6" showIf="tipo == 'MODO_X' || tipo == 'MODO_Y'"/>
```

Solución: paneles anidados con el `showIf` en el panel; un panel oculto no ocupa espacio.
El mismo campo puede aparecer en varios paneles mutuamente excluyentes.

```xml
<!-- BIEN: un panel por modo; el panel oculto no deja hueco -->
<panel name="panelModoX" colSpan="12" showIf="tipo == 'MODO_X'" showFrame="false">
    <field name="campoA" colSpan="3"/>
    <field name="campoB" colSpan="9"/>
</panel>
<panel name="panelModoY" colSpan="12" showIf="tipo == 'MODO_Y'" showFrame="false">
    <field name="campoB" colSpan="4"/>
    <field name="campoC" colSpan="8"/>
</panel>
```

Cuándo hace falta el panel:
- **MUST** panel anidado con el `showIf` en el panel cuando detrás del condicional viene otro elemento en la misma fila, o cuando varios campos se muestran de forma exclusiva según otro campo (un panel por estado).
- **MUST NOT** panel anidado cuando el campo condicional es el último de su fila o el primero sin `colOffset`: el `showIf` (y el `requiredIf`) va directo en el campo. Es el caso normal de un solo campo opcional: se coloca al final de la fila de sus relacionados.
- Un `<panel>` anidado abre siempre fila nueva: envolver un solo campo en un panel para «alinearlo bajo» otro con `colOffset` deja un campo solo a mitad de pantalla y la fila anterior sin completar.

- ✅ CORRECTO (un solo campo opcional al final de la fila de sus relacionados):
  ```xml
  <field name="categoria" colSpan="6"/>
  <field name="tipo" colSpan="3"/>
  <field name="subtipo" colSpan="3" showIf="tipo.admiteSubtipo" requiredIf="tipo.admiteSubtipo"/>
  ```
  ```
  cccccctttsss   ← [subtipo visible]
  ccccccttt...   ← [subtipo oculto: hueco al borde, nada se desplaza]
  ```
- ❌ INCORRECTO (el mismo campo envuelto en un panel «para alinearlo bajo `tipo`»):
  ```xml
  <panel name="subtipoPanel" title="" colSpan="12" showFrame="false" showIf="tipo.admiteSubtipo">
      <field name="subtipo" colOffset="6" colSpan="3" required="true"/>
  </panel>
  ```
  ```
  ccccccttt...   ← suma 9
  ......sss...   ← campo solo a mitad de pantalla, en fila propia
  ```

## Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML (REQUIRED)

> **Nomenclatura:** el dibujo del layout de un panel se llama **ASCII Layout** (notación en §Representar `colOffset`). Es su nombre único en todo el proyecto: no «boceto ASCII» ni «notación ASCII».

**CRITICAL — MUST** diseñar el layout de cada panel de un `<form>` como ASCII Layout **antes** del XML y **MUST NOT** saltar directamente a poner `colSpan`/`colOffset` en los `<field>`: el XML es solo la traducción mecánica del dibujo.

Por cada panel, en este orden:

1. Lista los campos y agrúpalos por semántica (§Agrupación semántica).
2. Dimensiona cada campo con la tabla de proporcionalidad (§Proporcionalidad).
3. Dibuja cada fila en la rejilla de 12 columnas.
   El **dibujo** de cada fila ocupa siempre las 12 columnas (las vacías con `.`); los **campos** de una fila no tienen que sumar 12 ni se rellenan a la fuerza (§señal de alerta).
4. Alinea el inicio de los campos entre filas (§Alineación vertical).
5. Coloca los botones en su `buttons-panel` (`forms.md` §"Botones principales y secundarios").
6. Con elementos `showIf` (campos o botones), un ASCII Layout **por estado**, nunca uno solo mezclando estados; dónde va cada condicional → §huecos en el grid y `botones-por-estado.md`.
7. Imagina el dibujo renderizado y pasa el checklist; si no convence, ajusta y redibuja. Solo cuando lo cumple todo, tradúcelo a `<field colSpan="…" colOffset="…">`.
   **LIMIT**: máximo 3 redibujos por panel; si tras el 3º sigue fallando, muestra el ASCII Layout con los puntos del checklist que fallan y avísalo al usuario.

**REQUIRED — muestra el ASCII Layout** (en el chat, o en el diseño si estás en el pipeline SDD) antes de que exista el XML.

Ejemplo:
```
aaa...bbbbbb   ← code(3) + colOffset(3) + name(6)     [identificación]
ccccccdddddd   ← fechaInicio(6) + fechaFin(6)         [relacionadas → misma fila]
eeeeeeeeeeee   ← motivo(12)                            [texto libre multilinea → fila propia]
```

### Checklist de maquetación (por panel, antes de escribir el XML)

- [ ] ¿Cada fila está dibujada en las 12 columnas, con los `colSpan` que los campos necesitan y sin rellenar a la fuerza (paso 3)?
- [ ] ¿Los campos relacionados están en la **misma fila** y en su **orden natural** (§Agrupación semántica)?
- [ ] ¿Ningún `colSpan` está **inflado** respecto a su label + valor típico (§Proporcionalidad)?
- [ ] ¿Ningún campo queda **solo en una fila** con mucho hueco sin motivo real (§señal de alerta)?
- [ ] ¿El inicio de los campos se **alinea** entre filas y con los paneles condicionales anidados (§Alineación vertical)?
- [ ] ¿Botones **secundarios a la izquierda** y **principales a la derecha**, con la suma de todos los `colOffset` + `colSpan` de la fila igual a 12?
- [ ] Si hay `showIf`: ¿un ASCII Layout **por cada estado** que cumple todo lo anterior? ¿Cada condicional al borde de su fila con el `showIf` en el elemento (botones: solo el tramo inicial a la izquierda → `botones-por-estado.md`), o en un panel anidado por estado (§huecos en el grid)? ¿**Ningún** panel anidado envuelve un solo campo?
- [ ] ¿Dibujaste el ASCII Layout **antes** del XML y los `colSpan`/`colOffset` finales **coinciden** con él?

## Principios de diseño visual de formularios

### Agrupación semántica de campos
Campos relacionados van en la misma fila (o filas contiguas del mismo panel si no caben en 12): Nombre + Apellidos; Fecha de inicio + Fecha de fin; Slot + PIN; Para + En copia + En copia oculta.

El **orden dentro del grupo** también es parte de la regla, por prioridad:
1. La convención del dominio (Nombre antes que Apellidos; Para, En copia, En copia oculta).
2. La secuencia temporal o lógica (Fecha de inicio antes que Fecha de fin).
3. De lo general a lo particular (País → Provincia → Municipio).

- ❌ INCORRECTO: `fechaFin(6) + fechaInicio(6)` (invierte la secuencia temporal)
- ❌ INCORRECTO: `para(12)` / `enCopiaOculta(6) + enCopia(6)` (rompe el orden convencional y separa a uno de los tres)

### Alineación vertical entre filas

- La alineación se mide por dónde **empiezan** los campos, no por dónde acaban.
- Siempre que se pueda, las filas siguientes —en especial los paneles anidados condicionales— repiten el split de la primera (4+8 → 4+8); a veces el contenido justifica otro split.
- Si cambias el split de la primera fila, revisa los paneles condicionales.
- Es para paneles anidados **con varios campos**: no justifica un panel de un solo campo con `colOffset` (§huecos en el grid).

- ✅ CORRECTO: `aabbbbbbbbbb` sobre `aaccccccccc.` (el segundo campo empieza en la col 3 en las dos filas aunque acabe en sitios distintos)
- ❌ INCORRECTO: `aaaabbbbbbbb` sobre `ccccccdddddd` (el segundo campo empieza en col 5 y luego en col 7)

### Representar `colOffset` en el ASCII Layout

Notación única: cada campo es **una letra repetida tantas veces como su `colSpan`** (el cambio de letra marca el borde) y `.` es una **columna vacía**, tanto la de un `colOffset` como la que queda libre al final de la fila.
- ❌ `aaa   bbbbbb` (espacios en vez de `.` para las columnas vacías)

El `colOffset` son columnas vacías **antes** del campo que fluyen como cualquier celda desde la posición actual. Tiene tres usos:

**1. Hueco a la izquierda del campo (misma fila).** Si `colOffset` + `colSpan` caben en las columnas libres, el campo se queda en la fila:
```
aa......bbcc   ← btnBorrar(2) + colOffset(6) + btnCancelar(2) + btnGuardar(2)
```

**2. Saltar a la fila siguiente.** Si las celdas del `colOffset` completan la fila, el campo cae al **principio** de la siguiente:
```
aaaaaa......   ← centro(6); el colOffset(6) de grado consume las 6 libres y completa la fila
bbbbcccc....   ← grado(4) arranca la fila siguiente en la columna 1; nivel(4) le sigue
```
Es el `colOffset` de `grado` en la plantilla del Ciclo (`forms.md` §"Plantilla básica de un formulario"). El offset no se re-aplica en la fila nueva: **MUST NOT** usarlo esperando alinear a la derecha de la fila siguiente; el hueco se pone en la fila donde se quiere (uso 1).

**3. Dejar un campo solo en su fila.** Para que un campo quede solo **sin inflar su `colSpan`**, el campo **siguiente** lleva `colOffset` igual a las columnas libres:
- ✅ CORRECTO: `<field name="centro" colSpan="3"/>` seguido de `<field name="dniDestinatario" colSpan="3" colOffset="9"/>`
- ❌ INCORRECTO: `<field name="centro" colSpan="12"/>` para dejarlo solo (infla a 12 un campo que pide 3)

Los paneles condicionales se dibujan en bloques separados:
```
aabb........   ← codigo(2) + selector(2)
── MODO_X ──────────────────────
ccdddddddddd   ← campoCorto(2) + campoLargo(10)
── MODO_Y ──────────────────────
cceeeeeeeeee   ← campoCorto(2) + otroCampoLargo(10)
```

### Proporcionalidad al contenido: label + tipo de dato

El `colSpan` refleja el espacio del **título y del valor típico** del campo, no el espacio libre.

| Tipo de campo                                   | colSpan orientativo |
|-------------------------------------------------|---------------------|
| Número/código muy corto (Slot, Nº)              | **2**               |
| PIN, DNI, código identificador, fecha           | **3**               |
| Widget compacto (`binary-link`)                 | **3–4**             |
| Selector enum largo (Tipo, Estado)              | **4–6**             |
| Nombre corto / identificador (Nombre, Alias)    | **6–8**             |
| Nombre o descripción media (Descripción, Asunto) | **8–10**           |
| Ruta de fichero                                 | **9–10**            |
| Texto libre / multiline (Motivo, Observaciones) | **12**              |

No asignes 12 columnas porque «puede ser largo»: piensa en el valor típico real (un enum hace scroll interno).
En la misma fila no se reparte el espacio a partes iguales: más columnas al campo cuyo valor ocupa más.
- ✅ CORRECTO: `centro(6) + numeroRegistro(3) + fecha(3)`
- ❌ INCORRECTO: `centro(4) + numeroRegistro(4) + fecha(4)` (centro estrecho; los otros dos con espacio de sobra)

### Un campo solo en una fila es una señal de alerta
Si un campo queda solo con mucho espacio a su derecha, probablemente:
1. deba agruparse con un relacionado en la misma fila, o
2. su `colSpan` sea demasiado pequeño para el dato, o
3. haya un campo oculto creando hueco (paneles anidados), o
4. sea un condicional envuelto en un panel anidado propio (→ §huecos en el grid).

Un campo corto (slot, PIN) solo en una fila **es correcto** si no hay ningún relacionado con el que agruparlo; no se rellena a la fuerza.
