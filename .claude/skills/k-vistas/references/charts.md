# Chart View

The chart view shows data as 2D graphs and is powered by [Apache ECharts](https://echarts.apache.org/).

## Índice

- Chart types
- Config
- Colors
- Actions

```xml
<chart name="chart.sales.per.month" title="Sales per month">
  <search-fields>
     <field type="datetime" name="fromDateTime" title="From Date"/>
     <field type="datetime" name="toDateTime" title="To Date"/>
  </search-fields>
  <dataset type="jpql">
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
  <category key="month" type="month"/>
  <series key="amount" groupBy="customer" type="bar"/>
</chart>
```

`<search-fields>` values can be used as query params; the `<dataset>` type is `jpql`, `sql` or `rpc`.
The chart view is not bound to any object: it depends on the dataset; the optional `<search-fields>` also give context to rpc calls.

## Chart types

Supported `type` values and the attributes of `<chart>`, `<category>` and `<series>` → `charts.md` §"Tipos de gráfica disponibles", §"Atributos del elemento `<chart>`", §"`<category>` — eje X" and §"`<series>` — eje Y / datos".

- `<config>` - custom configuration data: `name` (configuration item) and `value`
- `<actions>` - add actions on chart menu

## Config

Not all config values apply to every chart type:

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
  <config name="colors" value="#f44336,green" /> <!-- or a palette name: value="roma" -->
  <config name="shades" value="10" />
</chart>
```

## Actions

Actions on the chart menu (gear icon):

```xml
<chart ...>
  ...
  <actions>
    <action name="myBtn1" title="Act1" action="com.axelor.Hello:myAction1"/>
    <action name="myBtn2" title="Act2" action="some-action2"/>
  </actions>
</chart>
```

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
