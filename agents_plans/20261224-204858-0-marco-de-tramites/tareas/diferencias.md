# Los dos trámites reales, antes y después

## Cómo se ha comparado

Se ha ejecutado **el mismo guion de peticiones** contra el código de hoy y contra el nuevo, con `TramitadorServiceImpl` y `Tramitador` de verdad: perfil del estado, `uidEstado`, lista de campos permitidos, restauración de personas, reglas y retorno de las firmas de la bandeja.
Lo de fuera es de mentira y apunta lo que se le pide: base de datos, almacén de certificados, PDF, registro, correo, SMS y bandeja.
El banco de pruebas era temporal y no se conserva.

- Anulación de matrícula: 86 peticiones. Justificación de falta: 45 (42 en el código de hoy: allí el administrador consigue tramitar y las que repiten ese paso sobran).
- Por la web, en papel, en representación y en papel y representación; subsanar, volver atrás, firmar en el servidor y con AutoFirma, que se nieguen el secretario o el director, devolver a jefatura, borrar; y quien no debe: otro alumno, el administrador, alguien de otro centro, el director donde toca el secretario, una pantalla caducada, un campo colado; borrar lo registrado, un plazo que vence entre preparar la solicitud y firmarla, y otra solicitud presentada entre medias.

**No está ejecutado**: la aplicación entera, la base de datos, el PDF y la firma reales, ni las pantallas en un navegador. Las pantallas pasan el preprocesador de EFBT y los tests de vistas, y se han leído.

## Lo que es igual

- **Los campos que puede escribir el cliente**: idénticos en los dos trámites, estado a estado y evento a evento (se han volcado y comparado: ninguna diferencia).
- Los estados a los que se llega, el `perfilEstado` y si queda abierto.
- El orden de los efectos: firma, registro, correo y SMS, guardar. Los destinatarios, los adjuntos y los anexos del registro.
- A quién se deja actuar, salvo las diferencias 1 y 21.
- Los botones y los textos de ayuda de cada pantalla, salvo la 7, la 11, de la 16 a la 19 y la 22.
- Los finales, las fechas de los documentos, el curso académico y el resguardo mientras se subsana.

## Todas las diferencias

