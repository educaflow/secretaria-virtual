package com.educaflow.subsystem.firmas.controller;

import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.i18n.I18n;
import com.axelor.meta.CallMethod;
import com.axelor.rpc.ActionRequest;
import com.axelor.rpc.ActionResponse;
import com.educaflow.base.infrastructure.autofirma.AutoFirma;
import com.educaflow.base.infrastructure.pdf.Rectangulo;
import com.axelor.db.modelservice.BusinessMessages;
import com.educaflow.base.infrastructure.axelorhelper.ActionRequestHelper;
import com.educaflow.base.infrastructure.axelorhelper.ActionResponseHelper;
import com.educaflow.subsystem.firmas.db.DocumentoFirma;
import com.educaflow.subsystem.firmas.db.EstadoTareaFirma;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaService;
import com.google.inject.Inject;

import java.util.List;
import java.util.Optional;

public class  TareaFirmaController {

    /** Nombre del campo de vista en el que el firmante teclea la clave (ver views/Pendiente-TareaFirma.xml). */
    private static final String CAMPO_VISTA_CLAVE_CERTIFICADO = "claveCertificado";

    @Inject
    private ModelServiceFactory modelServiceFactory;

    @CallMethod
    public void firmarDocumentosConAutoFirma(ActionRequest actionRequest, ActionResponse actionResponse) {
        final TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);

        ActionRequestHelper<TareaFirma> actionRequestHelper = new ActionRequestHelper(actionRequest, TareaFirma.class);
        ActionResponseHelper actionResponseHelper = new ActionResponseHelper(actionResponse);

        TareaFirma tareaFirma = tareaFirmaService.getById(actionRequestHelper.getId());

        Optional<BusinessMessages> validationResult = tareaFirmaService.validateFirmarConAutoFirma(tareaFirma);
        if (validationResult.isPresent()) {
            actionResponseHelper.doResponseBusinessMessagesAsError(validationResult.get());
            return;
        }

        AutoFirma autofirma = new AutoFirma(TareaFirma.class)
                .setDni(tareaFirma.getFirmante().getDni());
        if (tareaFirma.getNombreCampoFirma() != null) {
            autofirma.setNombreCampoFirma(tareaFirma.getNombreCampoFirma());
        } else {
            autofirma.setRectangulo(new Rectangulo(tareaFirma.getX().floatValue(),tareaFirma.getY().floatValue(),tareaFirma.getWidth().floatValue(),tareaFirma.getHeight().floatValue()))
                    .setPageNumber(tareaFirma.getPage());
        }

        List<DocumentoFirma> documentosFirma = tareaFirma.getDocumentosFirma();
        for(int i=0;i<documentosFirma.size();i++) {
            autofirma.addSourceTargetField("documentosFirma[" + i + "].documentoOriginal","documentosFirma[" + i + "].documentoFirmado");
        }

