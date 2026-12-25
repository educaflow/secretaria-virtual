---
description: Convierte la anulación de matrícula y la justificación de falta al marco y pone al día sus tests e2e y los guiones de Bombadil.
---

# Fase 2 · Los dos trámites reales

Al acabar, la anulación de matrícula y la justificación de falta están escritas con el marco y hacen lo mismo que antes, salvo lo que dice [`diferencias.md`](tareas/diferencias.md).

- [✅] Copiar los dos trámites convertidos
  Copiar el contenido de `tareas/fase-2/` sobre la raíz del proyecto: 39 ficheros de `alumnos/anulacion_matricula_ciclo_formativo` y `profesores/justificacion_falta_profesorado`. No hay que borrar nada.
  Hecho cuando `./gradlew -q -I src/main/java/com/educaflow/tramites/marco/tramites.gradle generaTramites -Ptipo=<trámite>`, lanzado para `anulacion_matricula_ciclo_formativo` y `justificacion_falta_profesorado`, termina bien y no cambia ningún fichero respecto al anexo.
- [✅] Poner al día los tests e2e
  Ocho tests buscan textos o paneles que cambian: seis en `src/test/e2e/tramites/profesores/justificacion_falta_profesorado/actual/v1/` (`t-001`, `t-015`, `t-016`, `t-017`, `t-018` y `t-021`) y dos en `src/test/e2e/system/ventanilla/` (`t-018` y `t-019`). La tabla de `tareas/fuera-de-tramites.md` §2 dice qué busca cada uno y qué hay ahora. Cambiar también su `.desc.md` si nombra lo que ha cambiado.
  `t-028`, de ventanilla, comprueba que **no** está `panel:datos-profesor-readonly` y ya no comprobaría nada: ahora tiene que buscar `panel:datos-profesor`.
  Cambia lo que se busca, no lo que se comprueba: no quitar ni relajar ninguna aserción. En `t-015`, a jefatura ahora le sale «Salir», y solo ese botón.
  Hecho cuando los nueve pasan con la aplicación arrancada (`just stop build start`).
- [✅] Poner al día los guiones de Bombadil
  En `src/test/bombadil/`: `spec-profesor.ts` (línea 102) busca «Firmar y presentar la solicitud», y `spec-secretario.ts` y `spec-director.ts` (línea 16), la tarea «Firmar la resolución del expediente …». Detalle, en `tareas/fuera-de-tramites.md` §2.
  Hecho cuando los tres textos son los que enseña la aplicación arrancada.
- [✅] Comprobar que todo funciona
  `just stop build start` sin fallos (al preparar el plan, 2030 tests) y `just test-online-slow` con el mismo resultado que antes de la fase, salvo los nueve tests cambiados.
  Es la primera vez que el marco se usa con la aplicación de verdad. Recorrer en el navegador, de principio a fin y con cada usuario, una anulación (solicitud, verificación, resolución, las firmas en la bandeja y el cierre) y una justificación, incluida una vuelta a subsanar y un rechazo de la firma. Mirar que se generan los PDF, que quedan los asientos en el registro y los correos, y que un usuario al que no le toca no ve el botón. Si algo falla en `tramites/marco`, arreglarlo ahí y añadir el test que lo habría visto. Parar con `just stop`.
- [✅] Poner al día la documentación
  Repasar `CLAUDE.md`, `agent_docs/` y `tramites/marco/CLAUDE.md` con lo que se haya cambiado en esta fase al probar la aplicación. Si no se ha cambiado nada, no hay nada que hacer.
