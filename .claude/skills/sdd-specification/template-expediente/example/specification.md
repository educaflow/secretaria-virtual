---
type: specification
template: expediente
---

# Objetivo

Permitir que un alumno pida prestado un equipo informático del centro, que la jefatura de estudios valore la petición y que, si se concede, quede constancia de la entrega del equipo.

# El trámite

- **Nombre visible:** Préstamo de equipo informático
- **A qué colectivo va dirigido:** alumnado — es la categoría bajo la que el alumno lo encuentra en la lista de trámites.
- **Quién puede iniciarlo:** cualquier alumno del centro.
- **Para qué sirve:** el centro presta portátiles y tabletas al alumnado que no dispone de equipo propio para trabajar en casa. Este trámite recoge la petición, la somete a la valoración de la jefatura de estudios y, cuando se concede, deja constancia firmada de qué equipo se entregó y en qué estado.
- **Texto de ayuda que ve el usuario antes de empezar:**

  > Con este trámite puedes pedir prestado un portátil o una tableta del centro para el curso actual. Antes de empezar, ten preparado un documento que acredite tu situación (por ejemplo, el informe de tu tutor o el justificante de la avería de tu equipo). Al terminar de rellenar la petición tendrás que firmarla con tu certificado digital desde tu propio ordenador, así que necesitarás tenerlo instalado. Una vez presentada, la jefatura de estudios la valorará y recibirás la respuesta en este mismo expediente. Si te la conceden, tendrás que pasar por la secretaría del centro a recoger el equipo.

- **Versión:** la primera versión del trámite.

# Actores y perfiles

| Perfil | Qué papel juega en este trámite | Quién lo ostenta |
|---|---|---|
| CREADOR | Pide el préstamo: rellena los datos, firma la petición y la presenta. | El tipo de usuario Alumno. |
| TRAMITADOR | Valora la petición: la concede, la deniega o pide que se corrija. | El cargo Jefes de estudio. |
| SECRETARIO | Entrega el equipo y deja constancia de qué se entregó y en qué estado. | El cargo Administrativas. |

El perfil SECRETARIO de este trámite lo ostenta el cargo Administrativas, no el cargo Secretario del centro: son cosas distintas.

Además de los perfiles anteriores, cualquier otro usuario con acceso al expediente (el propio alumno cuando no tiene el turno, o el equipo directivo) lo ve en solo consulta, con un único botón «Salir».

# Historias de usuario

## HU-001 — Como Alumno quiero pedir prestado un equipo informático para poder trabajar en casa

- ESC-001 — Petición completa y presentada:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. El sistema muestra el texto de ayuda del trámite.
  5. Pulsa crear un expediente nuevo.
  6. El sistema abre el expediente en el estado SOLICITUD / DATOS_PETICION y muestra el curso académico en vigor y sus datos personales ya rellenos.
  7. Elige el equipo solicitado «Portátil», el motivo «No dispongo de equipo en casa», la fecha prevista de devolución del 30 de junio del curso académico en vigor y adjunta el fichero «informe-tutor.pdf».
  8. Pulsa «Siguiente».
  9. El sistema genera el documento de solicitud, lo muestra incrustado en la pantalla y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.
  10. Pulsa «Firmar y presentar» y confirma el aviso «Una vez presentada la petición no podrá modificarla».
  11. Firma el documento en su propio equipo con su certificado digital.
  12. El sistema deja constancia de la entrada de la solicitud, guarda el justificante de presentación y el expediente queda en VALORACION / PENDIENTE_VALORACION.

- ESC-002 — Se intenta continuar sin adjuntar el documento acreditativo:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Elige el equipo solicitado «Tableta», el motivo «Avería de mi equipo» y la fecha prevista de devolución del 30 de junio del curso académico en vigor, y no adjunta ningún fichero.
  6. Pulsa «Siguiente».
  7. El sistema muestra «Debe adjuntar el documento que acredita su situación» y el expediente sigue en SOLICITUD / DATOS_PETICION.

