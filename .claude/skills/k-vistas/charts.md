# Vista `<chart>` — referencia

`<chart>` muestra datos agregados como gráficas.
No está ligada a un modelo de dominio: sus datos vienen de un `<dataset>` (por defecto `type="rpc"`, ver §*Dataset*).
Referencia completa de atributos (`<config>`, `<actions>`): `references/charts.md` (cárgalo si un atributo del `<chart>` no está aquí).

## Índice

- Estructura básica
- Diferencias clave respecto a `<grid>` y `<form>`
- Dataset: SQL, JPQL y RPC (`type="rpc"`)
- Campos de búsqueda (`<search-fields>`)
- `<category>` — eje X
- `<series>` — eje Y / datos
- Tipos de gráfica disponibles
- Atributos del elemento `<chart>`
- Convención de nombres

---

## Estructura básica

```xml
<action-view name="{marcadorMódulo}.{Variante}@{Entidad}-action" title="Título de la pantalla" model="com.educaflow.subsystem.{subsistema}.db.{Entidad}">
    <view type="chart" name="{marcadorMódulo}.{Variante}@{Entidad}-chart"/>
</action-view>

<chart name="{marcadorMódulo}.{Variante}@{Entidad}-chart" title="Título de la gráfica">
    <dataset type="rpc">{marcadorMódulo}.{Variante}@{Entidad}-Remote-{funcion}-action</dataset>
    <category key="_eje_x" type="text" title="Etiqueta eje X"/>
    <series key="_valor" type="bar" title="Etiqueta eje Y"/>
</chart>
```

El `<action-method>`, el controlador y el servicio están en §*Dataset* → *type="rpc"*.

---

## Diferencias clave respecto a `<grid>` y `<form>`

- `model` → `actions.md` §"`<action-view>`".
- La `<view>` del `<action-view>` lleva `type="chart"`, y es la única: **no** lleva `<view type="grid">` ni `<view type="form">` junto al chart.
  Si la pantalla necesita también un grid, se usan dos `<action-view>` separados.

---

## Dataset: SQL, JPQL y RPC

El `<dataset>` admite tres tipos: `sql` y `jpql` (consulta declarativa) y `rpc` (una acción Java devuelve los datos).

**REQUIRED — patrón por defecto del proyecto** (`VAR-11.1`): toda gráfica sigue `chart → <action-method> → servicio` salvo indicación expresa en contrario.

- **MUST** usar `type="rpc"` en el `<dataset>`, apuntando a un `<action-method>`.
- El `<action-method>` llama a un método `@CallMethod` del controlador (→ `actions.md` §"`<action-method>`"), que **MUST** limitarse a delegar en un método de servicio, que es quien obtiene y devuelve los datos.
- **MUST NOT** usar `type="sql"` ni `type="jpql"` salvo que el usuario lo pida de forma expresa.

→ `examples/chart-sql-jpql.md` (cárgalo cuando el usuario pida expresamente una gráfica con SQL o JPQL).

### type="rpc" — datos calculados por una acción Java

El contenido del `<dataset>` **es el nombre de una acción Axelor** (un `<action-method>`), **no** una consulta ni un `FQN.Clase:metodo`.
- ✅ `<dataset type="rpc">subsysNotificaciones.GraficaDia@Correo-Remote-graficaDia-action</dataset>`
- ❌ `<dataset type="rpc">com.educaflow.subsystem.notificaciones.controller.CorreoController:graficaDia</dataset>` (es un `FQN:metodo`, no el nombre de una acción)

Los `search-fields` llegan en el contexto de la petición y el chart pinta lo que la acción pone en `response.setData(...)`.

Reglas del método del controlador:

- Lo que pasa a `actionResponse.setData(...)` (la lista que devuelve el servicio) es una `List<Map<String,Object>>` cuyas claves **MUST** coincidir con los `key` de `<category>`/`<series>` (guion bajo incluido): un alias mal escrito hace que la serie salga vacía sin error.
- El contexto incluye además `__user__`, `__userId__`, `__userCode__`.
- Errores de negocio (p.ej. rango de fechas inválido) → `k-sistemas/controladores.md` §"MUST NOT — usar `actionResponse.setError(String)` para errores de negocio".

**1. Vista del chart** — el `<dataset>` apunta a la acción por su nombre:

```xml
<chart name="subsysNotificaciones.GraficaDia@Correo-chart" title="Correos por estado (por día)" stacked="true">
    <search-fields>
        <field type="date" name="fechaInicial" title="Fecha inicial"/>
        <field type="date" name="fechaFinal" title="Fecha final"/>
    </search-fields>
    <dataset type="rpc">subsysNotificaciones.GraficaDia@Correo-Remote-graficaDia-action</dataset>
    <category key="_intervalo" type="date" title="Día"/>
    <series key="_total" type="bar" title="Correos" groupBy="_estado"/>
</chart>
```

**2. Acción que enlaza el `dataset` con el controlador:**

```xml
<action-method name="subsysNotificaciones.GraficaDia@Correo-Remote-graficaDia-action" model="com.educaflow.subsystem.notificaciones.db.Correo">
    <call class="com.educaflow.subsystem.notificaciones.controller.CorreoController" method="graficaDia"/>
</action-method>
```

**3. Controlador** — lee los `search-fields` con `ActionRequestHelper.getRequestData()` (nunca con cast a `getData().get("context")`, → `k-sistemas/controladores.md`) y delega en el servicio:

