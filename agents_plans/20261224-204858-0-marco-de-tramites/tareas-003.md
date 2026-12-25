---
description: Añade a la aplicación los tres trámites de ejemplo, escritos con el marco.
---

# Fase 3 · Los tres trámites de ejemplo

Al acabar, el alumnado puede presentar en la aplicación el certificado académico, la convalidación de módulos y la exención de la formación en empresa. Sus reglas son inventadas; entran tal cual, por decisión del dueño.

- [✅] Copiar los tres trámites
  Copiar el contenido de `tareas/fase-3/` sobre la raíz del proyecto: 80 ficheros nuevos en `tramites/alumnos/` (`certificado_academico`, `convalidacion_modulos` y `exencion_formacion_empresa`).
  Hecho cuando el generador, lanzado para cada uno, termina bien y no cambia ningún fichero respecto al anexo.
- [✅] Comprobar que todo funciona
  `just stop build start` sin fallos (al preparar el plan, 2030 tests). Los tres tienen que salir en «Nuevo trámite» para un alumno. Recorrer cada uno en el navegador hasta un final, comparando con su `recorrido.txt`: en el certificado, el pago y las dos firmas; en la convalidación, el informe del profesor elegido, que tiene que encontrar el expediente en «Pendientes de mí»; en la exención, desistir. Después, `just test-online-fast` y `just stop`.
- [✅] Poner al día la documentación
  Repasar `CLAUDE.md`, `agent_docs/` y `tramites/marco/CLAUDE.md` con lo que se haya cambiado en esta fase. Si no se ha cambiado nada, no hay nada que hacer.
