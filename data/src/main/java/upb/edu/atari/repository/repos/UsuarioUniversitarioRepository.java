package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.UsuarioUniversitario;

import java.util.Optional;
import java.util.UUID;

@Repository
public class UsuarioUniversitarioRepository {
    private final EntityManager entityManager;

    public UsuarioUniversitarioRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(UsuarioUniversitario entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<UsuarioUniversitario> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(UsuarioUniversitario.class, id, lockMode));
    }

    public void eliminar(UsuarioUniversitario entity) {
        entityManager.remove(entity);
    }
}