- ESC-003 — Se elige el motivo «Otros» sin explicarlo:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Elige el equipo solicitado «Portátil» y el motivo «Otros», deja vacía la explicación, rellena la fecha prevista de devolución del 30 de junio del curso académico en vigor y adjunta el fichero «informe-tutor.pdf».
  6. Pulsa «Siguiente».
  7. El sistema muestra «Debe explicar el motivo cuando elige «Otros»» y el expediente sigue en SOLICITUD / DATOS_PETICION.

- ESC-004 — Se corrige la petición volviendo atrás antes de presentarla:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Elige el equipo solicitado «Portátil», el motivo «No dispongo de equipo en casa», la fecha prevista de devolución del 30 de junio del curso académico en vigor y adjunta el fichero «informe-tutor.pdf».
  6. Pulsa «Siguiente».
  7. El sistema genera el documento de solicitud y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.
  8. Pulsa «Atrás».
  9. El sistema devuelve el expediente a SOLICITUD / DATOS_PETICION con todos los datos que había introducido.
  10. Cambia el equipo solicitado a «Tableta».
  11. Pulsa «Siguiente».
  12. El sistema vuelve a generar el documento de solicitud, ahora con «Tableta», y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.

- ESC-005 — Se abandona la petición y se borra el expediente:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Pulsa «Borrar el expediente» y confirma el aviso «Se va a eliminar el expediente y no podrá recuperarlo».
  6. El sistema elimina el expediente y vuelve a la lista de trámites.
  7. Abre su lista de expedientes.
  8. El sistema no muestra el expediente borrado.

## HU-002 — Como Jefe de estudios quiero valorar las peticiones de préstamo para repartir los equipos disponibles

- ESC-006 — Se concede el préstamo:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Elige el equipo solicitado «Portátil», el motivo «No dispongo de equipo en casa» y la fecha prevista de devolución del 30 de junio del curso académico en vigor, y adjunta el fichero «informe-tutor.pdf».
  6. Pulsa «Siguiente».
  7. El sistema genera el documento de solicitud y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.
  8. Pulsa «Firmar y presentar» y confirma el aviso «Una vez presentada la petición no podrá modificarla».
  9. Firma el documento en su propio equipo con su certificado digital.
  10. El sistema deja constancia de la entrada y el expediente queda en VALORACION / PENDIENTE_VALORACION.
  11. El alumno cierra sesión.
  12. El jefe de estudios «jefeestudios1@mislata.es» inicia sesión con la contraseña «demo1234».
  13. Abre su lista de expedientes.
  14. Abre el expediente de «Préstamo de equipo informático».
  15. El sistema muestra el expediente en VALORACION / PENDIENTE_VALORACION.
  16. Elige el sentido de la valoración «Conceder el préstamo».
  17. Pulsa «Valorar la petición» y confirma el aviso «Va a resolver la petición y no podrá deshacerlo».
  18. El sistema pasa el expediente a ENTREGA / PENDIENTE_ENTREGA y no genera ningún documento de resolución.

- ESC-007 — Se deniega el préstamo, con y sin motivo:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Elige el equipo solicitado «Tableta», el motivo «Avería de mi equipo» y la fecha prevista de devolución del 30 de junio del curso académico en vigor, y adjunta el fichero «informe-tutor.pdf».
  6. Pulsa «Siguiente».
  7. El sistema genera el documento de solicitud y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.
  8. Pulsa «Firmar y presentar» y confirma el aviso «Una vez presentada la petición no podrá modificarla».
  9. Firma el documento en su propio equipo con su certificado digital.
  10. El sistema deja constancia de la entrada y el expediente queda en VALORACION / PENDIENTE_VALORACION.
  11. El alumno cierra sesión.
  12. El jefe de estudios «jefeestudios1@mislata.es» inicia sesión con la contraseña «demo1234».
  13. Abre su lista de expedientes.
  14. Abre el expediente de «Préstamo de equipo informático».
  15. Elige el sentido de la valoración «Denegar el préstamo» y deja vacío el motivo.
  16. Pulsa «Valorar la petición» y confirma el aviso «Va a resolver la petición y no podrá deshacerlo».
  17. El sistema muestra «Debe indicar el motivo de la denegación» y el expediente sigue en VALORACION / PENDIENTE_VALORACION.
  18. Escribe el motivo «No quedan equipos disponibles este curso».
  19. Vuelve a pulsar «Valorar la petición» y confirma el aviso «Va a resolver la petición y no podrá deshacerlo».
  20. El sistema genera el documento de resolución de denegación firmado por el centro, deja constancia de su salida y el expediente queda en VALORACION / DENEGADO.

