package com.concurso.repo;

import com.concurso.domain.CurtidaComentario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CurtidaComentarioRepository extends JpaRepository<CurtidaComentario, Long> {

    List<CurtidaComentario> findByComentarioIdIn(Collection<Long> comentarioIds);

    Optional<CurtidaComentario> findByComentarioIdAndUsuarioId(Long comentarioId, Long usuarioId);

    long countByComentarioId(Long comentarioId);

    void deleteByComentarioId(Long comentarioId);

    void deleteByUsuarioId(Long usuarioId);

    List<CurtidaComentario> findByUsuarioId(Long usuarioId);
}
