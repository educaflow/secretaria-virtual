package com.educaflow.subsystem.tramitador.service;

import com.axelor.db.Model;
import com.axelor.db.modelservice.BusinessMessage;
import com.axelor.db.modelservice.BusinessMessages;
import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.i18n.I18n;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.base.util.SecurityUtil;
import com.educaflow.base.util.TextUtil;
import com.educaflow.subsystem.common.db.Centro;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.expedientes.db.Profile;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.ContextoTramitacion;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State;
import com.educaflow.subsystem.tramitador.tramitacion.internal.ExpedienteLocator;
import com.educaflow.subsystem.tramitador.tramitacion.core.Tramitador;
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil;
import com.educaflow.subsystem.security.service.PerfilesUsuarioService;
import com.google.inject.Inject;
import com.google.inject.persist.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class TramitadorService {

    @Inject
    Tramitador tramitador;

    @Inject
    PerfilesUsuarioService perfilesUsuarioService;

    @Inject
    ExpedienteLocator expedienteLocator;

    @Inject
    ModelServiceFactory modelServiceFactory;


    @Transactional
    public Expediente triggerInitialEvent(ContextoTramitacion contextoTramitacion) throws BusinessException {
        validateTriggerInitialEvent(contextoTramitacion).ifPresent(BusinessMessages::throwIfInvalid);

        return tramitador.triggerInitialEvent(contextoTramitacion);
    }

    /**
     * Dispara un evento sobre el expediente.
     *
     * <p>Quién puede dispararlo es el actor del estado actual. Sin esto, cualquiera con acceso de
     * lectura al expediente podría disparar los eventos de cualquier perfil — por ejemplo, el creador
     * autoaprobándose el expediente con el evento del TRAMITADOR.
     */
    @Transactional
    public void triggerEvent(Expediente expediente, String eventName, Map<String, Object> requestData, EventContext eventContext) throws BusinessException {
        validateTriggerEvent(expediente, eventName, requestData, eventContext).ifPresent(BusinessMessages::throwIfInvalid);

        tramitador.triggerEvent(expediente, eventName, requestData, eventContext);
    }

    public BusinessMessages validateChild(Expediente expediente, Model bean, Class<? extends Model> beanClass, String validateProperty, Map<String, Object> requestData) {
        validateValidateChild(expediente, bean, beanClass, validateProperty, requestData).ifPresent(BusinessMessages::throwIfInvalid);

        return tramitador.validateChild(expediente, bean, beanClass, validateProperty, requestData);
    }


    public VistaExpediente getVistaExpediente(Expediente expediente, Profile profile) {
        validateGetVistaExpediente(expediente, profile).ifPresent(BusinessMessages::throwIfInvalid);

        EventContext eventContext = new EventContext(expediente, profile, modelServiceFactory);
        PhaseEventManager phaseEventManager = expedienteLocator.getPhaseEventManager(expediente.getTipoExpediente(), expediente.getCodePhase());
        String viewName = phaseEventManager.getViewName(expediente, eventContext);

        return new VistaExpediente(viewName, phaseEventManager.getModelClass(), expediente, profile);
    }








    /*************************************************************************************/
    /****************************** Funciones de Validación ******************************/
    /*************************************************************************************/

    public Optional<BusinessMessages> validateTriggerInitialEvent(ContextoTramitacion contextoTramitacion) {
        BusinessMessages businessMessages = new BusinessMessages();

        validateCentroYPerfil(contextoTramitacion, businessMessages);
        validateRepresentacion(contextoTramitacion, businessMessages);

        return businessMessages.isValid() ? Optional.empty() : Optional.of(businessMessages);
    }

    public Optional<BusinessMessages> validateTriggerEvent(Expediente expediente, String eventName, Map<String, Object> requestData, EventContext eventContext) {
        BusinessMessages businessMessages = new BusinessMessages();

        // Con la pantalla obsoleta el resto de comprobaciones se hacen contra un estado que el usuario no ha visto.
        validateUidEstado(expediente, eventContext, businessMessages);
        if (!businessMessages.isValid()) {
            return Optional.of(businessMessages);
        }

        validatePerfilDelEstado(expediente, businessMessages);

        return businessMessages.isValid() ? Optional.empty() : Optional.of(businessMessages);
    }

    /**
     * Validar un detalle es parte de tramitar el expediente: las reglas que se le aplican son las del
     * estado actual, así que quien no es su actor tampoco lo valida.
     */
    public Optional<BusinessMessages> validateValidateChild(Expediente expediente, Model bean, Class<? extends Model> beanClass, String validateProperty, Map<String, Object> requestData) {
        BusinessMessages businessMessages = new BusinessMessages();

        validatePerfilDelEstado(expediente, businessMessages);

        return businessMessages.isValid() ? Optional.empty() : Optional.of(businessMessages);
    }

    public Optional<BusinessMessages> validateGetVistaExpediente(Expediente expediente, Profile profile) {
        BusinessMessages businessMessages = new BusinessMessages();

        validatePerfilDelUsuario(expediente, profile, businessMessages);

        return businessMessages.isValid() ? Optional.empty() : Optional.of(businessMessages);
    }




    /********************************************************************************/
    /****************************** Funciones privadas ******************************/
    /********************************************************************************/

    private void validateCentroYPerfil(ContextoTramitacion contextoTramitacion, BusinessMessages businessMessages) {
        Centro centro = contextoTramitacion.centro();
        if (centro == null) {
            businessMessages.add(new BusinessMessage(I18n.get("Debe indicar el centro")));
            return;
        }

        Set<Profile> perfilesDeInicio = perfilesUsuarioService.getPerfilesDeInicioSobreTramite(contextoTramitacion.tramite(), SecurityUtil.getUser(), centro);
        if (perfilesDeInicio.isEmpty()) {
            businessMessages.add(new BusinessMessage(I18n.get("No puede crear expedientes de este trámite en el centro indicado")));
            return;
        }

        Profile profile = contextoTramitacion.profile();
        if (profile == null || !profile.puedeCrearExpediente() ||!perfilesDeInicio.contains(profile)) {
            businessMessages.add(new BusinessMessage(I18n.get("No puede presentar el expediente de esa forma en el centro indicado")));
        }
    }

    private void validateRepresentacion(ContextoTramitacion contextoTramitacion, BusinessMessages businessMessages) {
        if (contextoTramitacion.presentadoEnRepresentacion() && !contextoTramitacion.tramite().getPermitidoPresentarEnRepresentacion()) {
            businessMessages.add(new BusinessMessage(I18n.get("Este trámite no permite presentar la solicitud en representación de otra persona")));
        }
    }

    /**
     * Dos personas con el mismo expediente abierto: la segunda tramitaría sobre una pantalla obsoleta, encima de lo que
     * hizo la primera. El {@code @Version} de Hibernate no lo ve, porque el expediente se lee en la propia transacción,
     * así que se compara con el {@code uidEstado} que conocía quien dispara el evento, que viene en el
     * {@code EventContext}: lo pone quien hace de controlador (la pantalla lo lleva en un campo oculto del footer y
     * {@code TramitadorController} lo saca de la petición; un callback, p. ej. el de una tarea de firma, lo guardó al crearse).
     * Que falte cualquiera de los dos es un fallo de programación (una vista sin el footer, un contexto construido sin
     * él), no un caso a dejar pasar: sin él no se puede saber si la pantalla está obsoleta.
     */
    private static void validateUidEstado(Expediente expediente, EventContext eventContext, BusinessMessages businessMessages) {
        String uidEstado = eventContext.getUidEstado();
        if (TextUtil.isNullOrBlank(uidEstado)) {
            throw new IllegalStateException("El EventContext del evento sobre el expediente id=" + expediente.getId() + " no trae el uidEstado");
        }
        if (TextUtil.isNullOrBlank(expediente.getUidEstado())) {
            throw new IllegalStateException("El expediente id=" + expediente.getId() + " no tiene uidEstado");
        }

        if (uidEstado.equals(expediente.getUidEstado()) == false) {
            businessMessages.add(new BusinessMessage(I18n.get("Otra persona ha modificado el expediente mientras lo tenía abierto. Vuelva a abrirlo para ver los cambios antes de continuar")));
        }
    }

    private void validatePerfilDelEstado(Expediente expediente, BusinessMessages businessMessages) {
        State state = ExpedienteUtil.getState(expediente);
        Profile profileDelEstado = state.getProfile();
        if (profileDelEstado == null) {
            return;
        }

        Set<Profile> perfilesSobreExpediente = getPerfilesSobreExpediente(expediente);
        if (perfilesSobreExpediente.contains(profileDelEstado)) {
            return;
        }

        businessMessages.add(new BusinessMessage(I18n.get("No puede actuar sobre el expediente en su estado actual. Se necesita el perfil %s y sus perfiles en el expediente son: %s").formatted(profileDelEstado.name(), getNombresPerfiles(perfilesSobreExpediente))));
    }

    private void validatePerfilDelUsuario(Expediente expediente, Profile profile, BusinessMessages businessMessages) {
        Set<Profile> perfilesSobreExpediente = getPerfilesSobreExpediente(expediente);
        if (profile != null && perfilesSobreExpediente.contains(profile)) {
            return;
        }

        String nombrePerfil = profile == null ? "" : profile.name();
        businessMessages.add(new BusinessMessage(I18n.get("Se necesita el perfil %s y sus perfiles en el expediente son: %s").formatted(nombrePerfil, getNombresPerfiles(perfilesSobreExpediente))));
    }

    private Set<Profile> getPerfilesSobreExpediente(Expediente expediente) {
        if (SecurityUtil.isAdmin(SecurityUtil.getUser())) {
            return Set.of(Profile.values());
        }

        return perfilesUsuarioService.getPerfilesSobreExpediente(expediente, SecurityUtil.getUser());
    }


    private String getNombresPerfiles(Set<Profile> perfiles) {
        return perfiles.stream()
                .map(Profile::name)
                .sorted()
                .collect(Collectors.joining(", "));
    }


}
