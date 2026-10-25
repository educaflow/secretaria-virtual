---
name: k-scheduler
description: Cómo crear y configurar jobs del scheduler de Axelor (Quartz) en la secretaría virtual: la clase `Job`, su registro como `MetaSchedule` con sus parámetros y las expresiones cron de Quartz. Úsalo cuando haya que crear una tarea programada, un job recurrente o un cron job, programar la ejecución periódica de código Java o configurar una entrada de `MetaSchedule`.
---

# k-scheduler

Describe cómo se crea un job programado (Quartz) y cómo se registra su `MetaSchedule`.
Lo cargan el modelo al implementar una tarea programada y las plantillas del pipeline SDD (`/sdd-designer`, `/sdd-implementer`, `/sdd-debug-with-test-e2e-desc`).

## Índice

1. Habilitar el scheduler
2. Implementar la clase Job
3. Registrar el job en la base de datos
4. Expresiones cron (Quartz)
5. Acceso a parámetros desde el Job
6. Internos de AOP
7. Checklist al crear un nuevo job
- Ejemplos en código existente
- Documentación de referencia

## 1. Habilitar el scheduler

La configuración está en el bloque `quartz.*` de `src/main/resources/axelor-config.properties`, donde `quartz.enable = true` ya está puesto.
**MUST** seguir en `quartz.enable = true`: sin él los jobs no se ejecutan, aunque estén en `MetaSchedule`.

## 2. Implementar la clase Job

Clase que implementa `org.quartz.Job`; los parámetros llegan en el `JobDataMap`.
Va en `<sistema>/job/<Nombre>Job.java` del sistema o subsistema dueño (paquete `com.educaflow.<system|subsystem>.<sistema>.job`, ver `k-sistemas`).

- ✅ `subsystem/notificaciones/job/EnvioCorreosJob.java` — ❌ `subsystem/notificaciones/service/EnvioCorreosJob.java` (fuera de `job/`).

```java
package com.educaflow.subsystem.notificaciones.job;

public class MiTareaJob implements Job {

  @Override
  public void execute(JobExecutionContext context) throws JobExecutionException {
    try {
      String param1 = context.getJobDetail().getJobDataMap().getString("param1");
      Beans.get(MiServicio.class).hacerAlgo(param1);
    } catch (Exception e) {
      throw new JobExecutionException(e);
    }
  }
}
```

### Notas importantes
- Guice instancia el job (AOP registra `GuiceJobFactory`, que lo crea con `Beans.get(jobClass)`), así que valen tanto `@Inject` como `Beans.get(...)`.
- El job corre sin transacción y sin usuario autenticado (`SecurityUtil.getUser()` devuelve `null`, no se aplican permisos): la escritura en BD va en un servicio `@Transactional` o en `JPA.runInTransaction`.
- Lanza `JobExecutionException` para errores: Quartz lo registra, pero no reintenta salvo `setRefireImmediately(true)`.
- Si necesitas patrón "thread separado", revisa `ThreadedJob` y `BatchJob` en `../axelor-open-suite/axelor-base/src/main/java/com/axelor/apps/base/job/`.

## 3. Registrar el job en la base de datos

### A) Vía UI: `Administración → Jobs → Schedules`
Crea un `MetaSchedule` con `name` (único), `job` (FQN de la clase, ej. `com.educaflow.subsystem.notificaciones.job.MiTareaJob`), `cron` (§4), `active = true` y `params` clave→valor (§5).

### B) Vía data-init XML
Carga los registros `MetaSchedule` en la `data-init` del sistema/subsistema dueño del job → `k-datainit`.

## 4. Expresiones cron (Quartz)

Quartz usa **6 o 7 campos**: `seg min hora día mes díaSemana [año]`.
**MUST NOT** usar el cron Unix de 5 campos.

- ✅ `0 0 2 * * ?` (cada día a las 02:00) — ❌ `0 2 * * *` (cron Unix).

Usa `?` en uno de los campos día-mes / día-semana (no se permite definir ambos).

## 5. Acceso a parámetros desde el Job

Los `params` (`MetaScheduleParam`) del `MetaSchedule` llegan como `JobDataMap` (ver el ejemplo de §2).

Para leer el `MetaSchedule` completo (p. ej. campos extra del modelo), usa `com.axelor.meta.db.repo.MetaScheduleRepository`:

```java
String name = context.getJobDetail().getKey().getName();
MetaSchedule schedule = Beans.get(MetaScheduleRepository.class).findByName(name);
```

## 6. Internos de AOP

- Control programático (`init`, `shutdown`, `restart`, `update(MetaSchedule)`, `remove(MetaSchedule)`) → `../axelor-open-platform/axelor-core/src/main/java/com/axelor/quartz/JobRunner.java`.
- Job store persistente y clustering → comentarios del bloque `quartz.*` de `src/main/resources/axelor-config.properties`.

## 7. Checklist al crear un nuevo job

1. `quartz.enable = true` (§1).
2. `<sistema>/job/<Nombre>Job.java` `implements org.quartz.Job`, `execute()` en try/catch → `JobExecutionException` (§2).
3. `MetaSchedule` con `name`, `job` (FQN), `cron`, `active=true` y, si hace falta, `MetaScheduleParam` (§3, §5).
4. Cron Quartz de 6 o 7 campos con `?` en un día (§4).
5. Prueba primero con un cron frecuente (p. ej. `0/30 * * * * ?` cada 30 s) y luego ajústalo.

## Ejemplos en código existente

- `../axelor-open-platform/axelor-core/src/main/java/com/axelor/mail/service/MailFetchJob.java` — job de fetch de correo (en la plataforma).
- Jobs de negocio de Axelor Open Suite en las carpetas `job/` de sus módulos (p. ej. `../axelor-open-suite/axelor-base/src/main/java/com/axelor/apps/base/job/`).

## Documentación de referencia
- `../axelor-open-platform/documentation/modules/dev-guide/pages/modules/scheduler.adoc` — guía oficial.
- `../axelor-open-platform/axelor-core/src/main/java/com/axelor/quartz/` — implementación completa (`JobRunner`, `SchedulerProvider`, factories).
- `../axelor-open-platform/axelor-core/src/main/resources/domains/MetaSchedule.xml` — modelo de `MetaSchedule` y `MetaScheduleParam`.
