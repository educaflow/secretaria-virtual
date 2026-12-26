# Qué se comprueba y qué no

## Lo que para el generador

El generador y el build paran:
- si algo del guion no casa con el XML, con los campos o con los PDF, o lo rechazaría un test de convenciones del proyecto;
- si una regla, una condición, un `prepara` o un PDF lanza una excepción con los expedientes inventados;
- si es **seguro** que por algún camino se usa algo vacío: a quién le toca o quién firma, el campo de un `segun`, el fichero de un documento, el motivo de una devolución;
- si un estado en el que alguien tiene el turno no tiene ningún botón de la oficina, tampoco la solicitud devuelta que nadie corrige, y no se dice que se acepta; o si un botón tiene un `soloSi` que ahí no se puede cumplir;
- si al negarse un firmante se vuelve a un estado que espera otra firma, o el motivo de una devolución es un campo que se pide donde se devuelve;
- si se cierra sin documento sin decirlo, o se admite papel o representación sin pedir de quién es;
- si la pantalla y el servidor no exigen lo mismo.

Cada mensaje dice qué hacer. Si crees que se equivoca, no lo rodees: dilo. Un «Aviso» no para: léelo.

## Los `OJO`

Cuando no lo puede saber (depende de una condición con palabras, de un `prepara` o de un campo optativo), genera y escribe un `OJO` en `recorrido.txt`, en su estado o al final, en `LO QUE HAY QUE COMPROBAR A MANO`. Resuelve cada uno:
- «puede estar vacío»: mira si de verdad se puede llegar ahí sin ese dato;
- «no le toca ninguna de sus firmas»: las condiciones de las firmas dejan un hueco, «menos de 600» y «más de 600» con 600 justos;
- «compruebe que lo que le llega es para él»: el campo de un aviso lo escribe también alguien del centro, o lo imprime un documento interno. Si puede ser el informe de un tutor, pide otro campo;
- «puede salir en blanco»: el PDF imprime un campo que en ese camino no se ha pedido, el motivo de la denegación por ejemplo;
- «solo puede hacer algo si…»: en los demás casos, quien tiene el turno no tiene ningún botón.

**No cuentes con que el servidor lo pare.** Si falta una persona, una decisión, un fichero o quien firme, se niega con un mensaje y no deja nada a medias, pero ese expediente no puede seguir hasta que se corrija el guion. Si lo que falta es un **texto** (el motivo de una devolución o de un aviso, un campo que imprime un PDF), no se niega nadie: el correo o el documento salen, firmados y registrados, con ese hueco en blanco.

## Lo que no ve nadie

**No** ven lo siguiente, y el expediente se puede quedar parado o salir mal:
- una condición escrita con palabras que en la práctica no se cumple nunca, o un `.cumple` que rechaza siempre o que se contradice con otra regla;
- dos finales o dos plantillas cambiados uno por otro, o un aviso con el motivo que no era: el recorrido los dice, pero no sabe que están mal;
- una comparación al revés (`>` por `<`, `cuando` por `cuandoNo`);
- un `prepara` que pisa lo que ha escrito alguien, o que deja de cumplir el `soloSi` de su propio botón;
- un documento o un dato que se enseña donde todavía no existe: el recuadro sale vacío;
- un campo optativo que tenía que ser obligatorio, si no hace falta para seguir.

## Qué mirar en el recorrido

Tampoco pueden saber lo que decía la descripción. En `recorrido.txt` mira:
- [ ] quién empieza, quién actúa en cada estado y quién firma cada documento;
- [ ] de qué tipo o cargo son las personas que se pueden elegir;
- [ ] a quién va cada aviso, qué lleva detrás y si le vale a quien lo pidió en papel;
- [ ] qué se pide en cada botón, con qué reglas, y qué es optativo o depende de algo (del derecho y no del revés);
- [ ] que dos datos que no pueden coincidir, o van en orden, lo dicen;
- [ ] con qué plantilla se dibuja cada documento, y qué anexos lleva;
- [ ] cada `SIN NINGÚN DOCUMENTO` y cada «sin avisar a nadie»;
- [ ] cada `OJO`;
- [ ] `CAMPOS QUE NO PIDE NINGÚN BOTÓN`: si no los escribe un `prepara` o un `alCrear`, se te ha olvidado pedirlos.

El recorrido no dice quién ve cada dato. Lo que se pide después de la solicitud sale en el recuadro «Tramitación», que ven el centro y las personas elegidas, pero **no quien la presentó**. Él solo lo ve si está en un `final(…)`, en un documento o aviso que le llega, en el motivo de una devolución suya o en un panel de `panelesDeDatos(…)`: no pongas ahí nada interno.

El recorrido dice que hay un `.cumple`, un `cuando("en palabras")`, un `prepara` o un `alCrear`, pero no lo que hace: repásalos en `Tramite.kt`. Los textos de los PDF, en su XML.
