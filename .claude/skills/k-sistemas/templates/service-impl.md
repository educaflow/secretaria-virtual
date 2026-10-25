# Plantilla de `*ServiceImpl`

## Índice

- Plantilla: los cinco bloques (Acciones, Métodos de Validación, AllowProperties, Action Rules, Otras funciones) de `servicios.md` §"Estructura de la implementación"

## Plantilla

```java
package com.educaflow.subsystem.SUBSYSTEM.service.impl;

import com.axelor.db.Repository;
import com.axelor.db.modelservice.DefaultModelService;
import com.axelor.db.modelservice.BusinessMessage;
import com.axelor.db.modelservice.BusinessMessages;
import com.axelor.db.modelservice.AllowProperties;
import com.educaflow.subsystem.SUBSYSTEM.db.MiEntidad;
import com.educaflow.subsystem.SUBSYSTEM.service.MiEntidadService;
import jakarta.inject.Inject;

import java.util.Map;
import java.util.Optional;

public class MiEntidadServiceImpl extends DefaultModelService<MiEntidad> implements MiEntidadService {

    // Repositorios adicionales (NO servicios) se pueden inyectar como campos con @Inject
    @Inject
    OtroRepositorio otroRepositorio;

    // Constructor obligatorio — ModelServiceFactory lo invoca por reflexión
    public MiEntidadServiceImpl(Class<MiEntidad> model, Repository<MiEntidad> repository) {
        super(model, repository);
    }

    @Override
    public MiEntidad update(MiEntidad entidad, MiEntidad entidadOriginal) {
        validateUpdate(entidad, entidadOriginal).ifPresent(BusinessMessages::throwIfInvalid);

        fireActionRule_AsignarCampoCalculado(entidad);
        entidad = repository.save(entidad);   // NUNCA super.update
        fireActionRule_NotificarCambio(entidad);
        return entidad;
    }

    @Override
    public MiEntidad hacerAlgoEspecial(MiEntidad entidad, MiEntidad entidadOriginal) {
        validateHacerAlgoEspecial(entidad, entidadOriginal).ifPresent(BusinessMessages::throwIfInvalid);

        entidad.setEstado(Estado.ESPECIAL);   // cuerpo de la acción: lo que hacerAlgoEspecial ES, inline, nunca en un fireActionRule_
        fireActionRule_AsignarCampoCalculado(entidad);
        entidad = repository.save(entidad);
        fireActionRule_NotificarCambio(entidad);
        return entidad;
    }

    /****************************************************************************************/
    /******************************** Métodos de Validación *********************************/
    /****************************************************************************************/

    @Override
    public Optional<BusinessMessages> validateHacerAlgoEspecial(MiEntidad entidad, MiEntidad entidadOriginal) {
        BusinessMessages messages = new BusinessMessages();

        if (entidad.getCampoA() == null) {
            messages.add(new BusinessMessage("campoA", "Es requerido"));
        }
        if (entidad.getCampoB() != null && entidad.getCampoB().isBlank()) {
            messages.add(new BusinessMessage("campoB", "No puede estar vacío"));
        }

        return messages.isValid() ? Optional.empty() : Optional.of(messages);
    }

    /**************************************************************************************/
    /********************************   AllowProperties   *********************************/
    /**************************************************************************************/

    @Override
    public AllowProperties allowPropertiesHacerAlgoEspecial() {
        return AllowProperties.createAllowProperties(Map.of("campoA", Map.of(), "campoB", Map.of()));
    }

    /*************************************************************************************/
    /********************************    Action Rules    *********************************/
    /*************************************************************************************/

    private void fireActionRule_AsignarCampoCalculado(MiEntidad entidad) {
        // efecto secundario: asignar un valor derivado de otros campos
    }

    private void fireActionRule_NotificarCambio(MiEntidad entidad) {
        // efecto secundario: notificar tras persistir
    }

    /*************************************************************************************/
    /********************************    Otras funciones    ******************************/
    /*************************************************************************************/

    private String formatearCampoX(MiEntidad entidad) {
        // helper interno: ni validación ni regla de negocio
        return entidad.getCampoX() == null ? "" : entidad.getCampoX().trim().toUpperCase();
    }

    private boolean cumpleCondicionTecnica(MiEntidad entidad) {
        // otro helper interno
        return entidad.getCampoY() != null;
    }
}
```
