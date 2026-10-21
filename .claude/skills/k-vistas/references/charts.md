# Chart View

The chart view shows data as 2D graphs and is powered by [Apache ECharts](https://echarts.apache.org/).

```xml
<chart name="chart.sales.per.month" title="Sales per month"> <!-- 1 -->
  <search-fields> <!-- 2 -->
     <field type="datetime" name="fromDateTime" title="From Date"/>
     <field type="datetime" name="toDateTime" title="To Date"/>
  </search-fields>
  <dataset type="jpql"> <!-- 3 -->
  <![CDATA[
  SELECT
      SUM(self.totalAmount) AS amount,
      MONTH(self.orderDate) AS month,
      _customer.fullName AS customer
  FROM
      Order self
  LEFT JOIN
      self.customer AS _customer
  WHERE
      YEAR(self.orderDate) = YEAR(current_date)
      AND self.orderDate > :fromDateTime
      AND self.orderDate < :toDateTime
  GROUP BY
      _customer,
      MONTH(self.orderDate)
  ORDER BY
      month
  ]]>
  </dataset>
  <category key="month" type="month"/> <!-- 4 -->
  <series key="amount" groupBy="customer" type="bar"/> <!-- 5 -->
</chart>
```

1. chart view
2. search fields (the input values can be used as query params)
3. data source (jpql, sql or rpc)
4. category axis
5. series

The chart view is not bound to any object: it depends on the dataset (JPQL/SQL query or rpc method call).
The optional `<search-fields>` provide query parameter values or context for the rpc calls.

## Chart types

Supported `type` values and the attributes of `<chart>`, `<category>` and `<series>` → `charts.md` §"Tipos de gráfica disponibles", §"Atributos del elemento `<chart>`", §"`<category>` — eje X" and §"`<series>` — eje Y / datos".

Specific to this reference:

- `<series>` - for the moment only one series is allowed
- `<config>` - custom configuration data: `name` (configuration item) and `value`
- `<actions>` - add actions on chart menu

## Config

Config values may not apply to all chart types. Most important:

- `width` / `height` - size of the chart
- `xFormat` - custom x-axis format, like `MM-YYYY` or `DD/MM/YYYY`
- `percent` - used with pie chart, show labels in percent
- `colors` - base colors for charts, each color is used to provide 4 gradient shades
- `shades` - number of gradient shades used for colors
- `hideLegend` - show/hide the legend
- `axisScale` - used with radar chart, define the axis scales:
  - `fixed` : one fixed scale for all axis, given by the `max` config
  - `distinct` : a distinct scale per axis, based on the series values (default)
  - `unique` : one scale for all axis, based on the series values
- `min/max` - used with gauge and radar chart (max support), minimum and maximum values
- `onClick` - call specified action with clicked data in context

## Colors

`colors` is either a pre-defined palette name (`material`, `roma`, `chartjs` or `macarons`) or a comma-separated list of named and/or hex colors.
`shades` (greater than `1`) generates a smooth range of variations of each color by adjusting the brightness.

```xml
<chart ...>
  ...
  ...
  <!-- named and/or colors -->
  <config name="colors" value="red,green" />
  <config name="colors" value="#f44336,#4caf50" />
  <config name="colors" value="#f44336,green" />

  <!-- or pre-defined palette name -->
  <config name="colors" value="roma" />

  <!-- with custom shades -->
  <config name="shades" value="10" />

</chart>
```

## Actions

Actions on the chart menu (gear icon on the top right):

```xml
<chart ...>
  ...
  <actions>
    <action name="myBtn1" title="Act1" action="com.axelor.Hello:myAction1"/>
    <action name="myBtn2" title="Act2" action="some-action2"/>
  </actions>
</chart>
```

- `name` : name of the action
- `title` : title of the button displayed on chart menu
- `action` : action to execute

`<actions>` must have at least one `<action>`.
The action gets in context the chart name (`_chart`), its dataset (`_data`), the dashlet action (`_domainAction`), the parent context (`_parent`), the `<search-fields>` values and the signal (`_signal`, the action name):

```json
{
  "_chart": "chart.sales.per.month.pie",
  "_data": [{...}, ...],
  "_domainAction": "chart:chart.sales.per.month.pie",
  "_parent": {...},
  "fromDate": "2022-04-20",
  "_signal": "myBtn1"
}
```
