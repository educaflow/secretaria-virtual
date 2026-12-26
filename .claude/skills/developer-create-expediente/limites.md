# Lo que no se puede: dilo, no lo inventes

Si la descripción pide algo de esto, escribe lo que sí se puede y **dilo en tu respuesta**. No lo resuelvas con código en `prepara`, ni tocando el marco o lo generado.

- **Un trámite que abre el centro sin que nadie lo solicite** (un disciplinario, una anulación por faltas). No lo escribas con un guion: se programa a mano, como dice el skill `k-tipo-expediente`, y convive con los demás.
- **Que algo pase solo al vencer un plazo** (caducidad, silencio, recordatorios). Un botón que alguien pulsa y que se niega mientras no haya vencido, contando desde que el expediente llegó a ese estado, que es `fechaUltimoEstado` y la pone el motor. No hace falta otro estado para apuntar la fecha:

```kotlin
boton("VENCER_PLAZO", "Ha vencido el plazo", loPulsa = Quien.UNIDAD_TRAMITADORA, soloSi = cuando("han pasado diez días naturales") { it.fechaUltimoEstado != null && hoy() > it.fechaUltimoEstado.toLocalDate().plusDays(10) }) { … }
```

  Vuelve a empezar con cada botón que se pulsa, también con los que lo dejan en el mismo estado (`REASIGNAR`), y si se devuelve y vuelve. Si el plazo no puede empezar de nuevo, o cuenta desde algo anterior, guarda la fecha en un `prepara` del botón que lo abre (en un `alCompletarse` no se puede).

- **Un documento que firma primero el centro y después el interesado** (un contrato, un convenio, un acuerdo de préstamo). El interesado solo firma lo que emite él, y lo firma el primero. Dilo; lo más parecido son dos documentos, el del centro y la aceptación del interesado (`documentoConRegistroDeEntrada`), si a quien lo pide le vale.
- **Dos firmas a la vez**, o «cualquiera de los dos». Se firma en orden.
- **Hacer algo mientras se firma en una bandeja.** La firma pendiente no se puede retirar. Mientras tanto nadie puede desistir, corregir ni cerrar; no se puede cambiar de firmante, aunque lo haya elegido alguien o esté de baja; y si ni firma ni se niega, el expediente se queda ahí y **nadie** lo puede desbloquear desde la aplicación. Si la descripción deja desistir «en cualquier momento», dilo.
- **Que en papel firme el interesado** en la aplicación: se adjunta el escaneado, y lo hace el marco.
- **Dos registros de entrada, o dos de salida, en el mismo clic.** En dos pasos.
- **Avisar a quien no es ni quien la presentó, ni quien tiene el turno, ni un cargo del centro.** Tampoco a la persona interesada, si la presentó otro.
- **Que le llegue algo a quien no ha dado correo ni teléfono.** Pasa en papel, donde el correo es optativo: no se le manda nada y no queda anotado. Con solo el teléfono le llega un SMS corto, sin el documento. Si importa, que la `ayuda` de la oficina le diga que se lo entregue en mano.
- **Comprobar la edad.** La aplicación no guarda la fecha de nacimiento: que el solicitante declare en una casilla que es mayor de edad, y lo comprueba el centro.
- **Una persona interesada sin DNI ni NIE** (un alumno pequeño): `interesado` siempre exige uno válido.
- **Varias personas en el mismo papel** (tres miembros de un tribunal): tres `persona`, uno detrás de otro.
- **Listas de filas** (un módulo por línea): un `texto` largo. Tampoco hay listas que ordenen varios expedientes (un baremo con lista provisional y definitiva).
- **Borrar** un expediente ya registrado (el botón desaparece y el servidor se niega), o pagar en la aplicación.
- **Que otro administrativo siga** una solicitud en papel que se devolvió para subsanar: solo puede quien la registró.
- **Que alguien con acceso no pueda leer un campo.** Lo interno no se le pinta al interesado, pero quien puede abrir el expediente puede leerlo entero por la API: no pongas en él lo que no pueda saber.
