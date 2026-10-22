# 8. Mapeo spec → diseño (test de completitud de la plantilla)

Comprobación final: recorre la columna izquierda y verifica que la fuente de cada fila existe y está completa; un apartado vacío deja sin escribir la sección del diseño correspondiente.

| Lo que el diseño tiene que decidir | Apartado de la spec que lo alimenta |
|---|---|
| Objetivo del trámite | `# Objetivo` |
| Identidad del trámite: nombre visible, categoría, versión activa | `# El trámite` (nombre visible, colectivo, versión) |
| Texto de ayuda del trámite | `# El trámite` (texto de ayuda literal) |
| Las **fases**, con su título y su orden | `estados.md` → `## Resumen` y las secciones `## Fase <FASE>` |
| Los **estados** de cada fase, con su título, su perfil, si es el inicial y si cierra | `estados.md` → `### Estado <ESTADO>` |
| Las **acciones** disponibles en cada estado, en su orden | `estados.md` → «Qué acciones puede lanzar» y las `#### Acción` |
| La **tabla de transiciones**, con sus ramas y sus condiciones | `estados.md` → `## Tabla de transiciones` (y «A qué estado lleva» de cada acción) |
| El **diagrama** del ciclo de vida | `estados.md` → la misma tabla de transiciones |
| Los **datos del expediente** y quién rellena cada uno (usuario o sistema) | `estados.md` → «Qué datos introduce el usuario» (usuario), «Datos que rellena el sistema» y «Qué produce la acción» (sistema) |
| Las **listas de opciones** de un dato con valores cerrados | `estados.md` → la descripción del dato y las ramas de las acciones que dependen de él |
| Lo que se rellena **al crear** el expediente, el documento de identidad de firma y quién es interesado y solicitante | `estados.md` → `## Al crear el expediente` |
| Los **efectos ordenados** de cada acción: generar, firmar, registrar, limpiar, avisar, transicionar | `estados.md` → «Qué produce la acción» (el orden es normativo) + «A qué estado lleva» |
| Las **comprobaciones** de cada pareja (estado, acción), con sus mensajes | `estados.md` → «Comprobaciones que deben pasar» (`VAL-`) |
| Qué **datos puede dictar el usuario** en cada acción (frontera de confianza) | `estados.md` → «Datos que el usuario envía al lanzarla» (`README.md` §3.5) |
| Los **documentos**: cuándo se generan, en qué se guardan, quién los firma, si se registran | `documentos.md` |
| El **contenido** de cada documento y su recuadro de firma | `documentos.md` → «Qué datos del expediente aparecen en él», «Textos fijos», «Dónde se estampa la firma», «Idiomas» |
| Los **registros de entrada y de salida**, con su documento principal y sus anexos | `# Registros de entrada y salida, y notificaciones` + `documentos.md` |
| Los **bloques** de cada pantalla y qué datos agrupan | `pantallas-<fase>.md` → «Qué ve el usuario, bloque a bloque» |
| Qué pantallas existen por estado y por perfil, incluida la de solo consulta | `pantallas-<fase>.md` (`README.md` §6.1) |
| Los **botones** de cada pantalla, su texto y su confirmación | `pantallas-<fase>.md` → «Botones» |
| Qué es editable y qué es de solo lectura en cada pantalla | `pantallas-<fase>.md` → «Qué puede rellenar» / «Qué solo puede consultar» |
| Qué documento se muestra incrustado y cuál solo como descarga | `pantallas-<fase>.md` → «Documentos que se le muestran» |
| Las reglas de visibilidad, obligatoriedad visual y avisos de pantalla | `pantallas-<fase>.md` → `#### Reglas de pantalla` (`RUI-`) |
| La **asignación de perfiles**: qué perfil a qué actor y con qué alcance | `# Actores y perfiles` + `# Datos iniciales` |
| Los **permisos** de lectura y el alcance por centro | `# Seguridad` |
| Los **datos maestros** que hay que precargar | `# Datos iniciales` |
| Los **tests**: uno por transición, uno de fallo por cada pareja con comprobaciones, y todos los estados visitados | `# Historias de usuario` (los `ESC-`) + `## Tabla de transiciones` + las `VAL-` |
| Los **supuestos** ante ambigüedades | `# Fuera de alcance` + lo que la conversación deje sin cerrar |
