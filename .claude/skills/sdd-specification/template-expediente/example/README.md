# Ejemplo completo de especificación de un trámite

**Este trámite es INVENTADO**: solo enseña el aspecto de una especificación terminada. **MUST NOT** copiarse su contenido al output ni tomarse por norma.

**MUST NOT** deducirse de aquí ninguna regla sobre **cuántas** cosas tiene un trámite: sus 3 fases, 6 estados, 3 perfiles y 3 documentos son casuales; el patrón vale igual con 1 fase, 2 estados, un perfil o ningún documento.

El trámite del ejemplo es **«Préstamo de equipo informático al alumnado»**: un alumno pide prestado un portátil o una tableta del centro, la jefatura de estudios valora la petición y, si la concede, el personal administrativo registra la entrega del equipo.

| Fichero | Qué ilustra |
|---|---|
| `specification.md` | El índice: el trámite y su texto de ayuda, los tres perfiles con quién los ostenta, cuatro historias con sus escenarios, los registros de entrada y salida, la seguridad con su alcance por centro y los datos iniciales. |
| `estados.md` | El ciclo de vida completo: qué se rellena al crear el expediente, tres fases, seis estados, una acción que **ramifica en tres**, una que **vuelve atrás**, el **borrado**, dos estados que **cierran** el expediente, la tabla de transiciones y los datos que rellena el sistema. |
| `pantallas-solicitud.md` | Las pantallas de la primera fase: dos estados con perfil, con sus pantallas editables y sus pantallas de solo consulta, un documento incrustado, un aviso permanente y reglas de pantalla condicionales. |
| `pantallas-valoracion.md` | Las pantallas de la fase de valoración: un estado con perfil y **un estado cerrado**, que solo tiene la pantalla de solo consulta. |
| `pantallas-entrega.md` | Las pantallas de la última fase: la entrega y el estado final. |
| `documentos.md` | Tres documentos que cubren **dos de las formas de firmar** (→ `../README.md` §7): uno que firma el propio interesado en su equipo, y dos con la firma institucional de un cargo del centro, uno del Director y otro del Secretario; dos se registran (uno de entrada, otro de salida) y uno no. |

Al leerlo, fíjate en lo que se comprueba siempre: ningún vocabulario técnico (→ `../README.md` §3.2), la pantalla de solo consulta con «Salir» en cada estado, también los que cierran el expediente (→ `../README.md` §6.1), y que los «Datos que el usuario envía» cuadran con el «Qué puede rellenar» (→ `../README.md` §3.5).