- ESC-008 — Se pide al alumno que corrija su petición:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Elige el equipo solicitado «Portátil», el motivo «Otros» con la explicación «Comparto el ordenador con mis hermanos» y la fecha prevista de devolución del 30 de junio del curso académico en vigor, y adjunta el fichero «informe-tutor.pdf».
  6. Pulsa «Siguiente».
  7. El sistema genera el documento de solicitud y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.
  8. Pulsa «Firmar y presentar» y confirma el aviso «Una vez presentada la petición no podrá modificarla».
  9. Firma el documento en su propio equipo con su certificado digital.
  10. El sistema deja constancia de la entrada y el expediente queda en VALORACION / PENDIENTE_VALORACION.
  11. El alumno cierra sesión.
  12. El jefe de estudios «jefeestudios1@mislata.es» inicia sesión con la contraseña «demo1234».
  13. Abre su lista de expedientes.
  14. Abre el expediente de «Préstamo de equipo informático».
  15. Elige el sentido de la valoración «Pedir que se corrija» y escribe en qué hay que corregir «Adjunte el informe de su tutor, el documento aportado no lo acredita».
  16. Pulsa «Valorar la petición» y confirma el aviso «Va a resolver la petición y no podrá deshacerlo».
  17. El sistema devuelve el expediente a SOLICITUD / DATOS_PETICION.
  18. El jefe de estudios cierra sesión.
  19. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  20. Abre su lista de expedientes.
  21. Abre el expediente de «Préstamo de equipo informático».
  22. El sistema muestra, en solo lectura, el texto «Adjunte el informe de su tutor, el documento aportado no lo acredita» y le deja volver a rellenar la petición.

## HU-003 — Como Administrativa quiero registrar la entrega del equipo para que quede constancia de qué se prestó y en qué estado

- ESC-009 — Se registra la entrega del equipo:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Elige el equipo solicitado «Portátil», el motivo «No dispongo de equipo en casa» y la fecha prevista de devolución del 30 de junio del curso académico en vigor, y adjunta el fichero «informe-tutor.pdf».
  6. Pulsa «Siguiente».
  7. El sistema genera el documento de solicitud y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.
  8. Pulsa «Firmar y presentar» y confirma el aviso «Una vez presentada la petición no podrá modificarla».
  9. Firma el documento en su propio equipo con su certificado digital.
  10. El sistema deja constancia de la entrada y el expediente queda en VALORACION / PENDIENTE_VALORACION.
  11. El alumno cierra sesión.
  12. El jefe de estudios «jefeestudios1@mislata.es» inicia sesión con la contraseña «demo1234».
  13. Abre su lista de expedientes.
  14. Abre el expediente de «Préstamo de equipo informático».
  15. Elige el sentido de la valoración «Conceder el préstamo».
  16. Pulsa «Valorar la petición» y confirma el aviso «Va a resolver la petición y no podrá deshacerlo».
  17. El sistema pasa el expediente a ENTREGA / PENDIENTE_ENTREGA.
  18. El jefe de estudios cierra sesión.
  19. La administrativa «administrativo1@mislata.es» inicia sesión con la contraseña «demo1234».
  20. Abre su lista de expedientes.
  21. Abre el expediente de «Préstamo de equipo informático».
  22. El sistema muestra el expediente en ENTREGA / PENDIENTE_ENTREGA.
  23. Rellena el número de inventario del equipo entregado con «INV-2026-0184» y las observaciones con «Equipo en buen estado, con cargador».
  24. Pulsa «Registrar la entrega» y confirma el aviso «Va a dar por entregado el equipo y no podrá deshacerlo».
  25. El sistema genera el acta de entrega firmada por el centro y el expediente queda cerrado en ENTREGA / ENTREGADO.

