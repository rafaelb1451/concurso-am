package com.concurso.repo;

import com.concurso.domain.DenunciaComentario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface DenunciaComentarioRepository extends JpaRepository<DenunciaComentario, Long> {

    List<DenunciaComentario> findTop200ByStatusOrderByCriadaEmDesc(DenunciaComentario.Status status);

    List<DenunciaComentario> findTop200ByOrderByCriadaEmDesc();

    List<DenunciaComentario> findByComentarioIdAndStatus(Long comentarioId, DenunciaComentario.Status status);

    List<DenunciaComentario> findByComentarioIdInAndUsuarioIdAndStatus(Collection<Long> comentarioIds,
            Long usuarioId, DenunciaComentario.Status status);

    boolean existsByComentarioIdAndUsuarioIdAndStatus(Long comentarioId, Long usuarioId,
            DenunciaComentario.Status status);

    long countByStatus(DenunciaComentario.Status status);

    void deleteByComentarioId(Long comentarioId);

    void deleteByUsuarioId(Long usuarioId);

    List<DenunciaComentario> findByUsuarioId(Long usuarioId);
}
