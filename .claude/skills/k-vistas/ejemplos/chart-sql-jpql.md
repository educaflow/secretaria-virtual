# Variantes `type="sql"` y `type="jpql"` de `<dataset>`

### type="sql" — consulta directa a la base de datos

Nombres reales de tablas y columnas PostgreSQL.

```xml
<dataset type="sql">
    <![CDATA[
        SELECT
            SUM(self.amount)   AS amount,
            status.name        AS _sale_stage
        FROM
            crm_opportunity self
        INNER JOIN
            crm_opportunity_status AS status ON status.id = self.opportunity_status
        JOIN
            auth_user AS _user ON _user.id = :__user__
        GROUP BY
            status.name, status.sequence
        ORDER BY
            status.sequence
    ]]>
</dataset>
```

### type="jpql" — consulta orientada a objetos

Nombres de entidades y campos JPA; navega relaciones con notación de punto.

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

## Ejemplo completo: barras de correos enviados por día

> Ilustra `type="sql"`; cuándo usar cada tipo → `charts.md` §"Dataset: SQL, JPQL y RPC".

```xml
<action-view name="subsysNotificaciones.EnviadosPorDia@Correo-action" title="Correos enviados por día">
    <view type="chart" name="subsysNotificaciones.EnviadosPorDia@Correo-chart"/>
</action-view>

<chart name="subsysNotificaciones.EnviadosPorDia@Correo-chart" title="Correos enviados por día">
    <search-fields>
        <field type="date" name="fromDate" title="Desde"/>
        <field type="date" name="toDate"   title="Hasta"/>
    </search-fields>
    <dataset type="sql">
        <![CDATA[
            SELECT
                DATE(self.fecha_envio)   AS _dia,
                COUNT(*)                  AS _total
            FROM
                subsys_notificaciones_correo self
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
    <category key="_dia"   type="date" title="Día"/>
    <series   key="_total" type="bar"  title="Correos enviados"/>
</chart>
```
