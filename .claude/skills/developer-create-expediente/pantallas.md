# Las pantallas

Se generan todas. `v1/views.xml` tiene que existir, con el `<form name="exp-<Entidad>-Templates">` aunque esté vacío:

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<object-views xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns="http://axelor.com/xml/ns/object-views" xsi:schemaLocation="http://axelor.com/xml/ns/object-views https://axelor.com/xml/ns/object-views/object-views_8.1.xsd">
    <form name="exp-ExencionFormacionEmpresaV1-Templates" width="large" title="Exención de la formación en empresa" model="com.educaflow.subsystem.expedientes.db.ExencionFormacionEmpresaV1" groups="admins,users">
        <panel name="ciclo" title="Estudios" colSpan="12">
            <field name="ciclo" required="true" colSpan="12" grid-view="subsysSistemaEducativo.Ref@Ciclo-grid" form-view="subsysSistemaEducativo.Ref@Ciclo-form"/>
        </panel>
    </form>
</object-views>
```

Escribe en él un `<panel name="…">` y nómbralo en `panelesDeDatos("…")` solo para:
- una referencia que no sea una persona ni un fichero (un ciclo, un municipio);
- los datos de la persona interesada, si no te vale el común `panelesDeDatos("solicitanteinteresada.persona-interesada")`, que es el de `interesadoConSuContacto()`. Con `admitePapel = true` o `admiteRepresentacion = true` **hay que pedir `interesado`** en la `faseDeEntrada` (en papel, lo que ha entregado alguien no puede quedar a nombre de nadie) y hace falta uno de los dos, con los mismos campos que pide `interesado { … }`. Se copia el común y se le quita o añade. Solo por la web y para sí mismo no hace falta ninguno: el marco enseña de quién es;
- agrupar u ocultar campos de otra manera (`showIf`);
- **enseñarle a alguien un dato que ha escrito otro** o que calcula un `prepara`. Lo que se teclea en la solicitud lo ve todo el mundo, pero lo que se pide después solo lo ve el centro. Para que lo vea el interesado, ponlo en un panel con `readonly="true"` y un `showIf` que diga cuándo se ha escrito. En un texto, una fecha o un enum vale `showIf="motivo!=null"`; un número o un importe sin rellenar vale 0, no `null`: usa lo que se decidió (`showIf="tipoResolucion=='CONCEDER'"`); si basta con que lo vea al final, `final(ESTADO, "texto", null, Expediente::getImporte)`.

Un enum va con `widget="RadioSelect"` y `x-direction="horizontal"` (`"vertical"` con más de cuatro opciones): lo exige un test del proyecto. La ayuda de un campo (`help="…"`) se escribe en `domains.xml`.

Los campos que estén en un panel no se pintan otra vez. El panel sale en todas las pantallas menos en la de adjuntar el escaneado, y de solo lectura donde no se piden sus campos. Los de `v1/views.xml` se nombran tal cual (`"ciclo"`), y los comunes de `tramites/shared`, con su carpeta delante.
