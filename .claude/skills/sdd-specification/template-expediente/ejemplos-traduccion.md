# Ejemplo de traducción del enunciado técnico a lenguaje de negocio

> **Ejemplo** (ilustrativo, NO normativo): siete traducciones sobre trámites **inventados**. Lo que se copia es el **tipo** de traducción, nunca los nombres.

| Lo que dice el enunciado | Lo que va en la spec |
|---|---|
| «vive en `TramiteInstance.xml` (`<help>`) y se muestra en un popup» | «es el texto de ayuda que el usuario lee antes de crear el expediente» |
| «el `InitialEventManagerImpl` copia nombre, apellidos y DNI del usuario registrador» | «al crear el expediente, el interesado es la persona que lo crea, con su nombre, sus apellidos y su documento de identidad» |
| «`closed="true"`: sin eventos disponibles» | «el estado cierra el expediente: desde él ya no se puede lanzar ninguna acción» |
| «`serial:` de dos pasos con `FirmaClienteController.firmarDocumento`» | «al pulsar el botón, el usuario firma el documento en su equipo con su certificado digital y a continuación se presenta» |
| «se genera el PDF `documentospdf/autorizacion.xml` en el campo `pdfAutorizacion`» | «se genera el documento de autorización y queda guardado en el expediente» |
| «`showIf` sobre `numeroCuenta` cuando `formaCobro == "TRANSFERENCIA"`» | «el número de cuenta solo se muestra cuando se elige cobrar por transferencia» |
| «regla `FirmaPdf`» | «el sistema comprueba que la firma es válida y que corresponde al documento de identidad de la persona esperada» |
