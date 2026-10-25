# Variantes `type="sql"` y `type="jpql"` de `<dataset>`

## Parámetros del dataset (sql/jpql)

Se pasan con `:nombreParam`.
Los personalizados vienen de los `<search-fields>` o del contexto del `<action-view>`; los del sistema:
- `:__user__` — ID del usuario autenticado (SQL) / objeto User (JPQL)
- `:__group__` — ID del grupo del usuario
- `:__date__` — fecha actual
- `:id` — ID del registro padre cuando la gráfica se embebe en un formulario (ej. `self.timesheet.id = :id`)
- `:_id` — variante de `:id` en algunos contextos (ej. `self.forecastRecap.id = :_id`)


## type="jpql" — consulta orientada a objetos

Nombres de entidades y campos JPA.

```xml
<dataset type="jpql">
    <![CDATA[
        SELECT
            SUM(self.totalAmount) AS amount,
            MONTH(self.orderDate) AS month
        FROM
            Order self
        WHERE
            YEAR(self.orderDate) = YEAR(current_date)
            AND self.orderDate > :fromDateTime
        GROUP BY
            MONTH(self.orderDate)
        ORDER BY
            month
    ]]>
</dataset>
```

## type="sql" — consulta directa a la base de datos (ejemplo completo: correos enviados por día)

Nombres reales de tablas y columnas PostgreSQL.
Cuándo usar cada tipo → `charts.md` §"Dataset: SQL, JPQL y RPC".

```xml
<action-view name="subsysNotificaciones.EnviadosPorDia@Correo-action" title="Correos enviados por día" model="com.educaflow.subsystem.notificaciones.db.Correo">
    <view type="chart" name="subsysNotificaciones.EnviadosPorDia@Correo-chart"/>
</action-view>

<chart name="subsysNotificaciones.EnviadosPorDia@Correo-chart" title="Correos enviados por día">
    <search-fields>
        <field type="date" name="fromDate" title="Desde"/>
        <field type="date" name="toDate" title="Hasta"/>
    </search-fields>
    <dataset type="sql">
        <![CDATA[
            SELECT
                DATE(self.fecha_envio) AS _dia,
                COUNT(*) AS _total
            FROM
                notificaciones_correo c
            JOIN
                notificaciones_notificacion self ON self.id = c.id
            JOIN
                auth_user AS _user ON _user.id = :__user__
            WHERE
                (:fromDate IS NULL OR self.fecha_envio >= :fromDate)
                AND (:toDate IS NULL OR self.fecha_envio <= :toDate)
            GROUP BY
                DATE(self.fecha_envio)
            ORDER BY
                _dia
        ]]>
    </dataset>
    <category key="_dia" type="date" title="Día"/>
    <series key="_total" type="bar" title="Correos enviados"/>
</chart>
```
