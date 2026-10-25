# Plantilla de `*Controller`

## Índice

- Plantilla: acción, `validate<Operacion>` y los headers de bloque de `controladores.md` §"ActionRequestHelper y ActionResponseHelper" › "Orden de los métodos"

## Plantilla

```java
package com.educaflow.{layer}.{nombre}.controller;

import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.meta.CallMethod;
import com.axelor.rpc.ActionRequest;
import com.axelor.rpc.ActionResponse;
import com.educaflow.base.infrastructure.axelorhelper.ActionRequestHelper;
import com.educaflow.base.infrastructure.axelorhelper.ActionResponseHelper;
import com.axelor.db.modelservice.BusinessMessages;
import com.educaflow.{layer}.{nombre}.db.MiEntidad;
import com.educaflow.{layer}.{nombre}.service.MiEntidadService;
import com.google.inject.Inject;
import com.google.inject.persist.Transactional;

import java.util.Optional;

public class MiEntidadController {

    @Inject
    private ModelServiceFactory modelServiceFactory;

    @CallMethod
    @Transactional
    public void hacerAlgoEspecial(ActionRequest actionRequest, ActionResponse actionResponse) {
        final MiEntidadService miEntidadService = (MiEntidadService) modelServiceFactory.resolve(MiEntidad.class);

        ActionRequestHelper<MiEntidad> actionRequestHelper = new ActionRequestHelper(actionRequest, MiEntidad.class);

        MiEntidad entidadOriginal = actionRequestHelper.getOriginalModel();
        MiEntidad entidad = actionRequestHelper.getModel(miEntidadService.allowPropertiesHacerAlgoEspecial());

        miEntidadService.hacerAlgoEspecial(entidad, entidadOriginal);

        actionResponse.setSignal("force-back", null);
    }

    /**************************************************************************************/
    /****************************** Acciones de Validaciones ******************************/
    /**************************************************************************************/

    @CallMethod
    public void validateHacerAlgoEspecial(ActionRequest actionRequest, ActionResponse actionResponse) {
        final MiEntidadService miEntidadService = (MiEntidadService) modelServiceFactory.resolve(MiEntidad.class);

        ActionRequestHelper<MiEntidad> actionRequestHelper = new ActionRequestHelper(actionRequest, MiEntidad.class);
        ActionResponseHelper actionResponseHelper = new ActionResponseHelper(actionResponse);

        MiEntidad entidadOriginal = actionRequestHelper.getOriginalModel();
        MiEntidad entidad = actionRequestHelper.getModel(miEntidadService.allowPropertiesHacerAlgoEspecial());

        Optional<BusinessMessages> validationResult = miEntidadService.validateHacerAlgoEspecial(entidad, entidadOriginal);
        if (validationResult.isPresent()) {
            actionResponseHelper.doResponseBusinessMessagesAsError(validationResult.get());
        }
    }

    /******************************************************************************/
    /****************************** Métodos privados ******************************/
    /******************************************************************************/

}
```
