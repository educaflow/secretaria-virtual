package com.educaflow.subsystem.security.db.repo;

import com.axelor.auth.db.User;
import com.axelor.db.JPA;
import com.educaflow.subsystem.common.db.CentroUsuario;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.expedientes.db.Profile;
import java.util.LinkedHashSet;
import java.util.Set;

public class AceProfileExpedienteRepository extends AbstractAceProfileExpedienteRepository {

    /**
     * Los perfiles que el usuario tiene sobre un expediente concreto. Recibe el {@code CentroUsuario}
     * del usuario en el centro del expediente, y no solo el usuario, para que nadie tenga perfiles
     * sobre un expediente de un centro al que no pertenece.
     */
    public Set<Profile> findPerfiles(Expediente expediente, CentroUsuario centroUsuario) {
        String jpql = """
                SELECT DISTINCT a.perfil
                FROM com.educaflow.subsystem.security.db.AceProfileExpediente a
                WHERE a.expediente = :expediente
                AND a.usuario = :usuario
                """;

        return new LinkedHashSet<>(JPA.em().createQuery(jpql, Profile.class)
                .setParameter("expediente", expediente)
                .setParameter("usuario", centroUsuario.getUsuario())
                .getResultList());
    }

    /** Lo pregunta el menú cada vez que se pinta, así que se para en la primera que encuentra. */
    public boolean existeEnUnExpedienteAbierto(User usuario) {
        String jpql = """
                SELECT a.id
                FROM com.educaflow.subsystem.security.db.AceProfileExpediente a
                WHERE a.usuario = :usuario
                AND a.perfil <> :creador
                AND a.expediente.abierto = true
                AND a.expediente.centro IN (SELECT cu.centro FROM com.educaflow.subsystem.common.db.CentroUsuario cu WHERE cu.usuario = :usuario)
                """;

        return JPA.em().createQuery(jpql, Long.class)
                .setParameter("usuario", usuario)
                .setParameter("creador", Profile.CREADOR)
                .setMaxResults(1)
                .getResultList()
                .isEmpty() == false;
    }

}