```java
public class CorreoController {

    @Inject
    private CorreoChartService correoChartService;

    @CallMethod
    public void graficaDia(ActionRequest actionRequest, ActionResponse actionResponse) {
        Map<String, Object> requestData = new ActionRequestHelper<>(actionRequest).getRequestData();
        actionResponse.setData(correoChartService.graficaDia(requestData.get("fechaInicial"), requestData.get("fechaFinal")));
    }
}
```

**4. Servicio** — convierte los valores del contexto, obtiene los datos y devuelve una fila por punto:

```java
public class CorreoChartServiceImpl implements CorreoChartService {

    @Override
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> graficaDia(Object fechaInicialContexto, Object fechaFinalContexto) {
        String sql = "SELECT DATE_TRUNC('day', n.fecha_creacion) AS _intervalo, n.estado AS _estado, COUNT(*) AS _total FROM notificaciones_correo c JOIN notificaciones_notificacion n ON n.id = c.id WHERE (CAST(:fechaInicial AS date) IS NULL OR n.fecha_creacion >= CAST(:fechaInicial AS date)) AND (CAST(:fechaFinal AS date) IS NULL OR n.fecha_creacion <= CAST(:fechaFinal AS date)) GROUP BY _intervalo, n.estado ORDER BY _intervalo";
        Query query = JPA.em().createNativeQuery(sql);
        query.setParameter("fechaInicial", toDate(fechaInicialContexto));
        query.setParameter("fechaFinal", toDate(fechaFinalContexto));

        List<Object[]> filas = query.getResultList();
        return filas.stream().map(fila -> Map.<String, Object>of("_intervalo", fila[0], "_estado", fila[1], "_total", fila[2])).toList();
    }

    private static LocalDate toDate(Object valor) {
        if (valor == null || "".equals(valor)) return null;
        if (valor instanceof LocalDate fecha) return fecha;
        return LocalDate.parse(valor.toString());
    }
}
```

---

## Campos de búsqueda (`<search-fields>`)

Inputs con los que el usuario filtra la gráfica (→ §"Dataset: SQL, JPQL y RPC"); además de `date`, admite referencias:

```xml
<field type="reference" name="centro" title="Centro" target="com.educaflow.subsystem.common.db.Centro" domain="..." x-required="true"/>
```

---

## `<category>` — eje X

`key` obligatorio en `<category>` y `<series>` (`VAR-11.2`).

| Atributo | Obligatorio | Descripción |
|----------|-------------|-------------|
| `key`    | sí          | Clave de la fila devuelta (en sql/jpql, alias del SELECT) que actúa como eje X |
| `type`   | sí          | Tipo: `text`, `numeric`, `date`, `time`, `month`, `year` |
| `title`  | no          | Etiqueta del eje X |

---

## `<series>` — eje Y / datos

Un solo `<series>` por `<chart>`: el frontend de AOP solo pinta el primero; varias series se obtienen con `groupBy`.

| Atributo    | Obligatorio | Descripción |
|-------------|-------------|-------------|
| `key`       | sí          | Clave de la fila devuelta (en sql/jpql, alias del SELECT) que contiene el valor numérico |
| `type`      | sí          | Tipo de gráfica (→ §*Tipos de gráfica disponibles*) |
| `groupBy`   | no          | Clave por la que agrupar series (una serie por valor distinto) |
| `title`     | no          | Etiqueta del eje Y o de la serie en la leyenda |
| `aggregate` | no          | Función de agregación al renderizar: `sum`, `avg`, etc. |

---

## Tipos de gráfica disponibles

`area`, `bar` (vertical), `hbar` (horizontal), `line`, `pie`, `donut`, `funnel`, `gauge`, `radar`, `scatter` y `text` (valor único como indicador).

---

## Atributos del elemento `<chart>`

Además de `name` y `title`:

| Atributo  | Descripción |
|-----------|-------------|
| `stacked` | `true` para apilar las series en lugar de mostrarlas lado a lado |
| `onInit`  | Acción o lista de acciones separadas por coma que se ejecutan al cargar; recibe el contexto de los `<search-fields>` y puede pre-rellenarlos con un `<action-record>` |

```xml
<chart name="subsysNotificaciones.GraficaDia@Correo-chart" title="Correos por estado (por día)" onInit="subsysNotificaciones.GraficaDia@Correo-onInit-action">
    …
</chart>

<action-group name="subsysNotificaciones.GraficaDia@Correo-onInit-action">
    <action name="subsysNotificaciones.GraficaDia@Correo-set-fechaInicial-inicioAnyo-action"/>
</action-group>

<action-record name="subsysNotificaciones.GraficaDia@Correo-set-fechaInicial-inicioAnyo-action" model="com.educaflow.subsystem.notificaciones.db.Correo">
    <field name="fechaInicial" expr="eval:LocalDate.now(com.educaflow.base.util.Convert.defaultZoneId).withDayOfYear(1)"/>
</action-record>
```

---

## Convención de nombres

Misma convención general del proyecto (→ `SKILL.md` §"Nombre de las vistas y acciones") con sufijo `-chart`:

- **Chart:** `{marcadorMódulo}.{Variante}@{Entidad}-chart` (`subsysNotificaciones.EnviadosPorDia@Correo-chart`)
- **Action-view:** `{marcadorMódulo}.{Variante}@{Entidad}-action`

