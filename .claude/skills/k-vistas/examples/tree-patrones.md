# Patrones de uso habituales de `<tree>`

## Árbol de dos niveles: agrupador + registros

El nodo raíz agrupa con un `EXISTS` que filtra solo los grupos con hijos; el nodo hijo filtra los registros reales.

```xml
<tree name="sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-tree" title="Trámites disponibles" showHeader="false">

    <column name="name"/>

    <node model="com.educaflow.subsystem.common.db.TipoUsuario" domain="EXISTS (SELECT 1 FROM Tramite t WHERE t.tipoUsuario=self AND t.id IN :_tramiteIds)">
        <field name="tituloTramites" as="name"/>
    </node>

    <node model="com.educaflow.subsystem.expedientes.db.Tramite" domain="self.id IN :_tramiteIds" parent="tipoUsuario" draggable="false" onClick="sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-onClick-action">
        <field name="name" as="name"/>
    </node>

</tree>
```

## Árbol con columnas de botones

→ `tree.md` §"Elemento `<button>` dentro de `<node>`".

```xml
<tree name="sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-tree" title="Trámites disponibles" showHeader="false">

    <column name="name"/>
    <column name="btnAyuda" type="button" title="Ayuda"/>

    <node model="com.educaflow.subsystem.common.db.TipoUsuario" domain="EXISTS (SELECT 1 FROM Tramite t WHERE t.tipoUsuario=self AND t.id IN :_tramiteIds)">
        <field name="tituloTramites" as="name"/>
    </node>

    <node model="com.educaflow.subsystem.expedientes.db.Tramite" domain="self.id IN :_tramiteIds" parent="tipoUsuario" draggable="false" onClick="sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-onClick-action">
        <field name="name" as="name"/>
        <button name="btnAyuda" onClick="sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-btnAyuda-action" icon="help" help="Descripción del trámite"/>
    </node>

</tree>
```

## Árbol con parámetros de búsqueda (desde dashboard)

Parámetros de `<search-fields>` y `<context>` → `tree.md` §"Integración con `<action-view>`".
Su `onClick="subsysTramitador-event-view-action"` es la acción global del motor de tramitación, no un `<action-group>`, y su `name` lleva `-buscar-` (por plantilla sería `…PruebaSearch@Expediente-tree`): **MUST NOT** tomarse ninguno como plantilla (→ `tree.md` §"Convención de nombres").
Tampoco su filtro de los `domain` por los centros del usuario (`CentroUsuario … :esAdministrador`): `system/ventanilla` **MUST NOT** filtrar por ellos (→ `CLAUDE.md` §"La aplicación").

```xml
<tree name="sysVentanilla.PruebaSearch@Expediente-buscar-tree" title="Expedientes">

    <column name="name" title="Nombre"/>
    <column name="numeroExpediente" width="100px" title="Número Expediente"/>
    <column name="createdBy" width="200px" title="Creado por"/>
    <column name="namePhase" width="15%" title="Fase"/>
    <column name="nameState" width="30%" title="Estado"/>
    <column name="fechaUltimoEstado" type="date" width="100px" title="Fecha"/>

    <node model="com.educaflow.subsystem.expedientes.db.Tramite" domain="EXISTS (SELECT 1 FROM Expediente e WHERE e.abierto=:estado and ((:anyo is null) OR (:anyo=0) OR (YEAR(e.fechaUltimoEstado)=:anyo)) AND (e.centro.id IN (SELECT cu.centro.id FROM CentroUsuario cu WHERE cu.usuario.id = :usuarioId) OR :esAdministrador = true) AND e.tipoExpediente.tramite=self)">
        <field name="name" as="name"/>
    </node>

    <node model="com.educaflow.subsystem.expedientes.db.Expediente" domain="(self.abierto=:estado) and ((:anyo is null) OR (:anyo=0) OR (YEAR(self.fechaUltimoEstado)=:anyo)) and (self.centro.id IN (SELECT cu.centro.id FROM CentroUsuario cu WHERE cu.usuario.id = :usuarioId) OR :esAdministrador = true)" parent="tipoExpediente.tramite" draggable="false" onClick="subsysTramitador-event-view-action">
        <field name="name"/>
        <field name="numeroExpediente"/>
        <field name="createdBy"/>
        <field name="namePhase"/>
        <field name="nameState"/>
        <field name="fechaUltimoEstado"/>
    </node>

</tree>
```
