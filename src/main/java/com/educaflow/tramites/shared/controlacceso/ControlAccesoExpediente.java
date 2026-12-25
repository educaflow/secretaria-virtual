package com.educaflow.tramites.shared.controlacceso;

import com.axelor.auth.db.User;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.base.util.SecurityUtil;
import com.educaflow.subsystem.common.db.Centro;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.expedientes.db.Profile;
import com.educaflow.subsystem.security.service.PerfilesUsuarioService;
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil;

import java.util.Objects;
import java.util.Set;

public final class ControlAccesoExpediente {

    private ControlAccesoExpediente() {
    }

    public static void exigeSerElCreador(Expediente expediente, String mensaje) throws BusinessException {
        User creador = expediente.getUsuarioRegistrador();
        if (creador == null) {
            throw new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " no tiene usuario registrador: lo fija el Tramitador al dar de alta el expediente");
        }
        User usuarioAutenticado = Objects.requireNonNull(SecurityUtil.getUser(), "No hay usuario autenticado: el Tramitador solo dispara eventos de un usuario autenticado");

        if (creador.getId().equals(usuarioAutenticado.getId()) == false) {
            throw new BusinessException(I18n.get(mensaje));
        }
    }

    public static void exigePertenecerAlCentroDelExpediente(Expediente expediente, String mensaje) throws BusinessException {
        Centro centroExpediente = expediente.getCentro();
        if (centroExpediente == null) {
            throw new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " no tiene centro: lo fija el Tramitador al dar de alta el expediente");
        }
        User usuarioAutenticado = Objects.requireNonNull(SecurityUtil.getUser(), "No hay usuario autenticado: el Tramitador solo dispara eventos de un usuario autenticado");

        if (usuarioAutenticado.getCentroUsuario(centroExpediente) == null) {
            throw new BusinessException(I18n.get(mensaje));
        }
    }

    // TramitadorService.validatePerfilDelEstado deja pasar al administrador en cualquier estado (le atribuye
    // todos los perfiles): esta guarda es la misma exigencia del motor, sin esa exención.
    public static void exigeOstentarElPerfilDelEstado(Expediente expediente, String mensaje) throws BusinessException {
        Profile perfilDelEstado = ExpedienteUtil.getState(expediente).getProfile();

        if (perfilDelEstado == null) {
            return;
        }

        exigeOstentarElPerfil(expediente, perfilDelEstado, mensaje);
    }

    public static void exigeOstentarElPerfil(Expediente expediente, Profile perfil, String mensaje) throws BusinessException {
        Set<Profile> perfilesDelUsuario = Beans.get(PerfilesUsuarioService.class).getPerfilesSobreExpediente(expediente, SecurityUtil.getUser());

        if (perfilesDelUsuario.contains(perfil) == false) {
            throw new BusinessException(I18n.get(mensaje));
        }
    }

}