| | Hoy | Nuevo | Por qué |
|---|---|---|---|
| 1 | En la **justificación**, el administrador puede verificar y resolver (el motor le exime del perfil y el trámite no lo vuelve a mirar). En la anulación, no puede | No puede en ninguno | Un turno declarado se exige siempre. Si el dueño quiere que el administrador actúe, es una línea en `Quien.DeLaOficina` |
| 2 | Otro texto si pulsa quien no debe («Solo puede modificar sus propias solicitudes», «Solo la secretaría del centro puede verificar esta solicitud»…) | «Solo puede actuar en sus propias solicitudes», «No le corresponde a usted este paso del expediente» | Un mensaje para todos los trámites |
| 3 | «Atrás» en los datos de una solicitud telemática (la pantalla no lo ofrece): `IllegalStateException` | Aviso «Ahora no se puede hacer «Atrás» en este expediente» | |
| 4 | Al volver atrás desde la presentación, queda guardado el PDF que ya no vale | Se vacía | Se dibuja otro al seguir |
| 5 | En la justificación, `otroMotivo`, `motivoRechazo` y `motivoDevolucion` se vacían **después** de dibujar el PDF (o los vacía la pantalla): una petición que los traiga de más los deja en el PDF o en el expediente | Se vacían antes | |
| 6 | En la justificación, `motivoDevolucion` y la decisión se vacían en cuanto el director devuelve; jefatura solo ve la nota | Se le enseñan a jefatura y se vacían cuando vuelve a verificar | Quien corrige ve qué |
| 7 | Quien registra en papel no tiene «Borrar» en la pantalla de los datos | Lo tiene | El evento ya estaba permitido en el XML. El borrado sigue exigiendo ser quien lo registró |
| 8 | Tarea de firma: «Resolución de la solicitud de anulación de matrícula del expediente X» | «Firmar la resolución del expediente X: Anulación de matrícula…» | Sale igual para todo documento |
| 9 | Notas: «Devolución a jefatura por: …», «Se ha rechazado firmar la resolución sin indicar el motivo» | «Devuelto a la unidad tramitadora por: …», «Rechazo firmar la resolución: no ha indicado el motivo» | |
| 10 | Correo del registro de entrada: «Su solicitud «X» (expediente N) se ha registrado de entrada…» | «Se ha registrado de entrada un documento de su expediente «X» (expediente N)…» | También sale con un desistimiento, un pago o unas alegaciones |
| 11 | En la justificación, los paneles de solo lectura se llaman de otra manera y el correo y el teléfono del profesor no se pueden tocar en la pantalla, aunque el servidor los admite; las preguntas antes de firmar y de resolver tienen otro texto | Un solo panel para escribir y para leer, donde los puede corregir; las preguntas salen del documento | Rompe ocho tests e2e y tres guiones de Bombadil, estos por el título del botón y por la 8: `fuera-de-tramites/LEEME.md`, §2 |
| 12 | Una solicitud **ya registrada** de entrada y devuelta para subsanar se puede borrar con el asiento hecho | «Ahora no se puede hacer «Borrar el expediente»…», y el botón no sale | El asiento de entrada apuntaría a un expediente que no existe |
| 13 | Al firmar solo se comprueba la firma: se puede dejar preparada la solicitud y presentarla cuando ya no se puede (con el plazo de siete días vencido, o con otra solicitud en curso para el mismo ciclo) | Al firmar se vuelve a comprobar lo que se comprobó al preparar el documento | Encontrado por una prueba a ciegas en otro trámite; aquí pasaba igual |
| 14 | En la justificación, el que recibe un «a subsanar» pasados siete días de la falta no puede corregirla: el plazo se cuenta hasta hoy | Se cuenta hasta el día en que la presentó | Sin esto, el expediente se quedaría parado para siempre |
| 15 | Un texto de más de 255 letras en una columna corta falla en la base de datos | Lo dice la validación | |
| 16 | Mientras la resolución espera firma en la bandeja, el borrador lo ve todo el que pueda abrir el expediente, también el interesado (`firma/views.xml`) | En la pantalla solo lo ve el centro; el interesado lo ve cuando está firmado y registrado. Quien pueda abrir el expediente lo sigue pudiendo leer por la API | Una resolución sin firmar no es una resolución |
| 17 | Los botones que se ven dependen del perfil con el que se abre la pantalla, uno solo: quien es a la vez jefe de estudios y solicitante no ve los de su otro papel | Al abrir, el servidor dice qué botones puede pulsar quien mira, con las mismas comprobaciones que hace al pulsarlos | Que nadie se quede sin su botón ni vea uno que le va a fallar |
| 18 | En la justificación, quien tramita abre los datos de una solicitud telemática ajena con los campos editables y sin ningún botón | De solo lectura y con «Salir», que sale siempre que no se puede hacer otra cosa | Lo cambia el test `t-015` |
| 19 | «La solicitud está pendiente de que el profesor la firme y la presente»; «La resolución está pendiente de la firma del director» | «Falta firmar la solicitud»; «Falta que el director firme la resolución» | Un texto para todo documento, sin concordancias que fallen. Dice quién falta, menos si es el interesado; el aviso de antes de firmar sigue recordando el certificado y el programa de firma |
| 20 | Lo que se decide por el camino (el resultado de la verificación, la decisión, los motivos) se ve en el estado en el que se rellena y, según el trámite, en los finales | El centro lo ve además en todos los estados siguientes, en un recuadro «Tramitación» que al interesado no se le pinta | Quien sigue el expediente sabe qué se ha decidido ya |
| 21 | En la **justificación** en papel, cualquiera de la unidad tramitadora puede adjuntar el escaneado de una solicitud que abrió otro (`CONTINUAR`); los datos, después, solo los puede guardar quien la abrió | Las dos cosas, solo quien la abrió, como ya era en la anulación | Con el paso siguiente reservado a quien la abrió, dejar el primero a los demás no servía para continuarla |
| 22 | Varios campos que el servidor exige no están marcados como obligatorios en la pantalla: el motivo de la falta, el otro motivo y el justificante en la justificación, y el ciclo en la anulación | Lo están, el justificante solo cuando hace falta | El generador compara ahora la pantalla con el servidor |

De la 16 a la 20 y la 22 son de pantalla: el banco no las ve. Las cubren `PantallasTest`, que evalúa las condiciones de los formularios generados para muchas combinaciones de persona y perfil, y la lectura de las vistas.
En el servidor, las dos salidas del banco son idénticas a las de la entrega anterior.

En la justificación, la comparación se descoloca un paso desde que el administrador verifica (en el código de hoy lo consigue y en el nuevo no): a partir de ahí se ha leído paso a paso y no hay ninguna diferencia más.

## Los tres trámites de ejemplo

No tienen con qué compararse, así que se han ejecutado y leído, sin ningún fallo sin declarar:
- **exención**: contrato obligatorio o no según «soy autónomo», alta que se vacía si no lo es, tutor de otro centro o que no es profesor, otro profesor que intenta informar, documento sin firmar rechazado, devolución del director, desistir, arrepentirse, que el tutor no firme y la secretaría lo retome o elija a otro, que secretaría siga sin esperar el desistimiento, inadmisión rechazada y repetida, horas eximidas mayores que las trabajadas, papel y representación rechazados;
- **convalidación**: informe, remisión a otro organismo con aviso y sin notificar el oficio, respuesta recibida que se incorpora sin registrarla de salida y la avisa al interesado, la jefatura de estudios que la incorpora y la secretaría que no puede, una solicitud devuelta que nadie corrige y cierra la oficina, desistir con el director resolviendo, inadmisión en papel y representación;
- **certificado**: pago, devolución del pago, cierre por no pagar con su aviso y sin documento, dos firmas en bandeja, el director se niega tras firmar el secretario, papel.
