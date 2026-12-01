package com.concurso.repo;

import com.concurso.domain.ReporteQuestao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReporteQuestaoRepository extends JpaRepository<ReporteQuestao, Long> {

    List<ReporteQuestao> findTop200ByStatusOrderByCriadoEmDesc(ReporteQuestao.Status status);

    List<ReporteQuestao> findTop200ByOrderByCriadoEmDesc();

    long countByStatus(ReporteQuestao.Status status);

    boolean existsByQuestionIdAndUsuarioIdAndStatus(Long questionId, Long usuarioId, ReporteQuestao.Status status);

    @Modifying
    @Query("update ReporteQuestao r set r.usuarioId = null where r.usuarioId = :usuarioId")
    int anonimizar(@Param("usuarioId") Long usuarioId);
}
