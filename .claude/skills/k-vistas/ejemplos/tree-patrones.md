# Patrones de uso habituales de `<tree>`

### Árbol de dos niveles: agrupador + registros

El nodo raíz agrupa con un `EXISTS` que filtra solo los grupos con hijos; el nodo hijo filtra los registros reales.

```xml
<tree name="subsysExpedientes.Expediente@Esperando-tree" title="Expedientes">

    <column name="name"/>
    <column name="numeroExpediente" width="100px" title="Número Expediente"/>
    <column name="nameState" width="30%" title="Estado"/>
    <column name="fechaUltimoEstado" type="date" width="100px" title="Fecha"/>

    <node model="com.educaflow.subsystem.expedientes.db.Tramite" domain="EXISTS (SELECT 1 FROM Expediente e WHERE e.abierto=true AND e.tipoExpediente.tramite=self)">
        <field name="name" as="name"/>
    </node>

    <node model="com.educaflow.subsystem.expedientes.db.Expediente" domain="abierto=true" parent="tipoExpediente.tramite" draggable="false" onClick="subsysTramitador-event-view-action">
        <field name="name"/>
        <field name="numeroExpediente"/>
        <field name="nameState"/>
        <field name="fechaUltimoEstado"/>
    </node>

</tree>
```

### Árbol con columnas de botones

→ `tree.md` §"Elemento `<button>` dentro de `<node>`".

```xml
<tree name="sysTramites-nuevo-tree" title="Trámites disponibles" showHeader="false">

    <column name="name"/>
    <column name="nuevo" type="button" title="Nuevo expediente"/>
    <column name="ayuda" type="button" title="Ayuda"/>

    <!-- Agrupador por el tipo de usuario al que va dirigido el trámite -->
    <node model="com.educaflow.subsystem.common.db.TipoUsuario" domain="EXISTS (SELECT 1 FROM Tramite t WHERE t.tipoUsuario=self)">
        <field name="tituloTramites" as="name"/>
    </node>

    <node model="com.educaflow.subsystem.expedientes.db.Tramite" parent="tipoUsuario" draggable="false" onClick="subsysExpedientes.Main@ContextoTramitacion-action">
        <field name="name" as="name"/>
        <button name="ayuda" onClick="sysTramites-mostrar-ayuda-action" icon="help" help="Descripción del trámite"/>
    </node>

</tree>
```

### Árbol con parámetros de búsqueda (desde dashboard)

Parámetros de `<search-fields>` → `tree.md` §"Integración con `<action-view>`".

```xml
<tree name="subsysExpedientes.Expediente@Buscar-tree" title="Expedientes">

    <column name="name" title="Nombre"/>
    <column name="numeroExpediente" width="100px" title="Número"/>
    <column name="fechaUltimoEstado" type="date" width="100px" title="Fecha"/>

    <node model="com.educaflow.subsystem.expedientes.db.Tramite" domain="EXISTS (SELECT 1 FROM Expediente e WHERE e.abierto=:estado AND ((:anyo is null) OR (:anyo=0) OR (YEAR(e.fechaUltimoEstado)=:anyo)) AND e.tipoExpediente.tramite=self)">
        <field name="name" as="name"/>
    </node>

    <node model="com.educaflow.subsystem.expedientes.db.Expediente" domain="(self.abierto=:estado) AND ((:anyo is null) OR (:anyo=0) OR (YEAR(self.fechaUltimoEstado)=:anyo))" parent="tipoExpediente.tramite" draggable="false" onClick="subsysTramitador-event-view-action">
        <field name="name"/>
        <field name="numeroExpediente"/>
        <field name="fechaUltimoEstado"/>
    </node>

</tree>
```