        AutoFirma.sendToActionResponse(autofirma,actionResponse);
    }

    @CallMethod
    public void marcarComoFirmada(ActionRequest actionRequest, ActionResponse actionResponse) {
        final TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);

        ActionRequestHelper<TareaFirma> actionRequestHelper = new ActionRequestHelper(actionRequest, TareaFirma.class);

        TareaFirma tareaFirmaOriginal=actionRequestHelper.getOriginalModel();
        TareaFirma tareaFirma = actionRequestHelper.getModel(tareaFirmaService.allowPropertiesMarcarComoFirmada());

        TareaFirma tareaFirmaResuelta = tareaFirmaService.marcarComoFirmada(tareaFirma, tareaFirmaOriginal);

        avisarSiHaQuedadoErronea(tareaFirmaResuelta, actionResponse);

    }

    @CallMethod
    public void marcarComoRechazada(ActionRequest actionRequest, ActionResponse actionResponse) {
        final TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);

        ActionRequestHelper<TareaFirma> actionRequestHelper = new ActionRequestHelper(actionRequest, TareaFirma.class);

        TareaFirma tareaFirmaOriginal=actionRequestHelper.getOriginalModel();
        TareaFirma tareaFirma = actionRequestHelper.getModel(tareaFirmaService.allowPropertiesMarcarComoRechazada());

        TareaFirma tareaFirmaResuelta = tareaFirmaService.marcarComoRechazada(tareaFirma, tareaFirmaOriginal);

        avisarSiHaQuedadoErronea(tareaFirmaResuelta, actionResponse);

    }

    @CallMethod
    public void firmarEnServidor(ActionRequest actionRequest, ActionResponse actionResponse) {
        final TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);

        ActionRequestHelper<TareaFirma> actionRequestHelper = new ActionRequestHelper(actionRequest, TareaFirma.class);

        TareaFirma tareaFirmaOriginal=actionRequestHelper.getOriginalModel();
        TareaFirma tareaFirma = actionRequestHelper.getModel(tareaFirmaService.allowPropertiesFirmarEnServidor());
        String claveCertificado = getClaveCertificado(actionRequestHelper);

        TareaFirma tareaFirmaResuelta = tareaFirmaService.firmarEnServidor(tareaFirma, tareaFirmaOriginal, claveCertificado);

        avisarSiHaQuedadoErronea(tareaFirmaResuelta, actionResponse);

    }

    /************************************************************************************/
    /***************************** Acciones de Validaciones *****************************/
    /************************************************************************************/

    @CallMethod
    public void validateMarcarComoFirmada(ActionRequest actionRequest, ActionResponse actionResponse) {
        final TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);

        ActionRequestHelper<TareaFirma> actionRequestHelper = new ActionRequestHelper(actionRequest, TareaFirma.class);
        ActionResponseHelper actionResponseHelper = new ActionResponseHelper(actionResponse);

        TareaFirma tareaFirmaOriginal=actionRequestHelper.getOriginalModel();
        TareaFirma tareaFirma = actionRequestHelper.getModel(tareaFirmaService.allowPropertiesMarcarComoFirmada());

        Optional<BusinessMessages> validationResult = tareaFirmaService.validateMarcarComoFirmada(tareaFirma, tareaFirmaOriginal);

        if (validationResult.isPresent()) {
            actionResponseHelper.doResponseBusinessMessagesAsError(validationResult.get());
        }

    }

    @CallMethod
    public void validateMarcarComoRechazada(ActionRequest actionRequest, ActionResponse actionResponse) {
        final TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);

        ActionRequestHelper<TareaFirma> actionRequestHelper = new ActionRequestHelper(actionRequest, TareaFirma.class);
        ActionResponseHelper actionResponseHelper = new ActionResponseHelper(actionResponse);

        TareaFirma tareaFirmaOriginal=actionRequestHelper.getOriginalModel();
        TareaFirma tareaFirma = actionRequestHelper.getModel(tareaFirmaService.allowPropertiesMarcarComoRechazada());

        Optional<BusinessMessages> validationResult = tareaFirmaService.validateMarcarComoRechazada(tareaFirma, tareaFirmaOriginal);

        if (validationResult.isPresent()) {
            actionResponseHelper.doResponseBusinessMessagesAsError(validationResult.get());
        }

    }

    @CallMethod
    public void validateFirmarEnServidor(ActionRequest actionRequest, ActionResponse actionResponse) {
        final TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);

        ActionRequestHelper<TareaFirma> actionRequestHelper = new ActionRequestHelper(actionRequest, TareaFirma.class);
        ActionResponseHelper actionResponseHelper = new ActionResponseHelper(actionResponse);

        TareaFirma tareaFirmaOriginal=actionRequestHelper.getOriginalModel();
        TareaFirma tareaFirma = actionRequestHelper.getModel(tareaFirmaService.allowPropertiesFirmarEnServidor());
        String claveCertificado = getClaveCertificado(actionRequestHelper);

        Optional<BusinessMessages> validationResult = tareaFirmaService.validateFirmarEnServidor(tareaFirma, tareaFirmaOriginal, claveCertificado);

        if (validationResult.isPresent()) {
            actionResponseHelper.doResponseBusinessMessagesAsError(validationResult.get());
        }

    }

    /****************************************************************************/
    /***************************** Métodos privados *****************************/
    /****************************************************************************/

    /**
     * Info y no error: el action-group sigue con el force-back al cerrarlo, y la tarea ya no está en la bandeja.
     */
    private static void avisarSiHaQuedadoErronea(TareaFirma tareaFirmaResuelta, ActionResponse actionResponse) {
        if (tareaFirmaResuelta.getEstadoTareaFirma() == EstadoTareaFirma.ERRONEA) {
            actionResponse.setInfo(I18n.get("No se ha podido completar la firma debido a un error en el envío del aviso al destinatario. La tarea ha dejado de estar pendiente y el administrador revisará la incidencia."));
        }
    }

    /**
     * La clave de firma tecleada en el formulario (PIN del dispositivo o contraseña del fichero del
     * certificado), o {@code null} si no se ha tecleado ninguna.
     *
     * <p>Es el único sitio del servidor que conoce el nombre del campo de vista {@code claveCertificado}: no existe en
     * el modelo, así que no lo trae {@code getModel(...)} y se lee directamente del contexto de la petición, que
     * lleva todos los campos del formulario, sean o no de la entidad.
     */
    private static String getClaveCertificado(ActionRequestHelper<TareaFirma> actionRequestHelper) {
        Object claveCertificado = actionRequestHelper.getRequestData().get(CAMPO_VISTA_CLAVE_CERTIFICADO);

        return claveCertificado == null ? null : claveCertificado.toString();
    }

}