- ESC-010 — Se intenta registrar la entrega sin número de inventario:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Elige el equipo solicitado «Portátil», el motivo «No dispongo de equipo en casa» y la fecha prevista de devolución del 30 de junio del curso académico en vigor, y adjunta el fichero «informe-tutor.pdf».
  6. Pulsa «Siguiente».
  7. El sistema genera el documento de solicitud y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.
  8. Pulsa «Firmar y presentar» y confirma el aviso «Una vez presentada la petición no podrá modificarla».
  9. Firma el documento en su propio equipo con su certificado digital.
  10. El sistema deja constancia de la entrada y el expediente queda en VALORACION / PENDIENTE_VALORACION.
  11. El alumno cierra sesión.
  12. El jefe de estudios «jefeestudios1@mislata.es» inicia sesión con la contraseña «demo1234».
  13. Abre su lista de expedientes.
  14. Abre el expediente de «Préstamo de equipo informático».
  15. Elige el sentido de la valoración «Conceder el préstamo».
  16. Pulsa «Valorar la petición» y confirma el aviso «Va a resolver la petición y no podrá deshacerlo».
  17. El sistema pasa el expediente a ENTREGA / PENDIENTE_ENTREGA.
  18. El jefe de estudios cierra sesión.
  19. La administrativa «administrativo1@mislata.es» inicia sesión con la contraseña «demo1234».
  20. Abre su lista de expedientes.
  21. Abre el expediente de «Préstamo de equipo informático».
  22. Deja vacío el número de inventario del equipo entregado.
  23. Pulsa «Registrar la entrega» y confirma el aviso «Va a dar por entregado el equipo y no podrá deshacerlo».
  24. El sistema muestra «Debe indicar el número de inventario del equipo entregado» y el expediente sigue en ENTREGA / PENDIENTE_ENTREGA.

## HU-004 — Como Alumno quiero consultar mi expediente en cualquier momento para saber en qué punto está mi petición

- ESC-011 — El alumno consulta su expediente mientras se valora:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Pulsa crear un expediente nuevo.
  5. Elige el equipo solicitado «Portátil», el motivo «No dispongo de equipo en casa» y la fecha prevista de devolución del 30 de junio del curso académico en vigor, y adjunta el fichero «informe-tutor.pdf».
  6. Pulsa «Siguiente».
  7. El sistema genera el documento de solicitud y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.
  8. Pulsa «Firmar y presentar» y confirma el aviso «Una vez presentada la petición no podrá modificarla».
  9. Firma el documento en su propio equipo con su certificado digital.
  10. El sistema deja constancia de la entrada y el expediente queda en VALORACION / PENDIENTE_VALORACION.
  11. Abre de nuevo su lista de expedientes.
  12. Abre el expediente de «Préstamo de equipo informático».
  13. El sistema lo muestra en solo lectura, con la fase «Valoración de la jefatura de estudios» y el estado «Pendiente de valoración» en la cabecera, con el justificante de presentación a la vista y con un único botón «Salir».
  14. Pulsa «Salir».
  15. El sistema vuelve a la lista sin cambiar nada.

- ESC-012 — Un jefe de estudios de otro centro no ve el expediente:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre la lista de trámites disponibles.
  3. Elige «Préstamo de equipo informático».
  4. Elige el centro «CIPFP Mislata».
  5. Pulsa crear un expediente nuevo.
  6. Elige el equipo solicitado «Portátil», el motivo «No dispongo de equipo en casa» y la fecha prevista de devolución del 30 de junio del curso académico en vigor, y adjunta el fichero «informe-tutor.pdf».
  7. Pulsa «Siguiente».
  8. El sistema genera el documento de solicitud y el expediente queda en SOLICITUD / PENDIENTE_FIRMA.
  9. Pulsa «Firmar y presentar» y confirma el aviso «Una vez presentada la petición no podrá modificarla».
  10. Firma el documento en su propio equipo con su certificado digital.
  11. El sistema deja constancia de la entrada y el expediente queda en VALORACION / PENDIENTE_VALORACION.
  12. El alumno cierra sesión.
  13. El jefe de estudios «jefeestudios1@batoi.es», del centro «CIPFP Batoi», inicia sesión con la contraseña «demo1234».
  14. Abre su lista de expedientes.
  15. El sistema no le muestra ese expediente entre los pendientes de valorar.

