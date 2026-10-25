# Vistas de referencia: fichero `Ref-{Entidad}.xml`

Las vistas de referencia **MUST** ir en un fichero separado `views/Ref-{Entidad}.xml`; grid y form comparten contexto, así que hay **un solo** `<?sv-view?>`:

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<object-views xmlns="http://axelor.com/xml/ns/object-views" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://axelor.com/xml/ns/object-views https://axelor.com/xml/ns/object-views/object-views_8.1.xsd">

    <?sv-view?>
    <grid name="subsysSistemaEducativo.Ref@Ciclo-grid" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo" title="" orderBy="name" editable="false" edit-icon="false" x-selector="none" canNew="false" canEdit="false" canDelete="false" canSave="false" canViewOnClick="true">
        <field name="name"/>
        <field name="familiaProfesional"/>
    </grid>

    <form name="subsysSistemaEducativo.Ref@Ciclo-form" title="Ciclo" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo" width="large" canAttach="false" canBack="false" canDelete="false" canNew="false" canSave="false" canMore="false">
        <panel name="Ciclo" title="">
            <field name="name" colSpan="6" readonly="true"/>
            <field name="familiaProfesional" colSpan="6" readonly="true"/>
        </panel>
        <panel name="buttons-panel" title="" colSpan="12" showFrame="false">
            <button name="btnCancel" title="Salir" onClick="subsysSistemaEducativo.Ref@Ciclo-btnCancel-action" colSpan="2" colOffset="10" outline="true"/>
        </panel>
    </form>

    <?sv-primary-actions?>
    <action-group name="subsysSistemaEducativo.Ref@Ciclo-btnCancel-action">
        <action name="close"/>
    </action-group>

    <?sv-validations?>

    <?sv-rules?>

    <?sv-remotes?>

</object-views>
```

- ❌ el `Ref@…-grid` y el `Ref@…-form` dentro de `views/Main-Ciclo.xml` (van en su propio `Ref-Ciclo.xml`); un `<?sv-view?>` por vista (grid y form comparten uno solo); `Ref@…-form` sin `buttons-panel` (no hay forma de salir, `VAR-6.1`)
- `Ref@…-grid` respecto al `Main@…-grid`: `canNew="false"`; `canViewOnClick="true"` en lugar de `canEditOnClick="true"` (al hacer clic se abre el `Ref@…-form`); sin `newButtonTitle`, `allowSearchFields`, `canAdvanceSearch` ni `canRefresh`; los canónicos de `VAR-5.1` se mantienen.
- `Ref@…-form`: sin `canBackOnSave` (no es un form de edición); todos los campos con `readonly="true"` (`VAR-5.2`); las cinco PI aunque estén vacías → `SKILL.md` §"Marcadores de bloque y sección (Processing Instructions)".
- `Ref@…-form` MUST llevar un `buttons-panel` con un único botón **Salir** (`btnCancel`, `outline="true"`) que dispare un `action-group` con `<action name="close"/>`; su colocación (`colSpan="2" colOffset="10"`) → `forms.md` §"Botones principales y secundarios".