# Fases y estados

- **Estado en el que nace el expediente:** SOLICITUD / DATOS_PETICION
- **Estados que cierran el expediente:** VALORACION / DENEGADO y ENTREGA / ENTREGADO
- **Desde qué estado se puede borrar el expediente:** SOLICITUD / DATOS_PETICION, y solo el perfil CREADOR

El ciclo de vida completo —fases, estados, acciones, comprobaciones, efectos y transiciones— está en [estados.md](./estados.md).

| Fase | Título que ve el usuario | Estados | Pantallas |
|---|---|---|---|
| SOLICITUD | Solicitud del préstamo | DATOS_PETICION, PENDIENTE_FIRMA | [pantallas-solicitud.md](./pantallas-solicitud.md) |
| VALORACION | Valoración de la jefatura de estudios | PENDIENTE_VALORACION, DENEGADO | [pantallas-valoracion.md](./pantallas-valoracion.md) |
| ENTREGA | Entrega del equipo | PENDIENTE_ENTREGA, ENTREGADO | [pantallas-entrega.md](./pantallas-entrega.md) |

# Pantallas

| Fichero | Fase | Qué pantallas contiene |
|---|---|---|
| [pantallas-solicitud.md](./pantallas-solicitud.md) | SOLICITUD | La pantalla del alumno y la de solo consulta para DATOS_PETICION y para PENDIENTE_FIRMA. |
| [pantallas-valoracion.md](./pantallas-valoracion.md) | VALORACION | La pantalla del jefe de estudios y la de solo consulta para PENDIENTE_VALORACION; la de solo consulta para DENEGADO. |
| [pantallas-entrega.md](./pantallas-entrega.md) | ENTREGA | La pantalla de la administrativa y la de solo consulta para PENDIENTE_ENTREGA; la de solo consulta para ENTREGADO. |

# Documentos

El trámite genera 3 documentos. Su contenido, cuándo se genera cada uno, quién lo firma y si se registra está en [documentos.md](./documentos.md).

# Registros de entrada y salida, y notificaciones

- **Registros de entrada:** uno, al presentar la petición. El documento principal es la solicitud de préstamo firmada por el alumno y va con el documento acreditativo que el alumno adjuntó como anexo.
- **Registros de salida:** uno, al denegar el préstamo. El documento principal es la resolución de denegación firmada por el centro, sin anexos. Si el préstamo se concede o se pide una corrección no se registra ninguna salida.
- **Avisos que se envían:** *(ninguno)* — el alumno se entera del resultado consultando su propio expediente.

# Seguridad

- **Alumno:** crea expedientes de este trámite y ve solo los suyos, en su centro.
- **Exalumno:** ve solo los suyos, en su centro; no puede crear ninguno nuevo.
- **Cargo Jefes de estudio:** ve y valora los expedientes de su centro.
- **Cargo Administrativas:** ve los expedientes de su centro y registra la entrega de los concedidos.
- **Cargo Director y cargo Secretario:** ven los expedientes de su centro, en solo consulta.
- **Supervisor:** ve los expedientes de su centro, en solo consulta.
- **Administrador:** ve los expedientes de todos los centros, en solo consulta.

# Datos iniciales

- **Asignación de perfiles:** el perfil CREADOR al tipo de usuario Alumno, para todo el trámite; el perfil TRAMITADOR al cargo Jefes de estudio, para todo el trámite; el perfil SECRETARIO al cargo Administrativas, para todo el trámite.
- **Categoría del trámite:** la categoría del alumnado, que ya existe.
- **Otros datos maestros que el trámite necesita:** los certificados del centro para las firmas del Director y del Secretario, que ya existen.

# Fuera de alcance

- La devolución del equipo y el control de los préstamos que se retrasan: este trámite termina con la entrega.
- El inventario de equipos disponibles: el número de inventario se teclea a mano, el trámite no consulta ningún catálogo de equipos.
- Los avisos por correo al alumno cuando se resuelve su petición.
- La firma del alumno en el acta de entrega: el acta la firma solo el centro.
